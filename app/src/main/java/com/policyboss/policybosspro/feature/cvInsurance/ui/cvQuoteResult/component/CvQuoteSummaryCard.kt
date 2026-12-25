package com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteVehicleVariantCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.VahanDataCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.ZextraInfoPopover
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.zextraThemedGradientBackground
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCpaOption
import com.policyboss.policybosspro.feature.cvInsurance.model.CvFilterCategory
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.ui.components.loading.AppCircularLottieLoader
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors

private const val CV_COUNT_UP_MILLIS = 600

private object CvControlInfoTexts {
    const val CV_VALUE_TITLE = "CV Value (IDV)"
    const val CV_VALUE =
        "Please note that the IDV range displayed reflects the amounts of IDV offered by different insurers based on their respective underwriting and valuation criteria."
    const val ADDONS_TITLE = "Bundled Add-ons"
    const val ADDONS =
        "Select optional commercial vehicle add-ons such as Zero Depreciation, RoadSide Assistance, Engine Protection, Consumables, Tyre Cover, Invoice Cover, and Legal Assistance."
    const val ADDITIONAL_COVER_TITLE = "Additional Covers"
    const val ADDITIONAL_COVER =
        "Customize Paid Driver LL/PA, TPPD, Cleaner/Coolie/Conductor LL, IMT 23, Geographical Area Extension, Towing, Fibre Glass Tank, Employee PA, and Accessories."
    const val DISCOUNTS_TITLE = "Discounts"
    const val DISCOUNTS =
        "Apply Anti Theft Device, Other Use, Own Premises, or Voluntary Excess discounts where applicable."
}

