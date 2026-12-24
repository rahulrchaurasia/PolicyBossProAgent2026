# POSP PAN, Education and Bank: saved details, locked until removed

**Status:** built on 23 Dec 2026. Sections 3 and 4 describe the app before the change and what was asked.

Make the app's PAN, Education and Bank steps behave like the website after a document is saved. Branch
`feature/posp`, module `app`, package `feature/pospDocs`.

**Sources:** the website script `posp_document_testing.js` (`verifyDocuments`, `ZoopOCR`,
`Bank_IFSC_Verification`, `Bank_Account_Verification`, `removeDocument`, and the page-load code), plus
a live run by the user on https://www.policyboss.com/posp-form.

---

## 1. What the website does

### Bank
1. The user picks a cheque. The server tries to read the account number and IFSC.
2. **Read fails:** the upload box is replaced by empty Account Number and IFSC fields, with "Please
   provide your account details."
3. When both are filled, it looks up the IFSC, then verifies the account.
   - **Bank or branch not found:** the user types the bank name and branch, then the account is verified.
   - **Account not verified:** the fields are cleared and the message shows again. Nothing is saved.
   - **Verified:** the log is saved with `Yes`, the cheque is uploaded, the row shows "Verified".
   - **App only (not on the website):** after a complete read the app shows "We've read your cheque -
     Check these details with your cheque, then tap Fetch account details.", because nothing is checked
     or saved until that button is tapped. It shows again if the user leaves and comes back.
4. After saving, the account number, IFSC, bank name and branch are shown. Account number and IFSC are
   locked. **Remove** clears everything.

### Education
1. A fixed note is always visible: "POSP must be at least 10th pass."
2. The user needs both a file and a qualification. It is logged with `NA`, so it shows
   "Verification Pending".
3. After saving, the qualification is shown but **locked**, and so is the file box.
4. **Remove** deletes the file, resets the dropdown to "Select" and unlocks both.

## 2. APIs

| Call | Params |
|---|---|
| `POST https://api.policyboss.com:5443/onboarding/api_verification` (multipart) | `Mobile_Number`, `User_Id`, `DocType=POSP_ACC_DOC`, `POSP_Cancel_Cheque` (file) |
| `POST https://api.policyboss.com:5443/onboarding/bank_ifsc_verification` | `User_Id`, `Ifsc`, `doc_type=POSP_ACC_DOC` |
| `POST https://api.policyboss.com:5443/onboarding/bank_details_verification` | `User_Id`, `Account_Number`, `Ifsc_Code`, `docType=POSP_ACC_DOC` |
| `POST https://api.policyboss.com:5443/onboarding/update_doc_log` | `Mobile_Number`, `User_Id`, `Verified_By_API`, `Uploaded_By_Ss_Id`, `Doc_Type`, `Remark` |
| `POST https://api.policyboss.com:5443/onboarding/upload_onboarding_documents` (multipart) | As `PospDocumentUpload.Education` and `CancelledCheque` send today |
| `GET https://api.policyboss.com:5443/onboarding/remove_documents?User_Id={ssid}&Doc_Type={docType}` | `QUALIFICATION` or `POSP_ACC_DOC` |

**Where the saved values come from** (checked on the live server, 23 Dec 2026)
- `GET https://api.policyboss.com:5443/onboarding/get_posp_doc_details?User_Id={ssid}` is what
  `getSavedDetails()` called before. It is an older record: `DOB_On_PAN`, `Education`, the bank fields,
  the address and the nominee are **not in it**.
- `GET https://api.policyboss.com:5443/onboarding/get_user_status?Ss_Id={ssid}&session_id={session}` is
  what the website uses. Without the website's session it answers 401, so the app can't use it.
- `GET https://horizon.policyboss.com:5443/posps/dsas/view/{ssid}` works, and the app already calls it
  after login. **Use this one.** Read from `POSP_USER`: `Education` (2 = 10th, 3 = 12th, 4 = Graduate),
  `Pan_No`, `Bank_Account_No`, `Ifsc_Code`, `Bank_Name`, `Bank_Branch`.

## 3. The app today

**Already right, do not change:** the bank read, manual entry and verify order; nothing saved when the
account fails; typed details kept for a retry (better than the website, which clears them).

**To fix**
- **A. Education, reopened after saving:** the dropdown is empty, so "Continue" fails with "Select your
  qualification." The user is stuck unless they pick a value, and that value is never sent.
- **B. Education dropdown is not locked.** Changing it looks accepted but does nothing.
- **C. Bank, reopened after saving:** the saved account details are not shown, and the button says
  "Fetch account number" and is disabled.
