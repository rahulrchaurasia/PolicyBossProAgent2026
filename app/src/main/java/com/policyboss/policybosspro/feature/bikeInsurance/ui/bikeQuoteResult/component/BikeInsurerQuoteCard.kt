package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.zextraThemedGradientBackground
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.image.ZextraSwitchLogo
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyCompactMedium
import com.policyboss.policybosspro.ui.theme.bodyCompactSemiBold
import com.policyboss.policybosspro.ui.theme.bodyMediumBold
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold
import com.policyboss.policybosspro.ui.theme.insurerPlanSubtitle
import com.policyboss.policybosspro.ui.theme.insurerTitle
import com.policyboss.policybosspro.ui.theme.labelMediumBold
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.quoteMetricValue
import com.policyboss.policybosspro.ui.theme.quotePremiumValue

private const val DEFAULT_BIKE_ZEXTRA_DISPLAY_DISCOUNT = 500

@Composable
fun BikeInsurerQuoteCard(
    quote: BikeQuote,
    uiState: BikeUiState,
    isCompared: Boolean,
    isAddOnsExpanded: Boolean,
    isSharing: Boolean,
    onToggleAddOnsExpanded: () -> Unit,
    onToggleCompare: () -> Unit,
    onBuyNowClick: () -> Unit,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isZextraSwitch = uiState.cpaOption == BikeCpaOption.ZEXTRA_SWITCH
    val selectedCoverKeys = buildBikeCoverKeys(uiState)

    if (quote.isZextraPlusQuote && !quote.plusInsurerName.isNullOrBlank()) {
        BikeZextraPlusQuoteCard(
            quote = quote,
            showIdv = !uiState.isTpOnlyFilter,
            showAddOns = !uiState.isTpOnlyFilter,
            selectedFilterAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds,
            isCompared = isCompared,
            isSharing = isSharing,
            onToggleCompare = onToggleCompare,
            onBuyNowClick = onBuyNowClick,
            onShareClick = onShareClick,
            onPolicyDetailsClick = onPolicyDetailsClick,
            modifier = modifier
        )
    } else {
        val adaptedQuote = adaptBikeQuoteForCard(quote, isZextraSwitch)
        val hasAddOnData = if (uiState.appliedQuoteFilter.selectedAddOnIds.isNotEmpty()) {
            BikeQuoteFilterData.addOnItems.any { it.id in uiState.appliedQuoteFilter.selectedAddOnIds }
        } else {
            quote.addOns.isNotEmpty()
        }
        val effectiveShowAddOns = !uiState.isTpOnlyFilter && hasAddOnData

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 3.dp,
                    shape = RoundedCornerShape(16.dp),
                    spotColor = AppColors.Black.copy(alpha = 0.06f)
                ),
            shape = RoundedCornerShape(16.dp),
            color = AppColors.White,
            border = BorderStroke(1.dp, AppColors.Slate200)
        ) {
            if (isZextraSwitch) {
                BikeZextraInsurerQuoteContent(
                    quote = adaptedQuote,
                    isAddOnsExpanded = isAddOnsExpanded,
                    isCompared = isCompared,
                    showAddOns = effectiveShowAddOns,
                    showIdv = !uiState.isTpOnlyFilter,
                    selectedFilterAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds,
                    showAdditionalCoverBreakdown = selectedCoverKeys.isNotEmpty(),
                    selectedAdditionalCoverKeys = selectedCoverKeys,
                    isSharing = isSharing,
                    onToggleAddOnsExpanded = onToggleAddOnsExpanded,
                    onToggleCompare = onToggleCompare,
                    onBuyNowClick = onBuyNowClick,
                    onShareClick = onShareClick,
                    onPolicyDetailsClick = onPolicyDetailsClick
                )
            } else {
                BikeLegacyInsurerQuoteContent(
                    quote = adaptedQuote,
                    isAddOnsExpanded = isAddOnsExpanded,
                    isCompared = isCompared,
                    showAddOns = effectiveShowAddOns,
                    showIdv = !uiState.isTpOnlyFilter,
                    selectedFilterAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds,
                    showAdditionalCoverBreakdown = selectedCoverKeys.isNotEmpty(),
                    selectedAdditionalCoverKeys = selectedCoverKeys,
                    isSharing = isSharing,
                    onToggleAddOnsExpanded = onToggleAddOnsExpanded,
                    onToggleCompare = onToggleCompare,
                    onBuyNowClick = onBuyNowClick,
                    onShareClick = onShareClick,
                    onPolicyDetailsClick = onPolicyDetailsClick
                )
            }
        }
    }
}

