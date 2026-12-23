package com.policyboss.policybosspro.feature.pospDocs.ui.crop

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.utils.createTempPictureUri

/**
 * Crops one photo. The library's own screen keeps its buttons in an ActionBar, which the app theme
 * doesn't have, so this screen puts them under the photo. Open it with [PospCropContract].
 */
class PospCropActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        val source = intent.data
        if (source == null) {
            finish()
            return
        }
        val isSquare = intent.getBooleanExtra(EXTRA_SQUARE, false)

        setContent {
            var state by remember { mutableStateOf(PospCropState.LOADING) }
            // Kept across a screen rotation by its id, which also brings back the chosen crop area.
            val cropView = remember {
                CropImageView(this).apply {
                    id = R.id.posp_crop_view
                    setImageCropOptions(cropOptions(isSquare))
                }
            }

            LaunchedEffect(cropView) {
                cropView.setOnSetImageUriCompleteListener { _, _, error ->
                    state = if (error == null) PospCropState.READY else PospCropState.CANNOT_OPEN
                }
                cropView.setOnCropImageCompleteListener { _, result ->
                    val cropped = result.uriContent
                    if (result.isSuccessful && cropped != null) {
                        setResult(RESULT_OK, Intent().setData(cropped))
                        finish()
                    } else {
                        state = PospCropState.CANNOT_SAVE
                    }
                }
                // Already there when Android restored the view with its picture
                if (cropView.imageUri == null) cropView.setImageUriAsync(source)
                else state = PospCropState.READY
            }

            PolicyBossTheme {
                PospCropScreen(
                    state = state,
                    onCancelClick = ::finish,
                    onRotateClick = { cropView.rotateImage(90) },
                    onUsePhotoClick = {
                        state = PospCropState.SAVING
                        // Saved as one of the app's own temp photos, so it is deleted after the upload
                        runCatching { createTempPictureUri() }
                            .onSuccess { output ->
                                cropView.croppedImageAsync(
                                    saveCompressFormat = Bitmap.CompressFormat.JPEG,
                                    saveCompressQuality = 90,
                                    customOutputUri = output,
                                )
                            }
                            .onFailure { state = PospCropState.CANNOT_SAVE }
                    },
                ) { modifier ->
                    AndroidView(
                        factory = { PospCropViewContainer(it, cropView) },
                        modifier = modifier.then(Modifier.clipToBounds())
                    )
                }
            }
        }
    }

    private fun cropOptions(isSquare: Boolean) = CropImageOptions(
        guidelines = CropImageView.Guidelines.ON,
        // Starts on the whole photo, so someone who doesn't need to crop can go straight on
        initialCropWindowPaddingRatio = 0f,
        fixAspectRatio = isSquare,
        aspectRatioX = 1,
        aspectRatioY = 1,
        // Blue, because white lines can't be seen on a white document
        borderLineColor = AppColors.Primary.toArgb(),
        borderCornerColor = AppColors.PrimaryDark.toArgb(),
        guidelinesColor = AppColors.Primary.copy(alpha = 0.5f).toArgb(),
        progressBarColor = AppColors.Primary.toArgb(),
    )

    companion object {
        internal const val EXTRA_SQUARE = "square"
    }
}

/** @param isSquare keeps the crop area square (the self photo). */
data class PospCropRequest(val source: Uri, val isSquare: Boolean)

/** Opens [PospCropActivity]; gives back the cropped JPG, or null when the user cancelled. */
class PospCropContract : ActivityResultContract<PospCropRequest, Uri?>() {
    override fun createIntent(context: Context, input: PospCropRequest): Intent =
        Intent(context, PospCropActivity::class.java)
            .setData(input.source)
            .putExtra(PospCropActivity.EXTRA_SQUARE, input.isSquare)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        intent?.data.takeIf { resultCode == Activity.RESULT_OK }
}
