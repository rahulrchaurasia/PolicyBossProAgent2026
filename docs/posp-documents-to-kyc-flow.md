# POSP flow: documents → KYC → final submission

**Checked:** 24 Dec 2026 on the live website with test account 25674. No ID was uploaded and no video was recorded.

| Mark | Meaning |
|---|---|
| ✅ Seen | Opened on the live website |
| 📄 Code | Read in the website's script or the HyperVerge workflow file, not run |
| 🖼 Doc | From the team's onboarding screenshots (2024) |
| ❓ Open | Needs an answer from the backend team or HyperVerge |

## 1. Short answer

- **The app does not need a QR code or scanner.** The QR only moves a user from a computer to a phone.
- On a phone, `https://www.policyboss.com/hyperverge_kyc?ss_id={ssid}` opens "Which ID Card are you using?" directly. ✅
- **Recommended:** open that page inside the app, allow camera and microphone, then check the result with our server.
- After KYC the user still has to accept the application form and enter a final OTP. The app has neither yet.

## 2. Full flow

```mermaid
flowchart TD
    A[7 document steps] --> B[Application form + terms<br/>KYC row: Proceed For KYC]
    B --> C{Device?}
    C -->|Computer| D[Proceed on Mobile: QR / short link]
    C -->|Phone| E[Choose ID card]
    D --> E
    E --> F[Photo or upload of the ID, review]
    F --> G{ID read and matched?}
    G -->|No| R[Manual review]
    G -->|Yes| H[Video instructions, English or Hindi]
    H --> I[Read the sentence aloud, up to 30 s]
    I --> J{Live face + face match?}
    J -->|No| R
    J -->|Yes| K[Approved]
    K --> L[Our server saves the result]
    R --> L
    L --> B2[Same form again]
    B2 -->|KYC is SUCCESS| M[Submit → OTP]
    B2 -->|KYC failed| B
    M --> N[Appointment letter email]
    N --> O[Verification pending]
```

| # | Step | Website | App today | Proof |
|---|---|---|---|---|
| 1 | Seven document steps | Yes | Built | ✅ |
| 2 | Form with details, terms and KYC row | Yes | **Missing** | ✅ |
| 3 | "Proceed For KYC" popup → "Click Here" | Yes | "Proceed to KYC" button | ✅ |
| 4 | HyperVerge KYC | Yes | **Built** (24 Dec 2026), camera, microphone and closing checked on a phone | ✅ up to PAN photo tips, then 📄 🖼 |
| 5 | Same form again, KYC row "SUCCESS" | Yes | **Missing** | 📄 |
| 6 | Submit → OTP | Yes | **Missing** | 📄 🖼 |
| 7 | Appointment letter by email | Yes | **Missing** | 📄 🖼 |

## 3. Document APIs (already in the app)

`{ssid}` is the logged-in user's SSID.

| Use | Method and URL | Params |
|---|---|---|
| Status of each document | GET `https://api.policyboss.com:5443/onboarding/get_posp_doc_log_details` | `User_Id` |
| Saved details | GET `https://horizon.policyboss.com:5443/posps/dsas/view/{ssid}` | in the path |
| Read photo, PAN or cheque | POST `https://api.policyboss.com:5443/onboarding/api_verification` | multipart: `Mobile_Number`, `User_Id`, `DocType`, file |
| PAN already used? | GET `https://api.policyboss.com:5443/onboarding/check_pan_status` | `pan`, `ss_id` |
| Verify PAN | POST `https://api.policyboss.com:5443/onboarding/zoop_pan_verification` | `User_Id`, `Pan_Number`, `Doc_Type` |
| Find bank | POST `https://api.policyboss.com:5443/onboarding/bank_ifsc_verification` | `User_Id`, `Ifsc`, `doc_type` |
| Verify account | POST `https://api.policyboss.com:5443/onboarding/bank_details_verification` | `User_Id`, `Account_Number`, `Ifsc_Code`, `docType` |
| City and state | GET `https://api.policyboss.com:5443/onboarding/get_pincode_details` | `Pincode` |
| Log a document | POST `https://api.policyboss.com:5443/onboarding/update_doc_log` | `Mobile_Number`, `User_Id`, `Verified_By_API`, `Uploaded_By_Ss_Id`, `Doc_Type`, `Remark` |
| Upload a document | POST `https://api.policyboss.com:5443/onboarding/upload_onboarding_documents` | multipart |
| Remove a document | GET `https://api.policyboss.com:5443/onboarding/remove_documents` | `User_Id`, `Doc_Type` |
| Save nominee and other details | POST `https://api.policyboss.com:5443/onboarding/update_posp_user_test` | form fields |

