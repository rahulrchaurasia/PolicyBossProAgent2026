package com.policyboss.policybosspro.feature.pospDocs.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.policyboss.policybosspro.feature.pospDocs.ui.crop.PospCropContract
import com.policyboss.policybosspro.feature.pospDocs.ui.crop.PospCropRequest
import com.policyboss.policybosspro.ui.components.bottomSheet.UploadBottomSheet
import com.policyboss.policybosspro.utils.createTempPictureUri
import com.policyboss.policybosspro.utils.extension.findActivity
import com.policyboss.policybosspro.utils.permission.PermissionRationaleDialog
import com.policyboss.policybosspro.utils.permission.PermissionSettingsDialog
import com.policyboss.policybosspro.utils.permission.openAppSettings

/**
 * State holder returned by [rememberPospDocumentPicker] that wires Camera, Gallery,
 * File Picker (PDF/images), and [UploadBottomSheet] cleanly in one place.
 */
@Stable
class PospDocumentPickerState internal constructor(
    private val onOpenSheet: () -> Unit,
) {
    fun open() = onOpenSheet()
}

/**
 * @param imagesOnly true for the self photo: offers Camera and Gallery only, so no PDF can be picked.
 * @param frontCamera true for the self photo, so the camera opens on the front lens (a best-effort hint
 *        the OEM camera may ignore).
 * @param squareCrop true for the self photo: the crop area stays square.
 */
@Composable
fun rememberPospDocumentPicker(
    onDocumentSelected: (Uri) -> Unit,
    onCameraPermissionRationale: () -> Unit = {},
    onCameraPermissionPermanentlyDenied: () -> Unit = {},
    allowedFileMimeTypes: Array<String> = arrayOf("image/*", "application/pdf"),
    imagesOnly: Boolean = false,
    frontCamera: Boolean = false,
    squareCrop: Boolean = false,
): PospDocumentPickerState {
    val context = LocalContext.current
    val activity = context.findActivity()

    var showBottomSheet by remember { mutableStateOf(false) }
    // Saved, so the photo is not lost if Android closes the app while the camera is open.
    var tempCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    // The full camera photo is no longer needed once it is cropped or given up.
    fun deleteCameraPhoto() {
        tempCameraUri?.let { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
        tempCameraUri = null
    }

    // Every picked/captured image goes through our crop screen, which also turns it upright. PDFs skip this.
    val cropLauncher = rememberLauncherForActivityResult(PospCropContract()) { cropped ->
        deleteCameraPhoto()
        cropped?.let(onDocumentSelected)
    }
    fun crop(uri: Uri) = cropLauncher.launch(PospCropRequest(uri, isSquare = squareCrop))

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let(::crop)
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onDocumentSelected)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = TakePictureWithFacing(frontCamera)
    ) { success ->
        if (success) {
            tempCameraUri?.let(::crop)
        } else {
            deleteCameraPhoto()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = context.createTempPictureUri()
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            val shouldShowRationale =
                activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true
            if (shouldShowRationale) {
                onCameraPermissionRationale()
            } else {
                onCameraPermissionPermanentlyDenied()
            }
        }
    }

    if (showBottomSheet) {
        UploadBottomSheet(
            onDismiss = { showBottomSheet = false },
            onCameraClick = {
                showBottomSheet = false
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onGalleryClick = {
                showBottomSheet = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onFilesClick = if (imagesOnly) {
                null
            } else {
                {
                    showBottomSheet = false
                    fileLauncher.launch(allowedFileMimeTypes)
                }
            }
        )
    }

    return remember {
        PospDocumentPickerState(onOpenSheet = { showBottomSheet = true })
    }
}

private enum class CameraDialog { RATIONALE, SETTINGS }

/**
 * [ActivityResultContracts.TakePicture] that asks the OEM camera to open on the front lens for the self
 * photo. These extras are only a hint — some camera apps honour them, others ignore them.
 */
private class TakePictureWithFacing(private val front: Boolean) : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input).apply {
            putExtra("android.intent.extras.CAMERA_FACING", if (front) 1 else 0)
            putExtra("android.intent.extras.LENS_FACING_FRONT", if (front) 1 else 0)
            putExtra("android.intent.extra.USE_FRONT_CAMERA", front)
        }
}

/** [rememberPospDocumentPicker] with the dialogs for a denied camera permission. */
@Composable
fun rememberPospDocumentPickerWithPermission(
    onDocumentSelected: (Uri) -> Unit,
    imagesOnly: Boolean = false,
    frontCamera: Boolean = false,
    squareCrop: Boolean = false,
): PospDocumentPickerState {
    val context = LocalContext.current
    var dialog by rememberSaveable { mutableStateOf<CameraDialog?>(null) }
    val picker = rememberPospDocumentPicker(
        onDocumentSelected = onDocumentSelected,
        onCameraPermissionRationale = { dialog = CameraDialog.RATIONALE },
        onCameraPermissionPermanentlyDenied = { dialog = CameraDialog.SETTINGS },
        imagesOnly = imagesOnly,
        frontCamera = frontCamera,
        squareCrop = squareCrop,
    )
    when (dialog) {
        CameraDialog.RATIONALE -> PermissionRationaleDialog(
            title = "Camera permission needed",
            description = "Allow the camera to take a photo, or choose one from your gallery.",
            onConfirm = {
                dialog = null
                picker.open()
            },
            onDismiss = { dialog = null },
            confirmText = "Try again"
        )
        CameraDialog.SETTINGS -> PermissionSettingsDialog(
            title = "Camera is blocked",
            message = "Turn on the camera permission in Settings, or choose a photo from your gallery.",
            onConfirm = {
                dialog = null
                openAppSettings(context)
            },
            onDismiss = { dialog = null }
        )
        null -> Unit
    }
    return picker
}
