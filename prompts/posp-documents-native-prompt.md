# Prompt: POSP Documentation flow, native screens up to "Proceed to KYC"

Act as a Senior Android Architect (Kotlin, Jetpack Compose, Material 3, MVVM, StateFlow, Coroutines, Hilt, Retrofit).
Keep the existing architecture. Do not commit.

## Goal
A newly registered user logs in and sees the "Complete POSP set up" card on Home. Tapping
**Documentation & KYC** opens native screens that collect every document and detail the website
(https://www.policyboss.com/posp-form) requires, and ends on the **Documents uploaded! / Proceed to KYC** screen.

This replaces the 18 Dec 2026 decision to open `posp-form` in a WebView. Keep the WebView code; only the card's
Documentation & KYC tap changes.

## Who wins in a conflict
1. Website flow, fields, rules and APIs.
2. Existing project code and components.
3. Figma and the screenshots in `../pospFlow/`: look and layout only.

## Flow
Home card → Upload documents (hub) →
1/7 Self photo → 2/7 Education → 3/7 PAN → 4/7 Address → 5/7 Bank → 6/7 Nominee → 7/7 Other details →
Documents uploaded! → Proceed to KYC (**stop here**).

- On Home, show Documentation & KYC as the first step of the card, before Training & Exam. Update `PospSetupCardTest`.
- **No email step.** The website treats an email that is already saved as Verified and asks for no OTP, and Register always collects
  one. The mobile is already checked by the login OTP.
- Fallback only: if `AppDataManager.userEmail` is blank, show one Email + OTP screen before step 1 (reuse `OTPVerifyAccountContent`).
  It has no step number and is not listed on the hub.
- The hub lists all steps with their real status. Its button reads "Start with face verification", or "Continue" when resuming.
- On open, read the server status and resume at the first incomplete step.
- Previous goes one step back without losing data. System back returns to the hub.
- A rejected document shows "Rejected" and its remark on the hub. Tapping it opens only that step, then returns to the hub.

## Left out on purpose (do not build)
- Marriage certificate and Account statement: Figma shows them only under "Re-Upload Start", and the website has no DocType for them.
- "Fetch PAN from DigiLocker": no API known.
- Nominee contact number: the website has no field for it.
- "200 Boss Coins received": not confirmed by the business.
- PAN–Aadhaar not linked warning and Bank Account Inactive sheet: no API field found that reports them. Show the normal
  failure message instead.
- "We've deposited ₹1": show only if a real response confirms it.
- Politically exposed / convicted questions: the website shows them, but no code was found that saves them.
- HyperVerge KYC, microphone, training, exam, final OTP, the ₹999 payment.

## Screens, fields and rules
Every file must be larger than 0 and at most 2 MB. Compress images to fit; reject a larger PDF with a message.

| Step | Fields | Rules |
|---|---|---|
| Fallback: email | Email, OTP | only when no email is saved; valid email; 4 digits; resend after 59 s |
| 1 Self photo | Photo | JPG, JPEG or PNG; no PDF; `rememberPospDocumentPicker(imagesOnly = true)` |
| 2 Education | Qualification, certificate | 10th = 2, 12th = 3, Graduate = 4 (send the number); image or PDF |
| 3 PAN | Card, PAN number, name, date of birth | `[A-Z]{3}P[A-Z][0-9]{4}[A-Z]`; age 18+; DD-MM-YYYY |
| 4 Address | Proof type, front, back (Voter ID only), line 1, lines 2–3 (optional), pincode, city, state | line 1 is 3–50 characters with no "XXX"; pincode is 6 digits, not starting with 0; city and state come from the pincode |
| 5 Bank | Cheque, account number, IFSC, bank name, branch | 5–20 digits, not all zeros; `[A-Z]{4}0[A-Z0-9]{6}` |
| 6 Nominee | Relation, name, date of birth | Self, Mother, Father, Spouse, Son, Daughter; Self needs no name or date; name up to 75 characters; 15+ years between parent and child |
| 7 Other details | Marital status, sales experience, GST (number and certificate if Yes), training consent | Single, Married, Divorced, Widow; 15-character GST format; hide GST for PARTNERPOS users; consent is required |

Voter ID (type 6) needs **both sides**:
- Choosing Voter ID shows two upload boxes, "Front side" and "Back side". All other types show one.
- Submit stays disabled until both are added. If only the back is missing, show "Please upload the back side of your Voter ID".
- Send both files in the same upload call: `Address_Proof_Certificate` and `Address_Proof_Certificate_Back`.
- Switching to another type clears the back side.

Address proof types: 1 Passport, 2 Letter from a public authority, 3 Driving licence, 4 Utility bill (up to 2 months old),
5 Bank statement or passbook (up to 3 months old), 6 Voter ID, 7 Registered rent or lease agreement,
8 Municipal or property tax receipt.

The two-tap PAN and Bank buttons from Figma stay:
- PAN: **Fetch PAN number** = read the card. **Fetch PAN details** = check duplicate, then verify. Then Submit.
- Bank: **Fetch account number** = read the cheque. **Fetch account details** = IFSC lookup, then verify. Then Submit.
- Show the green "Valid" chip only after the verify API succeeds. Figma shows it one tap too early.
- Values read from an image stay editable. Editing one clears "Valid" and requires verifying again.

## APIs
`{ssid}` = `AppDataManager.userSsId`, `{mobile}` = `AppDataManager.userMobile`.

Every document follows this order: check the file on the phone → verify (if it has an API) → log → upload → refresh status.

**Shared**
- `GET https://api.policyboss.com:5443/onboarding/get_posp_doc_log_details?User_Id={ssid}`: status of each document
- `GET https://api.policyboss.com:5443/onboarding/get_posp_doc_details?User_Id={ssid}`: saved details
- `POST https://api.policyboss.com:5443/onboarding/update_doc_log` (form): Mobile_Number, User_Id, Verified_By_API, Uploaded_By_Ss_Id, Doc_Type, Remark
- `POST https://api.policyboss.com:5443/onboarding/upload_onboarding_documents` (multipart): Mobile_Number, User_Id, DocType, file, details
- Do not depend on `GET https://api.policyboss.com:5443/onboarding/get_user_status?Ss_Id={ssid}&session_id={session_id}`
  until the backend explains where the app gets `session_id`. Never reuse `NetworkConstants.SESSION_ID` for it.

**Email (fallback screen only)**
One OTP call carries both the mobile and the email, and the code is checked against the mobile. There is no separate email-only API.
- `GET https://api.policyboss.com:5443/generateOTP/{mobile}/{email}/EduApp/515/EduApp`
- `GET https://api.policyboss.com:5443/resendOTP/{mobile}/{email}/EduApp/515/EduApp`
- `GET https://api.policyboss.com:5443/onboarding/verifyOTP/{mobile}/{otp}`
- Save with `POST https://api.policyboss.com:5443/onboarding/upload_onboarding_documents`: Email_Id, User_Id

**Read and verify**
- `POST https://api.policyboss.com:5443/onboarding/api_verification` (multipart): Mobile_Number, User_Id, DocType and the file.
  PROFILE + Profile_Photo, PAN + PanCard, POSP_ACC_DOC + POSP_Cancel_Cheque
- `GET https://api.policyboss.com:5443/onboarding/check_pan_status?pan={pan}&ss_id={ssid}`: Msg = PAN_ALREADY_EXIST means stop
- `POST https://api.policyboss.com:5443/onboarding/zoop_pan_verification` (form): User_Id, Pan_Number, Doc_Type = PAN
- `POST https://api.policyboss.com:5443/onboarding/bank_ifsc_verification` (form): User_Id, Ifsc, doc_type = POSP_ACC_DOC
- `POST https://api.policyboss.com:5443/onboarding/bank_details_verification` (form): User_Id, Account_Number, Ifsc_Code, docType = POSP_ACC_DOC
- `GET https://api.policyboss.com:5443/onboarding/get_pincode_details?Pincode={pincode}`

**Upload fields** (DocType, file field, details)
- PROFILE, Profile_Photo
- QUALIFICATION, Educational_Certificate, Education
- PAN, PanCard, Pan_No, Name_On_PAN, DOB_On_PAN, Father_Name, Gender
- ADDRESS_PROOF, Address_Proof_Certificate (+ Address_Proof_Certificate_Back for Voter ID), Address_Proof_Type
- POSP_ACC_DOC, POSP_Cancel_Cheque, Bank_Account_No, Ifsc_Code, Name_as_in_Bank, Bank_Name, Bank_Branch, Micr_Code
- GST_CERTIFICATE, GST_CertificateFile, GST_Registration_Number, Is_GST_Registration = Yes

`Verified_By_API`: Yes or No for photo, PAN and bank, matching what the verify API really said. NA for education, address proof
and GST. Voter ID also logs ADDRESS_PROOF_BACK.

**Address, nominee and other details: the same API, called twice (as on the website)**
- Step 4 saves the address fields and address_proof_type first (address lines in capitals), then uploads the proof.
- Step 7 saves the nominee and other details.
- `POST https://api.policyboss.com:5443/onboarding/update_posp_user_test` (form): User_Id; Present_ and Permanant_ versions of
  State, City, Pincode, Add1, Add2, Add3; Nominee_Relationship (+ Nominee_Name, Nominee_DOB_On_Pan unless Self); Marital_Status;
  address_proof_type (the name, not the number); Is_Sale_Experience; Is_GST_Registration.
- Keep the spelling `Permanant_`.
- Hold the nominee as a draft until the step 7 call succeeds. Show "Documents uploaded!" only after it succeeds.

Never call, even while testing: `send_appointment_letter_mail`, `remove_documents`, `generateOTP_New`, `start_training_call`, any payment page.

## Network layer: two traps
1. `QuoteRequestIdentityInterceptor` adds `source` and `device_id` to every `api.policyboss.com` call. Skip paths that start with
   `/onboarding/`, `/generateOTP` and `/resendOTP`. Add a test, and keep the quote tests green.
2. The debug logger prints full bodies, so PAN, account numbers, OTPs and photos would reach Logcat. Turn off body logging for these calls.

Uploads may need a longer write timeout than 30 s; set it only for this API.

## Structure
- `feature/pospDocs/data/api/PospOnboardingApi.kt` (full URLs, as in `CarInsuranceApi`), `data/model/`
- `core/repository/posp/PospDocumentsRepository.kt` + `Impl`, bound in `RepositoryModule`
- `feature/pospDocs/domain/`: validators and step/status mapping as pure Kotlin
- `feature/pospDocs/ui/`: one stateless Content and one Route per screen, `UiState` / `Action` / `UiEvent`, and a ViewModel
  scoped to the flow's nested nav graph so the draft survives between steps
- New typed routes in `Dest.kt`, a nested graph in `MainGraph.kt`
- Files: hold the Uri, stream it on IO; never keep the bytes in UI state

Reuse, do not duplicate: `PospSingleDocumentUploadScreen` (`extraContent`), `rememberPospDocumentPicker`, `PospDocumentHeader`,
`PospDocumentUploadCard`, `PospAlertBanner`, `PospIrdaiInfoBox`, `PrimaryCTAButton`, `AppOutlinedTextField`, `PanTextField`,
`AppSearchableBottomSheet`, `ClickableDateField`, `AppLoadingOverlay`, `OTPVerifyAccountContent`.

## Look (Figma)
- Blue header with faint circles and a curved bottom edge; white rounded card overlapping it; light grey page; pill buttons.
- "Retake image" with a camera icon under the preview, in place of the small X.
- The IRDAI note shows only while no file is selected.
- First step: one wide button. Later steps: Previous + Submit.
- Update the shared components once so all steps match. Follow `.agents/rules/`.

## Colours and text styles
- Use only `AppColors` and `AppTypography` (`MaterialTheme.typography`, plus the extension styles in `AppTypography.kt`).
- No `Color(0x…)`, no `fontSize =`, no `.copy(fontSize…)` in screens or components. If one is missing, add it to `AppColors` or
  `AppTypography.kt` and reuse it.
- Clean the existing `pospDocs/ui/components` files too: they have an inline `Color(0xFFF8F9FA)` and several inline `fontSize`.

## Data, errors, previews
- Runtime shows real data only. On error show an empty field or the error state, never samples. Dummy data only in `@Preview` and tests.
- Previews for every screen: empty, filled, loading, error; plus verified and failed for PAN and Bank. Use no real person's PAN or account number.
- Use `ErrorMessages` / `NetworkError`, `ConnectivityObserver` and `statusBarTopPadding()` as described in
  `docs/network-and-server-error-handling.md`.
- Each failure has its own message and next step (file too large, card not readable, PAN format, PAN already registered,
  PAN not verified, cheque not readable, account not verified, pincode not found, offline).
- For PAN_ALREADY_EXIST, never show the other person's details.
- Disable the button while a call runs. No endless retries: after 2 automatic tries, show Try again.
- If logging succeeds and the upload fails, Try again repeats only the upload.
- Mask PAN and account number once saved. Do not write them to disk or logs.

## Proceed to KYC
Show the "Documents uploaded!" screen. Its button calls `onProceedToKyc`, which for now shows a "KYC is coming soon" message.
Do not open the KYC page: it needs the microphone, which the app does not support yet, and HyperVerge is set to one video attempt.

## Build order (stop and report after each)
0. Ask me for sample responses of the two status GETs, `api_verification`, `zoop_pan_verification`, `bank_details_verification`
   and `get_pincode_details`, taken with a test user. Build the response models from them; do not guess field names.
1. Tokens, shared component restyle, all screens with previews. No network.
2. API, repository, the two network fixes.
3. Self photo and Education end to end.
4. PAN, then Bank.
5. Address, Nominee, Other details, Documents uploaded.
6. Hub status, resume, rejected documents, Home card tap and order.

The API host is live. Do not send a POST or an OTP without my go-ahead and a test user.

## Tests
- Validators: PAN, IFSC, account, pincode, age 18+, nominee age gap, GST, file size.
- Resume picks the first incomplete step; rejected maps to re-upload.
- `Verified_By_API` is Yes only after a successful verify; editing a value clears it.
- PAN_ALREADY_EXIST stops before verify, log and upload.
- Failed upload: the retry does not log again.
- Saved email skips the email screen; blank email shows it.
- Voter ID without a back side cannot be submitted; other types send no back file.
- Nominee Self sends no name or date; GST No sends no GST upload.
- Interceptor skips onboarding calls and still tags quote calls.
- Run `./gradlew :app:testDebugUnitTest`. All tests pass.

## Done when
A test user can go from the Home card to "Documents uploaded!", close the app midway and resume at the right step, and every
value sent matches the website's field names.

## Still to confirm on the real server
- Rejected documents: the website calls `remove_documents` before a new upload. The app uploads the new file directly, because that
  call deletes data. Backend to confirm the new file replaces the rejected one.
- `GET https://api.policyboss.com:5443/onboarding/get_posp_doc_details?User_Id={ssid}`: confirm it returns Nominee_Relationship,
  Marital_Status, Is_Sale_Experience, Is_GST_Registration, GST_Registration_Number, DOB_On_PAN, POSP_Sources and the Present_ address.
  Until then the app also remembers, on the phone, that the last two steps were saved.
