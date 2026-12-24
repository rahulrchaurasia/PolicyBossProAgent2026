package com.policyboss.policybosspro.feature.carInsurance.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** One fixed plan (`Plan_List[]`) of an insurer whose `Addon_Mode` is `BUFFET`, as the API sent it. */
@Immutable
@Serializable
data class BuffetPlan(
    val planName: String?,
    /** `Plan_Addon_Breakup`: every add-on the plan includes, priced above 0. */
    val addOns: List<MotorAddOn>,
    /** `Plan_Addon_Premium`, unrounded: the price of all [addOns] together. */
    val addonPremium: Double,
    /** Net premium and GST without add-ons; null when the API sent neither for this plan. */
    val netPremium: Double?,
    val serviceTax: Double?,
    val proposalUrl: String?,
    val breakupSnapshot: PolicyBreakupSnapshot
)

/** What the chosen BUFFET plan adds to a quote; present only on a quote priced from a plan. */
@Immutable
@Serializable
data class BuffetSelection(
    /** Price of every add-on in the plan (`Plan_Addon_Premium`). */
    val addonPremium: Int,
    /** Add-ons the plan includes although the agent did not select them. */
    val extraAddOns: List<MotorAddOn>
)

/**
 * The plan closest to [selectedAddOnIds]: most matching add-ons, then the lowest add-on premium,
 * then API order. With no match anywhere this is simply the cheapest plan.
 */
fun List<BuffetPlan>.closestTo(selectedAddOnIds: Set<String>): BuffetPlan? = minWithOrNull(
    compareByDescending<BuffetPlan> { plan -> plan.addOns.count { it.id in selectedAddOnIds } }
        .thenBy { it.addonPremium }
        .thenBy { it.addOns.size }
)

/**
 * BUFFET: prices the quote from the plan closest to the selected add-ons. The whole plan is paid
 * for, extras included. A quote without plans, or with no add-ons selected, is unchanged.
 * Like [withAlacarteAddons], start from the API quote to price for different add-ons.
 */
fun MotorQuote.withBuffetPlan(selectedAddOnIds: Set<String>): MotorQuote {
    if (selectedAddOnIds.isEmpty()) return this
    val plan = buffetPlans.closestTo(selectedAddOnIds) ?: return this
    val planNet = plan.netPremium ?: return this
    val planTax = plan.serviceTax ?: return this

    val priced = if (plan.addonPremium > 0.0) {
        val netPremium = (planNet + plan.addonPremium).roundToInt()
        val serviceTax = (planTax + plan.addonPremium * ADDON_GST_RATE).roundToInt()
        copy(
            finalPremium = netPremium,
            breakupSnapshot = plan.breakupSnapshot.copy(
                serviceTax = serviceTax,
                finalPremium = netPremium + serviceTax
            )
        )
    } else {
        this
    }
    val addonPremium = plan.addonPremium.roundToInt()
    return priced.copy(
        planName = plan.planName?.takeIf { it.isNotBlank() } ?: planName,
        buyNowUrl = plan.proposalUrl?.takeIf { it.isNotBlank() } ?: buyNowUrl,
        addOns = plan.addOns,
        addonPrices = plan.addOns.associate { it.id to it.price },
        // Policy Details also reads add-on prices from the snapshot
        breakupSnapshot = priced.breakupSnapshot?.copy(
            addonItems = plan.addOns,
            addonTotalPremium = addonPremium
        ),
        buffetSelection = BuffetSelection(
            addonPremium = addonPremium,
            extraAddOns = plan.addOns.filter { it.id !in selectedAddOnIds }
        )
    )
}
