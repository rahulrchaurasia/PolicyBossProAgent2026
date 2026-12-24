package com.policyboss.policybosspro.feature.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.policyboss.policybosspro.ui.components.bottomSheet.UploadBottomSheet
import com.policyboss.policybosspro.utils.createTempPictureUri

/**
 * Lets a website inside the web view pick files and use the camera and microphone.
 *
 * The website waits for an answer to every request, so each one is always answered, also when
 * the user cancels. Without that, the website's Browse button stops working until a reload.
 */
@Stable
class WebViewUploads internal constructor() {
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var cameraRequest: PermissionRequest? = null

    internal var showSheet by mutableStateOf(false)
    internal var imagesOnly by mutableStateOf(false)
    internal var photoUri: Uri? = null
    internal var askForWebsite: (permissions: List<String>) -> Unit = {}

    /** The website's Browse button was tapped. */
    fun onShowFileChooser(callback: ValueCallback<Array<Uri>>, acceptTypes: Array<String>) {
        finishFile(null)
        fileCallback = callback
        val types = acceptTypes.flatMap { it.split(",") }.map { it.trim() }.filter { it.isNotEmpty() }
        imagesOnly = types.isNotEmpty() && types.all { it.startsWith("image/") }
        showSheet = true
    }

    /** The website asked to use the live camera or microphone. Nothing else is ever granted. */
    fun onPermissionRequest(request: PermissionRequest) {
        val permissions = WebCameraPolicy.permissionsFor(request.resources)
        if (permissions.isEmpty() || !WebCameraPolicy.isTrusted(request.origin.toString())) {
            request.deny()
            return
        }
        finishCamera(granted = false)
        cameraRequest = request
        askForWebsite(permissions)
    }

    fun onPermissionRequestCanceled(request: PermissionRequest) {
        if (cameraRequest == request) cameraRequest = null
    }

    internal fun finishFile(uri: Uri?) {
        fileCallback?.onReceiveValue(uri?.let { arrayOf(it) })
        fileCallback = null
    }

    internal fun finishCamera(granted: Boolean) {
        val request = cameraRequest ?: return
        cameraRequest = null
        if (granted) {
            request.grant(request.resources)
        } else {
            request.deny()
        }
    }
}

@Composable
fun rememberWebViewUploads(): WebViewUploads {
    val context = LocalContext.current
    val uploads = remember { WebViewUploads() }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uploads.finishFile(uri) }

    val filesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uploads.finishFile(uri) }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { saved -> uploads.finishFile(uploads.photoUri.takeIf { saved }) }

    fun takePhoto() {
        val uri = context.createTempPictureUri()
        uploads.photoUri = uri
        takePhotoLauncher.launch(uri)
    }

    val photoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            takePhoto()
        } else {
            uploads.finishFile(null)
            context.showBlocked(micNeeded = false)
        }
    }

    val websitePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { answers ->
        // Android can answer with an empty map when the question was interrupted
        val granted = answers.isNotEmpty() && answers.values.all { it }
        uploads.finishCamera(granted)
        if (!granted) context.showBlocked(micNeeded = Manifest.permission.RECORD_AUDIO in answers)
    }

    uploads.askForWebsite = { permissions ->
        if (permissions.all(context::hasPermission)) {
            uploads.finishCamera(granted = true)
        } else {
            websitePermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    DisposableEffect(uploads) {
        onDispose {
            uploads.finishFile(null)
            uploads.finishCamera(granted = false)
        }
    }

    if (uploads.showSheet) {
        UploadBottomSheet(
            onDismiss = {
                uploads.showSheet = false
                uploads.finishFile(null)
            },
            onCameraClick = {
                uploads.showSheet = false
                if (context.hasCameraPermission()) {
                    takePhoto()
                } else {
                    photoPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onGalleryClick = {
                uploads.showSheet = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onFilesClick = if (uploads.imagesOnly) {
                null
            } else {
                {
                    uploads.showSheet = false
                    filesLauncher.launch(arrayOf("image/*", "application/pdf"))
                }
            }
        )
    }

    return uploads
}

private fun Context.hasCameraPermission(): Boolean = hasPermission(Manifest.permission.CAMERA)

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.showBlocked(micNeeded: Boolean) {
    Toast.makeText(
        this,
        if (micNeeded) "Camera and microphone are both needed. Turn them on in app settings, then try again."
        else "Camera is not allowed. Turn it on in app settings, or choose a photo instead.",
        Toast.LENGTH_LONG
    ).show()
}
