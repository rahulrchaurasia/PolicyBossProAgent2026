package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.EarningsBreakdown
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import kotlin.math.roundToInt

private val EMPTY_EARNINGS = EarningsBreakdown(0, "", 0, 0, 0)

/**
 * Commercial Vehicle quote item (`product_id = 12`).
 * NOTE: No Zextra Switch / Zextra Plus on CV; `serviceTax` and `finalPremium` ALWAYS come from
 * the server because GCV Third Party Basic uses a lower GST slab (~7%-11% blended effective tax).
 */
@Immutable
data class CvQuote(
    val id: String,
    val insurerName: String,
    val insurerLogoType: String = "",
    val insurerLogoUrl: String? = null,
    val insurerLogoBackupUrl: String? = null,
    val planName: String? = null,
    val insurerId: Int? = null,
    val isRecommended: Boolean = false,
    /** Net premium (excl. GST), matching web `₹ 51,478 Ex. GST`. */
    val netPremium: Int,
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
    val breakupSnapshot: CvBreakupSnapshot? = null,
    val alacarteBase: CvAlacartePriceBase? = null,
    val buffetPlans: List<CvBuffetPlan> = emptyList(),
    val buffetSelection: CvBuffetSelection? = null
) {
    val idvFormatted: String
        get() = MotorQuote.formatIndianCurrency(idvValue)

    fun toMotorQuote(): MotorQuote = MotorQuote(
        id = id,
        insurerName = insurerName,
        insurerLogoType = insurerLogoType,
        insurerLogoUrl = insurerLogoUrl,
        insurerLogoBackupUrl = insurerLogoBackupUrl,
        planName = planName,
        insurerId = insurerId,
        isRecommended = isRecommended,
        finalPremium = netPremium,
        totalEarnings = totalEarnings,
        earningsBreakdown = earningsBreakdown,
        addOns = addOns,
        addonPrices = addonPrices,
        additionalCoverPrices = additionalCoverPrices,
        benefits = benefits,
        idvValue = idvValue,
        minIdv = minIdv,
        maxIdv = maxIdv,
        buyNowUrl = buyNowUrl
    )
}

@Immutable
data class CvBreakupSnapshot(
    // Own Damage (A)
    val odFinalPremium: Int = 0,
    val odBasic: Int = 0,
    val odDiscount: Int = 0,
    val odNcbDiscount: Int = 0,
    val odElectricalAccessories: Int = 0,
    val odNonElectricalAccessories: Int = 0,
    val odBiFuel: Int = 0,
    val odAntiTheftDiscount: Int = 0,
    val odVoluntaryDiscount: Int = 0,
    val odAaiDiscount: Int = 0,
    val odOwnPremisesDiscount: Int = 0,
    val odGeoExt: Int = 0,
    val odMudguard: Int = 0,
    val odTowing: Int = 0,
    /** Note: Shriram General returns IMT 23 under `own_damage.tp_cover_imt23`. */
    val odImt23: Int = 0,
    val odFibreGlassTank: Int = 0,
    // Third Party (B)
    val tpFinalPremium: Int = 0,
    val tpBasic: Int = 0,
    val tpBiFuelLiability: Int = 0,
    val tpOwnerDriverPa: Int = 0,
    val tpPaidDriverLl: Int = 0,
    val tpPaidDriverPa: Int = 0,
    val tpTppd: Int = 0,
    val tpUnnamedPassengerPa: Int = 0,
    val tpCleanerLl: Int = 0,
    val tpConductorLl: Int = 0,
    val tpCoolieLl: Int = 0,
    val tpEmpPa: Int = 0,
    val tpEmployeeLl: Int = 0,
    val tpFairingPayingPassenger: Int = 0,
    val tpNonFairingPayingPassenger: Int = 0,
    val tpGeoExt: Int = 0,
    val tpAdditionalTowing: Int = 0,
    val tpFibreGlassTank: Int = 0,
    val tpImt23: Int = 0,
    val tpOtherUse: Int = 0,
    // Add-ons (C)
    val addonItems: List<MotorAddOn> = emptyList(),
    val addonTotalPremium: Int = 0,
    // Totals (exact server values — NEVER assume flat 18% GST for GCV!)
    val netPremium: Int = 0,
    val serviceTax: Int = 0,
    val finalPremium: Int = 0
)

@Immutable
data class CvAlacartePriceBase(
    val netPremium: Double,
    val serviceTax: Double,
    val addonPrices: Map<String, Double>,
    val includedAddonIds: Set<String> = emptySet(),
    val addonPlanName: String? = null,
    val addonProposalUrl: String? = null
)

