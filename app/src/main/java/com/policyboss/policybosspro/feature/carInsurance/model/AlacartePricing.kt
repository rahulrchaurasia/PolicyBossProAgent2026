package com.policyboss.policybosspro.feature.carInsurance.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

internal const val ADDON_GST_RATE = 0.18

/**
 * Unrounded `premium_list_db` values of an insurer whose `Addon_Mode` is `ALACARTE`.
 * Never changed by pricing, so add-ons are always added to the insurer's own price.
 */
@Immutable
@Serializable
data class AlacartePriceBase(
    /** `Premium_Breakup.net_premium`, without add-ons. */
    val netPremium: Double,
    /** `Premium_Breakup.service_tax`, without add-ons. */
    val serviceTax: Double,
    /** `Addon_List`: add-on code -> price, positive prices only. */
    val addonPrices: Map<String, Double>
)

/**
 * ALACARTE: adds the selected add-ons the insurer prices in `Addon_List`, plus 18% GST on them, to
 * the net premium, GST and final premium. Any other quote, or no matching add-on, is unchanged.
 * Safe to repeat with the same add-ons; to price for different ones, start from the API quote.
 */
fun MotorQuote.withAlacarteAddons(selectedAddOnIds: Set<String>): MotorQuote {
    val base = alacarteBase ?: return this
    val addonTotal = base.addonPrices.filterKeys { it in selectedAddOnIds }.values.sum()
    if (addonTotal <= 0.0) return this

    val netPremium = (base.netPremium + addonTotal).roundToInt()
    val serviceTax = (base.serviceTax + addonTotal * ADDON_GST_RATE).roundToInt()
    return copy(
        finalPremium = netPremium,
        breakupSnapshot = breakupSnapshot?.copy(
            serviceTax = serviceTax,
            finalPremium = netPremium + serviceTax
        )
    )
}

/**
 * API quotes priced for the applied filter, cheapest first. TP-only policies have no add-ons.
 * [apiQuotes] must come straight from `premium_list_db` ([PremiumQuoteList.quotes]).
 */
fun NewCarUiState.priceQuotes(apiQuotes: List<MotorQuote>): List<MotorQuote> {
    if (isTpOnlyFilter) return apiQuotes
    val selectedAddOnIds = appliedQuoteFilter.selectedAddOnIds
    return apiQuotes
        .map { it.withAlacarteAddons(selectedAddOnIds).withBuffetPlan(selectedAddOnIds) }
        .sortedBy { it.finalPremium }
}