@Composable
fun CvQuoteMorphingStatsBar(
    uiState: CvUiState,
    collapseFraction: Float,
    modifier: Modifier = Modifier
) {
    val t = collapseFraction.coerceIn(0f, 1f)
    val rawMaxEarnings = remember(uiState.quotes) {
        uiState.quotes.maxOfOrNull { it.totalEarnings } ?: 0
    }
    val animatedQuotesCount by animateIntAsState(
        targetValue = uiState.totalQuotesCount,
        animationSpec = tween(durationMillis = CV_COUNT_UP_MILLIS),
        label = "cvQuotesCount"
    )
    val animatedMinPremium by animateIntAsState(
        targetValue = uiState.minPremium,
        animationSpec = tween(durationMillis = CV_COUNT_UP_MILLIS),
        label = "cvMinPremium"
    )
    val animatedMaxEarnings by animateIntAsState(
        targetValue = rawMaxEarnings,
        animationSpec = tween(durationMillis = CV_COUNT_UP_MILLIS),
        label = "cvMaxEarnings"
    )

    val cardAlpha = (1f - (t * 1.45f)).coerceIn(0f, 1f)
    val cornerRadius = lerpDp(12.dp, 8.dp, t)
    val shape = RoundedCornerShape(cornerRadius)
    val horizontalPad = lerpDp(10.dp, 0.dp, t)
    val verticalPad = lerpDp(10.dp, 2.dp, t)
    val valueFontSize = lerpDp(16.dp, 13.dp, t).value.sp
    val labelFontSize = lerpDp(11.dp, 9.5.dp, t).value.sp
    val earningsFontSize = lerpDp(14.dp, 12.dp, t).value.sp
    val coinSize = lerpDp(14.dp, 11.dp, t)
    val dividerHeight = lerpDp(30.dp, 24.dp, t)
    val labelGap = lerpDp(2.dp, 0.dp, t)

    val valueColor = lerpColor(AppColors.TextPrimary, Color.White, t)
    val labelColor = lerpColor(AppColors.Slate500, Color.White.copy(alpha = 0.80f), t)
    val dividerColor = lerpColor(AppColors.Slate200, Color.White.copy(alpha = 0.25f), t)

    val isLoadingStats = uiState.quotes.isEmpty() && uiState.pollStatus == PremiumPollStatus.POLLING
    val overlayAlpha by animateFloatAsState(
        targetValue = if (isLoadingStats) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "cvStatsLoadingOverlay"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = (4f * cardAlpha).dp, shape = shape, clip = false)
            .clip(shape)
            .background(Color.White.copy(alpha = cardAlpha))
            .border(width = 1.dp, color = AppColors.Slate200.copy(alpha = cardAlpha), shape = shape)
            .padding(horizontal = horizontalPad, vertical = verticalPad)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                modifier = Modifier.weight(if (t > 0.5f) 0.85f else 1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = animatedQuotesCount.toString(),
                    fontSize = valueFontSize,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1
                )
                if (labelGap > 0.dp) Spacer(modifier = Modifier.height(labelGap))
                Text(
                    text = "Quotes",
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1
                )
            }

            VerticalDivider(modifier = Modifier.height(dividerHeight), color = dividerColor, thickness = 1.dp)

            Column(
                modifier = Modifier.weight(1.25f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "₹${MotorQuote.formatIndianCurrency(animatedMinPremium)}",
                    fontSize = valueFontSize,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (labelGap > 0.dp) Spacer(modifier = Modifier.height(labelGap))
                Text(
                    text = "Min. Premiums",
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1
                )
            }

            // Hidden until an insurer quote carries earnings
            if (rawMaxEarnings > 0) {
                VerticalDivider(modifier = Modifier.height(dividerHeight), color = dividerColor, thickness = 1.dp)

                Column(
                    modifier = Modifier.weight(1.25f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .background(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(999.dp))
                            .padding(horizontal = lerpDp(8.dp, 6.dp, t), vertical = lerpDp(2.dp, 1.dp, t)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_gold_coin),
                            contentDescription = "Earnings",
                            modifier = Modifier.size(coinSize)
                        )
                        Spacer(modifier = Modifier.width(lerpDp(4.dp, 3.dp, t)))
                        Text(
                            text = MotorQuote.formatIndianCurrency(animatedMaxEarnings),
                            fontSize = earningsFontSize,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Slate900,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (labelGap > 0.dp) Spacer(modifier = Modifier.height(labelGap))
                    Text(
                        text = "Max. Earnings",
                        fontSize = labelFontSize,
                        fontWeight = FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1
                    )
                }
            }
        }

        if (overlayAlpha > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.White.copy(alpha = 0.82f))
                    .graphicsLayer { alpha = overlayAlpha }
                    .semantics { contentDescription = "Getting quotes from insurers" },
                contentAlignment = Alignment.Center
            ) {
                AppCircularLottieLoader(
                    size = 36.dp,
                    description = "Getting quotes from insurers",
                    fallbackSize = 24.dp,
                    fallbackColor = AppColors.PrimaryBlue,
                    fallbackStrokeWidth = 2.5.dp
                )
            }
        }
    }
}

