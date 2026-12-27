package com.policyboss.policybosspro.feature.carInsurance.data.mapper

import com.policyboss.policybosspro.feature.carInsurance.data.model.InsurerPremiumDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.InsurerCpaRates
import com.policyboss.policybosspro.feature.carInsurance.model.AlacartePriceBase
import com.policyboss.policybosspro.feature.carInsurance.model.BuffetPlan
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.EarningsBreakdown
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyBreakupSnapshot
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import com.policyboss.policybosspro.ui.components.image.insurerWebpLogoUrl
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

fun PremiumSummaryDto?.toPremiumProgress(): PremiumProgress = PremiumProgress(
    status = this?.status.orEmpty(),
    total = this?.total ?: 0,
    pending = this?.pending ?: 0,
    success = this?.success ?: 0,
    fail = this?.fail ?: 0
)

fun PremiumListSummaryDto?.toPremiumProgress(): PremiumProgress = PremiumProgress(
    status = this?.status.orEmpty(),
    total = this?.total ?: 0,
    pending = this?.pending ?: 0,
    success = this?.success ?: 0,
    fail = this?.fail ?: 0
)

/**
 * A row is a valid plan only when the insurer reported no error and returned a premium:
 * `Error_Code` blank, `Premium_Breakup` present and `net_premium > 0`.
 */
fun InsurerPremiumDto.isValidPlan(): Boolean =
    errorCode.isNullOrBlank() && (premiumBreakup?.netPremium ?: 0.0) > 0.0

/**
 * `premium_list_db` -> results-screen model. Every valid insurer row becomes one [MotorQuote]
 * (one card per insurer, cheapest first); every other row becomes a [DeclinedInsurer].
 * Brokerage is not part of this API, so it is left at zero.
 */
fun PremiumListResponseDto.toPremiumQuoteList(
    searchReferenceNumber: String,
    /** Insurer id to its own CPA price ([InsurerCpaRates]); without it no Zextra saving is shown. */
    insurerCpaRates: Map<Int, Int> = emptyMap()
): PremiumQuoteList {
    val minIdv = summary?.idvMin?.roundToInt() ?: 0
    val maxIdv = summary?.idvMax?.roundToInt() ?: 0
    val vehicleExpectedIdv = summary?.requestCore?.get("vehicle_expected_idv").toIntOrZero()

    val (validRows, otherRows) = response.partition { it.isValidPlan() }
    val quotes = validRows
        .distinctBy { it.insurerId ?: it.insurer?.insurerId ?: it.serviceLogUniqueId }
        .map { it.toMotorQuote(minIdv, maxIdv, insurerCpaRates) }
        .sortedBy { it.finalPremium }
    val quotedIds = quotes.mapNotNull { it.insurerId }.toSet()
    val declined = otherRows
        .filter { (it.insurerId ?: it.insurer?.insurerId) !in quotedIds }
        .distinctBy { it.insurerId ?: it.insurer?.insurerId }
        .map { it.toDeclinedInsurer(errorMaster) }

    return PremiumQuoteList(
        searchReferenceNumber = summary?.requestUniqueId.orEmpty().ifBlank { searchReferenceNumber },
        crn = summary?.pbCrn?.takeIf { it > 0 }?.toString().orEmpty(),
        progress = summary.toPremiumProgress(),
        quotes = quotes,
        declinedInsurers = declined,
        minIdv = minIdv,
        maxIdv = maxIdv,
        vehicleExpectedIdv = vehicleExpectedIdv,
        appliedAddonIds = parseAppliedAddonIds(addonRequest)
    )
}

