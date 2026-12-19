package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.InsurerQuoteCard
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component.zextraThemedGradientBackground
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.image.ZextraSwitchLogo
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyCompactMedium
import com.policyboss.policybosspro.ui.theme.bodyCompactSemiBold
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold
import com.policyboss.policybosspro.ui.theme.insurerPlanSubtitle
import com.policyboss.policybosspro.ui.theme.insurerTitle
import com.policyboss.policybosspro.ui.theme.quoteMetricValue
import com.policyboss.policybosspro.ui.theme.quotePremiumValue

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
        val adaptedQuote = adaptBikeQuoteForCarCard(quote, isZextraSwitch)
        InsurerQuoteCard(
            quote = adaptedQuote,
            isZextraBundleEnabled = isZextraSwitch,
            isAddOnsExpanded = isAddOnsExpanded,
            isCompared = isCompared,
            onToggleAddOnsExpanded = onToggleAddOnsExpanded,
            onToggleAddOn = {},
            onToggleCompare = onToggleCompare,
            onBuyNowClick = onBuyNowClick,
            onShareClick = onShareClick,
            onPolicyDetailsClick = onPolicyDetailsClick,
            showAddOns = !uiState.isTpOnlyFilter,
            showIdv = !uiState.isTpOnlyFilter,
            selectedFilterAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds,
            showAdditionalCoverBreakdown = selectedCoverKeys.isNotEmpty(),
            selectedAdditionalCoverKeys = selectedCoverKeys,
            isSharing = isSharing,
            modifier = modifier
        )
    }
}

private fun adaptBikeQuoteForCarCard(
    quote: BikeQuote,
    isZextraSwitch: Boolean
): MotorQuote {
    val base = quote.toMotorQuote(isZextraSwitchEnabled = isZextraSwitch)
    val mappedCoverPrices = buildMap {
        putAll(base.additionalCoverPrices)
        quote.additionalCoverPrices["occupants_pa"]?.let { put("unnamed_passenger", it) }
        quote.additionalCoverPrices["occupants_ll"]?.let { put("paid_driver_liability", it) }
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
            // Twin OD + TP Logo Header matching Web & Car InsurerHeaderSection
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

                // Premium & Earnings Card matching QuotePremiumCard + QuoteEarningsCard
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

                // IDV + Zextra Plus Combo Row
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
                                    text = "Bike Value (IDV)",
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

                // Actions Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPolicyDetailsClick,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, AppColors.Slate300),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text(
                                text = "Policy Details",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.Slate800,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                        OutlinedButton(
                            onClick = onShareClick,
                            enabled = !isSharing,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, AppColors.PrimaryBlue.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Text(
                                text = if (isSharing) "Sharing..." else "Share",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.PrimaryBlue,
                                maxLines = 1
                            )
                        }
                    }

                    PrimaryCTAButton(
                        text = "Buy Now",
                        onClick = onBuyNowClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Compare Footer Strip matching InsurerQuoteCard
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
    }
}