## 4. KYC: our server's calls, in order

| # | When | Method and URL | Params / result | Proof |
|---|---|---|---|---|
| 1 | The form opens and KYC is not done | POST `https://api.policyboss.com:5443/onboarding/update_doc_log` | `User_Id`, `Verified_By_API=NA`, `Uploaded_By_Ss_Id`, `Doc_Type=KYC`, `Status=Pending` | ✅ |
| 2 | "Proceed For KYC" | GET `https://api.policyboss.com:5443/onboarding/initiate_kyc_link` | `ss_id`; emails the KYC link | ✅ |
| 3 | The KYC page opens | GET `https://api.policyboss.com:5443/onboarding/get_posp_user_status` | `Ss_Id` → `KYC_Status`, `Is_KYC_Rejected`, `KYC_Transaction_Id`, `KYC_On` | ✅ |
| 4 | KYC is not already done | GET `https://api.policyboss.com:5443/onboarding/hyperverge_token` | none → `Data.result.token` | ✅ |
| 5 | 5 s after HyperVerge closes, also when the user cancels | GET `https://api.policyboss.com:5443/onboarding/hyperverge_kyc_result` | `trxId`, `ssId` → `KYC_Status`, `Hyperverge_Failure_Reason` | 📄 |
| 6 | 5 s later, pass or fail | Page opens `https://www.policyboss.com/posp-form` | – | ✅ |

- `trxId` is made by the page: the current time in milliseconds. The workflow name is `SKYC`.
- KYC is complete only when `KYC_Status = SUCCESS`. The form also needs the KYC document link and no rejection.
- If KYC is already done, the page shows "KYC already completed." 📄 🖼

## 5. KYC: what HyperVerge does

The page uses HyperVerge's web library 8.7.3. These calls are made by HyperVerge, **not by our app**.

| # | Screen or check | HyperVerge URL (POST) | Rule | Proof |
|---|---|---|---|---|
| 1 | Start | `https://ind.idv.hyperverge.co/v1/startTransaction` | – | ✅ |
| 2 | Choose PAN, licence (two sides) or licence (one side) | – | India only | ✅ |
| 3 | Capture or upload the ID, review it | `{regional host}/v1/readId` | Checks glare, blur, photo of a screen, cut-off card, black and white | ✅ screen, 📄 rules |
| 4a | PAN check | `https://ind-engine.thomas.hyperverge.co/v1/NSDLPanValidation` | PAN existing and valid, **and name and date of birth match** | 📄 |
| 4b | Licence check | `https://ind-verify.hyperverge.co/api/centralDBCheck` | Must pass | 📄 |
| 5 | Video instructions, then English or Hindi | – | – | 📄 🖼 |
| 6 | Read the sentence aloud | see below | Up to 30 s, one face in the circle | 📄 🖼 |

Video checks:

| Check | URL (POST) | Rule |
|---|---|---|
| Real person | `{regional host}/v1/checkLiveness` | Live face; also checks blur, closed eyes, several faces, sunglasses, mask, hat |
| Same person as the ID | `{regional host}/v1/matchFace` | Face matches the ID photo |
| Right words | `https://ind-thomas.hyperverge.co/v1/speechToTextMatchV2` | Speech matches the sentence, so **the microphone is required** |
| Save video | `https://ind.idv.hyperverge.co/v1/convert`, `https://ind-thomas.hyperverge.co/v1/videoStatement` | – |

