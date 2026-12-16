package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteControlInfo
import com.policyboss.policybosspro.ui.components.image.ZextraSwitchLogo
import com.policyboss.policybosspro.ui.components.loading.AppCircularLottieLoader
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.FilterCategory
import com.policyboss.policybosspro.ui.theme.AppColors

/** Titles and notes behind the Car Value (IDV) and Addons ⓘ icons. */
private object QuoteControlInfoTexts {
    const val CAR_VALUE_TITLE = "Car Value (IDV)"
    const val CAR_VALUE =
        "Please note that the IDV range displayed reflects the amounts of IDV offered by different insurers based on their respective underwriting and valuation criteria"
    const val ADDONS_TITLE = "Bundled Add-ons"
    const val ADDONS =
        "Please note that certain insurers may offer bundled add-ons as part of their policy offerings, and accordingly, some add-ons may be included even if not specifically selected by the customer. Such inclusion is determined solely by the respective insurer"
}

@Composable
fun QuoteSummaryCard(
    uiState: NewCarUiState,
    onAction: (NewCarAction) -> Unit,
    onNavigateToFilters: (FilterCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuoteStatsCard(uiState = uiState)
        QuoteSummaryBodyCard(
            uiState = uiState,
            onAction = onAction,
            onNavigateToFilters = onNavigateToFilters
        )
    }
}

/**
 * Expanded 3-stat card (`Quotes`, `Min. Premiums`, `Max. Earnings`) with live count-up
 * animations and `SummaryLoadingOverlay`.
 */
@Composable
fun QuoteStatsCard(
    uiState: NewCarUiState,
    modifier: Modifier = Modifier
) {
    QuoteMorphingStatsBar(
        uiState = uiState,
        collapseFraction = 0f,
        modifier = modifier
    )
}

/**
 * Compact 3-stat row (`Quotes`, `Min. Premiums`, `Max. Earnings`) rendered transparently
 * directly over the pinned collapsed header gradient.
 */
@Composable
fun QuoteCompactStatsPill(
    uiState: NewCarUiState,
    modifier: Modifier = Modifier
) {
    QuoteMorphingStatsBar(
        uiState = uiState,
        collapseFraction = 1f,
        modifier = modifier
    )
}

/**
 * Single continuous 3-stat bar that morphs from the expanded white `QuoteStatsCard`
 * (`collapseFraction = 0f`) into the compact transparent gradient stats (`collapseFraction = 1f`)
 * as it travels from the bottom of the hero into the pinned top bar.
 */
