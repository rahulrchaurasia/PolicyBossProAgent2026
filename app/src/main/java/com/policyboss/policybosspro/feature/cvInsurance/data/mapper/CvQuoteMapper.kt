package com.policyboss.policybosspro.feature.cvInsurance.data.mapper

import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvInsurerPremiumDto
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumListResponseDto
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAlacartePriceBase
import com.policyboss.policybosspro.feature.cvInsurance.model.CvBreakupSnapshot
import com.policyboss.policybosspro.feature.cvInsurance.model.CvBuffetPlan
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterData
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteList
import com.policyboss.policybosspro.ui.components.image.insurerWebpLogoUrl
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

fun PremiumSummaryDto?.toCvProgress(): PremiumProgress = PremiumProgress(
    status = this?.status.orEmpty(),
    total = this?.total ?: 0,
    pending = this?.pending ?: 0,
    success = this?.success ?: 0,
    fail = this?.fail ?: 0
)

fun PremiumListSummaryDto?.toCvProgress(): PremiumProgress = PremiumProgress(
    status = this?.status.orEmpty(),
    total = this?.total ?: 0,
    pending = this?.pending ?: 0,
    success = this?.success ?: 0,
    fail = this?.fail ?: 0
)

fun CvInsurerPremiumDto.isCvValidPlan(): Boolean =
    errorCode.isNullOrBlank() && (premiumBreakup?.netPremium ?: 0.0) > 0.0

fun CvPremiumListResponseDto.toCvQuoteList(searchReferenceNumber: String): CvQuoteList {
    val minIdv = summary?.idvMin?.roundToInt() ?: 0
    val maxIdv = summary?.idvMax?.roundToInt() ?: 0
    val expectedIdv = summary?.requestCore?.get("vehicle_expected_idv").toIntOrZero()
    val newNcbNext = (summary?.requestProduct?.get("vehicle_ncb_next") as? JsonPrimitive)?.content?.trim()
    val vehicleClass = (summary?.requestCore?.get("vehicle_class") as? JsonPrimitive)?.content?.trim().orEmpty()
    val vehicleSubClass = (summary?.requestCore?.get("vehicle_sub_class") as? JsonPrimitive)?.content?.trim().orEmpty()
    val vehicleClassCode = (summary?.requestCore?.get("vehicle_class_code") as? JsonPrimitive)?.intOrNull
    val vehicleSubClassType = (summary?.requestCore?.get("vehicle_sub_class_type") as? JsonPrimitive)?.content?.trim().orEmpty()

    val (validRows, otherRows) = response.partition { it.isCvValidPlan() }
    val quotes = validRows
        .distinctBy { it.insurerId ?: it.insurer?.insurerId ?: it.serviceLogUniqueId }
        .map { it.toCvQuote(minIdv = minIdv, maxIdv = maxIdv) }
        .sortedBy { it.netPremium }

    val quotedIds = quotes.mapNotNull { it.insurerId }.toSet()
    val declined = otherRows
        .filter { (it.insurerId ?: it.insurer?.insurerId) !in quotedIds }
        .distinctBy { it.insurerId ?: it.insurer?.insurerId }
        .map { it.toCvDeclinedInsurer(errorMaster) }

    return CvQuoteList(
        searchReferenceNumber = summary?.requestUniqueId.orEmpty().ifBlank { searchReferenceNumber },
        crn = summary?.pbCrn?.takeIf { it > 0 }?.toString().orEmpty(),
        progress = summary.toCvProgress(),
        quotes = quotes,
        declinedInsurers = declined,
        minIdv = minIdv,
        maxIdv = maxIdv,
        vehicleExpectedIdv = expectedIdv,
        appliedAddonIds = parseCvAppliedAddonIds(addonRequest),
        newNcbPercent = newNcbNext,
        vehicleClass = vehicleClass,
        vehicleSubClass = vehicleSubClass,
        vehicleClassCode = vehicleClassCode,
        vehicleSubClassType = vehicleSubClassType
    )
}