English sentence: "I give consent to be P.O.S.P of Landmark Insurance Brokers PolicyBoss".

If all checks pass the result is **approve**; if one fails it is **manual review**. In try 5 a manual review of the ID photo was saved as `KYC_Status = FAIL`, with the reason. ✅

## 6. QR code and short link

| | Computer | Phone |
|---|---|---|
| First screen | "Proceed on Mobile" or "Proceed here" | "Which ID Card are you using?" |
| QR code | Yes, with a short link `https://hvkyc.com/{code}` | No |

- The short link opens the same KYC on `hypersnapweb.hyperverge.co`. ✅
- Meanwhile the computer shows "Come back here after completing your verification – we will wait". ✅ It is that computer page that saves the result (call 5). 📄
- **So the app must not open the `hvkyc.com` link:** no page of ours would be waiting to save the result.

## 7. How to build it in the app

| | A. KYC page inside the app (**recommended**) | B. HyperVerge Android library | C. Phone's browser |
|---|---|---|---|
| Work | Small | Larger | Smallest |
| Same rules as the website | Yes, same page | Yes, if the same workflow is allowed for apps ❓ | Yes |
| App knows when it ends | Yes, the page opens `/posp-form` | Yes, a result callback | No, only when the user returns |
| Look and camera | Website | Best | Website, user leaves the app |
| Needs from others | Nothing to start | HyperVerge access and guide, backend agreement ❓ | Nothing |

Start with **A**. Consider B later if many users fail at the camera step.

### Steps for A

**Built on 24 Dec 2026** (steps 1–8). Checked on a Samsung M53 with the live page and no SSID: camera and microphone start, and the screen closes when the page opens `/posp-form`. HyperVerge itself has not been run in the app.

- Screen: `PospKycScreen`; result: `PospDocumentsUploadedScreen`; page address and end check: `PospKycPage`.
- Before the page opens, the app sends call 1 of section 4 (`Doc_Type=KYC`, `Status=Pending`), as the website form does.
- Before KYC, and after a failure, the app shows three tips: original card, whole card in the frame, finish within 5 minutes.
- Any `KYC_Status` other than empty, `Pending`, `FAIL` or `SUCCESS` is shown as "We're checking your KYC". ❓ Confirm with question 1.
- The page saves the result about 5 seconds after the video ends, so leaving at that moment can lose it.

1. "Proceed to KYC" opens `https://www.policyboss.com/hyperverge_kyc?ss_id={ssid}` in a KYC screen based on `CommonWebViewScreen`.
2. **Add the microphone.** Before this change `WebViewUploads` allowed only the camera, so the video step could not work. Add `RECORD_AUDIO` and `MODIFY_AUDIO_SETTINGS`, ask the user first, and allow audio only for trusted sites.
3. Keep the trusted site as `policyboss.com`. The phone flow runs there, so no HyperVerge domain is needed in `WebCameraPolicy`.
4. When the page moves to `/posp-form`, close the KYC screen. **Do not treat this as success:** it happens on failure too.
5. Call `get_posp_user_status` and show: done, failed (try again), or still being checked. Also check when the user leaves early or returns to the app.
6. On Back, ask "Leave KYC? You'll need to start again."
7. If camera or microphone is refused, a message says to turn them on in app settings.
8. Never log the token, the KYC address with its SSID, the ID or the video.

### After KYC

9. Show the application form and terms, then the final OTP. Easiest first version: open `https://www.policyboss.com/posp-form` inside the app, so the legal text always comes from the server.

| Final step | Method and URL | Proof |
|---|---|---|
| Send OTP | GET `https://api.policyboss.com:5443/generateOTP_New/{mobile}/DOCUMENT-UPLOAD/0/0/{email}` | 📄 |
| Check OTP | GET `https://api.policyboss.com:5443/verifyOTP_New/{otp}/{mobile}/0/{email}/DOCUMENT-UPLOAD` | 📄 |
| Submit and email the appointment letter | GET `https://api.policyboss.com:5443/onboarding/send_appointment_letter_mail?ss_id={ssid}&otp={otp}` | 📄 |

