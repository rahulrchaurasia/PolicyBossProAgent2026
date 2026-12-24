package com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteResult.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCpaOption
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterData
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyCompactMedium
import com.policyboss.policybosspro.ui.theme.bodyCompactSemiBold
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold
import com.policyboss.policybosspro.ui.theme.insurerPlanSubtitle
import com.policyboss.policybosspro.ui.theme.insurerTitle
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.quoteMetricValue
import com.policyboss.policybosspro.ui.theme.quotePremiumValue

/**
 * 1:1 visual mirror of `BikeInsurerQuoteCard.kt` (Legacy style — no Zextra ribbon/earnings on CV),
 * adapted for Commercial Vehicle (`CV Value (IDV)`, `IDV From ... To ...`, collapsible 7 CV add-ons,
 * `Mandatory Personal Accident Cover For Owner-Insured`, and CV Additional Covers).
 */
@Composable
fun CvInsurerQuoteCard(
    quote: CvQuote,
    uiState: CvUiState,
    isCompared: Boolean,
    isAddOnsExpanded: Boolean,
    selectedFilterAddOnIds: Set<String>,
    onToggleAddOnsExpanded: () -> Unit,
    onToggleCompare: () -> Unit,
    onBuyNowClick: () -> Unit,
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedCoverKeys = buildCvCoverKeys(uiState)
    val showIdv = !uiState.isTpOnlyFilter
    val showAddOns = !uiState.isTpOnlyFilter && selectedFilterAddOnIds.isNotEmpty()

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
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                CvInsurerHeaderSection(
                    logoUrl = quote.insurerLogoUrl,
                    logoBackupUrl = quote.insurerLogoBackupUrl,
                    insurerName = quote.insurerName,
                    planName = quote.planName
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Premium Sub-card (`₹45,878 Ex. GST`)
                CvQuotePremiumCard(quote = quote)

                Spacer(modifier = Modifier.height(10.dp))

                // Collapsible Add-ons
                if (showAddOns) {
                    CvQuoteAddOnsCard(
                        quote = quote,
                        selectedFilterAddOnIds = selectedFilterAddOnIds,
                        isAddOnsExpanded = isAddOnsExpanded,
                        onToggleAddOnsExpanded = onToggleAddOnsExpanded
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // CV Value (IDV) & IDV Range
                if (showIdv) {
                    CvIdvCard(quote = quote)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Selected Additional Cover Rows
                if (selectedCoverKeys.isNotEmpty()) {
                    CvAdditionalCoverBreakdownSection(
                        additionalCoverPrices = quote.additionalCoverPrices,
                        selectedKeys = selectedCoverKeys
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                CvQuoteActionsSection(
                    onShareClick = onShareClick,
                    onPolicyDetailsClick = onPolicyDetailsClick,
                    onBuyNowClick = onBuyNowClick
                )
            }

            CvCompareFooterStrip(
                isCompared = isCompared,
                onToggleCompare = onToggleCompare
            )
        }
    }
}

private fun buildCvCoverKeys(uiState: CvUiState): Set<String> = buildSet {
    val f = uiState.appliedQuoteFilter
    if (!uiState.isCompany && (f.isOwnerDriverPaSelected || uiState.selectedCpaOption == CvCpaOption.INSURER_CPA)) {
        add(CvQuoteFilterData.COVER_OWNER_DRIVER_PA)
    }
    if (f.isPaidDriverLlSelected) add(CvQuoteFilterData.COVER_PAID_DRIVER_LL)
    if (f.isPaidDriverPaSelected) add(CvQuoteFilterData.COVER_PAID_DRIVER_PA)
    if (f.isTppdSelected) add(CvQuoteFilterData.COVER_LIMITED_TP_DAMAGE)
    if (f.isMudguardSelected) add(CvQuoteFilterData.COVER_MUDGUARD)
    if (f.cleanerLl) add("cleaner_ll")
    if (f.coolieLl) add("coolie_ll")
    if (f.conductorLl) add("conductor_ll")
    if (f.empPa) add("emp_pa")
    if (f.imt23) add("imt23")
    if (f.selectedUnnamedPassengerPa != "No") add("unnamed_passenger")
    if (f.antiTheftDevice) add("anti_theft")
    if (f.ownPremises) add("own_premises")
    if (f.otherUse) add("other_use")
}

@Composable
private fun CvInsurerHeaderSection(
    logoUrl: String?,
    logoBackupUrl: String?,
    insurerName: String,
    planName: String?
) {
    val context = LocalContext.current
    val cleanPlanName = planName?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals(insurerName.trim(), ignoreCase = true)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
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
private fun CvQuotePremiumCard(quote: CvQuote) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.QuoteSubCardBackground)
            .border(1.dp, AppColors.ProfileCardBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "₹${MotorQuote.formatIndianCurrency(quote.netPremium)}",
                style = MaterialTheme.typography.quotePremiumValue,
                color = AppColors.TextPrimary
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AppColors.White,
                border = BorderStroke(1.dp, AppColors.Slate200)
            ) {
                Text(
                    text = "Ex. GST",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.Slate600,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun CvQuoteAddOnsCard(
    quote: CvQuote,
    selectedFilterAddOnIds: Set<String>,
    isAddOnsExpanded: Boolean,
    onToggleAddOnsExpanded: () -> Unit
) {
    val selectedFilterAddOns = CvQuoteFilterData.addOnItems.filter { it.id in selectedFilterAddOnIds }
    if (selectedFilterAddOns.isEmpty()) return

    Column(
        modifier = Modifier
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
                text = "Add-ons (${selectedFilterAddOns.size})",
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = AppColors.Slate800
            )
            AnimatedContent(
                targetState = isAddOnsExpanded,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f, animationSpec = tween(180)))
                        .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.8f, animationSpec = tween(140)))
                },
                label = "cvAddOnsToggleIcon"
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
            enter = fadeIn(tween(220)) + expandVertically(tween(250, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(220, easing = FastOutSlowInEasing))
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
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check_circle),
                                contentDescription = "Selected",
                                tint = if (priceText == "N/A") AppColors.Slate400 else AppColors.SuccessGreen,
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
private fun CvIdvCard(quote: CvQuote) {
    val minIdvStr = MotorQuote.formatIndianCurrency(quote.minIdv)
    val maxIdvStr = MotorQuote.formatIndianCurrency(quote.maxIdv)

    Box(
        modifier = Modifier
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
                    text = "CV Value (IDV) :",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextSecondary
                )
                Text(
                    text = "₹${MotorQuote.formatIndianCurrency(quote.idvValue)}",
                    style = MaterialTheme.typography.quoteMetricValue,
                    color = AppColors.TextPrimary
                )
            }
            if (quote.minIdv > 0 && quote.maxIdv > 0) {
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
                        text = "₹$minIdvStr To ₹$maxIdvStr",
                        style = MaterialTheme.typography.bodyCompactSemiBold,
                        color = AppColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CvAdditionalCoverBreakdownSection(
    additionalCoverPrices: Map<String, Int>,
    selectedKeys: Set<String>
) {
    val allRows = listOf(
        CvQuoteFilterData.COVER_OWNER_DRIVER_PA to "Mandatory Personal Accident Cover For Owner-Insured:",
        CvQuoteFilterData.COVER_PAID_DRIVER_LL to "Paid Driver Legal Liability:",
        CvQuoteFilterData.COVER_PAID_DRIVER_PA to "Paid Driver PA Cover:",
        CvQuoteFilterData.COVER_LIMITED_TP_DAMAGE to "Limited 3rd Party Damage of 6,000:",
        CvQuoteFilterData.COVER_MUDGUARD to "Mudguard:",
        "cleaner_ll" to "Legal Liability to Paid Cleaner:",
        "coolie_ll" to "Legal Liability to Paid Coolie:",
        "conductor_ll" to "Legal Liability to Conductor:",
        "emp_pa" to "Personal Accident Cover For Employee:",
        "imt23" to "IMT 23:",
        "unnamed_passenger" to "Un-Named Passenger Cover:",
        "anti_theft" to "Anti Theft Device:",
        "own_premises" to "Own Premises Discount:",
        "other_use" to "Other Use:"
    )
    val visibleRows = allRows.filter { (k, _) -> k in selectedKeys }
    if (visibleRows.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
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
private fun CvQuoteActionsSection(
    onShareClick: () -> Unit,
    onPolicyDetailsClick: () -> Unit,
    onBuyNowClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onShareClick,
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
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.bodyCompactSemiBold,
                        color = AppColors.Slate700
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = AppColors.Slate700,
                        modifier = Modifier.size(15.dp)
                    )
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
private fun CvCompareFooterStrip(
    isCompared: Boolean,
    onToggleCompare: () -> Unit
) {
    Row(
        modifier = Modifier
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
