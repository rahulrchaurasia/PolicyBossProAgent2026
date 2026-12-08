package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * Vehicle & variant summary card shown directly below `VahanDataCard` inside `QuoteSummaryCard`.
 * Displays Make/Model/Fuel and the selected variant cleanly as data with a trailing Edit icon
 * (no dropdown border or down arrow) that opens the Variant selection sheet.
 */
@Composable
fun QuoteVehicleVariantCard(
    make: String,
    model: String,
    fuel: String,
    variantText: String,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val specsSummary = listOf(make, model, fuel).filter { it.isNotBlank() }.joinToString(", ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onEditClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (specsSummary.isNotBlank()) {
                    Text(
                        text = specsSummary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = variantText.ifBlank { "Select variant" },
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFEFF6FF),
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit Variant",
                        tint = AppColors.PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuoteControlsCard(
    crnNumber: String,
    registrationNumber: String,
    isNewCar: Boolean,
    idvAmount: Int = 0,
    carValueLabel: String = if (idvAmount == 0) "Set IDV" else "₹${MotorQuote.formatIndianCurrency(idvAmount)}",
    addonsCount: Int,
    addonsValue: String = if (addonsCount > 0) "$addonsCount Selected" else "Select",
    additionalCoverValue: String = "Select",
    isCarValueActive: Boolean = idvAmount > 0,
    isAddonsActive: Boolean = addonsCount > 0,
    isAdditionalCoverActive: Boolean = false,
    selectedCpaOption: CpaCoverageOption,
    onIdvClick: () -> Unit,
    onIdvInfoClick: () -> Unit,
    onAddonsClick: () -> Unit,
    onAddonsInfoClick: () -> Unit,
    onAdditionalCoverClick: () -> Unit,
    onAdditionalCoverInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** TP-only policies have no car value (IDV) or add-ons, so these rows are hidden. */
    showCarValue: Boolean = true,
    showAddons: Boolean = true
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // ==========================================
            // Line 3: CRN Badge + Registration Number Row
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Dynamic Gradient CRN Badge (Zextra linear theme when Zextra Switch selected)
                val isZextraSelected = selectedCpaOption == CpaCoverageOption.ZEXTRA_SWITCH
                Box(
                    modifier = Modifier
                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .zextraThemedGradientBackground(
                            isZextraTheme = isZextraSelected,
                            defaultStart = AppColors.MotorCrnDefaultStart,
                            defaultEnd = AppColors.MotorCrnDefaultEnd,
                            endYFraction = 0f
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (crnNumber.isNotBlank()) "CRN: $crnNumber" else "CRN",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Car Registration Number with safe trailing clearance
                val displayRegNumber = if (isNewCar) {
                    "NEW CAR"
                } else {
                    registrationNumber.ifBlank { "RJ 14 CV 0002" }
                }
                Text(
                    text = displayRegNumber,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ==========================================
            // Parameter Rows (Car Value, Addons, Additional Cover)
            // ==========================================
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Visible rows only; dividers go between rows, never before the first or after the last
                val rows = buildList<@Composable () -> Unit> {
                    if (showCarValue) add {
                        QuoteParameterRow(
                            label = "Car Value (IDV)",
                            value = carValueLabel,
                            isActive = isCarValueActive,
                            showInfoIcon = true,
                            onInfoClick = onIdvInfoClick,
                            onClick = onIdvClick
                        )
                    }
                    if (showAddons) add {
                        QuoteParameterRow(
                            label = "Addons",
                            value = addonsValue,
                            isActive = isAddonsActive,
                            showInfoIcon = true,
                            onInfoClick = onAddonsInfoClick,
                            onClick = onAddonsClick
                        )
                    }
                    add {
                        QuoteParameterRow(
                            label = "Additional Cover",
                            value = additionalCoverValue,
                            isActive = isAdditionalCoverActive,
                            showInfoIcon = onAdditionalCoverInfoClick != null,
                            onInfoClick = onAdditionalCoverInfoClick,
                            onClick = onAdditionalCoverClick
                        )
                    }
                }
                rows.forEachIndexed { index, row ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = Color(0xFFE2E8F0).copy(alpha = 0.7f),
                            thickness = 0.8.dp
                        )
                    }
                    row()
                }
            }
        }
    }
}

/**
 * Single-line parameter row with label + blue ⓘ info icon on the left,
 * and a state-aware value pill on the right (subtle neutral when default, highlighted blue when active).
 */
