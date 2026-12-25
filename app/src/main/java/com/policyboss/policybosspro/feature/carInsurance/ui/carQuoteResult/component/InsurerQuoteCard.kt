package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteDefaults
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.image.ZextraSwitchLogo
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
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
import com.policyboss.policybosspro.ui.theme.titleMediumBold

@Composable
fun InsurerQuoteCard(
    quote: MotorQuote,
    isZextraBundleEnabled: Boolean,
    isAddOnsExpanded: Boolean = false,
    isCompared: Boolean = false,
    onToggleAddOnsExpanded: () -> Unit = {},
    onToggleAddOn: (String) -> Unit = {},
    /** "+N" chip: add-ons the insurer's plan includes beyond the selected ones. */
    onExtraAddOnsClick: () -> Unit = {},
    onToggleCompare: () -> Unit,
    onBuyNowClick: () -> Unit,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** TP-only: no add-ons. */
    showAddOns: Boolean = false,
    /** TP-only: no car value (IDV). */
    showIdv: Boolean = true,
    /** Selected add-on keys from the filter; when non-empty, shows price or N/A per insurer. */
    selectedFilterAddOnIds: Set<String> = emptySet(),
    /** Whether to show the Additional Cover breakdown (with ₹ price or N/A). */
    showAdditionalCoverBreakdown: Boolean = false,
    /** Selected Additional Cover row keys to display on the card. */
    selectedAdditionalCoverKeys: Set<String> = emptySet(),
    /** True while this card's 1-insurer PDF is being generated for sharing. */
    isSharing: Boolean = false
) {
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
        val hasAddOnData = if (selectedFilterAddOnIds.isNotEmpty()) {
            MotorQuoteFilterData.addOnItems.any { it.id in selectedFilterAddOnIds }
        } else {
            quote.addOns.isNotEmpty()
        }
        val effectiveShowAddOns = showAddOns && hasAddOnData

        if (isZextraBundleEnabled) {
            ZextraInsurerQuoteContent(
                quote = quote,
                isAddOnsExpanded = isAddOnsExpanded,
                isCompared = isCompared,
                showAddOns = effectiveShowAddOns,
                showIdv = showIdv,
                selectedFilterAddOnIds = selectedFilterAddOnIds,
                showAdditionalCoverBreakdown = showAdditionalCoverBreakdown,
                selectedAdditionalCoverKeys = selectedAdditionalCoverKeys,
                isSharing = isSharing,
                onToggleAddOnsExpanded = onToggleAddOnsExpanded,
                onToggleAddOn = onToggleAddOn,
                onExtraAddOnsClick = onExtraAddOnsClick,
                onToggleCompare = onToggleCompare,
                onBuyNowClick = onBuyNowClick,
                onShareClick = onShareClick,
                onPolicyDetailsClick = onPolicyDetailsClick
            )
        } else {
            LegacyInsurerQuoteContent(
                quote = quote,
                isAddOnsExpanded = isAddOnsExpanded,
                isCompared = isCompared,
                showAddOns = effectiveShowAddOns,
                showIdv = showIdv,
                selectedFilterAddOnIds = selectedFilterAddOnIds,
                showAdditionalCoverBreakdown = showAdditionalCoverBreakdown,
                selectedAdditionalCoverKeys = selectedAdditionalCoverKeys,
                isSharing = isSharing,
                onToggleAddOnsExpanded = onToggleAddOnsExpanded,
                onToggleAddOn = onToggleAddOn,
                onExtraAddOnsClick = onExtraAddOnsClick,
                onToggleCompare = onToggleCompare,
                onBuyNowClick = onBuyNowClick,
                onShareClick = onShareClick,
                onPolicyDetailsClick = onPolicyDetailsClick
            )
        }
    }
}

