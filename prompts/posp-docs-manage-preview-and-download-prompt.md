# POSP Docs — Manage-mode preview, replace model, and real download

Refines Feature A (Download / Remove / re-upload). Fixes the confusing state where a
reopened, already-uploaded step shows a **blank upload box + a red "Upload …" error**
while Download / Remove prove a file exists on the server. Also turns Download from
"open in a viewer" into a real **save to the device's Downloads folder**.

Senior-engineer brief. Build in the order below. The API host is **LIVE** — never call
`remove_documents` or exercise upload against a real agent's data while testing; use a
disposable test identity only. Account 150253 (LANDMARK POSP) is a real agent: off limits.

---

## 1. Root cause

- `PospUploadBox` (`PospDocumentUploadCard.kt`) renders its preview from the **local**
  `fileUri`. On a manage-mode reopen `fileUri` is null, so it shows the empty
  "Tap to upload a photo or PDF" state with a red border.
- `PospDocValidator` (`panDetails` / education / bank etc.) requires `fileUri`
  (`requiredFile(state.fileUri, "Upload your education certificate.")`), so Submit / the
  error line complains even though `docUrl` is present.
- Net effect: box says "empty + required", the row below says "you have a file". Contradiction.

The single source of truth must be: **a step that already has `docUrl` is "has a file",
whether or not the user has picked a new local `fileUri` this visit.**

---

## 2. Card reflects the existing document (the core fix)

When `docUrl` is present and `fileUri` is null (reopened, unchanged):

- Render the uploaded document **inside the box** instead of the empty state:
  - **image** doc → thumbnail via `AsyncImage(docUrl)` (Coil already in use).
  - **PDF** doc → the existing "PDF added" tile style (default PDF icon + filename).
    Decide PDF vs image from the `docUrl` extension (`.pdf` → PDF), not from `fileUri`.
- **No red border, no "Upload …" error** in this state. Suppress the required-file
  validation when `docUrl.isNotBlank()` (see §4).
- Keep the Download / Remove row (from Feature A) directly under the box.
- Tapping the box = **replace** (open the picker). Picking a new file sets `fileUri`; the
  box then previews the new local file as usual, and Submit uploads the replacement.

`PospUploadBox` gains an optional `existingDocUrl: String = ""` (and `existingIsPdf`
derived from it). Preference order inside the box: local `fileUri` → else `existingDocUrl`
→ else empty state. `PospSingleDocumentUploadScreen` passes `docUrl` down to the box in
addition to the actions row it already feeds.

**Filename:** show a friendly label, not the raw URL tail ("Qualificatio…"). Use the step's
own name (e.g. "Education certificate") + the extension, eliding in the middle if long.

---

## 3. Replace / submit model (resolves the 3 scenarios)

Chosen model = **show the file + replace, never a blind re-submit, never a nag**:

1. **Unchanged + Next/Submit** → just proceed. Do **not** re-upload an already
   verified/pending document. (Rejects "re-submit every time".)
2. **Change** → either **Remove** (confirm → blank box → upload new) or **tap the box to
   replace** (pick new file → Submit uploads the new one, overwriting server-side).
3. No "it's already done, give a different image" message. (Rejects the nag scenario.)

So the step's primary button in manage mode:
- `docUrl` present and no new `fileUri` → button acts as **Next/Continue** (proceed, no upload).
- new `fileUri` picked → button acts as **Submit** (upload replacement, then finish/advance).
- Keep the existing per-stage labels for PAN/Bank; for single-file steps (self photo,
  education) the manage-mode label reads "Continue" when unchanged, "Submit" when replacing.

Locking (post final approval, `isLocked`) still disables Remove/replace when it lands.

---

## 4. Validation

- When `docUrl.isNotBlank()` and `fileUri == null`, the file requirement is already met:
  `requiredFile` must treat the step as satisfied. Add an overload / guard so the
  "Upload …" error is not produced in manage mode. Qualification / other inline fields
  still validate normally.
- After Remove (docUrl cleared, fileUri null) the required-file error returns, as expected.

---

## 5. Real download to the Downloads folder (no runtime permission)

Replace the current `ACTION_VIEW` open with a **save**:

- Use Android **`DownloadManager`** with `Request(docUrl.toUri())`:
  - `setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)` — the
    public Downloads folder. On API 29+ this needs **no** `WRITE_EXTERNAL_STORAGE`.
    **minSdk here is 24**, so for API 24–28 the app declares
    `WRITE_EXTERNAL_STORAGE` with `android:maxSdkVersion="28"` and requests it at runtime
    before the first download; API 29+ skips the request entirely. If permission is denied,
    show a short message and do nothing.
  - `setNotificationVisibility(VISIBLE_NOTIFY_COMPLETED)` so the system shows progress.
  - `setMimeType` from the extension so the file opens cleanly later.
- `fileName` = the friendly label + correct extension (`.jpg` / `.pdf`).
- Fire it from the routes layer (needs `Context`); the ViewModel just emits the existing
  `OpenUrl(docUrl)` event (rename to `DownloadUrl` for clarity) → routes enqueue the
  download.
- **Feedback:** on enqueue show a snackbar "Saving to Downloads…"; the system notification
  reports completion. Optionally flip the Download action to a subtle "Downloaded" state
  for the rest of the visit (local flag, resets on reload).

No credentials, cookies or PII in the request — `docUrl` is a plain server URL. Do not log
the URL.

---

## 6. Indicator recommendation (decided)

- **Uploaded doc in the card:** image → **thumbnail**; PDF → **default PDF icon tile**
  with filename. (Rendering a PDF thumbnail needs a renderer; the tile is lighter and
  already exists.)
- **Download feedback:** snackbar + optional "Downloaded" label on the action. A persistent
  per-file "downloaded" badge is low value — the file is in the system Downloads folder,
  reachable any time.

---

## 7. Tests

- VM: reopening a done single-file step with `docUrl` → required-file error is **not** set;
  Next proceeds without an `upload` call; picking a new file then Submit → one `upload`.
- VM: Remove → docUrl cleared, required-file error returns on Submit.
- Validator: `requiredFile` satisfied when `docUrl` present and `fileUri` null; unsatisfied
  when both empty.
- UI (optional, Compose): box shows preview (not empty state) when `existingDocUrl` set and
  `fileUri` null; shows empty state after Remove.
- Download: unit-test the filename/mime derivation; the `DownloadManager` call itself is a
  thin routes-layer side effect (manually verified).

---

## 8. Build order

1. `requiredFile` guard for `docUrl` (§4) + VM manage-mode primary behaviour (§3).
2. `PospUploadBox` `existingDocUrl` preview + friendly filename (§2).
3. `DownloadManager` save + snackbar; rename `OpenUrl` → `DownloadUrl` (§5).
4. Tests (§7). Compile `:app:compileDebugKotlin` and run the pospDocs unit tests.

Do not commit until the increment is complete and the pospDocs tests pass.
