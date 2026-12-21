# POSP Documentation & KYC — website parity plan (close the field gaps)

**Date:** 2026-12-21
**Goal:** bring the native `feature/pospDocs` flow to field parity with the website `/posp-form` **Profile** step. Rules and the already-built fields are correct; this plan only **adds the fields the website collects that the app is missing**.

---

## STATUS (2026-12-21): PARKED — nothing to build right now

**The app already matches the website's currently-VISIBLE Documentation & KYC flow.** Re-audited `/posp-form` (acct 211178) by rendered `innerText`, which excludes `display:none`. The only fields actually shown to a user are:

> Profile Photo · Email (Verified) · PAN · Education · Upload Cheque / POSP Bank · Address (Proof + Add1/2/3 + Pincode/City/State) · Marital Status · Nominee Relation (+ name/DOB) · Experience (Y/N) · GST (Y/N) · training-consent checkbox · Next

— i.e. **exactly the app's existing 7 steps**. And **no visible field carries a preset default**: marital = "Select", nominee relation = "Select", experience/GST = none checked, consent = unchecked — the app's empty defaults already match. So per "go by what's visible + its defaults", there is **nothing to add**.

**Every field below is hidden (`display:none`) on the live website — WIP/dormant, not shown, no default, mostly not saved. DO NOT build until the website activates them.** This doc is kept only as a ready spec + API contracts for that future work.

| Field | Hidden by | Status |
|---|---|---|
| **Aadhaar Front + Back** | `.field-box` `display:none` | ⛔ parked (hidden) |
| **Nominee PAN** | inactive `.tab-pane` | ⛔ parked (hidden) |
| **Nominee Bank** | inactive `.tab-pane` | ⛔ parked (hidden) |
| **PEP** (`politically_exposed`) | `.field-box` `display:none`; not saved | ⛔ parked (hidden) |
| **Legal-case** (`legal_case`) | `.field-box` `display:none`; not saved | ⛔ parked (hidden) |
| **Other Document** | `.field-box` `display:none` | ⛔ parked (hidden) |
| **Terms & Conditions** | not rendered | ⛔ parked (hidden) |