private fun InsurerPremiumDto.toMotorQuote(minIdv: Int, maxIdv: Int, insurerCpaRates: Map<Int, Int>): MotorQuote {
    val plan = planList.firstOrNull()
    val breakup = premiumBreakup ?: plan?.fullPremiumBreakup
    val insurerId = insurerId ?: insurer?.insurerId ?: 0
    val netPremium = (breakup?.netPremium ?: plan?.fullPremiumBreakup?.netPremium ?: 0.0).roundToInt()
    val bundleNet = (breakup?.rsaCpaBundle?.netPremium ?: plan?.fullPremiumBreakup?.rsaCpaBundle?.netPremium ?: 0.0).roundToInt()
    val isAlacarte = addonMode?.trim().equals("ALACARTE", ignoreCase = true)
    val isBuffet = addonMode?.trim().equals("BUFFET", ignoreCase = true)
    // ALACARTE: Addon_List is the only price source, so the rows shown match the added total
    val addonPrices = if (isAlacarte) {
        parseAlacarteAddonPrices().mapValues { it.value.roundToInt() }
    } else {
        parseAddonPrices()
    }
    val cardMinIdv = customRequest?.get("vehicle_min_idv").toIntOrZero().takeIf { it > 0 } ?: minIdv
    val cardMaxIdv = customRequest?.get("vehicle_max_idv").toIntOrZero().takeIf { it > 0 } ?: maxIdv

    return MotorQuote(
        id = serviceLogUniqueId.orEmpty()
            .ifBlank { plan?.serviceLogUniqueId.orEmpty() }
            .ifBlank { "INS-$insurerId" },
        insurerName = displayName(),
        insurerLogoType = insurer?.code.orEmpty(),
        insurerLogoUrl = logoUrl(),
        insurerLogoBackupUrl = insurerWebpLogoUrl(insurer?.logoName),
        planName = plan?.planName ?: "TP",
        insurerId = insurerId,
        isRecommended = false,
        finalPremium = netPremium,
        originalPremium = null,
        zextraDiscountAmount = InsurerCpaRates.saving(insurerCpaRates[insurerId], bundleNet),
        zextraBundlePremium = bundleNet,
        totalEarnings = 0,
        earningsBreakdown = NO_EARNINGS,
        addOns = plan?.addonBreakup.orEmpty().toAddOns()
            .filter { !isAlacarte || it.id in addonPrices },
        addonPrices = addonPrices,
        additionalCoverPrices = parseAdditionalCoverPrices(breakup, plan?.fullPremiumBreakup),
        benefits = emptyList(),
        idvValue = customRequest?.get("vehicle_expected_idv").toIntOrZero(),
        minIdv = cardMinIdv,
        maxIdv = cardMaxIdv,
        zextraSwitchCoverPrice = bundleNet,
        policyDetailsUrl = null,
        buyNowUrl = plan?.proposalUrl,
        breakupSnapshot = buildBreakupSnapshot(
            primary = plan?.fullPremiumBreakup,
            fallback = premiumBreakup,
            addonPrices = addonPrices,
            planAddonPremium = if (isBuffet) (plan?.addonPremium ?: 0.0) else null
        ),
        alacarteBase = if (isAlacarte) toAlacartePriceBase() else null,
        buffetPlans = if (addonMode?.trim().equals("BUFFET", ignoreCase = true)) toBuffetPlans() else emptyList()
    )
}

private fun InsurerPremiumDto.toDeclinedInsurer(errorMaster: Map<String, String>): DeclinedInsurer {
    val code = errorCode.orEmpty()
    // Error_Msg looks like "PREMIUM :: LM009 :: Vehicle Underwriting Restriction"
    val reason = errorMessage?.substringAfterLast("::")?.trim()?.takeIf { it.isNotBlank() }
        ?: errorMaster[code]
        ?: "Quote not available"
    return DeclinedInsurer(
        insurerId = insurerId ?: insurer?.insurerId ?: 0,
        insurerName = displayName(),
        logoUrl = logoUrl(),
        errorCode = code,
        reason = reason,
        logoBackupUrl = insurerWebpLogoUrl(insurer?.logoName)
    )
}

/** The sharp jpg; the smaller webp only when the API sends no jpg. */
private fun InsurerPremiumDto.logoUrl(): String? =
    insurer?.logoUrl?.takeIf { it.isNotBlank() } ?: insurerWebpLogoUrl(insurer?.logoName)

private fun InsurerPremiumDto.displayName(): String =
    insurer?.code?.takeIf { it.isNotBlank() }
        ?: insurer?.name?.takeIf { it.isNotBlank() }
        ?: "Insurer ${insurerId ?: ""}".trim()

/** Only priced add-ons are shown: `addon_zero_dep_cover: 680` -> "Zero Dep" ₹680. */
private fun Map<String, JsonElement>.toAddOns(): List<MotorAddOn> = mapNotNull { (code, value) ->
    val price = value.toIntOrZero().takeIf { it > 0 } ?: return@mapNotNull null
    MotorAddOn(id = code, name = addonDisplayName(code), price = price, isSelected = true)
}

internal fun addonDisplayName(code: String): String =
    code.removePrefix("addon_").removeSuffix("_cover")
        .split('_').filter { it.isNotBlank() }
        .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(Locale.ENGLISH) } }

internal fun addonTitleForBreakup(code: String): String =
    MotorQuoteFilterData.addOnItems.firstOrNull { it.id == code }?.title ?: addonDisplayName(code)