private fun adaptBikeQuoteForCard(
    quote: BikeQuote,
    isZextraSwitch: Boolean
): MotorQuote {
    val base = quote.toMotorQuote(isZextraSwitchEnabled = isZextraSwitch)
    val mappedCoverPrices = buildMap {
        putAll(base.additionalCoverPrices)
        quote.additionalCoverPrices["occupant_pa"]?.let { put("unnamed_passenger", it) }
        quote.additionalCoverPrices[BikeQuoteFilterData.COVER_OCCUPANTS_LL]?.let { put("paid_driver_liability", it) }
    }
    return base.copy(additionalCoverPrices = mappedCoverPrices)
}

private fun buildBikeCoverKeys(uiState: BikeUiState): Set<String> = buildSet {
    val filter = uiState.appliedQuoteFilter
    if (!uiState.isCompany && (filter.isOwnerDriverPaSelected || uiState.cpaOption == BikeCpaOption.INSURER_CPA)) {
        add("owner_driver_pa")
    }
    if (filter.isOccupantsLlSelected) add("paid_driver_liability")
    if (filter.selectedOccupantPaCover != "No") add("unnamed_passenger")
    if (filter.isElectricalActive) add("electrical_accessories")
    if (filter.isNonElectricalActive) add("non_electrical_accessories")
    if (!uiState.isTpOnlyFilter && filter.antiTheftDevice) add("anti_theft")
}