**One caveat to confirm later:** I could not test whether any of these reveal *after* a PAN upload/verification (a conditional step) without submitting on the live account. If the website later shows + saves them, use the contracts in Phase 0 below (and get backend keys for PEP/legal, which aren't saved yet).

Out of scope regardless: Email OTP (saved email = verified).

---

## Original gap spec (all PARKED — kept only for when the website activates these)

---

## Phase 0 — CONFIRM FIRST (blocking; do not build on guesses)

The API host is **LIVE**; wrong field/Doc_Type names fail silently or write bad data. Before coding, confirm:

1. **Required vs optional** for each of the 6 (esp. whether **Nominee PAN + Nominee Bank** are the **appointee** section shown only when the nominee is a **minor** — the live form has a second "Nominee Relation" + nominee bank block, which strongly suggests an appointee sub-form).
2. **Exact API contract** for each new field:
   - Aadhaar: the multipart `Doc_Type` + part names (today the app uses `PospDocType.PAN` → part `"PanCard"`, etc.). Need the Aadhaar equivalents (likely front/back parts) and whether it runs through `api_verification` (OCR) like PAN or just `upload_onboarding_documents`.
   - PEP / Legal case / T&C: the field keys in the **profile save** call (`saveProfileDetails` → `updateProfile` / `profileFields`). Candidates from the form: `politically_exposed`, `legal_case`, plus a T&C flag.
   - Nominee PAN / Nominee Bank: upload `Doc_Type`s + the nominee account-number/IFSC keys.
   - Source of truth: the website network calls (observe one real upload/save) or the backend team. I can extract the field keys from the site JS if wanted.
3. **Aadhaar number** — does the website store a (masked) Aadhaar number, or image(s) only? If a number, add a masked, non-logged field.

Deliverable of Phase 0: a one-page API contract table. Everything below assumes it is filled in.

### Phase 0 — EXTRACTED CONTRACTS (from `posp_document_testing.js`, ts 2026-12-10, read 2026-12-21)

**A. Document upload** — `POST {host}/onboarding/upload_onboarding_documents` (multipart FormData; every call also sends `Mobile_Number`, `User_Id`, `DocType`, and the file part):

| Document | File part name | `DocType` | Verify call |
|---|---|---|---|
| Profile photo | `Profile_Photo` | `PROFILE` | `api_verification` (face) |
| PAN | `PanCard` | `PAN` | `zoop_pan_verification` |
| **Aadhaar front** | `AadharCard_Front` | `AADHAAR` | **`zoop_aadhaar_verification`** |
| **Aadhaar back** | `AadharCard_Back` | `AADHAAR_BACK` | " |
| Education | `Educational_Certificate` | `QUALIFICATION` | — |
| Address proof (+back) | `Address_Proof_Certificate` / `Address_Proof_Certificate_Back` | `ADDRESS_PROOF` | — |
| Cheque | `POSP_Cancel_Cheque` | `POSP_ACC_DOC` | `bank_details_verification` |
| GST | `GST_CertificateFile` (+ `GST_Registration_Number`, `Is_GST_Registration`) | `GST_CERTIFICATE` | — |
| **Nominee PAN** | `Nominee_Pan_Card` | `NOMINEE_PAN_DOC` | (confirm) |
| **Nominee cheque** | `Nominee_Cancel_Cheque` | (confirm) | (confirm) |
| Other (optional) | `Other_Document` | — | — |

Aadhaar also captures **`Aadhaar_Number`** (12-digit, `aadharPattern`) + **`aadharName`**, verified by `zoop_aadhaar_verification` (same shape as PAN's zoop).

**B. Profile/details save** — `POST {host}/onboarding/update_posp_user_test` (object `update_profile_obj`):
`User_Id`, `Present_*`/`Permanant_*` (State/City/Pincode/Add1/Add2/Add3), `Marital_Status`, `address_proof_type`, **`Is_Sale_Experience`** (experience Y/N), `Is_GST_Registration`, `Nominee_Name`, `Nominee_DOB_On_Pan`, `Nominee_Relationship` (="Self" for self-nominee), plus **`Nominee Type`** = `"Self Nominee"` / `"Other Nominee"` (from `#self_nominee_detail`).

**C. Nominee bank / appointee save** — `saveNomineeDetails` → object `NomineeDetails`:
`Nominee_Bank_Account_No` / `Nominee_Bank_Account_Number`, `Nominee_IFSC_Code` / `Nominee_Ifsc`, `Nominee_Bank_Name`, `Nominee_Bank_Branch`, `Nominee_Bank_City`, `Nominee_Pan`.

### Two decisions this resolves
1. **Nominee PAN + Bank are gated by "Self Nominee" vs "Other Nominee"**, NOT by minor-age. For **Other Nominee** the website collects Nominee PAN (`Nominee_Pan_Card`) + Nominee bank (`Nominee_Cancel_Cheque` + account/IFSC). So the app needs a **Self/Other nominee toggle**, and shows the nominee-KYC sub-form only when "Other".
2. **PEP (`politically_exposed`) and Legal-case (`legal_case`) are in the website HTML (with `#political_err`/`#legal_err`) but are NOT read or sent** in the current `update_posp_user_test` payload — i.e., **website work-in-progress**. Action: before building these two, get the intended save keys from the backend (don't invent them); the UI fields are safe to add now, the submit wiring waits on the contract.

**Still to confirm:** exact file-size limit (JS method), nominee relation dropdown option list, whether Aadhaar number is mandatory, and the `Nominee_Cancel_Cheque` DocType.

---

## Phase 1 — Models & options

- `model/PospDocStep.kt`: add **`AADHAAR`** between `PAN` and `ADDRESS` (title/subtitle/listTitle/listSubtitle). This changes the count to **8/… ** — the `label` ("x/N") and Home progress auto-scale off `entries.size`, so verify both.
- `model/PospDocUiStates.kt`:
  - New `PospAadhaarState` (frontUri, backUri, optional number, errors, isLoading, notice).
  - Extend `PospNomineeState` with nominee PAN (fileUri + optional number) and nominee bank (cheque uri, accountNumber, ifsc, bankName, branch) — ideally gated by an `isAppointee`/`needsNomineeKyc` flag from Phase 0.
  - Extend `PospOtherDetailsState` with `isPep: Boolean?`, `hasLegalCase: Boolean?`, `hasAcceptedTerms: Boolean`.
  - Add `PospField` entries: `AADHAAR_FRONT`, `AADHAAR_BACK`, (`AADHAAR_NUMBER`), `NOMINEE_PAN_FILE`, (`NOMINEE_PAN_NUMBER`), `NOMINEE_CHEQUE`, `NOMINEE_ACCOUNT`, `NOMINEE_IFSC`, `PEP`, `LEGAL_CASE`, `TERMS`.
- `model/PospDocsAction.kt`: add actions — `OnAadhaarPicked(side,uri)`, `OnPepSelected(Boolean)`, `OnLegalCaseSelected(Boolean)`, `OnTermsChange(Boolean)`, nominee PAN/bank pick+text actions.
- `model/PospDocOptions.kt`: no new enums unless Phase 0 says the nominee relation list differs; if so, extend `PospNomineeRelation`.

## Phase 2 — Validation (`util/PospDocValidator.kt`)

- `aadhaar(state)`: front file required; back file required; (if numeric) 12-digit Aadhaar regex `^[2-9][0-9]{11}$`; reuse `fileSize`.
- Extend `nominee(...)`: when `needsNomineeKyc`, require nominee PAN file (+ `pan()` on number if captured) and nominee bank (reuse `accountNumber`, `ifsc`).
- Extend `otherDetails(state)`: add `PEP` required (Y/N non-null), `LEGAL_CASE` required, `TERMS` required (`!hasAcceptedTerms`). Keep existing marital/experience/GST/consent checks.

## Phase 3 — ViewModel (`viewmodel/PospDocsViewModel.kt`)

- Add `_aadhaar` StateFlow + `onAadhaarAction` (pick front/back → validate → `api_verification`?/upload → `finishStep(AADHAAR)` with next = ADDRESS).
- Wire `AADHAAR` into `openStep` / `openPrevious` / `nextStep` ordering (insert after PAN).
- Extend nominee save + the Other Details final `saveProfileDetails(...)` to carry PEP, legal case, T&C, and nominee PAN/bank. Keep the `isNomineeReady()` guard.
- Keep per-step upload pipeline identical (`api_verification → update_doc_log → upload_onboarding_documents`) for the new document uploads.

## Phase 4 — API & repository

- `data/api/PospOnboardingApi.kt`: reuse `readDocument(api_verification)` + `upload_onboarding_documents` for Aadhaar/nominee files (new `Doc_Type`s from Phase 0). Extend the profile-save body with `politically_exposed`, `legal_case`, terms flag, nominee PAN/bank keys.
- `core/repository/posp/PospDocumentsRepositoryImpl.kt`: add `checkAadhaar/uploadAadhaar(front,back)`, nominee-PAN and nominee-bank upload paths; extend `profileFields(...)` / `PospProfileDetails` with the new keys.
- `data/model/PospOnboardingModels.kt` + `PospOnboardingMapper.kt`: add `PospDocType` entries + any mapping.

## Phase 5 — UI (Compose, AppColors/AppTypography only, `@Preview` per screen)

- New `ui/PospAadhaarScreen.kt` (front + back upload cards; mirror `PospAddressScreen` two-file pattern / reuse `PospDocumentUploadCard`).
- Extend `ui/PospNomineeScreen` with nominee PAN + nominee bank cards (conditional on appointee/minor).
- Extend `ui/PospOtherDetailsScreen.kt` with PEP (Y/N), Legal case (Y/N) radio rows and a 2nd checkbox for T&C.
- `ui/PospDocsRoutes.kt` + `navigation/PospDocsGraph.kt`: route + wire the new Aadhaar screen.
- List row for Aadhaar in `ui/PospDocumentListScreen.kt` is automatic from the enum.

## Phase 6 — Home card

- `core/repository/posp/PospStatus.withDocuments(steps)` counts `steps.size`; adding Aadhaar makes it 8. Verify `DOCS_KYC_SHARE` progress math and the "x of N sent" text still read right. "KYC pending / never Completed from docs alone" stays.

## Phase 7 — Validate & preview

- Unit tests for the new `PospDocValidator` rules (aadhaar, nominee KYC, PEP/legal/terms required).
- Build `assembleDebug`; preview every new/changed screen on device (observe-only), **no submit on the live host** until a seeded test account with doc-logs is used.
- Re-run the website-vs-app parity check once built.

---

## Constraints (carry over)
- Website wins over Figma on any conflict; documents before training; stop before HyperVerge KYC.
- Only `AppColors` / `AppTypography`; no inline colors/sizes. Dummy data only in `@Preview`. No hardcoded runtime data (empty/0 on error).
- Don't log/store PAN, Aadhaar, account numbers, OTP in plaintext; keep them out of chat.
- Full API URLs (method + host + params) in any doc.
- `USE_NATIVE_DOCS = BuildConfig.DEBUG` — release still uses the website form; don't flip until parity is verified.

## Suggested sequencing
Phase 0 (confirm) → 1–2 (models+validation, testable) → 3–4 (VM+API) → 5 (UI) → 6 (Home) → 7 (verify). Aadhaar (new step) is the largest slice; PEP/legal/T&C are the smallest (3 fields in one screen) and can land first as a quick win once Phase 0 confirms the save keys.
