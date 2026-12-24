# POSP Docs — previews, download-and-view, camera facing, crop & rotation

Builds on the manage-mode work. Groups three themes: (A) show the uploaded document
everywhere, (B) make download land in Downloads and be viewable, (C) fix the capture pipeline
(front vs back camera, crop, rotation). Senior-engineer brief; build in the order below.
LIVE host — never remove/upload against a real agent's data while testing.

---

## 0. Root cause already fixed (context)

`Doc_URL` from the server is **relative** (a path containing `/onboarding/`). The app now rebases
it onto the onboarding host in `PospOnboardingMapper.absoluteDocUrl` —
`QUOTE_API_BASE_URL + "/onboarding/" + Doc_URL.split("/onboarding/")[1]` — mirroring the website's
`GetUrl() + '/onboarding/' + ...`. This is why the Coil preview was blank and the download never
landed. **Verify on device** that `https://api.policyboss.com:5443/onboarding/<path>` is fetchable
without auth headers (the website shows it in a plain `<img>`, so it should be). If Coil needs the
onboarding headers, add a Coil `OkHttpClient` that carries them.

---

## A. Show the uploaded document everywhere

- **Step card** (done): image → Coil thumbnail; PDF → "PDF added" tile.
- **Document list rows** (`PospDocumentListScreen`): show a small leading **thumbnail** for a row
  that has `docUrl` — image → Coil 40–44dp rounded thumbnail; PDF → a PDF file icon tile. Falls back
  to the current status icon when there's no doc. `PospDocListItem` already carries `docUrl`.
- **PDF placeholder:** keep the standard file icon + filename; enhance slightly with a red "PDF"
  badge so it reads as a PDF at a glance. One shared `PospDocThumbnail(docUrl, size)` composable used
  by both the card and the rows (image vs PDF decided by the `.pdf` extension).

## B. Download to Downloads, then view

- **Location = public Downloads folder** (decided). It's what "download" means to users: visible in
  Files / Downloads, survives uninstall. App cache is wrong here (hidden, auto-cleared). Keep
  `DownloadManager` + `DIRECTORY_DOWNLOADS`; permission handled (maxSdkVersion 28 + runtime on <29).
- **Snackbar + Open:** on enqueue show "Saving to Downloads…". Register a one-shot receiver for
  `DownloadManager.ACTION_DOWNLOAD_COMPLETE`; when our id completes, show a snackbar with an **"Open"**
  action that fires `ACTION_VIEW` on the saved file's content URI (`DownloadManager.getUriForDownloadedFile`,
  `FLAG_GRANT_READ_URI_PERMISSION`). Works for images and PDFs. If the download fails, say so.
- Keep file names step-based (`Self_Photo.jpg`, `Education.pdf`).

## C. Capture pipeline — facing, crop, rotation

Today capture uses `ActivityResultContracts.TakePicture()` (system camera) + `PickVisualMedia`
(gallery). Three gaps:

1. **Camera facing** — self photo should open the **front** camera; every other document the **back**
   camera. The system camera only takes a *hint* (`android.intent.extras.CAMERA_FACING`,
   `android.intent.extra.USE_FRONT_CAMERA`) which many OEMs ignore, so it is **best-effort**. Reliable
   front/back control needs an in-app **CameraX** capture screen.
2. **Crop** — neither camera nor gallery offers crop today. Users want to crop in both paths.
3. **Rotation** — captured photos carry EXIF orientation. Coil auto-rotates the *preview*, so the card
   looks right, but the *uploaded bytes* keep the EXIF and can look sideways to the back office.

**Two ways to close C (pick one — see the question to the user):**

- **Option 1 — Crop library (recommended, smaller):** add `com.vanniktech:android-image-cropper`
  (`CropImageContract`). One contract handles **camera + gallery + crop**, and it **outputs an
  orientation-normalized** image (bakes EXIF rotation into pixels) — so crop *and* the sideways-photo
  problem are both solved. Camera facing stays best-effort (its camera is the system camera): pass the
  front-facing hint for self photo. Low effort, one dependency.
- **Option 2 — CameraX capture screen (bigger):** build an in-app camera with `CameraSelector`
  (front for self photo, back for docs), capture, then crop (still needs a crop step/lib), and write an
  orientation-normalized JPEG. Reliable facing + rotation, more code and testing.

Recommendation: **Option 1 now** (fixes crop + rotation + best-effort facing cheaply); add Option 2
later only if OEM front-camera reliability proves to be a real problem.

### Wiring (Option 1)
- Replace the camera + gallery launchers in `rememberPospDocumentPicker` with `CropImageContract`.
  `CropImageContractOptions` → `imageSourceIncludeCamera/Gallery = true`; for self photo set a square-ish
  aspect and the front-camera hint; for docs a document-friendly ratio, back hint.
- PDFs keep the `OpenDocument` path (no crop).
- Output uri → `onDocumentSelected`, same as today; upload path unchanged.

---

## Tests
- Mapper: `absoluteDocUrl` — relative `/onboarding/x.jpg` → full host URL; already-absolute http URL
  unchanged; blank → blank.
- Download: filename/mime derivation; "Open" fires a view intent (manual on device).
- Thumbnail: image url → image branch, `.pdf` → PDF tile.
- Capture (Option 1): picker returns the cropped uri; VM upload unchanged.

## Build order
1. (done) absolute `Doc_URL`.
2. `PospDocThumbnail` + list-row thumbnails + PDF badge (A).
3. Download "Open" action via completion receiver (B).
4. Capture per chosen option (C).
5. Compile + pospDocs tests.
