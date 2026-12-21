# POSP Documentation & KYC — navigation flow: analysis, options & implementation prompt

**Date:** 2026-12-21 · **Branch:** feature/posp

Act as a **Senior Android Engineer** (Kotlin, Jetpack Compose, Material 3, MVVM, repository pattern, StateFlow, Hilt, type-safe navigation, reusable components). Objective: make the per-step navigation of the Documentation & KYC flow **consistent and predictable**, and keep each step's on-screen status in sync with the document list.

---

## 1. How it works today (grounded in the code)

Single completion contract — `PospDocsViewModel.finishStep(step, status, notice)`:
- Updates that step's list item status, then decides navigation:
  - `notice != null || !hasStatuses || wasRejected` → **back to list**
  - `isAllSubmitted` → uploaded/summary screen
  - else if a later not-submitted step exists → **`openStep(next)` (auto-advance)**
  - else → back to list
- The **list updates only when `finishStep` runs.**

Per step:
| Step | Interaction | When `finishStep` is called |
|---|---|---|
| **Self Photo** | 1 tap: pick → submit (`submitPhoto`) | immediately on submit → auto-advances to Education |
| Education | 1 tap: pick → submit | on submit → auto-advance |
| **PAN** | **3 stages** (`NOT_READ → READ → VERIFIED`): upload/OCR (`readPan`) → **Verify** (`verifyPan`/zoop) → **Submit** (`submitPan`) | only at the **final Submit** (`submitPan`) |
| Address | pick + fields → submit | on submit → auto-advance |
| Bank | 3 stages (read cheque → verify account → submit) | final submit |
| Nominee + Other Details | saved together | Other Details submit |

### Why Self Photo feels smooth but PAN doesn't
- Self Photo = **one action → finishStep → auto-advance**.
- PAN = **three actions**; `finishStep` fires only on the 3rd (Submit). After `verifyPan` succeeds the screen shows **"Verified" (stage = VERIFIED)** but **the list is NOT updated and nothing advances** until the user taps the final Submit/Continue. If the user goes back after seeing "Verified," the list still shows PAN as not-done — the reported bug (screenshot: PAN row has a chevron, no status).

So **"verified on the screen" ≠ "done in the list."** The list is correct (it reflects `finishStep`); the mismatch is that PAN surfaces a verified state *before* the step is actually finished.

---

## 2. Your specific questions, answered

1. **After PAN fetch succeeds, do we go back to the list and reselect, or go directly (Next)?**
   Go **directly**. The flow already auto-advances on `finishStep`; the fix is to make PAN reach `finishStep` without a confusing extra manual hop (see §3). Returning to the list to reselect is the *fallback* model (Option B), not the preferred one.

2. **PAN "Verified" not showing in the main list, and does it auto-reflect?**
   It auto-reflects **only after `finishStep`** (optimistic `_list.update`, no server round-trip). Today PAN's `finishStep` is the final Submit, so verifying (zoop) alone doesn't update the list. Fix: either finish PAN right after verify, or mark the list "in progress" on verify (§3).

3. **Self Photo auto-moves to Education but PAN doesn't — is PAN verification slow?**
   Not a timing issue. It's the 1-tap vs 3-stage difference above. `verifyPan` is a network call but it's awaited; the screen moves to stage VERIFIED when it returns. The gap is purely that PAN needs a 2nd/3rd tap before `finishStep`.

4. **Scenario 2 — "Unfortunately your PAN Card document verification has failed" (website asks PAN + DOB). Our app uses only PAN, not DOB?**
   - The app **does collect and save the PAN DOB** — `PospPanState.dob`, validated by `PospDocValidator.adultDob`, saved as `DOB_On_PAN` (`PospDocumentsRepositoryImpl:217`). It is editable and pre-filled from zoop/the card.
   - The verify endpoint `zoop_pan_verification` takes **only `User_Id, Pan_Number, Doc_Type` — no DOB** (`PospOnboardingApi:54`). So the app matches the backend contract; the website's popup DOB feeds the saved profile, which the app also captures. **No gap — DOB is already handled.**
   - When OCR can't read the card, the app already lets the user **type the PAN manually** (`NOT_READABLE → stage READ`, `PAN_NOT_READ` notice) — the native equivalent of that website popup. If product wants DOB re-entered at that exact point too, it already is (the DOB field is on the PAN screen).

5. **Is the "verification failed" message used in Self Photo? Which Compose screen is Self Photo?**
   - **No.** That message is PAN-specific: `PospDocsMessages.PAN_NOT_VERIFIED` ("PAN verification failed"). Self Photo has its **own** message `PHOTO_NOT_VERIFIED`. They are separate and must not be shared.
   - Self Photo screen = **`app/.../feature/pospDocs/ui/PospSelfPhotoScreen.kt`**. PAN screen = `PospPanScreen.kt`. (All screens live in `feature/pospDocs/ui/`.)

---

## 3. Navigation options (pick one standard, apply to every step)

