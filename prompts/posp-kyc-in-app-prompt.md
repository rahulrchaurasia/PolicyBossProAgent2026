# POSP KYC inside the app

**Status:** built on 24 Dec 2026. Branch `feature/posp`, module `app`, package `feature/pospDocs`.
Sections 1–4 describe the website, the APIs and what was built. Section 6 lists what is still missing.

Open the website's KYC page inside the app after the documents are uploaded, let the user do KYC with
their camera and microphone, then read the result from our server and show it.

**Sources:** the live website page `https://www.policyboss.com/hyperverge_kyc?ss_id={ssid}` and its
script (read in full), plus two live runs on a phone (Chrome) and a phone-sized browser with test
account 25674 on 24 Dec 2026. The KYC itself runs on HyperVerge's web SDK 8.7.3, workflow `SKYC`.

---

## 1. What the website does

1. On the POSP form (`/posp-form`), row 19(f) is **KYC**. When KYC is not done, opening the form logs a
   pending KYC row on our server (`update_doc_log`, `Doc_Type=KYC`, `Status=Pending`).
2. **Proceed For KYC** → a popup → **Click Here** opens `hyperverge_kyc?ss_id={ssid}` and emails the link.
3. The KYC page, on load:
   - calls `get_posp_user_status`. If `KYC_Status=SUCCESS` and `Is_KYC_Rejected=No`, it shows
     "KYC already completed." and stops.
   - otherwise calls `hyperverge_token` and launches the HyperVerge SDK.
4. On a **computer** the first screen offers "Proceed on Mobile" (a QR / short link `hvkyc.com/{code}`)
   or "Proceed here". On a **phone** it opens "Which ID Card are you using?" directly — **no QR, no
   scanner needed in the app.**
5. HyperVerge steps: choose ID (PAN / DL) → capture or upload the ID, quality check → PAN name + DOB
   match (NSDL) → video: read a sentence aloud (needs **microphone**), liveness + face match.
6. About 5 seconds after HyperVerge ends, the page calls `hyperverge_kyc_result?trxId=&ssId=`, shows
   success or the failure reason, then after ~5 more seconds opens `/posp-form` — **on pass and on fail.**

### Confirmed live (24 Dec 2026)
- The KYC page needs only the **SSID** in the URL; it does not need a website login. (No `ss_id` →
  "SSID IS MANDATORY".)
- The HyperVerge **token lasts only 5 minutes** (300 s, read from the token). It starts when the page
  opens and is never renewed; a slow user fails with "Token Expired" after taking the photo.
- **"Document captured from screen"**: a PAN shown on a screen (not the original card) is refused; after
  three bad photos KYC ends.
- A **manual review** result is saved by our server as `KYC_Status=FAIL` (with a reason), not a separate
  state. So the app cannot tell manual review apart from a plain fail.
- `get_posp_user_status` does **not** carry the failure reason; only the KYC page shows it, for ~5 s.

## 2. APIs

`{ssid}` is the logged-in user's SSID. Base host `https://api.policyboss.com:5443`.

| When | Method and URL | Params / result |
|---|---|---|
| Before opening KYC | `POST /onboarding/update_doc_log` | `User_Id`, `Verified_By_API=NA`, `Uploaded_By_Ss_Id`, `Doc_Type=KYC`, `Status=Pending` |
| On KYC open / to read result | `GET /onboarding/get_posp_user_status?Ss_Id={ssid}` | `data.KYC_Status` ("" / Pending / FAIL / SUCCESS / manualReview), `data.Is_KYC_Rejected` (Yes/No) |
| (Website only) emails the link | `GET /onboarding/initiate_kyc_link?ss_id={ssid}` | — |
| (Website only) SDK token | `GET /onboarding/hyperverge_token` | `Data.result.token`, 5-minute life |
| (Website only) result after HyperVerge | `GET /onboarding/hyperverge_kyc_result?trxId=&ssId=` | `KYC_Status`, `Hyperverge_Failure_Reason` |

The app only calls the first two. The others run **inside the web page** we open, so the app must not
duplicate them.

### Status → state mapping (`PospOnboardingMapper.kycStatus`)
| Server | App state |
|---|---|
| `Is_KYC_Rejected=Yes` | REJECTED |
| `KYC_Status=SUCCESS` | DONE |
| `KYC_Status=""` or `Pending` | NOT_DONE |
| `KYC_Status=FAIL`/`FAILED` | FAILED |
| anything else | IN_REVIEW (`TODO`: confirm with backend) |

## 3. The app before this change

- `PospDocumentsUploadedScreen` showed "Documents uploaded!" and a "Proceed to KYC" button that only
  raised a snackbar "KYC is coming soon."
- `CommonWebViewScreen` had no way to destroy the web view, intercept a URL, or allow audio.
- `WebViewUploads` / `WebCameraPolicy` allowed only the **camera** (`RESOURCE_VIDEO_CAPTURE`).
- The manifest had `CAMERA` but no `RECORD_AUDIO` / `MODIFY_AUDIO_SETTINGS`.

## 4. What was built

