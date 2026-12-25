package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.EarningsBreakdown
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import kotlin.math.roundToInt

internal const val BIKE_ADDON_GST_RATE = 0.18
private val EMPTY_EARNINGS = EarningsBreakdown(0, "", 0, 0, 0)

@Immutable
data class BikeQuote(
    val id: String,
    val insurerName: String,
    val insurerLogoType: String = "",
    val insurerLogoUrl: String? = null,
    val insurerLogoBackupUrl: String? = null,
    val planName: String? = null,
    val insurerId: Int? = null,
    val isRecommended: Boolean = false,
    /** Net premium (excl. GST), matching web `₹ X,XXX Ex. GST` BEFORE Zextra bundle addition. */
    val netPremium: Int,
    /** Original net premium with insurer CPA (`net + motor_pb_rates[10][insurer].cpa`), rendered struck-through when Zextra Switch is cheaper. */
    val originalPremium: Int? = null,
    /** Zextra Switch reduction shown as `Reduced by ₹... with Zextra ↓` when positive. */
    val zextraDiscountAmount: Int? = null,
    /** `rsa_cpa_bundle_breakup.bundle_net_premium` returned by backend when `is_bundle_cpa_rsa = "yes"`. */
    val zextraBundlePremium: Int? = null,
    val zextraBundleTax: Int = 0,
    val zextraBundleFinal: Int = 0,
    val zextraSwitchCoverPrice: Int = 0,
    val isZextraPaymentDone: Boolean = false,
    /** Zextra Plus partner TP insurer (from `Plus_Insurer` on New Bike `1CH_4TP`). */
    val plusInsurerName: String? = null,
    val plusInsurerLogoUrl: String? = null,
    val plusInsurerLogoBackupUrl: String? = null,
    val isZextraPlusQuote: Boolean = false,
    val totalEarnings: Int = 0,
    val earningsBreakdown: EarningsBreakdown = EMPTY_EARNINGS,
    val benefits: List<String> = emptyList(),
    val addOns: List<MotorAddOn> = emptyList(),
    val addonPrices: Map<String, Int> = emptyMap(),
    val additionalCoverPrices: Map<String, Int> = emptyMap(),
    val idvValue: Int = 0,
    val minIdv: Int = 0,
    val maxIdv: Int = 0,
    val buyNowUrl: String? = null,
    val breakupSnapshot: BikeBreakupSnapshot? = null,
    val alacarteBase: BikeAlacartePriceBase? = null,
    val buffetPlans: List<BikeBuffetPlan> = emptyList(),
    val buffetSelection: BikeBuffetSelection? = null
) {
    val idvFormatted: String
        get() = MotorQuote.formatIndianCurrency(idvValue)

    fun effectivePremium(isZextraSwitchEnabled: Boolean): Int {
        val bundle = zextraBundlePremium
        if (isZextraSwitchEnabled && !isZextraPaymentDone && bundle != null && bundle > 0) {
            return netPremium + bundle
        }
        return netPremium
    }

    fun effectiveEarnings(isZextraEnabled: Boolean): Int =
        if (isZextraEnabled) totalEarnings else (totalEarnings - earningsBreakdown.extraZextraEarnings).coerceAtLeast(0)

    /** Adapts this BikeQuote into [MotorQuote] cleanly for shared Car components without mutating Car code. */
    fun toMotorQuote(isZextraSwitchEnabled: Boolean = false): MotorQuote {
        val effBundle = if (isZextraSwitchEnabled && !isZextraPaymentDone) zextraBundlePremium else null
        return MotorQuote(
            id = id,
            insurerName = insurerName,
            insurerLogoType = insurerLogoType,
            insurerLogoUrl = insurerLogoUrl,
            insurerLogoBackupUrl = insurerLogoBackupUrl,
            planName = planName,
            insurerId = insurerId,
            isRecommended = isRecommended,
            finalPremium = netPremium,
            originalPremium = originalPremium,
            zextraDiscountAmount = zextraDiscountAmount,
            zextraBundlePremium = effBundle,
            totalEarnings = totalEarnings,
            earningsBreakdown = earningsBreakdown,
            addOns = addOns,
            addonPrices = addonPrices,
            additionalCoverPrices = additionalCoverPrices,
            benefits = benefits,
            idvValue = idvValue,
            minIdv = minIdv,
            maxIdv = maxIdv,
            zextraSwitchCoverPrice = if (isZextraSwitchEnabled) zextraSwitchCoverPrice else 0,
            buyNowUrl = buyNowUrl
        )
    }
}