**Option A — Guided auto-advance (recommended; keeps today's model, makes it uniform).**
A step is "done" only via `finishStep`, which auto-advances to the first incomplete step; the last step → summary. Make multi-stage steps (PAN, Bank) reach `finishStep` as their single terminal action:
- Unify the PAN screen's primary button as a progressive CTA: **"Verify PAN" → (on success) "Continue"**, and treat the whole screen as one step. Optionally **auto-finish on verify**: once zoop succeeds and name/DOB are present+valid, run the upload + `finishStep(PAN, VERIFIED)` immediately so PAN behaves like Self Photo (1 meaningful confirmation). Keep an explicit "Continue" only if product wants the user to confirm the editable name/DOB first.
- Pros: fastest, linear, consistent. Cons: less overview; Back must return to the list.

**Option B — Hub-and-spoke checklist (return to list after every step).**
After any step completes, always `send(OpenList)`; the list row now shows Verified/Pending; the user taps the next item. Pros: clear progress, fully consistent, user-paced. Cons: more taps. (This is a one-line change: make `finishStep` always OpenList.)

**Option C — Hybrid (best UX, a bit more work).**
Auto-advance (Option A) **and** reflect progress in the list the moment a sub-stage completes:
- On `verifyPan` success, set the PAN list row to an **in-progress** status (e.g. VERIFICATION_PENDING) so leaving mid-flow doesn't look "not started."
- Show a brief inline "Verified ✓" confirmation, then advance.
- Add a consistent bottom bar on every step: primary **"Continue"** (= finish+advance) and a secondary **"Back to list."**

**Recommendation:** **Option A** for consistency with the least churn, upgraded toward **Option C** for PAN/Bank specifically (reflect the verified sub-state in the list so the screenshot bug can't happen).

---

## 4. Implementation prompt (hand this to the engineer / next session)

> **Role:** Senior Android Engineer — Kotlin, Jetpack Compose, Material 3, MVVM, StateFlow, Hilt, type-safe navigation, reusable components.
>
> **Goal:** Make the POSP Documentation & KYC per-step navigation consistent, and keep each step's on-screen verification status in sync with the document list. Work on branch `feature/posp`.
>
> **Current contract (keep it):** `PospDocsViewModel.finishStep(step, status, notice)` updates the list item and auto-advances to the first incomplete step when there's no notice; else returns to the list. One-tap steps (Self Photo, Education, Address) already feel right.
>
> **Fix the multi-stage steps (PAN, Bank) so they match:**
> 1. Treat the whole PAN screen as one step. Make the primary CTA progressive: **Upload/Read → "Verify PAN" → "Continue"**. On `verifyPan` success with a valid, present name + DOB, either (a) auto-run the upload and `finishStep(PAN, VERIFIED)` so it behaves like Self Photo, or (b) require one explicit "Continue" tap that calls `submitPan` → `finishStep`. Choose (a) unless product wants the user to confirm the editable name/DOB; make it a single clear decision, not three ambiguous taps.
> 2. **Reflect the verified sub-state in the list immediately** (Option C): when `verifyPan` (and the bank's `verifyAccount`) succeeds, set that list row to `VERIFICATION_PENDING`/in-progress so backing out never shows it as "not started." The final `finishStep` then sets VERIFIED.
> 3. Apply the identical pattern to the Bank step (read cheque → verify account → submit).
>
> **Status display:** the list row and the step screen must read the same status source (`_list` items). Never show "Verified" on a screen while the list row is empty. Use a shared status → label/color mapper (reuse `PospDocStatus`), one reusable status chip composable for both the list and the step header.
>
> **Navigation rules (uniform for all 7 steps):**
> - Completing a step = exactly one terminal action that calls `finishStep`.
> - After `finishStep`: auto-advance to the first incomplete step; if all submitted → uploaded/summary; on a notice or a re-submitted (rejected) doc → return to list.
> - Back from a step → return to the list (not the previous step), matching `OnBackClick`.
> - Keep the existing dependency guard (Other Details requires Nominee).
>
> **Messages:** keep step-specific notices separate — `PHOTO_NOT_VERIFIED` (Self Photo) and `PAN_NOT_VERIFIED` (PAN) must not be shared. Keep the manual-PAN-entry path (`NOT_READABLE → stage READ`, `PAN_NOT_READ`) as the native equivalent of the website's "enter PAN + DOB" popup; the DOB field already lives on the PAN screen and saves as `DOB_On_PAN`.
>
> **Constraints:** AppColors/AppTypography only (no inline colors/sizes); dummy data only in `@Preview`; no hardcoded runtime data (empty/0 on error); don't log PAN/DOB/account in plaintext; add a `@Preview` for each changed screen; add/extend unit tests for the navigation decision in `finishStep` and the PAN/Bank stage transitions. Build `:app:assembleDebug` and verify on device (observe-only, no live submit on a real account).
>
> **Screens in scope:** `PospSelfPhotoScreen.kt`, `PospPanScreen.kt`, `PospBankScreen.kt`, `PospDocumentListScreen.kt`, and `PospDocsViewModel.kt` (navigation). Reuse components in `ui/components/`.

---

## 5. Files to touch
- `feature/pospDocs/viewmodel/PospDocsViewModel.kt` — `finishStep`, `verifyPan`/`submitPan`, bank `verifyAccount`/`submitBank`; set in-progress list status on verify.
- `feature/pospDocs/ui/PospPanScreen.kt`, `PospBankScreen.kt` — progressive single CTA, status header chip.
- `feature/pospDocs/ui/PospDocumentListScreen.kt` — ensure rows render the in-progress/verified states.
- `feature/pospDocs/model/PospDocUiStates.kt` / `PospDocStatus` — if an explicit "in progress" state is added.
- `feature/pospDocs/ui/components/` — one shared status chip.
- Tests: `PospDocsViewModelTest.kt` — navigation + stage transitions.