@Composable
fun CvQuoteSummaryBodyCard(
    uiState: CvUiState,
    onAction: (CvAction) -> Unit,
    onNavigateToFilters: (CvFilterCategory) -> Unit,
    onOpenVariantSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // CPA Controls: ONLY Insurer CPA / No CPA (NO Zextra Switch / Zextra Plus on CV!)
        if (!uiState.isCompany) {
            CvCpaRadioSelectorRow(
                selectedOption = uiState.selectedCpaOption,
                onSelectOption = { onAction(CvAction.CpaOptionSelected(it)) }
            )
        }

        if (uiState.vahanData.isNotBlank()) {
            VahanDataCard(
                vahanDescription = uiState.vahanData,
                registrationNumber = if (uiState.isNewCv) "" else uiState.cvNumber,
                isNewCar = uiState.isNewCv,
                isZextraTheme = false
            )
        }

        QuoteVehicleVariantCard(
            make = uiState.displayMake,
            model = uiState.displayModel,
            fuel = uiState.displayFuel.ifBlank { "DIESEL" },
            variantText = uiState.vehicleDropdownLabel,
            onEditClick = onOpenVariantSheet
        )

        val f = uiState.appliedQuoteFilter
        val additionalCoverCount = f.additionalCoverFilterCount(isCompany = uiState.isCompany)
        val additionalCoverSummary = when {
            additionalCoverCount == 1 -> "1 Cover Selected"
            additionalCoverCount > 1 -> "$additionalCoverCount Covers Selected"
            else -> "Select"
        }
        val addonsSelectedCount = f.selectedAddOnIds.size
        val addonsSummary = when {
            addonsSelectedCount == 1 -> "1 Addon Selected"
            addonsSelectedCount > 1 -> "$addonsSelectedCount Addons Selected"
            else -> "Select Addons"
        }
        val discountsCount = listOf(f.antiTheftDevice, f.otherUse, f.ownPremises).count { it } +
            (if (f.voluntaryExcess != "No") 1 else 0)
        val discountsSummary = if (discountsCount > 0) "$discountsCount Selected" else "Select Discounts"

        val isIdvCustomized = f.isIdvExplicitlyChanged
        val defaultIdvInt = f.defaultIdv.toInt()
        val cvValueLabel = when {
            isIdvCustomized -> "₹${MotorQuote.formatIndianCurrency(f.selectedIdv.toInt())}"
            defaultIdvInt > 0 -> "Auto · ₹${MotorQuote.formatIndianCurrency(defaultIdvInt)}"
            else -> "Set IDV"
        }

        CvQuoteControlsCard(
            crnNumber = uiState.crn,
            regOrRtoText = if (uiState.isNewCv) {
                uiState.selectedRto?.vehicleCityRtoCode ?: "NEW CV"
            } else {
                uiState.cvNumber.ifBlank { uiState.selectedRto?.vehicleCityRtoCode ?: "CV" }
            },
            policyTypeText = uiState.policyType.displayName,
            cvValueLabel = cvValueLabel,
            addonsValue = addonsSummary,
            additionalCoverValue = additionalCoverSummary,
            discountsValue = discountsSummary,
            isCvValueActive = isIdvCustomized,
            isAddonsActive = addonsSelectedCount > 0,
            isAdditionalCoverActive = additionalCoverCount > 0,
            isDiscountsActive = discountsCount > 0,
            showCvValue = !uiState.isTpOnlyFilter,
            showAddons = !uiState.isTpOnlyFilter,
            showDiscounts = !uiState.isTpOnlyFilter,
            onIdvClick = { onNavigateToFilters(CvFilterCategory.SET_IDV) },
            onIdvInfoClick = {
                onAction(CvAction.OnControlHeaderClick("${CvControlInfoTexts.CV_VALUE_TITLE}|${CvControlInfoTexts.CV_VALUE}"))
            },
            onAddonsClick = { onNavigateToFilters(CvFilterCategory.ADD_ONS) },
            onAddonsInfoClick = {
                onAction(CvAction.OnControlHeaderClick("${CvControlInfoTexts.ADDONS_TITLE}|${CvControlInfoTexts.ADDONS}"))
            },
            onAdditionalCoverClick = { onNavigateToFilters(CvFilterCategory.ADDITIONAL_COVER) },
            onAdditionalCoverInfoClick = {
                onAction(CvAction.OnControlHeaderClick("${CvControlInfoTexts.ADDITIONAL_COVER_TITLE}|${CvControlInfoTexts.ADDITIONAL_COVER}"))
            },
            onDiscountsClick = { onNavigateToFilters(CvFilterCategory.DISCOUNTS) },
            onDiscountsInfoClick = {
                onAction(CvAction.OnControlHeaderClick("${CvControlInfoTexts.DISCOUNTS_TITLE}|${CvControlInfoTexts.DISCOUNTS}"))
            }
        )
    }
}