/** Zextra Switch ON layout aligned with the Figma card design. */
@Composable
private fun ZextraInsurerQuoteContent(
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
    onToggleAddOn: (String) -> Unit,
    onExtraAddOnsClick: () -> Unit,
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
            InsurerHeaderSection(
                logoUrl = quote.insurerLogoUrl,
                logoBackupUrl = quote.insurerLogoBackupUrl,
                insurerName = quote.insurerName,
                planName = quote.planName
            )

            QuotePremiumCard(
                quote = quote,
                isZextraBundleEnabled = true
            )

            // No earnings from the quote APIs yet: hide the box instead of showing 0
            if (quote.totalEarnings > 0) QuoteEarningsCard(quote = quote)

            if (showAddOns) {
                QuoteAddOnsCard(
                    quote = quote,
                    selectedFilterAddOnIds = selectedFilterAddOnIds,
                    isAddOnsExpanded = isAddOnsExpanded,
                    onToggleAddOnsExpanded = onToggleAddOnsExpanded,
                    onToggleAddOn = onToggleAddOn,
                    onExtraAddOnsClick = onExtraAddOnsClick
                )
            }

            if (quote.benefits.isNotEmpty()) {
                QuoteBenefitsStrip(benefits = quote.benefits)
            }

            val showZextraCover = quote.zextraSwitchCoverPrice > 0
            if (showIdv || showZextraCover) {
                QuoteIdvAndZextraCard(
                    quote = quote,
                    showIdv = showIdv,
                    showZextraCover = showZextraCover
                )
            }

            if (showAdditionalCoverBreakdown) {
                AdditionalCoverBreakdownSection(
                    additionalCoverPrices = quote.additionalCoverPrices,
                    selectedAdditionalCoverKeys = selectedAdditionalCoverKeys,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            QuoteActionsSection(
                isSharing = isSharing,
                onShareClick = onShareClick,
                onPolicyDetailsClick = onPolicyDetailsClick,
                onBuyNowClick = onBuyNowClick
            )
        }

        CompareFooterStrip(
            isCompared = isCompared,
            onToggleCompare = onToggleCompare
        )
    }
}

/** Legacy Zextra Switch OFF layout preserving the original non-Zextra card hierarchy. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegacyInsurerQuoteContent(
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
    onToggleAddOn: (String) -> Unit,
    onExtraAddOnsClick: () -> Unit,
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
            InsurerHeaderSection(
                logoUrl = quote.insurerLogoUrl,
                logoBackupUrl = quote.insurerLogoBackupUrl,
                insurerName = quote.insurerName,
                planName = quote.planName
            )

            Spacer(modifier = Modifier.height(10.dp))

            QuotePremiumCard(
                quote = quote,
                isZextraBundleEnabled = false
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (showAddOns) {
                QuoteAddOnsCard(
                    quote = quote,
                    selectedFilterAddOnIds = selectedFilterAddOnIds,
                    isAddOnsExpanded = isAddOnsExpanded,
                    onToggleAddOnsExpanded = onToggleAddOnsExpanded,
                    onToggleAddOn = onToggleAddOn,
                    onExtraAddOnsClick = onExtraAddOnsClick
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (quote.benefits.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quote.benefits.forEach { benefit ->
                        BenefitBadgeChip(text = benefit)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showIdv) {
                    LegacyIdvCard(quote = quote)
                }

                if (showAdditionalCoverBreakdown) {
                    AdditionalCoverBreakdownSection(
                        additionalCoverPrices = quote.additionalCoverPrices,
                        selectedAdditionalCoverKeys = selectedAdditionalCoverKeys
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            QuoteActionsSection(
                isSharing = isSharing,
                onShareClick = onShareClick,
                onPolicyDetailsClick = onPolicyDetailsClick,
                onBuyNowClick = onBuyNowClick
            )
        }

        CompareFooterStrip(
            isCompared = isCompared,
            onToggleCompare = onToggleCompare
        )
    }
}

@Composable
private fun LegacyIdvCard(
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
                    text = "Car Value (IDV) :",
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
                    text = "IDV From :",
                    style = MaterialTheme.typography.bodyCompactMedium,
                    color = AppColors.TextSecondary
                )
                Text(
                    text = "₹$minIdvStr To : ₹$maxIdvStr",
                    style = MaterialTheme.typography.bodyCompactSemiBold,
                    color = AppColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun InsurerHeaderSection(
    logoUrl: String?,
    logoBackupUrl: String?,
    insurerName: String,
    planName: String? = null,
    modifier: Modifier = Modifier
) {
    val cleanPlanName = planName?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals(insurerName.trim(), ignoreCase = true)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InsurerLogo(
            logoUrl = logoUrl,
            logoBackupUrl = logoBackupUrl,
            insurerName = insurerName
        )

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

/** Full-width strip at the bottom of the card; tapping anywhere on it toggles compare. */
@Composable
private fun CompareFooterStrip(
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

/** Temporary Zextra reduction shown when API response does not provide a discount value. */
private const val DEFAULT_ZEXTRA_DISPLAY_DISCOUNT = 500

@Composable
private fun QuotePremiumCard(
    quote: MotorQuote,
    isZextraBundleEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val displayPremium = quote.effectivePremium(isZextraBundleEnabled)
    val discountAmount = if (isZextraBundleEnabled) {
        quote.zextraDiscountAmount?.takeIf { it > 0 } ?: DEFAULT_ZEXTRA_DISPLAY_DISCOUNT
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
private fun QuoteEarningsCard(
    quote: MotorQuote,
    modifier: Modifier = Modifier
) {
    val totalEarnings = quote.totalEarnings.coerceAtLeast(0)
    val standardBrokerage = quote.earningsBreakdown.standardBrokerage.coerceAtLeast(0)
    val specialDealTitle = quote.earningsBreakdown.specialDealTitle.ifBlank { "Special Deal By HDFC" }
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

        EarningsBreakdownRow(label = "Standard Brokerage", amount = standardBrokerage)
        EarningsBreakdownRow(label = specialDealTitle, amount = specialDealAmount)
        EarningsBreakdownRow(label = "Extra Sync Earnings", amount = extraSyncEarnings)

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
private fun QuoteAddOnsCard(
    quote: MotorQuote,
    selectedFilterAddOnIds: Set<String>,
    isAddOnsExpanded: Boolean,
    onToggleAddOnsExpanded: () -> Unit,
    onToggleAddOn: (String) -> Unit,
    onExtraAddOnsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Add-ons follow the applied filter only. The insurer's add-on price list
    // (Addon_List / Plan_Addon_Breakup) is not what the agent asked for, so it is never shown alone.
    val selectedFilterAddOns = MotorQuoteFilterData.addOnItems.filter { it.id in selectedFilterAddOnIds }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Add-ons ($displayAddOnCount)",
                    style = MaterialTheme.typography.labelMediumSemiBold,
                    color = AppColors.Slate800
                )
                val extraAddOns = quote.buffetSelection?.extraAddOns.orEmpty()
                if (extraAddOns.isNotEmpty()) {
                    var showExtraAddOnsPopover by remember { mutableStateOf(false) }
                    var anchorCenterXPx by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            anchorCenterXPx = coordinates.boundsInWindow().center.x
                        }
                    ) {
                        ExtraAddOnsChip(
                            count = extraAddOns.size,
                            onClick = {
                                showExtraAddOnsPopover = true
                                onExtraAddOnsClick()
                            }
                        )
                        if (showExtraAddOnsPopover) {
                            ExtraAddOnsPopover(
                                extraAddOns = extraAddOns,
                                anchorCenterXPx = anchorCenterXPx,
                                onDismiss = { showExtraAddOnsPopover = false }
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = isAddOnsExpanded,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f, animationSpec = tween(180)))
                        .togetherWith(
                            fadeOut(tween(140)) + scaleOut(targetScale = 0.8f, animationSpec = tween(140))
                        )
                },
                label = "addOnsToggleIcon"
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
                    AddOnPriceRow(
                        title = item.title,
                        priceText = priceText,
                        isSelected = true,
                        isInteractive = false,
                        onClick = {}
                    )
                }
            }
        }
    }
}