@Composable
fun QuoteMorphingStatsBar(
    uiState: NewCarUiState,
    collapseFraction: Float,
    modifier: Modifier = Modifier
) {
    val t = collapseFraction.coerceIn(0f, 1f)
    // Keep white card solid while traveling (0% -> 55%), then dissolve (55% -> 85%)
    val cardAlpha = (1f - ((t - 0.55f) / 0.30f)).coerceIn(0f, 1f)
    // Flip text color from dark -> white (50% -> 85%) in sync with cardAlpha so contrast stays crisp
    val textMorphT = ((t - 0.50f) / 0.35f).coerceIn(0f, 1f)

    val animatedQuotesCount by animateIntAsState(
        targetValue = uiState.totalQuotesCount,
        animationSpec = tween(durationMillis = COUNT_UP_MILLIS),
        label = "morphQuotesCount"
    )
    val animatedMinPremium by animateIntAsState(
        targetValue = uiState.minPremium,
        animationSpec = tween(durationMillis = COUNT_UP_MILLIS),
        label = "morphMinPremium"
    )
    val animatedMaxEarnings by animateIntAsState(
        targetValue = uiState.maxEarnings,
        animationSpec = tween(durationMillis = COUNT_UP_MILLIS),
        label = "morphMaxEarnings"
    )

    val valueColor = lerpColor(AppColors.Slate900, Color.White, textMorphT)
    val labelColor = lerpColor(AppColors.Slate500, Color.White.copy(alpha = 0.80f), textMorphT)
    val dividerColor = lerpColor(AppColors.Slate200, Color.White.copy(alpha = 0.28f), textMorphT)

    val valueFontSize = lerpDp(20.dp, 14.5.dp, t).value.sp
    val labelFontSize = lerpDp(12.dp, 10.dp, t).value.sp
    val dividerHeight = lerpDp(34.dp, 24.dp, t)
    val horizontalPad = lerpDp(14.dp, 4.dp, t)
    val verticalPad = lerpDp(12.dp, 4.dp, t)
    val coinSize = lerpDp(15.dp, 12.dp, t)
    val earningsFontSize = lerpDp(14.dp, 12.dp, t).value.sp
    val labelGap = lerpDp(2.dp, 0.dp, t)
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (cardAlpha > 0.05f) {
                    Modifier.shadow(
                        elevation = (4f * cardAlpha).dp,
                        shape = shape,
                        spotColor = Color.Black.copy(alpha = 0.08f * cardAlpha)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(AppColors.White.copy(alpha = cardAlpha))
            .border(
                width = 1.dp,
                color = AppColors.Slate200.copy(alpha = cardAlpha),
                shape = shape
            )
            .padding(horizontal = horizontalPad, vertical = verticalPad)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Column 1: Quotes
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

            VerticalDivider(
                modifier = Modifier.height(dividerHeight),
                color = dividerColor,
                thickness = 1.dp
            )

            // Column 2: Min. Premiums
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

            VerticalDivider(
                modifier = Modifier.height(dividerHeight),
                color = dividerColor,
                thickness = 1.dp
            )

            // Column 3: Max. Earnings
            Column(
                modifier = Modifier.weight(1.25f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(
                            horizontal = lerpDp(8.dp, 6.dp, t),
                            vertical = lerpDp(2.dp, 1.dp, t)
                        ),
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

        // Fades out when the first real plan arrives
        val overlayAlpha by animateFloatAsState(
            targetValue = if (uiState.isQuoteSummaryLoading) 1f else 0f,
            animationSpec = tween(durationMillis = 300),
            label = "morphSummaryLoadingOverlay"
        )
        if (overlayAlpha > 0f) {
            SummaryLoadingOverlay(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .graphicsLayer { alpha = overlayAlpha }
            )
        }
    }
}

/**
 * Remaining summary controls & vehicle/Zextra/Vahan cards rendered inside the scrollable
 * `LazyColumn` body beneath the collapsing stats header.
 */
@Composable
fun QuoteSummaryBodyCard(
    uiState: NewCarUiState,
    onAction: (NewCarAction) -> Unit,
    onNavigateToFilters: (FilterCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color.Black.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.White,
        border = BorderStroke(1.dp, AppColors.Slate200)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Featured Zextra Bundle Switch Card (above VahanDataCard)
            val isZextraSelected = uiState.cpaCoverageOption == CpaCoverageOption.ZEXTRA_SWITCH
            ZextraSwitchBannerCard(
                isSelected = isZextraSelected,
                onToggle = {
                    if (isZextraSelected) {
                        onAction(NewCarAction.OnShowRemoveZextraSheet(true))
                    } else {
                        onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
                    }
                }
            )

            // 2b. Single-line Active CPA Status Card right below Zextra banner (shown when Zextra is OFF)
            AnimatedVisibility(
                visible = !isZextraSelected,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    CpaStatusCard(
                        noticeText = uiState.cpaNoticeText,
                        onEditClick = { onAction(NewCarAction.OnShowRemoveZextraSheet(true)) }
                    )
                }
            }

            // 3. Embedded Blue Vahan Data Child Card
            val isNewCar = uiState.entryMode == CarEntryMode.NEW_CAR
            val regNumber = if (!isNewCar && uiState.registrationNumber.isNotBlank()) {
                uiState.formattedRegistrationNumber
            } else {
                ""
            }

            if (uiState.vahanDescriptionText.isNotBlank() || regNumber.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                VahanDataCard(
                    vahanDescription = uiState.vahanDescriptionText,
                    registrationNumber = regNumber,
                    isNewCar = isNewCar,
                    isZextraTheme = isZextraSelected
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Vehicle Make/Model/Fuel & Variant Data Card (below VahanDataCard)
            val variantText = uiState.quoteVariantDisplayText.ifBlank { uiState.selectedVariant?.label.orEmpty() }
            QuoteVehicleVariantCard(
                make = uiState.make,
                model = uiState.model,
                fuel = uiState.fuel,
                variantText = variantText,
                onEditClick = { onAction(NewCarAction.OnShowVariantSheet(true)) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Dedicated Quote Controls & CPA/Bundle Card
            val additionalCoverCount = run {
                // TP hides the accessories fields, so only liability + passenger covers count
                if (uiState.isTpOnlyFilter) {
                    return@run uiState.appliedQuoteFilter.additionalCoverFilterCount(isCompany = uiState.isCompany)
                }
                // OD Only hides liability + passenger covers, so only accessories count
                if (uiState.isOdOnlyFilter) {
                    return@run uiState.appliedQuoteFilter.accessoriesFilterCount
                }
                val visibleLiabilityIds = if (uiState.isCompany) {
                    uiState.appliedQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                } else {
                    uiState.appliedQuoteFilter.selectedLiabilityCoverIds
                }
                var count = visibleLiabilityIds.size
                val unNamed = uiState.appliedQuoteFilter.selectedUnNamedPassengerCover
                if (!unNamed.isNullOrBlank() && unNamed != "No") {
                    count++
                }
                if (uiState.appliedQuoteFilter.isElectricalActive) {
                    count++
                }
                if (uiState.appliedQuoteFilter.isNonElectricalActive) {
                    count++
                }
                count
            }
            val additionalCoverSummary = if (additionalCoverCount > 0) "$additionalCoverCount Selected" else "Select"

            val addonsSelectedCount = uiState.appliedQuoteFilter.selectedAddOnIds.size
            val addonsSummary = if (addonsSelectedCount > 0) "$addonsSelectedCount Selected" else "Select"

            val isIdvCustomized = uiState.appliedQuoteFilter.isIdvExplicitlyChanged
            val defaultIdvInt = uiState.appliedQuoteFilter.defaultIdv.toInt()
            val carValueLabel = when {
                isIdvCustomized -> "₹${MotorQuote.formatIndianCurrency(uiState.appliedQuoteFilter.selectedIdv.toInt())}"
                defaultIdvInt > 0 -> "Auto · ₹${MotorQuote.formatIndianCurrency(defaultIdvInt)}"
                else -> "Set IDV"
            }

            QuoteControlsCard(
                crnNumber = uiState.crnNumber,
                registrationNumber = uiState.formattedRegistrationNumber,
                isNewCar = isNewCar,
                carValueLabel = carValueLabel,
                addonsCount = addonsSelectedCount,
                addonsValue = addonsSummary,
                additionalCoverValue = additionalCoverSummary,
                isCarValueActive = isIdvCustomized,
                isAddonsActive = addonsSelectedCount > 0,
                isAdditionalCoverActive = additionalCoverCount > 0,
                selectedCpaOption = uiState.cpaCoverageOption,
                onIdvClick = { onNavigateToFilters(FilterCategory.SET_IDV) },
                onIdvInfoClick = {
                    onAction(
                        NewCarAction.OnShowQuoteControlInfo(
                            QuoteControlInfo(
                                message = QuoteControlInfoTexts.CAR_VALUE,
                                title = QuoteControlInfoTexts.CAR_VALUE_TITLE
                            )
                        )
                    )
                },
                onAddonsClick = { onNavigateToFilters(FilterCategory.ADD_ONS) },
                onAddonsInfoClick = {
                    onAction(
                        NewCarAction.OnShowQuoteControlInfo(
                            QuoteControlInfo(
                                message = QuoteControlInfoTexts.ADDONS,
                                title = QuoteControlInfoTexts.ADDONS_TITLE
                            )
                        )
                    )
                },
                onAdditionalCoverClick = { onNavigateToFilters(FilterCategory.ADDITIONAL_COVER) },
                showCarValue = !uiState.isTpOnlyFilter,
                showAddons = !uiState.isTpOnlyFilter
            )
        }
    }
}

@Preview(name = "Quote Summary Card - Complete Flow", showBackground = true)
@Composable
private fun QuoteSummaryCardPreview() {
    QuoteSummaryCard(
        uiState = NewCarUiState(
            make = "Kia",
            model = "Seltos",
            fuel = "Diesel",
            variant = "PLUS 1.5 GTX AT (1493 CC)",
            registrationNumber = "RJ14CV0002",
            vahanData = "KIA INDIA PRIVATE LIMITED, SELTOS D1.5 6AT GTX PLUS, DIESEL",
            crnNumber = "12678184",
            cpaCoverageOption = CpaCoverageOption.ZEXTRA_SWITCH,
            isZextraBundleEnabled = true,
            quotes = com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteDefaults.generateDefaultQuotes()
        ),
        onAction = {},
        onNavigateToFilters = {}
    )
}

@Preview(name = "Pinned Header Transparent (Option 1)", showBackground = true)
@Composable
private fun PinnedHeaderComparisonPreview() {
    val previewState = NewCarUiState(
        quotes = com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteDefaults.generateDefaultQuotes()
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        AppColors.MotorDefaultGradientStart,
                        AppColors.MotorDefaultGradientMid,
                        AppColors.MotorDefaultGradientEnd
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        QuoteCompactStatsPill(uiState = previewState)
    }
}

/** Duration of the count-up when a summary number changes. */
private const val COUNT_UP_MILLIS = 600

/** Spinner laid over the stats while insurers answer and no plan has arrived yet. */
@Composable
private fun SummaryLoadingOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(AppColors.White.copy(alpha = 0.82f))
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

/**
 * Featured Zextra Bundle toggle banner card placed directly below the 3-stat summary row
 * and above [VahanDataCard]. Shifts from the vibrant blue-lavender linear gradient when
 * [isSelected] to a calm neutral card when another CPA option is active.
 */
@Composable
private fun ZextraSwitchBannerCard(
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showInfoPopover by remember { mutableStateOf(false) }
    var infoAnchorCenterXPx by remember { mutableFloatStateOf(-1f) }

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.MotorZextraGradientStart.copy(alpha = 0.28f) else AppColors.Slate200,
        animationSpec = tween(durationMillis = 250),
        label = "zextraBannerBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.White else AppColors.TextPrimary,
        animationSpec = tween(durationMillis = 250),
        label = "zextraBannerText"
    )
    val infoTint by animateColorAsState(
        targetValue = if (isSelected) AppColors.White else AppColors.PrimaryBlue,
        animationSpec = tween(durationMillis = 250),
        label = "zextraBannerInfoTint"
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
                            title = CpaCoverageOption.ZEXTRA_SWITCH.infoTitle,
                            message = CpaCoverageOption.ZEXTRA_SWITCH.infoMessage,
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

        CompactSwitch(
            checked = isSelected,
            onCheckedChange = { onToggle() }
        )
    }
}

/**
 * Single-line card placed directly below [ZextraSwitchBannerCard] when Zextra is OFF,
 * showing the active CPA state (`No CPA` / `Insurer CPA`) and a trailing edit icon to
 * reopen [RemoveZextraBundleBottomSheet].
 */
@Composable
private fun CpaStatusCard(
    noticeText: String,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val detailText = noticeText.removePrefix("CPA:").trim()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 1.5.dp,
                shape = RoundedCornerShape(12.dp),
                spotColor = AppColors.Black.copy(alpha = 0.06f)
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEditClick),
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
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary
                        )
                    ) {
                        append("CPA: ")
                    }
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Normal,
                            color = AppColors.Slate600
                        )
                    ) {
                        append(detailText)
                    }
                },
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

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