@Immutable
data class BikeBreakupSnapshot(
    val odFinalPremium: Int = 0,
    val odBasic: Int = 0,
    val odDiscount: Int = 0,
    val odNcbDiscount: Int = 0,
    val odElectricalAccessories: Int = 0,
    val odNonElectricalAccessories: Int = 0,
    val odAntiTheftDiscount: Int = 0,
    val odVoluntaryDiscount: Int = 0,
    val odBiFuel: Int = 0,
    val tpFinalPremium: Int = 0,
    val tpBasic: Int = 0,
    val tpBiFuelLiability: Int = 0,
    val tpOwnerDriverPa: Int = 0,
    val tpOccupantsLl: Int = 0,
    val tpOccupantsPa: Int = 0,
    val tpPaidDriverLl: Int = 0,
    val tpUnnamedPassengerPa: Int = 0,
    val bundleNetPremium: Int = 0,
    val bundleServiceTax: Int = 0,
    val bundleFinalPremium: Int = 0,
    val addonItems: List<MotorAddOn> = emptyList(),
    val addonTotalPremium: Int = 0,
    val netPremium: Int = 0,
    val serviceTax: Int = 0,
    val finalPremium: Int = 0
)

@Immutable
data class BikeAlacartePriceBase(
    val netPremium: Double,
    val serviceTax: Double,
    val addonPrices: Map<String, Double>,
    /** Add-on IDs whose price is already baked into [netPremium] by the insurer API (e.g. Shriram Legal Assistance). */
    val includedAddonIds: Set<String> = emptySet()
)

@Immutable
data class BikeBuffetPlan(
    val planName: String?,
    val addOns: List<MotorAddOn>,
    val addonPremium: Double,
    val netPremium: Double?,
    val serviceTax: Double?,
    val proposalUrl: String?,
    val breakupSnapshot: BikeBreakupSnapshot
)

@Immutable
data class BikeBuffetSelection(
    val addonPremium: Int,
    val extraAddOns: List<MotorAddOn>
)

fun BikeQuote.withAlacarteAddons(selectedAddOnIds: Set<String>): BikeQuote {
    val base = alacarteBase ?: return this
    val addonTotal = base.addonPrices
        .filterKeys { it in selectedAddOnIds && it !in base.includedAddonIds }
        .values
        .sum()
    val displayAddonTotal = base.addonPrices
        .filterKeys { it in selectedAddOnIds }
        .values
        .sum()
    if (addonTotal <= 0.0 && displayAddonTotal <= 0.0) return this

    val bundleNet = breakupSnapshot?.bundleNetPremium ?: 0
    val bundleTax = breakupSnapshot?.bundleServiceTax ?: 0
    val net = (base.netPremium + addonTotal).roundToInt()
    val tax = (base.serviceTax + addonTotal * BIKE_ADDON_GST_RATE).roundToInt()
    return copy(
        netPremium = net,
        breakupSnapshot = breakupSnapshot?.copy(
            addonTotalPremium = displayAddonTotal.roundToInt(),
            netPremium = net + bundleNet,
            serviceTax = tax + bundleTax,
            finalPremium = (net + bundleNet) + (tax + bundleTax)
        )
    )
}