/** "+N": opens the list of extra add-ons. 48dp to touch, without making the header row taller. */
@Composable
private fun ExtraAddOnsChip(count: Int, onClick: () -> Unit) {
    val currentOnClick by rememberUpdatedState(onClick)
    val description = "$count extra add-${if (count == 1) "on" else "ons"} included"
    Box(
        modifier = Modifier
            .height(20.dp)
            .wrapContentHeight(unbounded = true)
            .height(48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { currentOnClick(); true }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+$count",
            style = MaterialTheme.typography.labelMediumBold,
            color = AppColors.PrimaryBlue,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AppColors.BlueTintBackground)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun AddOnItemRow(
    addOn: MotorAddOn,
    onClick: () -> Unit
) {
    AddOnPriceRow(
        title = addOn.name,
        priceText = "₹${MotorQuote.formatIndianCurrency(addOn.price)}",
        isSelected = addOn.isSelected,
        isInteractive = true,
        onClick = onClick
    )
}

@Composable
private fun AddOnPriceRow(
    title: String,
    priceText: String,
    isSelected: Boolean,
    isInteractive: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isInteractive) Modifier.clickable(onClick = onClick) else Modifier),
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
                tint = if (isSelected) AppColors.SuccessGreen else AppColors.Slate300,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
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

@Composable
private fun QuoteBenefitsStrip(
    benefits: List<String>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        benefits.forEach { benefit ->
            BenefitBadgeChip(text = benefit)
        }
    }
}