- **F. PAN, reopened after saving:** the number is not shown and the button is disabled.
- **D. Saved details never arrive**, because of the wrong call (section 2). This also affects the saved
  address, nominee, marital status, GST and date of birth.
- **E. Education note** is missing. The yellow box has similar text but disappears once a file is added.

## 4. What to build

### 4.1 Saved details
- Switch `getSavedDetails()` to the `posps/dsas/view` call and read `POSP_USER`. `DOB_On_PAN`,
  `Nominee_Relationship`, `POSP_Sources`, `Present_Add1` and `Present_Pincode` are there too.
  `Marital_Status`, `Is_Sale_Experience` and `Is_GST_Registration` were absent on an account that has not
  saved them; keep them null when absent, and check them on one that has.
- The answer has a `Cache_Key`, so it may be a little old. Values just sent win over it.
- Add the fields from section 2 to `PospSavedDetails` and `PospOnboardingMapper.savedDetails`. An unknown
  or blank `Education` becomes null. Keep account details out of logs and `toString()`.
- Fill them into the step in `prepare(step)`. After an upload in this session, use the values just
  sent, so reopening the step never shows older ones.

### 4.2 Education
- Show "Note: POSP must be at least 10th pass." under the subtitle area, always visible.
- **Saved, and no new file picked:** show the saved qualification, dropdown locked (grey, no sheet),
  with the hint "To change this, remove it first." Hide "Retake image". Button: "Continue",
  which only moves on.
- **Remove:** existing confirmation, then the dropdown is empty and unlocked and the file box is empty.
- **Rejected:** unlocked, so the user can upload again directly.
- **Saved file, but the server has no qualification:** unlocked. Ask for both the qualification and the
  file, because the qualification is only sent together with the file.
- **Saved details could not be loaded:** keep it locked and let "Continue" work. Never show a guess.
- Before the first upload, the dropdown stays free to change, also after picking a file.
- `PospDropdown` needs an `enabled` parameter; `ClickableDateField` already has one.

### 4.3 Bank
- **Saved, and no new file picked:** show account number, IFSC, bank name and branch, all read-only.
  Hide "Retake image". Button: "Continue", which only moves on.
- **Remove:** clears all fields and starts again from the cheque upload.
- **Rejected:** unlocked, starts again from the cheque upload.
- **Read fails:** as today, empty account number and IFSC fields appear on the same screen, not in a sheet.

### 4.4 PAN
- **Saved (Verified or Verification Pending):** show the PAN number, read-only and grey. Hide "Retake
  image". Button: "Continue", which only moves on, with no verify or upload.
- **Remove:** clears the number and starts again from the PAN card upload.
- **Rejected or Invalid:** unlocked, starts again from the upload.

One rule for all three: `isSaved` is true when the document has a `docUrl` and its status is Verified or
Verification Pending. The ViewModel sets it in `prepare(step)`; the screens only read it.

## 5. Files
- `data/model/PospOnboardingModels.kt`, `data/model/PospOnboardingMapper.kt`
- `model/PospDocUiStates.kt`, `util/PospDocValidator.kt`, `viewmodel/PospDocsViewModel.kt`
- `ui/PospEducationScreen.kt`, `ui/PospBankScreen.kt`, `ui/PospPanScreen.kt`
- `ui/components/PospFormFields.kt` (`PospDropdown`), `PospDocumentUploadCard.kt` (hide "Retake image"),
  `PospSingleDocumentUploadScreen.kt` (note, locked file box)

No hardcoded runtime data; sample values only in `@Preview` and tests.

## 6. Unit tests
1. Saved details are parsed from `POSP_USER`, including a missing or unknown `Education`.
2. Education saved: qualification shown, selecting another is ignored, "Continue" moves on with no upload.
3. Education removed: dropdown empty and unlocked, both fields required again.
4. Education rejected: unlocked.
5. Education saved with no qualification on the server: unlocked, file required.
6. Saved details failed to load: "Continue" still works.
7. Upload, then reopen in the same session: shows the values just sent.
8. Bank saved: details shown and locked, "Continue" moves on with no verify or upload.
9. Bank removed: fields cleared, back to the cheque upload.
10. Bank account not verified: nothing logged or uploaded, typed values kept.
11. PAN saved: number shown and locked, "Continue" moves on with no calls. Removed: cleared. Invalid: unlocked.

## 7. Check on the phone
This is the live server. Upload or remove only on the user's own test account, with their go-ahead.
- PAN, Education and Bank: save, leave, reopen, close and reopen the app. Same values, still locked.
- Remove each one, then upload again with a different value.
