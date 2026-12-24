package com.policyboss.policybosspro.feature.pospDocs.ui.crop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

enum class PospCropState(val message: String, val isError: Boolean = false) {
    LOADING("Opening your photo…"),
    READY("Drag the corners to crop, or use the photo as it is."),
    SAVING("Saving your photo…"),
    CANNOT_OPEN("We couldn't open this photo. Go back and choose another one.", isError = true),
    CANNOT_SAVE("We couldn't save this photo. Try again.", isError = true),
}

/** @param cropArea the photo with its crop box; it must use the modifier it is given. */
@Composable
fun PospCropScreen(
    state: PospCropState,
    onCancelClick: () -> Unit,
    onRotateClick: () -> Unit,
    onUsePhotoClick: () -> Unit,
    modifier: Modifier = Modifier,
    cropArea: @Composable (Modifier) -> Unit,
) {
    val canEdit = state == PospCropState.READY || state == PospCropState.CANNOT_SAVE
    val textButtonColors = ButtonDefaults.textButtonColors(
        contentColor = AppColors.TextPrimary,
        disabledContentColor = AppColors.TextPrimary.copy(alpha = 0.4f)
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
    ) {
        Text(
            text = "Crop photo",
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
        // The side gap keeps the crop corners away from the phone's swipe-back area
        cropArea(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )
        Text(
            text = state.message,
            style = MaterialTheme.typography.bodySmall,
            color = if (state.isError) AppColors.ErrorRed else AppColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TextButton(onClick = onCancelClick, colors = textButtonColors) {
                Text("Cancel", style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onRotateClick, enabled = canEdit, colors = textButtonColors) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.RotateRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Rotate", style = MaterialTheme.typography.bodyMedium)
            }
            PrimaryCTAButton(
                text = "Use Photo",
                onClick = onUsePhotoClick,
                enabled = canEdit,
                showArrow = false,
                containerColor = AppColors.Primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(name = "Ready", widthDp = 375, heightDp = 812)
@Composable
private fun PospCropReadyPreview() {
    PolicyBossTheme {
        PospCropScreen(PospCropState.READY, {}, {}, {}) { Box(it.background(Color.Gray)) }
    }
}

@Preview(name = "Can't open", widthDp = 375, heightDp = 812)
@Composable
private fun PospCropErrorPreview() {
    PolicyBossTheme {
        PospCropScreen(PospCropState.CANNOT_OPEN, {}, {}, {}) { Box(it) }
    }
}
