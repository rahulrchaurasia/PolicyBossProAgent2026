package com.policyboss.policybosspro.ui.components.dialog

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * Animated confirm popup: scrim fades in while the card springs from 85% to full size; on
 * close (X, back, outside tap) or confirm the exit animation plays first, then [onDismiss] /
 * [onConfirm] is called. Holds no texts of its own: callers pass them (car quote popups take
 * theirs from QuotePopup).
 */
/** Text layout of [AppConfirmPopup]: centred (default) or left-aligned with a bold title. */
enum class PopupContentAlign { Center, Start }

@Composable
fun AppConfirmPopup(
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
    @DrawableRes iconRes: Int? = null,
    contentAlign: PopupContentAlign = PopupContentAlign.Center
) {
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    AnimatedPopupHost(onDismiss = onDismiss) { close ->
        PopupCard(
            title = title,
            message = message,
            confirmLabel = confirmLabel,
            iconRes = iconRes,
            contentAlign = contentAlign,
            onConfirm = { close { currentOnConfirm() } },
            onClose = { close { currentOnDismiss() } }
        )
    }
}

@Composable
private fun PopupCard(
    title: String?,
    message: String,
    confirmLabel: String,
    @DrawableRes iconRes: Int?,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
    contentAlign: PopupContentAlign = PopupContentAlign.Center
) {
    val alignStart = contentAlign == PopupContentAlign.Start
    val textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
    // Long messages scroll so the button always stays on screen
    val maxMessageHeight = (LocalConfiguration.current.screenHeightDp * 0.5f).dp

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            // Taps on the card must not reach the scrim behind it
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        Box {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(36.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = "Close",
                    tint = AppColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 24.dp),
                horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (iconRes != null) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        fontSize = if (alignStart) 22.sp else 18.sp,
                        fontWeight = if (alignStart) FontWeight.Bold else FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                        textAlign = textAlign,
                        // Start-aligned title shares the top row with the X: keep clear of it
                        modifier = if (alignStart) Modifier.padding(end = 28.dp) else Modifier
                    )
                    Spacer(modifier = Modifier.height(if (alignStart) 12.dp else 8.dp))
                }
                Text(
                    text = message,
                    fontSize = 15.sp,
                    lineHeight = if (alignStart) 24.sp else 22.sp,
                    color = AppColors.TextSecondary,
                    textAlign = textAlign,
                    modifier = Modifier
                        .heightIn(max = maxMessageHeight)
                        .verticalScroll(rememberScrollState())
                )
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryCTAButton(
                    text = confirmLabel,
                    onClick = onConfirm,
                    showArrow = false,
                    containerColor = AppColors.PrimaryBlue,
                    modifier = if (alignStart) {
                        // Centred, ~60% wide, with a soft blue glow
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .fillMaxWidth(0.6f)
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(14.dp),
                                ambientColor = AppColors.PrimaryBlue,
                                spotColor = AppColors.PrimaryBlue
                            )
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppConfirmPopupCardPreview() {
    PopupCard(
        title = "Variant changed",
        message = "You have changed the vehicle variant. Please confirm if you want to re-calculate quotes.",
        confirmLabel = "Re-calculate",
        iconRes = null,
        onConfirm = {},
        onClose = {}
    )
}

@Preview(name = "Confirm popup - Zextra bundle consent", showBackground = true)
@Composable
private fun AppConfirmPopupZextraConsentPreview() {
    PopupCard(
        title = "Bundle Information",
        message = "I hereby confirm that I am voluntarily opting for the bundled product (CPA + RSA) and acknowledge that the Company is acting solely as a facilitator, offering this bundle as a value-added service for the benefit of its customers. I understand that all underlying services and benefits associated with this product will be provided directly by the respective product providers.",
        confirmLabel = "Confirm",
        iconRes = null,
        onConfirm = {},
        onClose = {},
        contentAlign = PopupContentAlign.Start
    )
}

@Preview(name = "Confirm popup - No CPA consent", showBackground = true)
@Composable
private fun AppConfirmPopupNoCpaConsentPreview() {
    PopupCard(
        title = "Bundle Information",
        message = "By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license.",
        confirmLabel = "Confirm",
        iconRes = null,
        onConfirm = {},
        onClose = {},
        contentAlign = PopupContentAlign.Start
    )
}
