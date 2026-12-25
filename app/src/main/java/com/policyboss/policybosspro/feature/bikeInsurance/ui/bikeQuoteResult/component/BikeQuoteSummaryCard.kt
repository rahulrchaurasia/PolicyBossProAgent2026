package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeFilterCategory
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.QuoteVehicleVariantCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.VahanDataCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.ZextraInfoPopover
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.zextraThemedGradientBackground
import com.policyboss.policybosspro.ui.components.image.ZextraSwitchLogo
import com.policyboss.policybosspro.ui.components.loading.AppCircularLottieLoader
import com.policyboss.policybosspro.ui.theme.AppColors

private const val BIKE_COUNT_UP_MILLIS = 600

private object BikeControlInfoTexts {
    const val BIKE_VALUE_TITLE = "Bike Value (IDV)"
    const val BIKE_VALUE =
        "Please note that the IDV range displayed reflects the amounts of IDV offered by different insurers based on their respective underwriting and valuation criteria."
    const val ADDONS_TITLE = "Bundled Add-ons"
    const val ADDONS =
        "Please note that certain insurers may offer bundled add-ons as part of their policy offerings, and accordingly, some add-ons may be included even if not specifically selected."
    const val ADDITIONAL_COVER_TITLE = "Additional Covers"
    const val ADDITIONAL_COVER =
        "Customize liability covers, occupant PA, and electrical or non-electrical accessory values."
}