private fun buildBreakupSnapshot(
    primary: com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto?,
    fallback: com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto?,
    addonPrices: Map<String, Int>,
    planAddonPremium: Double?
): PolicyBreakupSnapshot {
    fun amountFrom(map: Map<String, JsonElement>?, key: String): Int =
        map?.get(key).toIntOrZero()

    fun amount(
        primaryMap: Map<String, JsonElement>?,
        fallbackMap: Map<String, JsonElement>?,
        key: String
    ): Int = primaryMap?.get(key)?.toIntOrZero() ?: amountFrom(fallbackMap, key)

    val pOd = primary?.ownDamage
    val fOd = fallback?.ownDamage
    val pLiab = primary?.liability
    val fLiab = fallback?.liability

    val addonItems = addonPrices.entries
        .filter { it.value > 0 }
        .map { (code, price) ->
            MotorAddOn(id = code, name = addonTitleForBreakup(code), price = price, isSelected = true)
        }
    val addonTotal = if (planAddonPremium != null) {
        planAddonPremium.roundToInt().coerceAtLeast(0)
    } else {
        addonItems.sumOf { it.price }
    }

    return PolicyBreakupSnapshot(
        odFinalPremium = amount(pOd, fOd, "od_final_premium"),
        odBasic = amount(pOd, fOd, "od_basic"),
        odDiscount = amount(pOd, fOd, "od_disc"),
        odGarageDiscount = amount(pOd, fOd, "od_disc_garage"),
        odNcbDiscount = amount(pOd, fOd, "od_disc_ncb"),
        odElectricalAccessories = amount(pOd, fOd, "od_elect_access"),
        odNonElectricalAccessories = amount(pOd, fOd, "od_non_elect_access"),
        odCngLpg = amount(pOd, fOd, "od_cng_lpg"),
        odAntiTheftDiscount = amount(pOd, fOd, "od_disc_anti_theft"),
        odVoluntaryDiscount = amount(pOd, fOd, "od_disc_vol_deduct"),
        odPaydDiscount = amount(pOd, fOd, "od_disc_payd"),
        odAaiDiscount = amount(pOd, fOd, "od_disc_aai"),
        tpFinalPremium = amount(pLiab, fLiab, "tp_final_premium"),
        tpBasic = amount(pLiab, fLiab, "tp_basic"),
        tpCngLpg = amount(pLiab, fLiab, "tp_cng_lpg"),
        tpOwnerDriverPa = amount(pLiab, fLiab, "tp_cover_owner_driver_pa"),
        tpPaidDriverLl = amount(pLiab, fLiab, "tp_cover_paid_driver_ll"),
        tpOccupantsLl = amount(pLiab, fLiab, "tp_cover_occupants_ll"),
        tpOccupantsPa = amount(pLiab, fLiab, "tp_cover_occupants_pa"),
        tpEmployeeLl = amount(pLiab, fLiab, "tp_cover_employee_ll"),
        tpPaidDriverPa = amount(pLiab, fLiab, "tp_cover_paid_driver_pa"),
        tpUnnamedPassengerPa = amount(pLiab, fLiab, "tp_cover_unnamed_passenger_pa"),
        tpTppd = amount(pLiab, fLiab, "tp_cover_tppd"),
        bundleNetPremium = ((primary?.rsaCpaBundle?.netPremium ?: fallback?.rsaCpaBundle?.netPremium) ?: 0.0)
            .roundToInt().coerceAtLeast(0),
        addonItems = addonItems,
        addonTotalPremium = addonTotal,
        netPremium = ((primary?.netPremium ?: fallback?.netPremium) ?: 0.0).roundToInt().coerceAtLeast(0),
        serviceTax = ((primary?.serviceTax ?: fallback?.serviceTax) ?: 0.0).roundToInt().coerceAtLeast(0),
        finalPremium = ((primary?.finalPremium ?: fallback?.finalPremium) ?: 0.0).roundToInt().coerceAtLeast(0)
    )
}

internal fun parseAppliedAddonIds(addonRequest: JsonElement?): Set<String> {
    val root = addonRequest as? JsonObject ?: return emptySet()
    val standalone = root["addon_standalone"] as? JsonObject ?: return emptySet()
    return standalone.entries
        .filter { (_, value) ->
            (value as? JsonPrimitive)?.content?.trim()?.equals("yes", ignoreCase = true) == true
        }
        .map { it.key }
        .toSet()
}

/**
 * Add-on code -> price for one insurer row. The card looks prices up by the filter id
 * (`addon_zero_dep_cover`, ...), which is the same key the API uses everywhere.
 * Sources, first positive value wins:
 *  1. `Response[].Addon_List`
 *  2. `Response[].Premium_Breakup.addon`
 *  3. `Response[].Plan_List[].Plan_Addon_Breakup` (every plan, first plan first)
 *  4. `Response[].Plan_List[].Full_Premium_Breakup.addon`
 * A key that is missing, null, 0 or non-numeric in all of them shows "N/A".
 */
private fun InsurerPremiumDto.parseAddonPrices(): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    fun collect(source: Map<String, JsonElement>?) {
        source?.forEach { (key, value) ->
            if (!key.startsWith("addon_") || result.containsKey(key)) return@forEach
            val price = value.toIntOrZero()
            if (price > 0) result[key] = price
        }
    }
    collect(addonList as? JsonObject)
    collect(premiumBreakup?.addon)
    planList.forEach { collect(it.addonBreakup) }
    planList.forEach { collect(it.fullPremiumBreakup?.addon) }
    return result
}