@Immutable
data class CvBuffetPlan(
    val planName: String?,
    val addOns: List<MotorAddOn>,
    val addonPremium: Double,
    val netPremium: Double?,
    val serviceTax: Double?,
    val proposalUrl: String?,
    val breakupSnapshot: CvBreakupSnapshot
)

@Immutable
data class CvBuffetSelection(
    val addonPremium: Int,
    val extraAddOns: List<MotorAddOn>
)

fun CvQuote.withAlacarteAddons(selectedAddOnIds: Set<String>): CvQuote {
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

    val net = (base.netPremium + addonTotal).roundToInt()
    // Add-ons themselves attract 18% GST on top of the server's blended base service_tax.
    val tax = (base.serviceTax + addonTotal * 0.18).roundToInt()
    val useAddonPlan = addonTotal > 0.0
    return copy(
        netPremium = net,
        planName = if (useAddonPlan) base.addonPlanName?.takeIf { it.isNotBlank() } ?: planName else planName,
        buyNowUrl = if (useAddonPlan) base.addonProposalUrl?.takeIf { it.isNotBlank() } ?: buyNowUrl else buyNowUrl,
        breakupSnapshot = breakupSnapshot?.copy(
            addonTotalPremium = displayAddonTotal.roundToInt(),
            netPremium = net,
            serviceTax = tax,
            finalPremium = net + tax
        )
    )
}

fun CvQuote.withBuffetPlan(selectedAddOnIds: Set<String>): CvQuote {
    if (selectedAddOnIds.isEmpty()) return this
    val plan = buffetPlans.minWithOrNull(
        compareByDescending<CvBuffetPlan> { p -> p.addOns.count { it.id in selectedAddOnIds } }
            .thenBy { p -> p.addonPremium }
            .thenBy { p -> p.addOns.size }
    ) ?: return this
    val planNet = plan.netPremium ?: return this
    val planTax = plan.serviceTax ?: return this

    val addonPremium = plan.addonPremium.roundToInt()
    val net = (planNet + plan.addonPremium).roundToInt()
    val tax = (planTax + plan.addonPremium * 0.18).roundToInt()
    return copy(
        netPremium = if (plan.addonPremium > 0.0) net else netPremium,
        planName = plan.planName?.takeIf { it.isNotBlank() } ?: planName,
        buyNowUrl = plan.proposalUrl?.takeIf { it.isNotBlank() } ?: buyNowUrl,
        addOns = plan.addOns,
        addonPrices = plan.addOns.associate { it.id to it.price },
        breakupSnapshot = (if (plan.addonPremium > 0.0) {
            plan.breakupSnapshot.copy(
                netPremium = net,
                serviceTax = tax,
                finalPremium = net + tax
            )
        } else {
            plan.breakupSnapshot
        }).copy(
            addonItems = plan.addOns,
            addonTotalPremium = addonPremium
        ),
        buffetSelection = CvBuffetSelection(
            addonPremium = addonPremium,
            extraAddOns = plan.addOns.filter { it.id !in selectedAddOnIds }
        )
    )
}

fun CvUiState.priceQuotes(apiQuotes: List<CvQuote>): List<CvQuote> {
    if (isTpOnlyFilter) return apiQuotes.sortedBy { it.netPremium }
    val selectedAddOnIds = appliedQuoteFilter.selectedAddOnIds
    return apiQuotes
        .map { it.withAlacarteAddons(selectedAddOnIds).withBuffetPlan(selectedAddOnIds) }
        .sortedBy { it.netPremium }
}

@Immutable
data class CvQuoteList(
    val searchReferenceNumber: String,
    val crn: String,
    val progress: PremiumProgress,
    val quotes: List<CvQuote>,
    val declinedInsurers: List<DeclinedInsurer>,
    val minIdv: Int,
    val maxIdv: Int,
    val vehicleExpectedIdv: Int = 0,
    val appliedAddonIds: Set<String> = emptySet(),
    val newNcbPercent: String? = null,
    val vehicleClass: String = "",
    val vehicleSubClass: String = "",
    val vehicleClassCode: Int? = null,
    val vehicleSubClassType: String = ""
) {
    fun mergedWith(newer: CvQuoteList): CvQuoteList {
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

sealed interface CvQuotePollEvent {
    data class Update(val quotes: CvQuoteList, val status: PremiumPollStatus) : CvQuotePollEvent
    data class Failed(val error: AppError) : CvQuotePollEvent {
        val message: String get() = error.message
    }
}