@Composable
fun BikeQuoteMorphingStatsBar(
    uiState: BikeUiState,
    collapseFraction: Float,
    modifier: Modifier = Modifier
) {
    val t = collapseFraction.coerceIn(0f, 1f)
    val isZextra = uiState.isZextraActive

    val rawMaxEarnings = remember(uiState.quotes, isZextra) {
        uiState.quotes.maxOfOrNull { it.effectiveEarnings(isZextra) } ?: 0
    }
    val animatedQuotesCount by animateIntAsState(
        targetValue = uiState.totalQuotesCount,
        animationSpec = tween(durationMillis = BIKE_COUNT_UP_MILLIS),
        label = "bikeQuotesCount"
    )
    val animatedMinPremium by animateIntAsState(
        targetValue = uiState.minPremium,
        animationSpec = tween(durationMillis = BIKE_COUNT_UP_MILLIS),
        label = "bikeMinPremium"
    )
    val animatedMaxEarnings by animateIntAsState(
        targetValue = rawMaxEarnings,
        animationSpec = tween(durationMillis = BIKE_COUNT_UP_MILLIS),
        label = "bikeMaxEarnings"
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

    val isLoadingStats = uiState.quotes.isEmpty() && uiState.premiumPollStatus == PremiumPollStatus.POLLING
    val overlayAlpha by animateFloatAsState(
        targetValue = if (isLoadingStats) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "bikeStatsLoadingOverlay"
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
fun BikeQuoteSummaryBodyCard(
    uiState: BikeUiState,
    onAction: (BikeAction) -> Unit,
    onNavigateToFilters: (BikeFilterCategory) -> Unit,
    onOpenVariantSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!uiState.isCompany) {
            val isSwitchSelected = uiState.cpaOption == BikeCpaOption.ZEXTRA_SWITCH
            BikeZextraSwitchBannerCard(
                isSelected = isSwitchSelected,
                onToggle = {
                    if (isSwitchSelected) {
                        onAction(BikeAction.OnOpenRemoveZextraSheet)
                    } else {
                        onAction(BikeAction.OnSelectCpaOption(BikeCpaOption.ZEXTRA_SWITCH))
                    }
                }
            )

            AnimatedVisibility(
                visible = uiState.canShowZextraPlus,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                val isPlusSelected = uiState.cpaOption == BikeCpaOption.ZEXTRA_PLUS
                BikeZextraPlusBannerCard(
                    isSelected = isPlusSelected,
                    onToggle = {
                        if (isPlusSelected) {
                            onAction(BikeAction.OnSelectCpaOption(BikeCpaOption.ZEXTRA_SWITCH))
                        } else {
                            onAction(BikeAction.OnSelectCpaOption(BikeCpaOption.ZEXTRA_PLUS))
                        }
                    }
                )
            }

            BikeCpaStatusCard(
                noticeText = uiState.cpaNoticeText ?: "₹15 Lakh PA Owner Driver cover included.",
                showEditIcon = true,
                onEditClick = { onAction(BikeAction.OnOpenRemoveZextraSheet) }
            )
        } else if (!uiState.cpaNoticeText.isNullOrBlank()) {
            BikeCpaStatusCard(
                noticeText = uiState.cpaNoticeText.orEmpty(),
                showEditIcon = false,
                onEditClick = {}
            )
        }

        if (uiState.vahanData.isNotBlank()) {
            VahanDataCard(
                vahanDescription = uiState.vahanData,
                registrationNumber = if (uiState.isNewBike) "" else uiState.registrationNumber,
                isNewCar = uiState.isNewBike,
                isZextraTheme = uiState.isZextraActive
            )
        }

        QuoteVehicleVariantCard(
            make = uiState.make,
            model = uiState.model,
            fuel = uiState.fuel.ifBlank { "PETROL" },
            variantText = uiState.quoteVariantDisplayText.ifBlank { uiState.variant },
            onEditClick = onOpenVariantSheet
        )

        val additionalCoverCount = uiState.appliedQuoteFilter.additionalCoverFilterCount(
            isCompany = uiState.isCompany,
            isOdOnly = uiState.isOdOnlyFilter
        )
        val additionalCoverSummary = if (additionalCoverCount > 0) "$additionalCoverCount Selected" else "Select"
        val addonsSelectedCount = uiState.appliedQuoteFilter.selectedAddOnIds.size
        val addonsSummary = if (addonsSelectedCount > 0) "$addonsSelectedCount Selected" else "Select"

        val isIdvCustomized = uiState.appliedQuoteFilter.isIdvExplicitlyChanged
        val defaultIdvInt = uiState.appliedQuoteFilter.defaultIdv.toInt()
        val bikeValueLabel = when {
            isIdvCustomized -> "₹${MotorQuote.formatIndianCurrency(uiState.appliedQuoteFilter.selectedIdv.toInt())}"
            defaultIdvInt > 0 -> "Auto · ₹${MotorQuote.formatIndianCurrency(defaultIdvInt)}"
            else -> "Set IDV"
        }

        BikeQuoteControlsCard(
            crnNumber = uiState.crnNumber,
            registrationNumber = uiState.registrationNumber,
            isNewBike = uiState.isNewBike,
            isZextraTheme = uiState.isZextraActive,
            bikeValueLabel = bikeValueLabel,
            addonsValue = addonsSummary,
            additionalCoverValue = additionalCoverSummary,
            isBikeValueActive = isIdvCustomized,
            isAddonsActive = addonsSelectedCount > 0,
            isAdditionalCoverActive = additionalCoverCount > 0,
            showBikeValue = !uiState.isTpOnlyFilter,
            showAddons = !uiState.isTpOnlyFilter,
            onIdvClick = { onNavigateToFilters(BikeFilterCategory.SET_IDV) },
            onIdvInfoClick = {
                onAction(
                    BikeAction.OnControlHeaderClick("${BikeControlInfoTexts.BIKE_VALUE_TITLE}|${BikeControlInfoTexts.BIKE_VALUE}")
                )
            },
            onAddonsClick = { onNavigateToFilters(BikeFilterCategory.ADD_ONS) },
            onAddonsInfoClick = {
                onAction(
                    BikeAction.OnControlHeaderClick("${BikeControlInfoTexts.ADDONS_TITLE}|${BikeControlInfoTexts.ADDONS}")
                )
            },
            onAdditionalCoverClick = { onNavigateToFilters(BikeFilterCategory.ADDITIONAL_COVER) },
            onAdditionalCoverInfoClick = {
                onAction(
                    BikeAction.OnControlHeaderClick("${BikeControlInfoTexts.ADDITIONAL_COVER_TITLE}|${BikeControlInfoTexts.ADDITIONAL_COVER}")
                )
            }
        )
    }
}

@Composable
private fun BikeZextraSwitchBannerCard(
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showInfoPopover by remember { mutableStateOf(false) }
    var infoAnchorCenterXPx by remember { mutableFloatStateOf(-1f) }

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.MotorZextraGradientStart.copy(alpha = 0.28f) else AppColors.Slate200,
        animationSpec = tween(durationMillis = 250),
        label = "bikeZextraBannerBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.White else AppColors.TextPrimary,
        animationSpec = tween(durationMillis = 250),
        label = "bikeZextraBannerText"
    )
    val infoTint by animateColorAsState(
        targetValue = if (isSelected) AppColors.White else AppColors.PrimaryBlue,
        animationSpec = tween(durationMillis = 250),
        label = "bikeZextraBannerInfo"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .zextraThemedGradientBackground(
                isZextraTheme = isSelected,
                defaultStart = AppColors.Slate50,
                defaultEnd = AppColors.Slate50,
                durationMillis = 250
            )
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ZextraSwitchLogo(height = 22.dp)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .onGloballyPositioned { coords ->
                            infoAnchorCenterXPx = coords.boundsInWindow().center.x
                        }
                        .clickable(role = Role.Button) { showInfoPopover = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Zextra Switch info",
                        tint = infoTint,
                        modifier = Modifier.size(19.dp)
                    )
                    if (showInfoPopover) {
                        ZextraInfoPopover(
                            title = BikeCpaOption.ZEXTRA_SWITCH.infoTitle,
                            message = BikeCpaOption.ZEXTRA_SWITCH.infoMessage,
                            anchorCenterXPx = infoAnchorCenterXPx,
                            onDismiss = { showInfoPopover = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "This search qualifies for special Zextra Bundle - CPA/RSA",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 18.sp,
                color = contentColor
            )
        }

        BikeCompactSwitch(checked = isSelected, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun BikeZextraPlusBannerCard(
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showInfoPopover by remember { mutableStateOf(false) }
    var infoAnchorCenterXPx by remember { mutableFloatStateOf(-1f) }

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.MotorZextraGradientStart.copy(alpha = 0.28f) else AppColors.Slate200,
        animationSpec = tween(durationMillis = 250),
        label = "bikeZextraPlusBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.White else AppColors.TextPrimary,
        animationSpec = tween(durationMillis = 250),
        label = "bikeZextraPlusText"
    )
    val infoTint by animateColorAsState(
        targetValue = if (isSelected) AppColors.White else AppColors.PrimaryBlue,
        animationSpec = tween(durationMillis = 250),
        label = "bikeZextraPlusInfo"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .zextraThemedGradientBackground(
                isZextraTheme = isSelected,
                defaultStart = AppColors.Slate50,
                defaultEnd = AppColors.Slate50,
                durationMillis = 250
            )
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelected) Color.White.copy(alpha = 0.2f) else AppColors.PrimaryBlue.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "Zextra Plus",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else AppColors.PrimaryBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .onGloballyPositioned { coords ->
                            infoAnchorCenterXPx = coords.boundsInWindow().center.x
                        }
                        .clickable(role = Role.Button) { showInfoPopover = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Zextra Plus info",
                        tint = infoTint,
                        modifier = Modifier.size(18.dp)
                    )
                    if (showInfoPopover) {
                        ZextraInfoPopover(
                            title = BikeCpaOption.ZEXTRA_PLUS.infoTitle,
                            message = BikeCpaOption.ZEXTRA_PLUS.infoMessage,
                            anchorCenterXPx = infoAnchorCenterXPx,
                            onDismiss = { showInfoPopover = false }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "OD + TP + Zextra Switch Special Combo",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
        }

        BikeCompactSwitch(checked = isSelected, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun BikeCpaStatusCard(
    noticeText: String,
    showEditIcon: Boolean,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val detailText = noticeText.removePrefix("CPA:").trim()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 1.5.dp, shape = RoundedCornerShape(12.dp), spotColor = AppColors.Black.copy(alpha = 0.06f))
            .clip(RoundedCornerShape(12.dp))
            .let { if (showEditIcon) it.clickable(onClick = onEditClick) else it },
        shape = RoundedCornerShape(12.dp),
        color = AppColors.White,
        border = BorderStroke(1.dp, AppColors.Slate200)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)) {
                        append("CPA: ")
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = AppColors.Slate600)) {
                        append(detailText)
                    }
                },
                fontSize = 13.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showEditIcon) {
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit CPA",
                    tint = AppColors.Slate800,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun BikeQuoteControlsCard(
    crnNumber: String,
    registrationNumber: String,
    isNewBike: Boolean,
    isZextraTheme: Boolean,
    bikeValueLabel: String,
    addonsValue: String,
    additionalCoverValue: String,
    isBikeValueActive: Boolean,
    isAddonsActive: Boolean,
    isAdditionalCoverActive: Boolean,
    showBikeValue: Boolean,
    showAddons: Boolean,
    onIdvClick: () -> Unit,
    onIdvInfoClick: () -> Unit,
    onAddonsClick: () -> Unit,
    onAddonsInfoClick: () -> Unit,
    onAdditionalCoverClick: () -> Unit,
    onAdditionalCoverInfoClick: () -> Unit,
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
                            isZextraTheme = isZextraTheme,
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

                val displayRegNumber = if (isNewBike) "NEW BIKE" else registrationNumber.ifBlank { "BIKE" }
                Text(
                    text = displayRegNumber,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val rows = buildList<@Composable () -> Unit> {
                    if (showBikeValue) {
                        add {
                            BikeQuoteParameterRow(
                                label = "Bike Value (IDV)",
                                value = bikeValueLabel,
                                isActive = isBikeValueActive,
                                onInfoClick = onIdvInfoClick,
                                onClick = onIdvClick
                            )
                        }
                    }
                    if (showAddons) {
                        add {
                            BikeQuoteParameterRow(
                                label = "Addons",
                                value = addonsValue,
                                isActive = isAddonsActive,
                                onInfoClick = onAddonsInfoClick,
                                onClick = onAddonsClick
                            )
                        }
                    }
                    add {
                        BikeQuoteParameterRow(
                            label = "Additional Cover",
                            value = additionalCoverValue,
                            isActive = isAdditionalCoverActive,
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

@Composable
private fun BikeQuoteParameterRow(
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
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pillContentColor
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

@Composable
private fun BikeCompactSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF10B981) else AppColors.Slate300,
        animationSpec = tween(200),
        label = "bikeSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(200),
        label = "bikeSwitchThumb"
    )

    Box(
        modifier = Modifier
            .width(42.dp)
            .height(24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