private fun CvInsurerPremiumDto.toCvQuote(minIdv: Int, maxIdv: Int): CvQuote {
    val plan = planList.firstOrNull()
    val breakup = premiumBreakup ?: plan?.fullPremiumBreakup
    val insurerId = insurerId ?: insurer?.insurerId ?: 0
    val netPremium = (breakup?.netPremium ?: plan?.fullPremiumBreakup?.netPremium ?: 0.0).roundToInt()

    val isAlacarte = addonMode?.trim().equals("ALACARTE", ignoreCase = true)
    val isBuffet = addonMode?.trim().equals("BUFFET", ignoreCase = true)
    val addonPrices = if (isAlacarte) {
        parseCvAlacartePrices().mapValues { it.value.roundToInt() }
    } else {
        parseCvAddonPrices()
    }
    val cardMinIdv = customRequest?.get("vehicle_min_idv").toIntOrZero().takeIf { it > 0 } ?: minIdv
    val cardMaxIdv = customRequest?.get("vehicle_max_idv").toIntOrZero().takeIf { it > 0 } ?: maxIdv

    return CvQuote(
        id = serviceLogUniqueId.orEmpty()
            .ifBlank { plan?.serviceLogUniqueId.orEmpty() }
            .ifBlank { "INS-$insurerId" },
        insurerName = displayName(),
        insurerLogoType = insurer?.code.orEmpty(),
        insurerLogoUrl = logoUrl(),
        insurerLogoBackupUrl = insurerWebpLogoUrl(insurer?.logoName),
        planName = plan?.planName ?: "Basic",
        insurerId = insurerId,
        netPremium = netPremium,
        addOns = plan?.addonBreakup.orEmpty().toCvAddOns()
            .filter { !isAlacarte || it.id in addonPrices },
        addonPrices = addonPrices,
        additionalCoverPrices = parseCvAdditionalCoverPrices(breakup, plan?.fullPremiumBreakup),
        idvValue = customRequest?.get("vehicle_expected_idv").toIntOrZero(),
        minIdv = cardMinIdv,
        maxIdv = cardMaxIdv,
        buyNowUrl = plan?.proposalUrl,
        breakupSnapshot = buildCvBreakupSnapshot(
            primary = plan?.fullPremiumBreakup,
            fallback = premiumBreakup,
            addonPrices = addonPrices,
            planAddonPremium = if (isBuffet) (plan?.addonPremium ?: 0.0) else null
        ),
        alacarteBase = if (isAlacarte) toCvAlacarteBase() else null,
        buffetPlans = if (addonMode?.trim().equals("BUFFET", ignoreCase = true)) toCvBuffetPlans() else emptyList()
    )
}

private fun CvInsurerPremiumDto.toCvDeclinedInsurer(errorMaster: Map<String, String>): DeclinedInsurer {
    val code = errorCode.orEmpty()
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

private fun CvInsurerPremiumDto.logoUrl(): String? =
    insurer?.logoUrl?.takeIf { it.isNotBlank() } ?: insurerWebpLogoUrl(insurer?.logoName)

private fun CvInsurerPremiumDto.displayName(): String =
    insurer?.name?.takeIf { it.isNotBlank() }
        ?: insurer?.code?.takeIf { it.isNotBlank() }
        ?: "Insurer ${insurerId ?: ""}".trim()

private fun cvAddonTitle(code: String): String =
    CvQuoteFilterData.addOnItems.firstOrNull { it.id == code }?.title
        ?: code.removePrefix("addon_").removeSuffix("_cover")
            .split('_').filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(Locale.ENGLISH) } }

private fun Map<String, JsonElement>.toCvAddOns(): List<MotorAddOn> = mapNotNull { (code, value) ->
    val price = value.toIntOrZero().takeIf { it > 0 } ?: return@mapNotNull null
    MotorAddOn(id = code, name = cvAddonTitle(code), price = price, isSelected = true)
}