### 4.1 Microphone in the web view
- Manifest: add `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`, and a `microphone` feature `required=false`.
- `WebCameraPolicy.permissionsFor(resources)`: maps `VIDEO_CAPTURE`→CAMERA and `AUDIO_CAPTURE`→
  RECORD_AUDIO; returns empty (refuse the whole request) if the page asks for anything else.
- `WebViewUploads`: grant exactly what the page asked (`request.grant(request.resources)`) for trusted
  sites only, using `RequestMultiplePermissions`; a clear message when camera/mic is blocked.
- `WebCameraPolicy` trusted host stays `policyboss.com` + subdomains, https only. The phone KYC flow runs
  on our own page, so **no HyperVerge domain is needed.**

### 4.2 KYC screen
- `Dest.PospKyc(url)` + `PospKycScreen` built on `CommonWebViewScreen` with:
  - `autoplayMedia=true` (`mediaPlaybackRequiresUserGesture=false`) so the camera/video start.
  - `onPageOpening`: when the page navigates to a policyboss `/posp-form` path, **close the screen**
    (this is the end of KYC, pass **or** fail — not success by itself).
  - `onRelease`: `stopLoading()` + `destroy()` so the camera/mic turn off.
  - Back shows a confirm popup: "Leave KYC? ... you may need to start again."
  - Rotation is locked while the screen is open, so a turn does not reload and lose the KYC.

### 4.3 Result flow (`PospDocsViewModel`)
- `loadKyc()` runs every time `PospDocumentsUploadedScreen` opens (also after returning from KYC) and
  reads `get_posp_user_status`.
- `startKyc()` (Proceed to KYC): logs the pending KYC row, then sends `OpenKyc(PospKycPage.url(ssid))`.
  Blocked when KYC is DONE / IN_REVIEW / unknown.
- States on screen: NOT_DONE "Documents uploaded!" → Proceed; FAILED "KYC not completed" → Try again;
  REJECTED "Please do your KYC again" → Start again; IN_REVIEW "We're checking your KYC" → Check again;
  DONE "KYC completed!"; network error → Try again.

### 4.4 Tips (added after the live failures)
Shown before KYC (NOT_DONE) and after a fail/reject, because these are the two commonest live failures:
- Use your original card, not a photo on a screen.
- Keep the whole card inside the frame.
- Finish within 5 minutes.

### 4.5 Tests
- Unit: mapper statuses, repository (`logKycStarted` fields + `getKycStatus`), view model (log-then-open,
  blocked when done/in-review/unknown, no open when log fails, `PospKycPage.isFinished` only our form).
- Compose/on-device: tips show only when KYC can start; KYC state screens.
- `WebCameraPolicyTest`: camera+mic granted, anything else refuses the whole request.

## 5. Files

`main` → `app/src/main/java/com/policyboss/policybosspro/`
- `feature/pospDocs/model/PospKyc.kt` (new): `PospKycStatus`, `PospKycState`, `PospKycPage`.
- `feature/pospDocs/ui/PospKycScreen.kt` (new).
- `feature/pospDocs/ui/PospDocumentsUploadedScreen.kt` (states + tips).
- `feature/pospDocs/viewmodel/PospDocsViewModel.kt` (`loadKyc`, `startKyc`).
- `feature/pospDocs/data/api/PospOnboardingApi.kt`, `core/repository/posp/PospDocumentsRepository*.kt`,
  `feature/pospDocs/data/model/PospOnboardingMapper.kt` (`getKycStatus`, `logKycStarted`, `kycStatus`).
- `feature/pospDocs/navigation/PospDocsGraph.kt`, `navigation/Dest.kt`, `model/PospDocsEvent.kt`,
  `model/PospDocsMessages.kt`.
- `feature/common/CommonWebViewScreen.kt`, `WebViewUploads.kt`, `WebCameraPolicy.kt`;
  `AndroidManifest.xml`.
- Doc: `docs/posp-documents-to-kyc-flow.md`.

## 6. Still missing (not in this PR)

- **Application form + terms, then final OTP + Submit** after KYC. Easiest first version: open
  `/posp-form` inside the app so the legal text comes from the server. Final calls (seen in the script):
  `GET /generateOTP_New/{mobile}/DOCUMENT-UPLOAD/0/0/{email}`,
  `GET /verifyOTP_New/{otp}/{mobile}/0/{email}/DOCUMENT-UPLOAD`,
  `GET /onboarding/send_appointment_letter_mail?ss_id={ssid}&otp={otp}`.
- **One successful live KYC inside the app** with the account holder's original card — not yet done.
- `PospManualStatus` local flag must move to the server before release.

## 7. Questions for the backend team

1. Manual review is saved as `KYC_Status=FAIL`. Is it still reviewed, and can it later become `SUCCESS`?
2. If the user closes the app mid-KYC, does the result still reach our server?
3. The 5-minute token is never renewed; a slow user fails. Can it last longer (e.g. 30 min)?
4. Can `get_posp_user_status` (or another call) return the failure reason, so the app can show it?
5. Security: the KYC page opens with only the SSID in the URL — can someone open another user's KYC? A
   one-time link would be safer. Also `get_posp_doc_log_details` and `posps/dsas/view` answer without a
   login.
6. Does our HyperVerge plan include the Android library (so KYC could run natively instead of in a web
   view), and can it use the `SKYC` workflow?