@Composable
private fun QuoteParameterRow(
    label: String,
    value: String,
    isActive: Boolean = false,
    showInfoIcon: Boolean = false,
    onInfoClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillContainerColor = if (isActive) Color(0xFFEFF6FF) else AppColors.Slate50
    val pillBorderColor = if (isActive) AppColors.PrimaryBlue.copy(alpha = 0.45f) else AppColors.Slate300
    val pillContentColor = if (isActive) AppColors.PrimaryBlue else AppColors.Slate700
    val pillIconTint = if (isActive) AppColors.PrimaryBlue else AppColors.Slate500

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Group: Parameter Label + Clickable Blue Info Icon (26.dp touch target)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.TextPrimary
            )

            if (showInfoIcon && onInfoClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onInfoClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "$label Info",
                        tint = AppColors.PrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Right Group: State-aware Editable Value Pill
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onClick() },
            shape = RoundedCornerShape(8.dp),
            color = pillContainerColor,
            border = BorderStroke(1.dp, pillBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AppColors.PrimaryBlue)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = value,
                    fontSize = 12.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    color = pillContentColor,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit $label",
                    tint = pillIconTint,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

/**
 * Compact custom toggle switch matching the sleek proportions of PolicyBoss Pro cards.
 * Provides a slim width (38.dp) and height (22.dp) with smooth thumb sliding animation.
 */
@Composable
fun CompactSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(durationMillis = 200),
        label = "switchThumbOffset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) AppColors.Slate800 else AppColors.Slate300,
        animationSpec = tween(durationMillis = 200),
        label = "switchTrackColor"
    )

    Box(
        modifier = modifier
            .size(width = 38.dp, height = 22.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .shadow(elevation = 2.dp, shape = CircleShape)
                .background(color = Color.White, shape = CircleShape)
        )
    }
}

@Preview(name = "Quote Vehicle Variant Card", showBackground = true)
@Composable
private fun QuoteVehicleVariantCardPreview() {
    QuoteVehicleVariantCard(
        make = "Kia",
        model = "Seltos",
        fuel = "Diesel",
        variantText = "PLUS 1.5 GTX AT (1493 CC)",
        onEditClick = {}
    )
}

@Preview(name = "Quote Controls Card - Interactive", showBackground = true)
@Composable
private fun QuoteControlsCardInteractivePreview() {
    QuoteControlsCard(
        crnNumber = "12678184",
        registrationNumber = "RJ 14 CV 0002",
        isNewCar = false,
        idvAmount = 986745,
        addonsCount = 17,
        addonsValue = "17 Addons",
        additionalCoverValue = "1 Selected",
        selectedCpaOption = CpaCoverageOption.ZEXTRA_SWITCH,
        onIdvClick = {},
        onIdvInfoClick = {},
        onAddonsClick = {},
        onAddonsInfoClick = {},
        onAdditionalCoverClick = {}
    )
}

@Preview(name = "Quote Controls Card - Insurer CPA", showBackground = true)
@Composable
private fun QuoteControlsCardInsurerCpaPreview() {
    QuoteControlsCard(
        crnNumber = "12678184",
        registrationNumber = "RJ 14 CV 0002",
        isNewCar = false,
        idvAmount = 986745,
        addonsCount = 17,
        addonsValue = "17 Addons",
        additionalCoverValue = "Select",
        selectedCpaOption = CpaCoverageOption.INSURER_CPA,
        onIdvClick = {},
        onIdvInfoClick = {},
        onAddonsClick = {},
        onAddonsInfoClick = {},
        onAdditionalCoverClick = {}
    )
}

@Preview(name = "Quote Controls Card - New Car", showBackground = true)
@Composable
private fun QuoteControlsCardNewCarPreview() {
    QuoteControlsCard(
        crnNumber = "12984120",
        registrationNumber = "",
        isNewCar = true,
        idvAmount = 1450000,
        addonsCount = 17,
        addonsValue = "17 Addons",
        additionalCoverValue = "Select",
        selectedCpaOption = CpaCoverageOption.NO_CPA,
        onIdvClick = {},
        onIdvInfoClick = {},
        onAddonsClick = {},
        onAddonsInfoClick = {},
        onAdditionalCoverClick = {}
    )
}

@Preview(name = "Quote Controls - TP only", showBackground = true)
@Composable
private fun QuoteControlsCardInteractivePreviewTp() {
    QuoteControlsCard(
        crnNumber = "12678184",
        registrationNumber = "RJ 14 CV 0002",
        isNewCar = false,
        idvAmount = 986745,
        addonsCount = 17,
        addonsValue = "17 Addons",
        additionalCoverValue = "1 Selected",
        selectedCpaOption = CpaCoverageOption.ZEXTRA_SWITCH,
        onIdvClick = {},
        onIdvInfoClick = {},
        onAddonsClick = {},
        onAddonsInfoClick = {},
        onAdditionalCoverClick = {},
        showCarValue = false,
        showAddons = false
    )
}