private fun buildCvBreakupSnapshot(
    primary: PremiumBreakupDto?,
    fallback: PremiumBreakupDto?,
    addonPrices: Map<String, Int>,
    planAddonPremium: Double?
): CvBreakupSnapshot {
    fun amount(primaryMap: Map<String, JsonElement>?, fallbackMap: Map<String, JsonElement>?, key: String): Int {
        val p = primaryMap?.get(key).toDoubleOrNullSafe()
        val f = fallbackMap?.get(key).toDoubleOrNullSafe()
        return (p ?: f ?: 0.0).roundToInt().coerceAtLeast(0)
    }

    val pOd = primary?.ownDamage
    val fOd = fallback?.ownDamage
    val pLiab = primary?.liability
    val fLiab = fallback?.liability

    val addonItems = addonPrices.entries
        .filter { it.value > 0 }
        .map { (code, price) -> MotorAddOn(id = code, name = cvAddonTitle(code), price = price, isSelected = true) }
    val addonTotal = if (planAddonPremium != null) {
        planAddonPremium.roundToInt().coerceAtLeast(0)
    } else {
        addonItems.sumOf { it.price }
    }

    // Always use server net_premium, service_tax, final_premium (blended GST for GCV!).
    val net = ((primary?.netPremium ?: fallback?.netPremium) ?: 0.0).roundToInt().coerceAtLeast(0)
    val tax = ((primary?.serviceTax ?: fallback?.serviceTax) ?: 0.0).roundToInt().coerceAtLeast(0)
    val finalTotal = ((primary?.finalPremium ?: fallback?.finalPremium) ?: (net + tax).toDouble())
        .roundToInt().coerceAtLeast(0)

    return CvBreakupSnapshot(
        odFinalPremium = amount(pOd, fOd, "od_final_premium"),
        odBasic = amount(pOd, fOd, "od_basic"),
        odDiscount = amount(pOd, fOd, "od_disc"),
        odNcbDiscount = amount(pOd, fOd, "od_disc_ncb"),
        odElectricalAccessories = amount(pOd, fOd, "od_elect_access"),
        odNonElectricalAccessories = amount(pOd, fOd, "od_non_elect_access"),
        odBiFuel = amount(pOd, fOd, "od_cng_lpg"),
        odAntiTheftDiscount = amount(pOd, fOd, "od_disc_anti_theft"),
        odVoluntaryDiscount = amount(pOd, fOd, "od_disc_vol_deduct"),
        odAaiDiscount = amount(pOd, fOd, "od_disc_aai"),
        odOwnPremisesDiscount = amount(pOd, fOd, "od_disc_own_premises"),
        odGeoExt = amount(pOd, fOd, "od_cover_geographicalareaext")
            .takeIf { it > 0 } ?: amount(pOd, fOd, "od_geo_extension"),
        odMudguard = amount(pOd, fOd, "od_mudguard"),
        odTowing = amount(pOd, fOd, "od_towing").takeIf { it > 0 } ?: amount(pOd, fOd, "add_towing"),
        // Shriram General quirk: IMT 23 is returned under own_damage.tp_cover_imt23!
        odImt23 = amount(pOd, fOd, "tp_cover_imt23"),
        odFibreGlassTank = amount(pOd, fOd, "tp_cover_fibreglasstankfitted"),
        tpFinalPremium = amount(pLiab, fLiab, "tp_final_premium"),
        tpBasic = amount(pLiab, fLiab, "tp_basic"),
        tpBiFuelLiability = amount(pLiab, fLiab, "tp_cng_lpg"),
        tpOwnerDriverPa = amount(pLiab, fLiab, "tp_cover_owner_driver_pa"),
        tpPaidDriverLl = amount(pLiab, fLiab, "tp_cover_paid_driver_ll"),
        tpPaidDriverPa = amount(pLiab, fLiab, "tp_cover_paid_driver_pa"),
        tpTppd = amount(pLiab, fLiab, "tp_cover_tppd"),
        tpUnnamedPassengerPa = amount(pLiab, fLiab, "tp_cover_unnamed_passenger_pa"),
        tpCleanerLl = amount(pLiab, fLiab, "tp_cover_cleaner_ll"),
        tpConductorLl = amount(pLiab, fLiab, "tp_cover_conductor_ll"),
        tpCoolieLl = amount(pLiab, fLiab, "tp_cover_coolie_ll"),
        tpEmpPa = amount(pLiab, fLiab, "tp_cover_emp_pa"),
        tpEmployeeLl = amount(pLiab, fLiab, "tp_cover_employee_ll"),
        tpFairingPayingPassenger = amount(pLiab, fLiab, "tp_cover_fairing_paying_passenger"),
        tpNonFairingPayingPassenger = amount(pLiab, fLiab, "tp_cover_non_fairing_paying_passenger"),
        tpGeoExt = amount(pLiab, fLiab, "tp_cover_geographicalareaext"),
        tpAdditionalTowing = amount(pLiab, fLiab, "tp_cover_additionaltowing"),
        tpFibreGlassTank = amount(pLiab, fLiab, "tp_cover_fibreglasstankfitted"),
        tpImt23 = amount(pLiab, fLiab, "tp_cover_imt23"),
        tpOtherUse = amount(pLiab, fLiab, "tp_basic_other_use"),
        addonItems = addonItems,
        addonTotalPremium = addonTotal,
        netPremium = net,
        serviceTax = tax,
        finalPremium = finalTotal
    )
}

private fun parseCvAppliedAddonIds(addonRequest: JsonElement?): Set<String> {
    val root = addonRequest as? JsonObject ?: return emptySet()
    val standalone = root["addon_standalone"] as? JsonObject ?: return emptySet()
    return standalone.entries
        .filter { (_, v) -> (v as? JsonPrimitive)?.content?.trim()?.equals("yes", ignoreCase = true) == true }
        .map { it.key }
        .toSet()
}