fun BikeQuote.withBuffetPlan(selectedAddOnIds: Set<String>): BikeQuote {
    if (selectedAddOnIds.isEmpty()) return this
    val plan = buffetPlans.minWithOrNull(
        compareByDescending<BikeBuffetPlan> { p -> p.addOns.count { it.id in selectedAddOnIds } }
            .thenBy { p -> p.addonPremium }
            .thenBy { p -> p.addOns.size }
    ) ?: return this
    val planNet = plan.netPremium ?: return this
    val planTax = plan.serviceTax ?: return this

    val addonPremium = plan.addonPremium.roundToInt()
    val bundleNet = breakupSnapshot?.bundleNetPremium ?: 0
    val bundleTax = breakupSnapshot?.bundleServiceTax ?: 0
    val net = (planNet + plan.addonPremium).roundToInt()
    val tax = (planTax + plan.addonPremium * BIKE_ADDON_GST_RATE).roundToInt()
    return copy(
        netPremium = if (plan.addonPremium > 0.0) net else netPremium,
        planName = plan.planName?.takeIf { it.isNotBlank() } ?: planName,
        buyNowUrl = plan.proposalUrl?.takeIf { it.isNotBlank() } ?: buyNowUrl,
        addOns = plan.addOns,
        addonPrices = plan.addOns.associate { it.id to it.price },
        breakupSnapshot = (if (plan.addonPremium > 0.0) {
            plan.breakupSnapshot.copy(
                netPremium = net + bundleNet,
                serviceTax = tax + bundleTax,
                finalPremium = (net + bundleNet) + (tax + bundleTax)
            )
        } else {
            plan.breakupSnapshot
        }).copy(
            bundleNetPremium = bundleNet,
            bundleServiceTax = bundleTax,
            bundleFinalPremium = bundleNet + bundleTax,
            addonItems = plan.addOns,
            addonTotalPremium = addonPremium
        ),
        buffetSelection = BikeBuffetSelection(
            addonPremium = addonPremium,
            extraAddOns = plan.addOns.filter { it.id !in selectedAddOnIds }
        )
    )
}

fun BikeUiState.priceQuotes(apiQuotes: List<BikeQuote>): List<BikeQuote> {
    if (isTpOnlyFilter) return apiQuotes.sortedBy { it.effectivePremium(isZextraActive) }
    val selectedAddOnIds = appliedQuoteFilter.selectedAddOnIds
    return apiQuotes
        .map { it.withAlacarteAddons(selectedAddOnIds).withBuffetPlan(selectedAddOnIds) }
        .sortedBy { it.effectivePremium(isZextraActive) }
}

@Immutable
data class BikeQuoteList(
    val searchReferenceNumber: String,
    val crn: String,
    val progress: PremiumProgress,
    val quotes: List<BikeQuote>,
    val declinedInsurers: List<DeclinedInsurer>,
    val minIdv: Int,
    val maxIdv: Int,
    val vehicleExpectedIdv: Int = 0,
    val appliedAddonIds: Set<String> = emptySet(),
    val newNcbPercent: String? = null,
    val isBundleCpaRsa: Boolean = false,
    val isZextraPlus: Boolean = false,
    val isZextraPaymentDone: Boolean = false,
    val resolvedSubtype: String? = null
) {
    fun mergedWith(newer: BikeQuoteList): BikeQuoteList {
        val newerIds = newer.quotes.mapNotNull { it.insurerId }.toSet() +
            newer.declinedInsurers.map { it.insurerId }.toSet()
        val keptQuotes = quotes.filter { it.insurerId != null && it.insurerId !in newerIds }
        val keptDeclined = declinedInsurers.filter { it.insurerId !in newerIds }
        return newer.copy(
            quotes = (newer.quotes + keptQuotes).sortedBy { it.netPremium },
            declinedInsurers = newer.declinedInsurers + keptDeclined
        )
    }
}

sealed interface BikeQuotePollEvent {
    data class Update(val quotes: BikeQuoteList, val status: PremiumPollStatus) : BikeQuotePollEvent
    data class Failed(val error: AppError) : BikeQuotePollEvent {
        val message: String get() = error.message
    }
}