private fun InsurerPremiumDto.toAlacartePriceBase(): AlacartePriceBase? {
    val net = premiumBreakup?.netPremium ?: return null
    val tax = premiumBreakup.serviceTax ?: return null
    return AlacartePriceBase(netPremium = net, serviceTax = tax, addonPrices = parseAlacarteAddonPrices())
}

private fun InsurerPremiumDto.toBuffetPlans(): List<BuffetPlan> = planList.map { plan ->
    val addOns = plan.addonBreakup.mapNotNull { (code, value) ->
        val price = value.toIntOrZero().takeIf { it > 0 } ?: return@mapNotNull null
        MotorAddOn(id = code, name = addonTitleForBreakup(code), price = price, isSelected = true)
    }
    // The plan's own price when it is complete, else the insurer's
    val base = plan.fullPremiumBreakup?.takeIf { it.netPremium != null && it.serviceTax != null } ?: premiumBreakup
    // Buffet mode: use Plan_Addon_Premium directly (default 0.0); never sum Plan_Addon_Breakup.
    val addonPremium = plan.addonPremium?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    BuffetPlan(
        planName = plan.planName,
        addOns = addOns,
        addonPremium = addonPremium,
        netPremium = base?.netPremium,
        serviceTax = base?.serviceTax,
        proposalUrl = plan.proposalUrl,
        breakupSnapshot = buildBreakupSnapshot(
            primary = plan.fullPremiumBreakup,
            fallback = premiumBreakup,
            addonPrices = addOns.associate { it.id to it.price },
            planAddonPremium = addonPremium
        )
    )
}

/** Unrounded `Response[].Addon_List` prices above 0. */
private fun InsurerPremiumDto.parseAlacarteAddonPrices(): Map<String, Double> =
    (addonList as? JsonObject).orEmpty().mapNotNull { (key, value) ->
        val primitive = value as? JsonPrimitive ?: return@mapNotNull null
        val price = primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull()
        price?.takeIf { it.isFinite() && it > 0.0 }?.let { key to it }
    }.toMap()

private fun parseAdditionalCoverPrices(
    breakup: com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto?,
    planBreakup: com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto? = null
): Map<String, Int> {
    if (breakup == null && planBreakup == null) return emptyMap()
    fun positiveFrom(map: Map<String, JsonElement>?, key: String): Int? {
        val raw = map?.get(key) ?: return null
        val primitive = raw as? JsonPrimitive ?: return null
        val amount = primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull() ?: return null
        return if (amount > 0.0) amount.roundToInt().takeIf { it > 0 } else null
    }
    fun positiveFromMaps(primary: Map<String, JsonElement>?, fallback: Map<String, JsonElement>?, key: String): Int? =
        positiveFrom(primary, key) ?: positiveFrom(fallback, key)

    val result = mutableMapOf<String, Int>()
    positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_owner_driver_pa")
        ?.let { result["owner_driver_pa"] = it }
    positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_occupants_ll")
        ?.let { result["ll_occupants"] = it }
    positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_employee_ll")
        ?.let { result["ll_employee"] = it }
    positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_paid_driver_ll")
        ?.let { result["paid_driver_liability"] = it }
    positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_paid_driver_pa")
        ?.let { result["paid_driver_pa"] = it }
    positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_tppd")
        ?.let { result["limited_tp_damage"] = it }
    (positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_occupants_pa")
        ?: positiveFromMaps(breakup?.liability, planBreakup?.liability, "tp_cover_unnamed_passenger_pa"))
        ?.let { result["unnamed_passenger"] = it }
    positiveFromMaps(breakup?.ownDamage, planBreakup?.ownDamage, "od_elect_access")
        ?.let { result["electrical_accessories"] = it }
    positiveFromMaps(breakup?.ownDamage, planBreakup?.ownDamage, "od_non_elect_access")
        ?.let { result["non_electrical_accessories"] = it }
    positiveFromMaps(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_anti_theft")
        ?.let { result["anti_theft_device"] = it }
    positiveFromMaps(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_vol_deduct")
        ?.let { result["voluntary_excess"] = it }
    positiveFromMaps(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_garage")
        ?.let { result["garage_benefit"] = it }
    positiveFromMaps(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_payd")
        ?.let { result["pay_as_you_drive"] = it }
    return result
}

private fun JsonElement?.toIntOrZero(): Int {
    val primitive = this as? JsonPrimitive ?: return 0
    return (primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull())?.roundToInt() ?: 0
}

private val NO_EARNINGS = EarningsBreakdown(
    standardBrokerage = 0,
    specialDealTitle = "",
    specialDealAmount = 0,
    extraSyncEarnings = 0,
    extraZextraEarnings = 0
)
