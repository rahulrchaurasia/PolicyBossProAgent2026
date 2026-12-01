package com.policyboss.policybosspro.ui.components.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.ui.theme.AppColors

private val InfoBadgeSize = 28.dp
private val NeutralBadgeSize = 30.dp
private val InfoBadgeGap = 12.dp

/** Look of the "i" badge at the popup's top-left. */
enum class InfoBadgeStyle {
    /** Filled red circle, white "i": options that change the quote (CPA). */
    Alert,

    /** Soft blue circle, blue serif "i": plain notes (Car Value, Addons). */
    Neutral
}

/**
 * Animated info popup (no action button): springs in on the shared [AnimatedPopupHost]; X, back
 * or an outside tap plays the exit animation, then calls [onDismiss].
 *
 * With a [title] the badge, title and X share the first row and the message sits under the
 * title. Without one the message sits beside the badge, with room kept for the X.
 * Wrap the call in `key(...)` so switching to another info replays the entry animation.
 */
@Composable
fun AppInfoPopup(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    badgeStyle: InfoBadgeStyle = InfoBadgeStyle.Alert
) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    AnimatedPopupHost(onDismiss = onDismiss) { close ->
        InfoPopupCard(
            title = title,
            message = message,
            badgeStyle = badgeStyle,
            onClose = { close { currentOnDismiss() } },
            modifier = modifier
        )
    }
}

@Composable
private fun InfoPopupCard(
    title: String?,
    message: String,
    badgeStyle: InfoBadgeStyle,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            // Taps on the card must not reach the scrim behind it
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        if (title.isNullOrBlank()) {
            UntitledInfoContent(message = message, badgeStyle = badgeStyle, onClose = onClose)
        } else {
            TitledInfoContent(title = title, message = message, badgeStyle = badgeStyle, onClose = onClose)
        }
    }
}

/** Badge + title + X on one row, message underneath aligned to the title. */
@Composable
private fun TitledInfoContent(
    title: String,
    message: String,
    badgeStyle: InfoBadgeStyle,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InfoBadge(style = badgeStyle)
            Spacer(modifier = Modifier.width(InfoBadgeGap))
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            CloseButton(onClose)
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = message,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = AppColors.TextSecondary,
            modifier = Modifier.padding(start = badgeStyle.size + InfoBadgeGap, end = 12.dp)
        )
    }
}

/** Badge beside the message (top-aligned to its first line), X at the top-right. */
@Composable
private fun UntitledInfoContent(
    message: String,
    badgeStyle: InfoBadgeStyle,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 4.dp, top = 4.dp, bottom = 20.dp),
        verticalAlignment = Alignment.Top
    ) {
        InfoBadge(style = badgeStyle, modifier = Modifier.padding(top = 18.dp))
        Spacer(modifier = Modifier.width(InfoBadgeGap))
        Text(
            text = message,
            fontSize = 15.sp,
            lineHeight = 24.sp,
            color = AppColors.TextSecondary,
            // The X column sits beside the text, so lines never run under it
            modifier = Modifier
                .weight(1f)
                .padding(top = 16.dp)
        )
        CloseButton(onClose)
    }
}

private val InfoBadgeStyle.size get() = if (this == InfoBadgeStyle.Neutral) NeutralBadgeSize else InfoBadgeSize

@Composable
private fun InfoBadge(style: InfoBadgeStyle, modifier: Modifier = Modifier) {
    val (background, foreground) = when (style) {
        InfoBadgeStyle.Alert -> AppColors.BadgeRedText to Color.White
        InfoBadgeStyle.Neutral -> AppColors.BlueTintBackground to AppColors.PrimaryBlue
    }
    Box(
        modifier = modifier
            .size(style.size)
            .background(background, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "i",
            fontSize = 16.sp,
            fontWeight = if (style == InfoBadgeStyle.Alert) FontWeight.ExtraBold else FontWeight.Bold,
            fontFamily = if (style == InfoBadgeStyle.Neutral) FontFamily.Serif else null,
            color = foreground
        )
    }
}

@Composable
private fun CloseButton(onClose: () -> Unit) {
    IconButton(onClick = onClose) {
        Icon(
            painter = painterResource(id = R.drawable.ic_close),
            contentDescription = "Close",
            tint = AppColors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Preview(name = "Info popup - Zextra Switch", showBackground = true)
@Composable
private fun InfoPopupZextraPreview() {
    val option = CpaCoverageOption.ZEXTRA_SWITCH
    InfoPopupCard(title = option.infoTitle, message = option.infoMessage, badgeStyle = InfoBadgeStyle.Alert, onClose = {})
}

@Preview(name = "Info popup - Insurer CPA", showBackground = true)
@Composable
private fun InfoPopupInsurerCpaPreview() {
    val option = CpaCoverageOption.INSURER_CPA
    InfoPopupCard(title = option.infoTitle, message = option.infoMessage, badgeStyle = InfoBadgeStyle.Alert, onClose = {})
}

@Preview(name = "Info popup - No CPA", showBackground = true)
@Composable
private fun InfoPopupNoCpaPreview() {
    val option = CpaCoverageOption.NO_CPA
    InfoPopupCard(title = option.infoTitle, message = option.infoMessage, badgeStyle = InfoBadgeStyle.Alert, onClose = {})
}

@Preview(name = "Info popup - Car Value (no title)", showBackground = true)
@Composable
private fun InfoPopupCarValuePreview() {
    InfoPopupCard(
        title = null,
        message = "Please note that the IDV range displayed reflects the amounts of IDV offered by different insurers based on their respective underwriting and valuation criteria",
        badgeStyle = InfoBadgeStyle.Neutral,
        onClose = {}
    )
}

@Preview(name = "Info popup - Addons (no title)", showBackground = true)
@Composable
private fun InfoPopupAddonsPreview() {
    InfoPopupCard(
        title = null,
        message = "Please note that certain insurers may offer bundled add-ons as part of their policy offerings, and accordingly, some add-ons may be included even if not specifically selected by the customer. Such inclusion is determined solely by the respective insurer",
        badgeStyle = InfoBadgeStyle.Neutral,
        onClose = {}
    )
}
