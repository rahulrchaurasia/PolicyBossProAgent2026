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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import com.policyboss.policybosspro.ui.theme.bodyCompactMedium
import com.policyboss.policybosspro.ui.theme.bodyCompactSemiBold

private val InfoBadgeSize = 28.dp
private val NeutralBadgeSize = 30.dp
private val InfoBadgeGap = 12.dp
private val InfoRowsMaxHeight = 360.dp

/** One name / value line in the popup body, e.g. "Key Cover" - "₹100". */
@Immutable
data class InfoPopupRow(val label: String, val value: String)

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
 * Shows a header row ([InfoBadge], optional [title], and close button) separated by a hairline
 * divider from the full-width body message below.
 * Wrap the call in `key(...)` so switching to another info replays the entry animation.
 */
@Composable
fun AppInfoPopup(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    badgeStyle: InfoBadgeStyle = InfoBadgeStyle.Alert,
    /** Name / value rows below the message; the body scrolls when they are many. */
    rows: List<InfoPopupRow> = emptyList()
) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    AnimatedPopupHost(onDismiss = onDismiss) { close ->
        InfoPopupCard(
            title = title,
            message = message,
            badgeStyle = badgeStyle,
            rows = rows,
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
    modifier: Modifier = Modifier,
    rows: List<InfoPopupRow> = emptyList()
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
        InfoPopupContent(
            title = title,
            message = message,
            badgeStyle = badgeStyle,
            rows = rows,
            onClose = onClose
        )
    }
}

/** Header row ([InfoBadge] + optional [title] + close icon), divider, and full-width body below. */
@Composable
private fun InfoPopupContent(
    title: String?,
    message: String,
    badgeStyle: InfoBadgeStyle,
    rows: List<InfoPopupRow>,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InfoBadge(style = badgeStyle)
            if (!title.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(InfoBadgeGap))
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.Slate900,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            CloseButton(onClose)
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = AppColors.Slate200.copy(alpha = 0.8f)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (rows.isEmpty()) {
                        Modifier
                    } else {
                        Modifier
                            .heightIn(max = InfoRowsMaxHeight)
                            .verticalScroll(rememberScrollState())
                    }
                )
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = message,
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                color = AppColors.TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            rows.forEach { row -> InfoRow(row) }
        }
    }
}

@Composable
private fun InfoRow(row: InfoPopupRow) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.label,
            style = MaterialTheme.typography.bodyCompactMedium,
            color = AppColors.Slate700,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = row.value,
            style = MaterialTheme.typography.bodyCompactSemiBold,
            color = AppColors.Slate900
        )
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

@Preview(name = "Info popup - Car Value", showBackground = true)
@Composable
private fun InfoPopupCarValuePreview() {
    InfoPopupCard(
        title = "Car Value (IDV)",
        message = "Please note that the IDV range displayed reflects the amounts of IDV offered by different insurers based on their respective underwriting and valuation criteria",
        badgeStyle = InfoBadgeStyle.Neutral,
        onClose = {}
    )
}

@Preview(name = "Info popup - Extra Add-ons", showBackground = true)
@Composable
private fun InfoPopupExtraAddonsPreview() {
    InfoPopupCard(
        title = "Extra Add-ons Included",
        message = "This plan also includes the add-ons below. Their price is part of the premium.",
        badgeStyle = InfoBadgeStyle.Neutral,
        rows = listOf(
            InfoPopupRow("Zero Depreciation", "₹5,081"),
            InfoPopupRow("Key Cover", "₹100"),
            InfoPopupRow("Loss of Personal Belonging", "₹500")
        ),
        onClose = {}
    )
}

@Preview(name = "Info popup - Bundled Add-ons", showBackground = true)
@Composable
private fun InfoPopupAddonsPreview() {
    InfoPopupCard(
        title = "Bundled Add-ons",
        message = "Please note that certain insurers may offer bundled add-ons as part of their policy offerings, and accordingly, some add-ons may be included even if not specifically selected by the customer. Such inclusion is determined solely by the respective insurer",
        badgeStyle = InfoBadgeStyle.Neutral,
        onClose = {}
    )
}
