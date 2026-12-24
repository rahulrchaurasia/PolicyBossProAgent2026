# POSP PAN card: wrong image, manual entry, and "PAN already exists"

Make the app's PAN step follow the website's flow when the image can't be read. Branch
`feature/posp`, module `app`, package `feature/pospDocs`.

**Sources:** the website script `posp_document_testing.js` (`ZoopOCR`, `check_pan_availablity`,
`PanVerification`, `check_pan_similarity`), plus two live runs by the user on
https://www.policyboss.com/posp-form.

---

## 1. What the website does

1. The user picks an image. The server tries to read the PAN from it.
2. **Read fails** (blurry, wrong image, or no valid PAN or date of birth found): the popup opens
   straight away with "Unfortunately your PAN Card document verification has failed", a PAN field,
   a date of birth field and SUBMIT. Both fields are empty.
3. SUBMIT checks the PAN format (4th letter must be P) and that the user is at least 18.
4. It checks whether the PAN is already registered.
   - **Exists:** popup "PAN ALREADY EXISTS". Nothing is saved. OK goes back to the entry popup.
   - **New:** continue.
5. It verifies the typed PAN, then saves the log and uploads the image.
6. The PAN row shows "Verified".

**Read succeeds:** the same checks run without the popup. If the PAN exists, the popup shows and the
image is cleared.

**Do not copy these website mistakes**
- Step 5 ignores the verification answer and always saves `Verified_By_API = Yes`.
- The "already exists" popup shows the other person's name, SSID and FBA ID.

## 2. APIs, in order

| # | Call | Params |
|---|---|---|
| 1 | `POST https://api.policyboss.com:5443/onboarding/api_verification` (multipart) | `Mobile_Number`, `User_Id`, `DocType=PAN`, `PanCard` (file) |
| 2 | `GET https://api.policyboss.com:5443/onboarding/check_pan_status?pan={pan}&ss_id={ssid}` | Exists when `Msg` is `PAN_ALREADY_EXIST` |
| 3 | `POST https://api.policyboss.com:5443/onboarding/zoop_pan_verification` | `User_Id`, `Pan_Number`, `Doc_Type=PAN` |
| 4 | `POST https://api.policyboss.com:5443/onboarding/update_doc_log` | `Mobile_Number`, `User_Id`, `Verified_By_API`, `Uploaded_By_Ss_Id`, `Doc_Type=PAN`, `Remark` |
| 5 | `POST https://api.policyboss.com:5443/onboarding/upload_onboarding_documents` (multipart) | As `PospDocumentUpload.Pan` sends today |

All five already exist in `PospDocumentsRepository`. No new API is needed.

## 3. Gaps in the app today

- **A. Wrong image does not open the sheet.** In `PospDocsViewModel.readPanCard()`, `NOT_READABLE`
  only shows an inline message and an empty PAN field. The sheet opens only for other failures.
- **B. Manual submit skips checks 2 and 3.** `manualSubmitPan()` goes straight to log and upload, so
  someone else's PAN can be submitted, and a correct PAN can never become Verified.
- **C. "Already registered" is only a message on the card**, not a popup.

## 4. What to build

### 4.1 Read fails: open the sheet immediately
- `NOT_READABLE` opens the existing `PospPanFailureSheet` with no extra tap.
- Do the same when the server returns a number that fails `PospDocValidator.pan`. Prefill that number
  so the user can correct it.
- Keep the picked image. Closing the sheet returns to the PAN screen, where the user can retake the
  image or type the number.
- A file that is empty, too large or can't be opened still shows its error under the upload box, with
  no sheet.
- A readable card with no date of birth keeps today's behaviour: verification usually returns it, and
  the user is asked only if it doesn't.

### 4.2 Sheet text
- Title: "We couldn't read your PAN card" after a failed read, "PAN verification failed" after a
  failed verification.
- Message: "Enter your PAN number and date of birth to continue."
- Button: "Submit"; while working, "Please wait" and disabled.

### 4.3 Manual submit
Run in this order, and stop at the first failure:
1. `PospDocValidator.panManual`. Show errors under the fields.
2. `checkPanAvailable(pan)`
   - `PAN_ALREADY_REGISTERED`: show the message from 4.4. Save nothing.
   - No clear answer (offline, timeout, server error): show the message **inside the sheet**, save
     nothing, keep the typed values, let the user submit again.
3. `verifyPan(pan)`
   - Success: use the returned name, date of birth and gender (they win over typed values), send
     `YES`, show **Verified**.
   - Any failure: send `NA`, show **Verification Pending**. Never send `YES` or `NO` here.
4. Log and upload, close the sheet, go to the next step as today.

If the upload fails, keep the sheet open with the values and show the reason inside it. Clear any old
`panDetails` before a new check, so details from another PAN are never sent.

### 4.4 "PAN already exists" message
Changed on 23 Dec 2026: this was a popup above the sheet. It is now a field error, so the user sees
the reason and the number together. This differs from the website on purpose.
- Red PAN box, with this under it: "This PAN is already registered with another account. Check the
  number or contact support." Same for the manual sheet and the normal path. No popup.
- It goes away when the PAN is changed. Closing the sheet keeps it on the card.
- The typed date of birth stays. Never show the other person's name, SSID, FBA ID, ERP code or RM.

### 4.5 Status

| Result | `Verified_By_API` | Label |
|---|---|---|
| PAN verified (normal or manual) | `Yes` | Verified |
| Manual PAN, could not be verified | `NA` | Verification Pending |
| PAN already exists | Nothing sent | Unchanged |

## 5. Files
- `viewmodel/PospDocsViewModel.kt`: `readPanCard`, `offerManualPanEntry`, `manualSubmitPan`
- `model/PospDocUiStates.kt`: sheet-reason state in `PospPanState`
- `model/PospDocsMessages.kt`: texts
- `ui/PospPanScreen.kt`: sheet text, messages inside the sheet, previews

Share the check and verify steps with `verifyPan()` instead of writing them twice. No hardcoded
runtime data; sample values only in `@Preview` and tests.

## 6. Unit tests (`PospDocsViewModelTest`)
1. Unreadable image: sheet opens, nothing is logged or uploaded.
2. Number in the wrong format from the image: sheet opens with that number.
3. Manual, new and verified: calls run check, verify, log Yes, upload; row is Verified.
4. Manual, new but not verified: log NA, upload; row is Verification Pending.
5. Manual, already exists: error under the PAN, no verify, log or upload; the sheet keeps the values.
6. Manual, duplicate check has no clear answer: message in the sheet, nothing saved, retry works.
7. Manual, upload fails: sheet stays open with values, retry works.
8. Normal path, already exists: error under the PAN, no manual sheet.
9. Under 18 or invalid PAN: field errors, no calls.

Update the existing tests that expect the old behaviour, such as `manual pan submit uploads as
pending and advances` and `a registered pan is a hard stop...`.

## 7. Check on the phone
This is the live server. Use only the user's own test account and PAN, with their go-ahead.
- Wrong image: the sheet opens by itself.
- A PAN that already exists: the message shows under the PAN in the sheet, nothing is saved.
- The user's correct PAN: Verified, and still Verified after reopening the app.
- Not confirmed yet: whether the server accepts `NA` for PAN. Check this before release.