@Composable
private fun CvCpaRadioSelectorRow(
    selectedOption: CvCpaOption,
    onSelectOption: (CvCpaOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CvCpaOption.entries.forEach { option ->
            val selected = selectedOption == option
            var showInfo by remember { mutableStateOf(false) }
            var anchorX by remember { mutableFloatStateOf(-1f) }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectOption(option) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Color(0xFFEFF6FF) else AppColors.White,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) AppColors.PrimaryBlue else AppColors.Slate200
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppRadioButton(
                        selected = selected,
                        onClick = { onSelectOption(option) },
                        selectedColor = AppColors.PrimaryBlue,
                        selectedBorderColor = AppColors.PrimaryDark
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = option.label,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) AppColors.PrimaryBlue else AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .onGloballyPositioned { anchorX = it.boundsInWindow().center.x }
                            .clickable(role = Role.Button) { showInfo = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "${option.label} info",
                            tint = AppColors.PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        if (showInfo) {
                            ZextraInfoPopover(
                                title = option.infoTitle,
                                message = option.infoMessage,
                                anchorCenterXPx = anchorX,
                                onDismiss = { showInfo = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CvQuoteControlsCard(
    crnNumber: String,
    regOrRtoText: String,
    policyTypeText: String,
    cvValueLabel: String,
    addonsValue: String,
    additionalCoverValue: String,
    discountsValue: String,
    isCvValueActive: Boolean,
    isAddonsActive: Boolean,
    isAdditionalCoverActive: Boolean,
    isDiscountsActive: Boolean,
    showCvValue: Boolean,
    showAddons: Boolean,
    showDiscounts: Boolean,
    onIdvClick: () -> Unit,
    onIdvInfoClick: () -> Unit,
    onAddonsClick: () -> Unit,
    onAddonsInfoClick: () -> Unit,
    onAdditionalCoverClick: () -> Unit,
    onAdditionalCoverInfoClick: () -> Unit,
    onDiscountsClick: () -> Unit,
    onDiscountsInfoClick: () -> Unit,
    modifier: Modifier = Modifier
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .zextraThemedGradientBackground(
                            isZextraTheme = false,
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

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = regOrRtoText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = policyTypeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val rows = buildList<@Composable () -> Unit> {
                if (showCvValue) {
                    add {
                        CvQuoteParameterRow(
                            label = "CV Value (IDV)",
                            value = cvValueLabel,
                            isActive = isCvValueActive,
                            onInfoClick = onIdvInfoClick,
                            onClick = onIdvClick
                        )
                    }
                }
                if (showAddons) {
                    add {
                        CvQuoteParameterRow(
                            label = "Addons",
                            value = addonsValue,
                            isActive = isAddonsActive,
                            onInfoClick = onAddonsInfoClick,
                            onClick = onAddonsClick
                        )
                    }
                }
                add {
                    CvQuoteParameterRow(
                        label = "Additional Covers",
                        value = additionalCoverValue,
                        isActive = isAdditionalCoverActive,
                        onInfoClick = onAdditionalCoverInfoClick,
                        onClick = onAdditionalCoverClick
                    )
                }
                if (showDiscounts) {
                    add {
                        CvQuoteParameterRow(
                            label = "Discounts",
                            value = discountsValue,
                            isActive = isDiscountsActive,
                            onInfoClick = onDiscountsInfoClick,
                            onClick = onDiscountsClick
                        )
                    }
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

@Composable
private fun CvQuoteParameterRow(
    label: String,
    value: String,
    isActive: Boolean,
    onInfoClick: () -> Unit,
    onClick: () -> Unit
) {
    val pillContainerColor = if (isActive) Color(0xFFEFF6FF) else AppColors.Slate50
    val pillBorderColor = if (isActive) AppColors.PrimaryBlue.copy(alpha = 0.45f) else AppColors.Slate300
    val pillContentColor = if (isActive) AppColors.PrimaryBlue else AppColors.Slate700

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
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
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onInfoClick),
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

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(8.dp),
            color = pillContainerColor,
            border = BorderStroke(1.dp, pillBorderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pillContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit $label",
                    tint = if (isActive) AppColors.PrimaryBlue else AppColors.Slate500,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