## 8. Questions for the backend team

1. When HyperVerge says manual review, our server saves `FAIL` (seen in try 5). Does anyone still review it, and can it change to `SUCCESS` later?
2. If the user closes the app in the middle, does HyperVerge tell our server the result, or is it lost?
3. Security: the KYC page opens with only an SSID in the address. Can someone open another person's KYC by changing the number? A one-time link would be safer.
4. Security: `get_posp_doc_log_details` and `posps/dsas/view` answer without a login. Should they?
5. The HyperVerge token lasts 5 minutes and the page never renews it, so a slow user fails after taking the photo. Can it last longer, for example 30 minutes?
6. Can `hyperverge_kyc_result` return the real reason? For an expired token it was empty.
7. Does our HyperVerge plan include the Android library, and can it use the `SKYC` workflow?

## 9. Not checked yet

- PAN upload, video, and a real SUCCESS result. They need the account holder's own ID, face and voice.
- HyperVerge's own screens inside the app (ID choice, photo, video).
- The final OTP and submission.

### Test record, 24 Dec 2026

| Try | Result |
|---|---|
| 1. Computer: "Proceed For KYC" → "Click Here" → "Proceed on Mobile" | Returned to the form; server status went from empty to `FAIL`. Reason not known |
| 2. Phone size: KYC page | ID choice shown directly, PAN photo tips opened, stopped there |
| 3. Computer again: QR shown; short link opened at phone size | Same ID choice; the computer page switched to "we will wait" |
| 4. Phone Chrome (Samsung M53), KYC page opened directly, PAN photo taken | **Failed: "Token Expired"**, see below |
| 5. Same phone, new page, three PAN photos within 80 seconds | **Failed: "Document captured from screen"**, see below |

**What happened in try 4** ✅

| Time | Step |
|---|---|
| 10:59 | Page opened; it asked for the HyperVerge token at once. "Which ID Card are you using?" |
| 11:07 | PAN Card chosen |
| 11:07:55 | First HyperVerge background call refused: 401 |
| 11:12:23 | "Use This Photo" → `readId` answered 401 "Token Expired" |
| 11:12:30 | `hyperverge_kyc_result` saved `KYC_Status = FAIL`, with an **empty** `Hyperverge_Failure_Reason` |
| 11:12:31 | Page showed "KYC Failed / Something went wrong" |
| 11:12:36 | Page opened `/posp-form`, then `/login`, because that browser was not signed in |

- **The token lasts only 5 minutes** (300 seconds, read from the token itself). It starts when the page opens, not when the user takes the photo, and the page never renews it.
- The user can still take the photo after it expires and only then sees the failure. The PAN itself was never checked.
- `/posp-form` opened 5 seconds after the failure was shown, as the app screen expects.

**What happened in try 5** ✅

| Time | Step |
|---|---|
| 11:14:05 | Page opened, `startTransaction` 200 |
| 11:14:32 | Photo 1 → `readId` 200, "Document captured from screen" (code 130), action `retake` |
| 11:14:52 | Photo 2 → same answer, `retake` |
| 11:15:23 | Photo 3 → same answer, also partly cut off, action `manualReview` |
| 11:15:28 | `NSDLPanValidation` 200, then `finishTransaction` 200 |
| 11:15:35 | `hyperverge_kyc_result`: `KYC_Status = FAIL`, reason "Document captured from screen" |
| 11:15:36 | Page showed "KYC Failed" with that reason |
| 11:15:41 | Page opened `/posp-form` |

- The user gets three photos. After the third bad one KYC ends, and the video step is not shown.
- `get_posp_user_status` had no failure reason in it, so the app can show only "KYC not completed". The page itself shows the reason for 5 seconds first.

**More from 24 Dec 2026 (phone Chrome):** KYC must use the **original physical card** — HyperVerge refused a PAN shown on a screen ("Document captured from screen"). The site camera permission can also get blocked in the phone browser and then the page shows an "Allow camera permissions" screen; the user has to re-allow it. A SUCCESS run inside the app is still pending and needs the account holder with their original card.