@Composable
private fun BikeZextraInsurerQuoteContent(
    quote: MotorQuote,
    isAddOnsExpanded: Boolean,
    isCompared: Boolean,
    showAddOns: Boolean,
    showIdv: Boolean,
    selectedFilterAddOnIds: Set<String>,
    showAdditionalCoverBreakdown: Boolean,
    selectedAdditionalCoverKeys: Set<String>,
    isSharing: Boolean,
    onToggleAddOnsExpanded: () -> Unit,
    onToggleCompare: () -> Unit,
    onBuyNowClick: () -> Unit,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BikeInsurerHeaderSection(
                logoUrl = quote.insurerLogoUrl,
                logoBackupUrl = quote.insurerLogoBackupUrl,
                insurerName = quote.insurerName,
                planName = quote.planName
            )

            BikeQuotePremiumCard(
                quote = quote,
                isZextraBundleEnabled = true
            )

            // No earnings from the quote APIs yet: hide the box instead of showing 0
            if (quote.totalEarnings > 0) BikeQuoteEarningsCard(quote = quote)

            if (showAddOns) {
                BikeQuoteAddOnsCard(
                    quote = quote,
                    selectedFilterAddOnIds = selectedFilterAddOnIds,
                    isAddOnsExpanded = isAddOnsExpanded,
                    onToggleAddOnsExpanded = onToggleAddOnsExpanded
                )
            }

            if (quote.benefits.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quote.benefits.forEach { benefit -> BikeBenefitBadgeChip(text = benefit) }
                }
            }

            val showZextraCover = quote.zextraSwitchCoverPrice > 0
            if (showIdv || showZextraCover) {
                BikeQuoteIdvAndZextraCard(
                    quote = quote,
                    showIdv = showIdv,
                    showZextraCover = showZextraCover
                )
            }

            if (showAdditionalCoverBreakdown) {
                BikeAdditionalCoverBreakdownSection(
                    additionalCoverPrices = quote.additionalCoverPrices,
                    selectedAdditionalCoverKeys = selectedAdditionalCoverKeys,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            BikeQuoteActionsSection(
                isSharing = isSharing,
                onShareClick = onShareClick,
                onPolicyDetailsClick = onPolicyDetailsClick,
                onBuyNowClick = onBuyNowClick
            )
        }

        BikeCompareFooterStrip(
            isCompared = isCompared,
            onToggleCompare = onToggleCompare
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BikeLegacyInsurerQuoteContent(
    quote: MotorQuote,
    isAddOnsExpanded: Boolean,
    isCompared: Boolean,
    showAddOns: Boolean,
    showIdv: Boolean,
    selectedFilterAddOnIds: Set<String>,
    showAdditionalCoverBreakdown: Boolean,
    selectedAdditionalCoverKeys: Set<String>,
    isSharing: Boolean,
    onToggleAddOnsExpanded: () -> Unit,
    onToggleCompare: () -> Unit,
    onBuyNowClick: () -> Unit,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            BikeInsurerHeaderSection(
                logoUrl = quote.insurerLogoUrl,
                logoBackupUrl = quote.insurerLogoBackupUrl,
                insurerName = quote.insurerName,
                planName = quote.planName
            )

            Spacer(modifier = Modifier.height(10.dp))

            BikeQuotePremiumCard(
                quote = quote,
                isZextraBundleEnabled = false
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (showAddOns) {
                BikeQuoteAddOnsCard(
                    quote = quote,
                    selectedFilterAddOnIds = selectedFilterAddOnIds,
                    isAddOnsExpanded = isAddOnsExpanded,
                    onToggleAddOnsExpanded = onToggleAddOnsExpanded
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (quote.benefits.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quote.benefits.forEach { benefit -> BikeBenefitBadgeChip(text = benefit) }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showIdv) {
                    BikeLegacyIdvCard(quote = quote)
                }

                if (showAdditionalCoverBreakdown) {
                    BikeAdditionalCoverBreakdownSection(
                        additionalCoverPrices = quote.additionalCoverPrices,
                        selectedAdditionalCoverKeys = selectedAdditionalCoverKeys
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            BikeQuoteActionsSection(
                isSharing = isSharing,
                onShareClick = onShareClick,
                onPolicyDetailsClick = onPolicyDetailsClick,
                onBuyNowClick = onBuyNowClick
            )
        }

        BikeCompareFooterStrip(
            isCompared = isCompared,
            onToggleCompare = onToggleCompare
        )
    }
}

@Composable
private fun BikeLegacyIdvCard(
    quote: MotorQuote,
    modifier: Modifier = Modifier
) {
    val minIdvStr = MotorQuote.formatIndianCurrency(quote.minIdv)
    val maxIdvStr = MotorQuote.formatIndianCurrency(quote.maxIdv)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.ProfileCardBackground)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bike Value (IDV) :",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary
                )
                Text(
                    text = "₹${MotorQuote.formatIndianCurrency(quote.idvValue)}",
                    style = MaterialTheme.typography.quoteMetricValue,
                    color = AppColors.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "IDV Range :",
                    style = MaterialTheme.typography.bodyCompactMedium,
                    color = AppColors.TextSecondary
                )
                Text(
                    text = "₹$minIdvStr to ₹$maxIdvStr",
                    style = MaterialTheme.typography.bodyCompactSemiBold,
                    color = AppColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun BikeInsurerHeaderSection(
    logoUrl: String?,
    logoBackupUrl: String?,
    insurerName: String,
    planName: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanPlanName = planName?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals(insurerName.trim(), ignoreCase = true)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AppColors.White)
                .border(1.dp, AppColors.Slate200, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = buildTrimmedLogoRequest(
                    context = context,
                    url = logoUrl ?: logoBackupUrl.orEmpty(),
                    backupUrl = logoBackupUrl
                ),
                contentDescription = insurerName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = insurerName,
                style = MaterialTheme.typography.insurerTitle,
                color = AppColors.Slate800,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (cleanPlanName != null) {
                Text(
                    text = cleanPlanName,
                    style = MaterialTheme.typography.insurerPlanSubtitle,
                    color = AppColors.Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BikeQuotePremiumCard(
    quote: MotorQuote,
    isZextraBundleEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val displayPremium = quote.effectivePremium(isZextraBundleEnabled)
    val discountAmount = if (isZextraBundleEnabled) {
        quote.zextraDiscountAmount?.takeIf { it > 0 } ?: DEFAULT_BIKE_ZEXTRA_DISPLAY_DISCOUNT
    } else {
        null
    }
    val strikeThroughPremium = if (isZextraBundleEnabled && discountAmount != null) {
        quote.originalPremium?.takeIf { it > displayPremium }
            ?: (displayPremium + discountAmount)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.QuoteSubCardBackground)
            .border(1.dp, AppColors.ProfileCardBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Premium",
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = AppColors.Black
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (strikeThroughPremium != null) {
                    Text(
                        text = "₹${MotorQuote.formatIndianCurrency(strikeThroughPremium)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = AppColors.Slate400
                    )
                }

                Text(
                    text = "₹${MotorQuote.formatIndianCurrency(displayPremium)}",
                    style = MaterialTheme.typography.quotePremiumValue,
                    color = AppColors.TextPrimary
                )
            }
        }

        if (isZextraBundleEnabled && discountAmount != null && discountAmount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.QuoteZextraDiscountPillBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reduced by ₹${MotorQuote.formatIndianCurrency(discountAmount)} with Zextra ↓",
                    style = MaterialTheme.typography.bodyCompactSemiBold,
                    color = AppColors.QuoteZextraDiscountPillText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BikeQuoteEarningsCard(
    quote: MotorQuote,
    modifier: Modifier = Modifier
) {
    val totalEarnings = quote.totalEarnings.coerceAtLeast(0)
    val standardBrokerage = quote.earningsBreakdown.standardBrokerage.coerceAtLeast(0)
    val specialDealTitle = quote.earningsBreakdown.specialDealTitle.ifBlank { "Special Deal" }
    val specialDealAmount = quote.earningsBreakdown.specialDealAmount.coerceAtLeast(0)
    val extraSyncEarnings = quote.earningsBreakdown.extraSyncEarnings.coerceAtLeast(0)
    val extraZextraEarnings = quote.earningsBreakdown.extraZextraEarnings.coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.QuoteSubCardBackground)
            .border(1.dp, AppColors.ProfileCardBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Total earnings",
                style = MaterialTheme.typography.bodyMediumBold,
                color = AppColors.Slate900
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AppColors.WarningContainerLight)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.img_gold_coin),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = MotorQuote.formatIndianCurrency(totalEarnings),
                    style = MaterialTheme.typography.labelMediumBold,
                    color = AppColors.Slate900
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        BikeEarningsBreakdownRow(label = "Standard Brokerage", amount = standardBrokerage)
        BikeEarningsBreakdownRow(label = specialDealTitle, amount = specialDealAmount)
        BikeEarningsBreakdownRow(label = "Extra Sync Earnings", amount = extraSyncEarnings)

        Spacer(modifier = Modifier.height(10.dp))

        var earningsLabelSize by remember(extraZextraEarnings) { mutableStateOf(12.sp) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .zextraThemedGradientBackground(
                    isZextraTheme = true,
                    defaultStart = AppColors.MotorZextraGradientStart,
                    defaultEnd = AppColors.MotorZextraGradientEnd,
                    endYFraction = 0.35f
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ZextraSwitchLogo(height = 19.dp)

            Text(
                text = "Extra Zextra Earnings",
                style = MaterialTheme.typography.bodyCompactSemiBold.copy(
                    fontSize = earningsLabelSize
                ),
                color = AppColors.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (result.didOverflowWidth && earningsLabelSize.value > 9f) {
                        earningsLabelSize = (earningsLabelSize.value - 0.5f).sp
                    }
                },
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "₹${MotorQuote.formatIndianCurrency(extraZextraEarnings)} ↑",
                style = MaterialTheme.typography.labelMediumBold.copy(fontSize = 11.sp),
                color = AppColors.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun BikeEarningsBreakdownRow(
    label: String,
    amount: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyCompactMedium,
            color = AppColors.Slate600
        )
        Text(
            text = "₹${MotorQuote.formatIndianCurrency(amount)}",
            style = MaterialTheme.typography.bodyCompactSemiBold,
            color = AppColors.Slate800
        )
    }
}

@Composable
private fun BikeQuoteAddOnsCard(
    quote: MotorQuote,
    selectedFilterAddOnIds: Set<String>,
    isAddOnsExpanded: Boolean,
    onToggleAddOnsExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Exact 7 Bike add-ons in PolicyBoss Two-Wheeler web order
    val selectedFilterAddOns = BikeQuoteFilterData.addOnItems.filter { it.id in selectedFilterAddOnIds }
    val displayAddOnCount = selectedFilterAddOns.size
    if (displayAddOnCount == 0) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.White)
            .border(1.dp, AppColors.Slate200, RoundedCornerShape(12.dp))
            .clickable { onToggleAddOnsExpanded() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Add-ons ($displayAddOnCount)",
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = AppColors.Slate800
            )

            AnimatedContent(
                targetState = isAddOnsExpanded,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f, animationSpec = tween(180)))
                        .togetherWith(
                            fadeOut(tween(140)) + scaleOut(targetScale = 0.8f, animationSpec = tween(140))
                        )
                },
                label = "bikeAddOnsToggleIcon"
            ) { expanded ->
                Icon(
                    painter = painterResource(if (expanded) R.drawable.ic_minus_fill else R.drawable.ic_plus_fill),
                    contentDescription = if (expanded) "Collapse Add-ons" else "Expand Add-ons",
                    tint = AppColors.Slate700,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isAddOnsExpanded,
            enter = fadeIn(tween(220)) + expandVertically(
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(tween(180)) + shrinkVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectedFilterAddOns.forEach { item ->
                    val price = quote.addonPrices[item.id]
                    val priceText = if (price != null && price > 0) {
                        "₹${MotorQuote.formatIndianCurrency(price)}"
                    } else {
                        "N/A"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check_circle),
                                contentDescription = "Selected",
                                tint = AppColors.SuccessGreen,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyCompactMedium,
                                color = AppColors.Slate700
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = priceText,
                            style = MaterialTheme.typography.bodyCompactSemiBold,
                            color = if (priceText == "N/A") AppColors.Slate500 else AppColors.Slate900
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BikeBenefitBadgeChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(AppColors.GreenBadgeBg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyCompactMedium.copy(fontSize = 12.sp),
            color = AppColors.GreenBadgeText,
            maxLines = 1
        )
    }
}

@Composable
private fun BikeQuoteIdvAndZextraCard(
    quote: MotorQuote,
    showIdv: Boolean,
    showZextraCover: Boolean,
    modifier: Modifier = Modifier
) {
    val minIdvStr = MotorQuote.formatIndianCurrency(quote.minIdv)
    val maxIdvStr = MotorQuote.formatIndianCurrency(quote.maxIdv)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.Slate50)
            .border(1.dp, AppColors.Slate100, RoundedCornerShape(12.dp))
    ) {
        if (showIdv) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Bike Value (IDV) :",
                        style = MaterialTheme.typography.bodyCompactMedium.copy(fontSize = 11.5.sp),
                        color = AppColors.Slate600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹${MotorQuote.formatIndianCurrency(quote.idvValue)}",
                        style = MaterialTheme.typography.quoteMetricValue,
                        color = AppColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }

                AnimatedVisibility(
                    visible = showZextraCover,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 6.dp),
                        thickness = 1.dp,
                        color = AppColors.Slate200
                    )
                }

                AnimatedVisibility(
                    visible = showZextraCover,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally(),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Zextra Switch Cover",
                            style = MaterialTheme.typography.bodyCompactMedium.copy(fontSize = 11.5.sp),
                            color = AppColors.Slate600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${MotorQuote.formatIndianCurrency(quote.zextraSwitchCoverPrice)}",
                            style = MaterialTheme.typography.quoteMetricValue,
                            color = AppColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = AppColors.Slate200.copy(alpha = 0.7f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Slate100.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = AppColors.Slate500,
                                fontWeight = FontWeight.Normal
                            )
                        ) {
                            append("IDV Range: ")
                        }
                        withStyle(
                            SpanStyle(
                                color = AppColors.Slate700,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append("₹$minIdvStr to ₹$maxIdvStr")
                        }
                    },
                    style = MaterialTheme.typography.bodyCompactMedium.copy(fontSize = 12.sp),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        } else if (showZextraCover) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Zextra Switch Cover",
                    style = MaterialTheme.typography.bodyCompactMedium,
                    color = AppColors.Slate600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "₹${MotorQuote.formatIndianCurrency(quote.zextraSwitchCoverPrice)}",
                    style = MaterialTheme.typography.quoteMetricValue,
                    color = AppColors.TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BikeAdditionalCoverBreakdownSection(
    additionalCoverPrices: Map<String, Int>,
    selectedAdditionalCoverKeys: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        "owner_driver_pa" to "Mandatory Personal Accident Cover For Owner-Insured:",
        "paid_driver_liability" to "Legal Liability for Occupant:",
        "unnamed_passenger" to "PA Cover for Occupants:",
        "electrical_accessories" to "Electrical Accessories:",
        "non_electrical_accessories" to "Non-Electrical Accessories:",
        "anti_theft" to "Anti Theft Device:"
    )
    val visibleRows = if (selectedAdditionalCoverKeys.isEmpty()) {
        rows
    } else {
        rows.filter { (key, _) -> key in selectedAdditionalCoverKeys }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        visibleRows.forEach { (key, label) ->
            val price = additionalCoverPrices[key]
            val valueText = if (price != null && price > 0) {
                "₹${MotorQuote.formatIndianCurrency(price)}"
            } else {
                "N/A"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyCompactMedium,
                    color = AppColors.Slate500,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyCompactSemiBold,
                    color = if (valueText == "N/A") AppColors.Slate700 else AppColors.Slate900
                )
            }
        }
    }
}

@Composable
private fun BikeQuoteActionsSection(
    isSharing: Boolean = false,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit,
    onBuyNowClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onShareClick,
                enabled = !isSharing,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, AppColors.Slate300),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.PrimaryBlue
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.bodyCompactSemiBold,
                        color = AppColors.Slate700
                    )
                    if (!isSharing) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share",
                            tint = AppColors.Slate700,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onPolicyDetailsClick,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, AppColors.Slate300),
                modifier = Modifier
                    .weight(1.3f)
                    .height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Policy Details",
                        style = MaterialTheme.typography.bodyCompactSemiBold,
                        color = AppColors.Slate700,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = AppColors.Slate700,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        PrimaryCTAButton(
            text = "Buy Now",
            onClick = onBuyNowClick,
            containerColor = AppColors.PrimaryBlue,
            contentColor = AppColors.White,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun BikeCompareFooterStrip(
    isCompared: Boolean,
    onToggleCompare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.Slate100)
            .toggleable(
                value = isCompared,
                role = Role.Checkbox,
                onValueChange = { onToggleCompare() }
            )
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isCompared,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = AppColors.PrimaryBlue,
                uncheckedColor = AppColors.Slate400,
                checkmarkColor = AppColors.White
            )
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Compare",
            style = MaterialTheme.typography.bodyMediumSemiBold.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp
            ),
            color = AppColors.TextPrimary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BikeZextraPlusQuoteCard(
    quote: BikeQuote,
    showIdv: Boolean,
    showAddOns: Boolean,
    selectedFilterAddOnIds: Set<String>,
    isCompared: Boolean,
    isSharing: Boolean,
    onToggleCompare: () -> Unit,
    onBuyNowClick: () -> Unit,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalEarnings = quote.effectiveEarnings(isZextraEnabled = true)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 3.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = AppColors.Black.copy(alpha = 0.06f)
            ),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.White,
        border = BorderStroke(1.dp, AppColors.MotorZextraGradientStart.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, AppColors.Slate200, RoundedCornerShape(8.dp))
                                .background(AppColors.White)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = buildTrimmedLogoRequest(
                                    context = context,
                                    url = quote.insurerLogoUrl ?: quote.insurerLogoBackupUrl.orEmpty(),
                                    backupUrl = quote.insurerLogoBackupUrl
                                ),
                                contentDescription = quote.insurerName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Text(
                            text = "+",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Slate500
                        )

                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, AppColors.Slate200, RoundedCornerShape(8.dp))
                                .background(AppColors.White)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = buildTrimmedLogoRequest(
                                    context = context,
                                    url = quote.plusInsurerLogoUrl ?: quote.plusInsurerLogoBackupUrl.orEmpty(),
                                    backupUrl = quote.plusInsurerLogoBackupUrl
                                ),
                                contentDescription = quote.plusInsurerName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AppColors.PrimaryBlue.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = "Zextra Plus",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${quote.insurerName} + ${quote.plusInsurerName.orEmpty()}",
                        style = MaterialTheme.typography.insurerTitle,
                        color = AppColors.Slate800,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "OD (${quote.insurerName}) + TP (${quote.plusInsurerName.orEmpty()})",
                        style = MaterialTheme.typography.insurerPlanSubtitle,
                        color = AppColors.Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.Slate50,
                    border = BorderStroke(1.dp, AppColors.Slate200)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "₹${MotorQuote.formatIndianCurrency(quote.netPremium)}",
                                style = MaterialTheme.typography.quotePremiumValue,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "Excl. GST",
                                style = MaterialTheme.typography.bodyCompactMedium,
                                color = AppColors.Slate500
                            )
                        }

                        if (totalEarnings > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFFEF3C7))
                                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_gold_coin),
                                    contentDescription = "Earnings",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Earn ₹${MotorQuote.formatIndianCurrency(totalEarnings)}",
                                    style = MaterialTheme.typography.bodyCompactSemiBold,
                                    color = AppColors.Slate900
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showIdv) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = AppColors.Slate50,
                            border = BorderStroke(1.dp, AppColors.Slate200)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = "Bike Value (IDV) :",
                                    style = MaterialTheme.typography.bodyCompactMedium,
                                    color = AppColors.Slate500
                                )
                                Text(
                                    text = "₹${quote.idvFormatted}",
                                    style = MaterialTheme.typography.quoteMetricValue,
                                    color = AppColors.TextPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .zextraThemedGradientBackground(
                                isZextraTheme = true,
                                defaultStart = AppColors.Slate100,
                                defaultEnd = AppColors.Slate100
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        ZextraSwitchLogo(height = 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Included",
                            style = MaterialTheme.typography.bodyCompactSemiBold,
                            color = Color.White
                        )
                    }
                }

                if (showAddOns && selectedFilterAddOnIds.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BikeQuoteFilterData.addOnItems
                            .filter { it.id in selectedFilterAddOnIds }
                            .forEach { addOn ->
                                val price = quote.addonPrices[addOn.id] ?: 0
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AppColors.Slate50,
                                    border = BorderStroke(1.dp, AppColors.Slate200)
                                ) {
                                    Text(
                                        text = if (price > 0) {
                                            "${addOn.title}: ₹${MotorQuote.formatIndianCurrency(price)}"
                                        } else {
                                            "${addOn.title}: N/A"
                                        },
                                        style = MaterialTheme.typography.bodyCompactMedium,
                                        color = AppColors.Slate700,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                    }
                }

                HorizontalDivider(color = AppColors.Slate100)

                BikeQuoteActionsSection(
                    isSharing = isSharing,
                    onShareClick = onShareClick,
                    onPolicyDetailsClick = onPolicyDetailsClick,
                    onBuyNowClick = onBuyNowClick
                )
            }

            BikeCompareFooterStrip(
                isCompared = isCompared,
                onToggleCompare = onToggleCompare
            )
        }
    }
}
