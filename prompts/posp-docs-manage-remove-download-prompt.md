# POSP Documentation & KYC — manage an uploaded document (Download / Remove / Re-upload) + bank wrong-details UX: analysis & implementation prompt

**Date:** 2026-12-22 · **Branch:** feature/posp

Act as a **Senior Android Engineer & Architect** (Kotlin, Jetpack Compose, Material 3, MVVM, repository pattern, StateFlow, Hilt, Retrofit3 + kotlinx.serialization, reusable components). Objective: let the POSP bring **Documentation parity** with the website for *managing* an already-uploaded document — **Download**, **Remove**, and **re-upload** — available per document both **before** and **after** that document's own verification (as long as the overall set isn't finalised), and settle the **bank cheque "wrong details"** UX (bottom sheet vs inline animated card).

Everything below is grounded in the current code and the website script (`posp_document_testing.js`, origin-cdnh.policyboss.com/website/UI22/js/, page https://www.policyboss.com/posp-form). The API host is **LIVE** — see the guardrails at the end before any real call.

---

## 1. What the website does (the parity target)

From the screenshots (Education Cert, Address Proof, Profile Picture) and the script:

- Under every uploaded document the user sees two actions: **Download** and **Remove** — e.g. Education shows `QualificationC….jpg` + **Verification Pending** + Download/Remove; Address Proof the same; Profile Picture shows **Verified** + **Remove**.
- **Remove is available even when that single document reads "Verified"** (Profile image). So a per-document `Verified`/`Verification Pending` status does **not** lock it.
- **Download** = open the file's URL. The server returns a per-document `Doc_URL`; the display name is just the last path segment (`doc_url.split("/").last()`). (`posp_document_testing.js` ~line 1000–1012.)
- **Remove** = `GET /onboarding/remove_documents?User_Id={ss_id}&Doc_Type={DocType}`; on success the field resets to the empty "Browse a file" state so the user can upload again. (`removeDocument()`, `posp_document_testing.js:1382`.)
- **What *does* lock everything:** once the whole submission is finalised — `Is_Doc_Verified === "Yes"`, `Is_Doc_Approved === "Yes"`, or `Is_IIB_Uploaded === "Yes"` — the site switches to the summary / exam view and the per-document edit affordances go away (`posp_document_testing.js:3211–3260`). So Remove/Download are a property of the **editable documentation stage**, not of an individual doc's status.

**Doc_Type values** (website `doc_fields`, line 21): `PAN`, `QUALIFICATION`, `ADDRESS_PROOF`, `ADDRESS_PROOF_BACK`, `AADHAAR(_BACK)`, `POSP_ACC_DOC`, `NOMINEE_ACC_DOC`, `NOMINEE_PAN_DOC`, `OTHER`, `GST_CERTIFICATE`, `PROFILE`.

---

## 2. What the app does today (grounded in code)

- There is **no** "remove an uploaded (server) document" and **no** "download" feature. The only `remove`/`delete` in the flow is `files.deleteIfCameraPhoto(uri)` — cleaning up **local temporary camera files**, not server documents (`PospDocsViewModel.kt` — ~15 call sites, e.g. :256, :295, :537, :709, :1117).
- A finished step is **locked**: tapping a done row shows `ALREADY_SUBMITTED` (`PospDocsViewModel.openStep`, :176). There is no way to replace a submitted document from the app.
- The server document URL **is already parsed** but only as a boolean: `hasFile = it.text("Doc_URL").isNotEmpty()` (`PospOnboardingMapper.kt:98`). The actual URL is discarded.
- Step → `PospDocType` mapping already exists (`PospOnboardingMapper.kt:156–167`): `SELF_PHOTO→PROFILE, EDUCATION→QUALIFICATION, PAN→PAN, ADDRESS→ADDRESS_PROOF (+ADDRESS_PROOF_BACK), BANK→POSP_ACC_DOC, OTHER_DETAILS→GST_CERTIFICATE`. `PospDocType` enum: `PROFILE, QUALIFICATION, PAN, ADDRESS_PROOF, ADDRESS_PROOF_BACK, POSP_ACC_DOC, GST_CERTIFICATE`.
- API surface: `PospOnboardingApi` (`data/api/PospOnboardingApi.kt`) — has `get_posp_doc_log_details`, `get_posp_doc_details`, `api_verification`, `zoop_pan_verification`, `bank_*`, `update_doc_log`, `upload_onboarding_documents`, etc. **No `remove_documents`.** Host constants `HOST` / `ONBOARDING` are defined there (:96).
- Shared upload UI: `PospSingleDocumentUploadScreen` → `PospUploadBox` (`ui/components/`). The step screens are `PospSelfPhotoScreen`, `PospEducationScreen`, `PospPanScreen`, `PospAddressScreen`, `PospBankScreen`, `PospOtherDetailsScreen`. The list is `PospDocumentListScreen` (status chips per step).
- `PospDocStatus` (`model/PospDocStep.kt`): `NOT_STARTED, VERIFICATION_PENDING, VERIFIED, SAVED, INVALID, REJECTED`; `isDone = VERIFIED || VERIFICATION_PENDING || SAVED`.

**Gap summary:** the app can upload and (now) handle verify-failure, but it cannot **download**, **remove**, or **replace** a document that already reached the server — the exact capability in images 1, 2 and 4.

---

## 3. Feature A — Download / Remove / Re-upload an uploaded document

### 3.1 Behaviour (acceptance criteria)
For every document step (Self Photo, Education, PAN, Address proof + its back, Bank cheque, GST cert):
1. When the step has a server document (`hasFile == true`, i.e. the server returned a `Doc_URL`), the step screen shows, under the file: **Download** and **Remove** — and the file name (last path segment), mirroring the website.
2. **Download** opens/saves the `Doc_URL`. This is an **outward action** → confirm per the guardrails (it's a download). Prefer opening in the system viewer/browser via an `Intent`/Custom Tab; do not stream file bytes through anything that logs them.
3. **Remove** calls `remove_documents`, and on success returns that step to `NOT_STARTED`, clears the cached URL/fields, and lets the user upload again. Show a confirm dialog first ("Remove this document? You'll need to upload it again.") — removal is destructive and user-initiated.
4. Available while the overall documentation is **still editable**. Hide Download/Remove (lock) once the whole set is finalised — `Is_Doc_Verified`/`Is_Doc_Approved`/`Is_IIB_Uploaded == Yes` (mirror the website's summary lock). A single doc being `VERIFIED`/`VERIFICATION_PENDING` must **not** hide them.
5. After a successful remove, refresh statuses (`loadStatuses()`), so the list row drops back to no-status and `nextStep` recomputes.

### 3.2 Data layer
- **API:** add to `PospOnboardingApi`:
  ```kotlin
  /** GET https://api.policyboss.com:5443/onboarding/remove_documents?User_Id={ssid}&Doc_Type={type} */
  @GET("${ONBOARDING}remove_documents")
  suspend fun removeDocument(
      @Query("User_Id") ssId: String,
      @Query("Doc_Type") docType: String,
  ): Response<JsonElement>
  ```
- **Parse the URL:** in `PospOnboardingMapper` keep the URL, not just the boolean — add `docUrl: String` (and `fileName = docUrl.substringAfterLast('/')`) to the per-step saved model so the UI can show the name + download. (Today only `hasFile` survives — `:98`.)
- **Repository:** add `suspend fun removeDocument(step: PospDocStep): PospResult<Unit>` that maps `step → PospDocType` (reuse the existing mapping, factor it out of the mapper so both upload and remove share it), calls the API, and returns a typed result. Map failures through the existing `PospDocsMessages.notice(result)` path.
- **Doc_Type for the Address back side:** Address can hold two documents (`ADDRESS_PROOF` + `ADDRESS_PROOF_BACK`, Voter ID). Removing the address proof should remove both sides (or offer each) — decide with product; default: remove both, since the back is meaningless without the front.

### 3.3 State & ViewModel
- Extend each step's saved/loaded state with `docUrl: String?` / `fileName: String?` and an `isRemoving: Boolean`.
- Add actions: `data class OnDownloadDocClick(val step)` and `data class OnRemoveDocClick(val step)` (+ a confirm path). Emit `PospDocsEvent.OpenUrl(url)` for download (new event) and run remove inside the existing `submit { }` guard so double-taps are swallowed.
- On remove success: reset that step's UI state to empty, then `loadStatuses()`.
- Add a single source of truth for the **finalised/locked** flag (parsed from `get_user_status`/doc-log: `Is_Doc_Verified/Approved/IIB`). Gate the Download/Remove affordances on `!isLocked`.

### 3.4 UI
- Add a reusable `PospUploadedFileActions(fileName, onDownload, onRemove, enabled)` row (Download link + Remove link, matching the website's blue/red treatment), rendered by `PospSingleDocumentUploadScreen` (and the Address screen for the back side) whenever `docUrl != null && !isLocked`.
- Keep the existing `PospUploadBox` for the empty/re-upload state; after Remove the box returns to "Tap to upload".
- **Where editing happens (decided):** the user edits a verified/pending document by **entering that step screen**, not via a separate "modify" action on the list row. Tapping a done row **reopens the step** with the uploaded file shown + Download/Remove; **Remove is what unlocks re-upload** (exactly like the website). This replaces today's `ALREADY_SUBMITTED` dead-end (`PospDocsViewModel.openStep`, :176) with: open the step in a read/manage state. Rationale: one place (the step screen) owns the file + validation logic; the list row stays a simple **status + navigation** row and isn't duplicated.
  - Concretely: in `openStep`, when `isDone(step)` **and** `!isLocked`, open the step (in manage mode) instead of sending `ALREADY_SUBMITTED`. Keep `ALREADY_SUBMITTED` only when `isLocked` (finalised).
- Confirm dialog: reuse the app's standard dialog component; copy: title "Remove document", body "You'll need to upload it again before you can submit.", actions Remove / Cancel.

---

## 4. Feature B — Bank cheque "wrong details": bottom sheet vs inline card (recommendation)

**Recommendation: inline, animated reveal — NOT a bottom sheet.** Here's the decision rule, so the whole flow stays consistent:

- **Bottom sheet** is the right pattern **only** when the inputs are *not otherwise on screen* and appear **as a failure fallback** — that's exactly the PAN case we shipped (PAN + DOB surface only when verification fails).
- **Bank is different:** account number + IFSC are **already part of the normal READ stage** and are shown **inline** today (`PospBankScreen.kt:55–78`, revealed once `stage != NOT_READ`). The "wrong details" case is simply the user **editing those already-visible inline fields** and tapping **Fetch account details** again. Introducing a bottom sheet would duplicate fields that are already on the screen and break the mental model.

So for bank:
1. Keep account/IFSC **inline**. On a verify failure (`ACCOUNT_NOT_VERIFIED` / `CHEQUE_NOT_READ`), keep the user on the screen, show the notice banner (already done), keep the fields editable, and let them retry — no new surface.
2. Add polish: wrap the revealed fields in `AnimatedVisibility` (expand/fade) so they **slide in** when the cheque is read, and gently **scroll to / highlight** the field that failed. This is the "card opens in a recommended animated way" the question asks for — achieved inline, not via a sheet.
3. Consistency guideline to document in code: **bottom sheet = failure-only fields that aren't otherwise visible (PAN); inline animated = fields that belong to the stage flow (Bank).** One rule, predictable everywhere.

(If product insists bank must visually mirror the website's PAN-style popup, the bottom-sheet component from the PAN work is reusable — but that's a product call, and it's the non-recommended option.)

---

## 5. Feature C — Remove after verified (it's the same as Feature A)

"Even after Verified you can delete it" (Profile image 4) is **not a separate feature** — it falls out of Feature A §3.1(4): the affordance is gated on the **overall finalised/locked** flag, not on the per-document status. So once Feature A is built correctly, a `VERIFIED`/`VERIFICATION_PENDING` single document still shows Remove/Download until the whole set is approved. Just make sure the gating condition is the overall lock flag — do **not** hide on `status.isDone`.

---

## 6. Suggested build order
1. Data: `remove_documents` endpoint + repository method + mapper keeps `docUrl`/`fileName` + shared `step→PospDocType` + parse the overall `isLocked` flag.
2. ViewModel: actions (download/remove/confirm), `OpenUrl` event, remove→reset→`loadStatuses()`, lock gating.
3. UI: `PospUploadedFileActions` row in `PospSingleDocumentUploadScreen` (+ Address back), confirm dialog, download via Intent/Custom Tab.
4. Bank: `AnimatedVisibility` reveal + scroll-to-error (Feature B polish).
5. Wire for every step; handle Address front+back.

## 7. Tests (JUnit, existing `PospDocsViewModelTest` / `FakePospDocumentsRepository` infra)
- `remove returns the step to NOT_STARTED and refreshes` — fake records `remove <DocType>`; assert status resets and `loadStatuses()` re-ran.
- `remove is offered for a verified document but hidden once the set is locked` — assert the affordance/flag, not navigation.
- `download emits OpenUrl with the server Doc_URL`.
- `a failed remove shows a notice and keeps the document` — error path leaves state intact.
- Mapper: `Doc_URL is parsed into docUrl + fileName (last path segment)`.
- Bank: existing inline retry still works; no new sheet introduced.

## 8. Edge cases & guardrails
- **LIVE host.** Do **not** call `remove_documents` against a real agent's data while testing. Never write to **account 150253**. Use only a disposable test identity; don't reuse `NetworkConstants.SESSION_ID` for `session_id`.
- **Download is an outward action** and **Remove is destructive** — both are user-initiated with confirmation; never auto-remove, never batch-remove.
- Don't log the `Doc_URL`, PAN/DOB/account numbers, or the ss_id in plaintext.
- Remove then immediately re-upload must be race-safe: run inside the `submit { }`/single-flight guard; disable the buttons while `isRemoving`.
- If `remove_documents` succeeds on the server but the refresh fails, show the "couldn't load" + Try again path (already exists) rather than a stale "removed" UI.
- Respect the finalised lock: after KYC/approval, the whole form is read-only (match the website summary view).

---

**Decided (see §3.4):** editing a verified/pending document happens by **entering the step screen** (tapping the list row reopens it in manage mode); the list row stays status + navigation only — no separate "modify" action on the row.

**Open product questions to confirm before coding:** (a) Address back-side removal — both together or individually? (b) Exact copy for the confirm dialog and the finalised-lock message.