@Composable
private fun BenefitBadgeChip(text: String) {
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
private fun QuoteIdvAndZextraCard(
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
                        text = "Car Value (IDV)",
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
                            append("IDV From : ")
                        }
                        withStyle(
                            SpanStyle(
                                color = AppColors.Slate700,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append("₹$minIdvStr To : ₹$maxIdvStr")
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
private fun QuoteActionsSection(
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
            arrowBackgroundColor = AppColors.White,
            arrowTint = AppColors.PrimaryBlue,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        )
    }
}

private fun insurerInitials(name: String): String =
    name.split(' ', '-', '_')
        .filter { it.isNotBlank() && it.first().isLetter() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

/**
 * Adaptive borderless insurer logo backed by `Insurer_Logo_Name_Whatsapp`.
 * Uses trimmed aspect-ratio sizing (from square icons up to wide wordmarks) on the card surface,
 * and falls back to an initials pill while loading, in previews, or on load failure.
 */
@Composable
private fun InsurerLogo(
    logoUrl: String?,
    logoBackupUrl: String?,
    insurerName: String,
    modifier: Modifier = Modifier
) {
    val url = logoUrl?.trim()?.replace(" ", "%20")?.takeIf { it.isNotEmpty() }
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    var urlFailed by remember(url) { mutableStateOf(false) }
    var isLoading by remember(url) { mutableStateOf(url != null && !isPreview) }
    val showFallback = url == null || urlFailed || isLoading || isPreview

    Box(
        modifier = modifier
            .height(48.dp)
            .then(
                if (showFallback) {
                    Modifier
                        .width(76.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.Slate50)
                        .border(1.dp, AppColors.Slate200, RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                } else {
                    Modifier
                }
            ),
        contentAlignment = if (showFallback) Alignment.Center else Alignment.CenterStart
    ) {
        if (showFallback) {
            Text(
                text = insurerInitials(insurerName),
                style = MaterialTheme.typography.quoteMetricValue,
                color = AppColors.PrimaryBlue
            )
        }

        if (url != null && !urlFailed && !isPreview) {
            val imageRequest = remember(url, logoBackupUrl, context) {
                buildTrimmedLogoRequest(context, url, logoBackupUrl)
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = insurerName,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                filterQuality = FilterQuality.High,
                onSuccess = { isLoading = false },
                onError = {
                    isLoading = false
                    urlFailed = true
                },
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 56.dp, max = 128.dp)
            )
        }
    }
}

@Composable
private fun AdditionalCoverBreakdownSection(
    additionalCoverPrices: Map<String, Int>,
    selectedAdditionalCoverKeys: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        "owner_driver_pa" to "Mandatory Personal Accident Cover For Owner-Insured:",
        "ll_occupants" to "Legal Liability for Occupant:",
        "ll_employee" to "Employee Legal Liability:",
        "paid_driver_liability" to "Paid Driver Legal Liability:",
        "paid_driver_pa" to "Paid Driver PA Cover:",
        "limited_tp_damage" to "Limited 3rd Party Damage of 6,000:",
        "unnamed_passenger" to "Personal Accident for Occupants:",
        "electrical_accessories" to "Electrical Accessories:",
        "non_electrical_accessories" to "Non-Electrical Accessories:",
        "anti_theft_device" to "Anti Theft Device:",
        "voluntary_excess" to "Voluntary Excess:",
        "garage_benefit" to "Garage Benefit:",
        "pay_as_you_drive" to "Pay As You Drive:"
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
private fun EarningsBreakdownRow(
    label: String,
    amount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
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

@Preview(name = "Insurer Quote Card - Zextra ON", showBackground = true)
@Composable
private fun InsurerQuoteCardPreview() {
    PolicyBossTheme {
        val sampleQuote = MotorQuoteDefaults.generateDefaultQuotes().first()
        InsurerQuoteCard(
            quote = sampleQuote,
            isZextraBundleEnabled = true,
            isAddOnsExpanded = true,
            isCompared = false,
            onToggleAddOnsExpanded = {},
            onToggleAddOn = {},
            onToggleCompare = {},
            onBuyNowClick = {},
            onShareClick = {},
            onPolicyDetailsClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Insurer Quote Card - Legacy Zextra OFF", showBackground = true)
@Composable
private fun InsurerQuoteCardLegacyPreview() {
    PolicyBossTheme {
        val sampleQuote = MotorQuoteDefaults.generateDefaultQuotes().first()
        InsurerQuoteCard(
            quote = sampleQuote,
            isZextraBundleEnabled = false,
            isAddOnsExpanded = true,
            isCompared = true,
            showAddOns = true,
            onToggleAddOnsExpanded = {},
            onToggleAddOn = {},
            onToggleCompare = {},
            onBuyNowClick = {},
            onShareClick = {},
            onPolicyDetailsClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Quote Premium & Earnings Sections", showBackground = true)
@Composable
private fun QuotePremiumAndEarningsPreview() {
    PolicyBossTheme {
        val sampleQuote = MotorQuoteDefaults.generateDefaultQuotes().first()
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuotePremiumCard(quote = sampleQuote, isZextraBundleEnabled = true)
            QuoteEarningsCard(quote = sampleQuote)
            QuoteIdvAndZextraCard(quote = sampleQuote, showIdv = true, showZextraCover = true)
        }
    }
}