private fun CvInsurerPremiumDto.parseCvAddonPrices(): Map<String, Int> {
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

private fun CvInsurerPremiumDto.parseCvAlacartePrices(): Map<String, Double> =
    (addonList as? JsonObject).orEmpty().mapNotNull { (key, value) ->
        val primitive = value as? JsonPrimitive ?: return@mapNotNull null
        val price = primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull()
        price?.takeIf { it.isFinite() && it > 0.0 }?.let { key to it }
    }.toMap()

private fun CvInsurerPremiumDto.toCvAlacarteBase(): CvAlacartePriceBase? {
    val net = premiumBreakup?.netPremium ?: return null
    val tax = premiumBreakup.serviceTax ?: return null
    val addonPrices = parseCvAlacartePrices()
    val paidPlan = planList.firstOrNull { (it.addonPremium ?: 0.0) > 0.0 || !it.addonBreakup.isNullOrEmpty() }
    return CvAlacartePriceBase(
        netPremium = net,
        serviceTax = tax,
        addonPrices = addonPrices,
        addonPlanName = paidPlan?.planName,
        addonProposalUrl = paidPlan?.proposalUrl
    )
}

private fun CvInsurerPremiumDto.toCvBuffetPlans(): List<CvBuffetPlan> = planList.map { plan ->
    val addOns = plan.addonBreakup.mapNotNull { (code, value) ->
        val price = value.toIntOrZero().takeIf { it > 0 } ?: return@mapNotNull null
        MotorAddOn(id = code, name = cvAddonTitle(code), price = price, isSelected = true)
    }
    val base = plan.fullPremiumBreakup?.takeIf { it.netPremium != null && it.serviceTax != null } ?: premiumBreakup
    // Buffet mode: use Plan_Addon_Premium directly (default 0.0); never sum Plan_Addon_Breakup.
    val addonPremium = plan.addonPremium?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    CvBuffetPlan(
        planName = plan.planName,
        addOns = addOns,
        addonPremium = addonPremium,
        netPremium = base?.netPremium,
        serviceTax = base?.serviceTax,
        proposalUrl = plan.proposalUrl,
        breakupSnapshot = buildCvBreakupSnapshot(
            primary = plan.fullPremiumBreakup,
            fallback = premiumBreakup,
            addonPrices = addOns.associate { it.id to it.price },
            planAddonPremium = addonPremium
        )
    )
}

private fun parseCvAdditionalCoverPrices(
    breakup: PremiumBreakupDto?,
    planBreakup: PremiumBreakupDto?
): Map<String, Int> {
    if (breakup == null && planBreakup == null) return emptyMap()
    fun positiveFrom(map: Map<String, JsonElement>?, key: String): Int? {
        val amount = map?.get(key).toDoubleOrNullSafe() ?: return null
        return if (amount > 0.0) amount.roundToInt().takeIf { it > 0 } else null
    }
    fun pick(primary: Map<String, JsonElement>?, fallback: Map<String, JsonElement>?, key: String): Int? =
        positiveFrom(primary, key) ?: positiveFrom(fallback, key)

    val result = mutableMapOf<String, Int>()
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_owner_driver_pa")
        ?.let { result[CvQuoteFilterData.COVER_OWNER_DRIVER_PA] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_paid_driver_ll")
        ?.let { result[CvQuoteFilterData.COVER_PAID_DRIVER_LL] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_paid_driver_pa")
        ?.let { result[CvQuoteFilterData.COVER_PAID_DRIVER_PA] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_tppd")
        ?.let { result[CvQuoteFilterData.COVER_LIMITED_TP_DAMAGE] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_mudguard")
        ?.let { result[CvQuoteFilterData.COVER_MUDGUARD] = it }
    // Additional CV breakup keys captured live from PolicyBoss CV
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_anti_theft")
        ?.let { result["anti_theft"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_vol_deduct")
        ?.let { result["voluntary_excess"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_own_premises")
        ?.let { result["own_premises"] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_basic_other_use")
        ?.let { result["other_use"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "tp_cover_imt23")
        ?.let { result["imt23"] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_cleaner_ll")
        ?.let { result["cleaner_ll"] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_coolie_ll")
        ?.let { result["coolie_ll"] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_conductor_ll")
        ?.let { result["conductor_ll"] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_emp_pa")
        ?.let { result["emp_pa"] = it }
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_unnamed_passenger_pa")
        ?.let { result["unnamed_passenger"] = it }
    return result
}

private fun JsonElement?.toDoubleOrNullSafe(): Double? {
    val primitive = this as? JsonPrimitive ?: return null
    return primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull()
}

private fun JsonElement?.toDoubleOrZero(): Double = toDoubleOrNullSafe() ?: 0.0
private fun JsonElement?.toIntOrZero(): Int = toDoubleOrZero().roundToInt()
