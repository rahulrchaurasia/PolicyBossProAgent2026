package com.policyboss.policybosspro.feature.bikeInsurance.data.mapper

import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikeInsurerPremiumDto
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePbCpaRates
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumListResponseDto
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAlacartePriceBase
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeBreakupSnapshot
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeBuffetPlan
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteList
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.ui.components.image.insurerWebpLogoUrl
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

fun PremiumSummaryDto?.toBikeProgress(): PremiumProgress = PremiumProgress(
    status = this?.status.orEmpty(),
    total = this?.total ?: 0,
    pending = this?.pending ?: 0,
    success = this?.success ?: 0,
    fail = this?.fail ?: 0
)

fun PremiumListSummaryDto?.toBikeProgress(): PremiumProgress = PremiumProgress(
    status = this?.status.orEmpty(),
    total = this?.total ?: 0,
    pending = this?.pending ?: 0,
    success = this?.success ?: 0,
    fail = this?.fail ?: 0
)

fun BikeInsurerPremiumDto.isBikeValidPlan(): Boolean =
    errorCode.isNullOrBlank() && (premiumBreakup?.netPremium ?: 0.0) > 0.0

fun BikePremiumListResponseDto.toBikeQuoteList(
    searchReferenceNumber: String,
    pbCpaRates: Map<Int, Int> = BikePbCpaRates.defaultCpaByInsurerId
): BikeQuoteList {
    val minIdv = summary?.idvMin?.roundToInt() ?: 0
    val maxIdv = summary?.idvMax?.roundToInt() ?: 0
    val expectedIdv = summary?.requestCore?.get("vehicle_expected_idv").toIntOrZero()
    val newNcbNext = (summary?.requestProduct?.get("vehicle_ncb_next") as? JsonPrimitive)?.content?.trim()
    val isBundle = summary?.requestCore?.get("is_bundle_cpa_rsa").toYesBoolean()
    val isZextraPlus = summary?.requestCore?.get("is_zextra_plus").toYesBoolean()
    val isZextraPaid = summary?.requestCore?.get("is_zextra_payment_done").toYesBoolean()
    val rawSubtype = (summary?.requestCore?.get("vehicle_insurance_subtype") as? JsonPrimitive)?.content?.trim()
    val resolvedSubtype = if (isZextraPlus && rawSubtype == "0CH_5TP") "1CH_4TP" else rawSubtype

    val (validRows, otherRows) = response.partition { it.isBikeValidPlan() }
    val quotes = validRows
        .distinctBy { it.insurerId ?: it.insurer?.insurerId ?: it.serviceLogUniqueId }
        .map {
            it.toBikeQuote(
                minIdv = minIdv,
                maxIdv = maxIdv,
                isBundleActive = isBundle,
                isZextraPlusActive = isZextraPlus,
                isZextraPaid = isZextraPaid,
                pbCpaRates = pbCpaRates
            )
        }
        .sortedBy { it.effectivePremium(isBundle) }

    val quotedIds = quotes.mapNotNull { it.insurerId }.toSet()
    val declined = otherRows
        .filter { (it.insurerId ?: it.insurer?.insurerId) !in quotedIds }
        .distinctBy { it.insurerId ?: it.insurer?.insurerId }
        .map { it.toBikeDeclinedInsurer(errorMaster) }

    return BikeQuoteList(
        searchReferenceNumber = summary?.requestUniqueId.orEmpty().ifBlank { searchReferenceNumber },
        crn = summary?.pbCrn?.takeIf { it > 0 }?.toString().orEmpty(),
        progress = summary.toBikeProgress(),
        quotes = quotes,
        declinedInsurers = declined,
        minIdv = minIdv,
        maxIdv = maxIdv,
        vehicleExpectedIdv = expectedIdv,
        appliedAddonIds = parseBikeAppliedAddonIds(addonRequest),
        newNcbPercent = newNcbNext,
        isBundleCpaRsa = isBundle,
        isZextraPlus = isZextraPlus,
        isZextraPaymentDone = isZextraPaid,
        resolvedSubtype = resolvedSubtype
    )
}

private fun BikeInsurerPremiumDto.toBikeQuote(
    minIdv: Int,
    maxIdv: Int,
    isBundleActive: Boolean,
    isZextraPlusActive: Boolean,
    isZextraPaid: Boolean,
    pbCpaRates: Map<Int, Int>
): BikeQuote {
    val plan = planList.firstOrNull()
    val breakup = premiumBreakup ?: plan?.fullPremiumBreakup
    val insurerId = insurerId ?: insurer?.insurerId ?: 0
    val netPremium = (breakup?.netPremium ?: plan?.fullPremiumBreakup?.netPremium ?: 0.0).roundToInt()
    val bundleDto = breakup?.rsaCpaBundle ?: plan?.fullPremiumBreakup?.rsaCpaBundle
    val bundleNet = (bundleDto?.netPremium ?: 0.0).roundToInt().coerceAtLeast(0)
    val bundleTax = (bundleDto?.serviceTax ?: 0.0).roundToInt().coerceAtLeast(0)
    val bundleFinal = (bundleDto?.finalPremium ?: (bundleNet + bundleTax).toDouble()).roundToInt().coerceAtLeast(0)
    val pbCpa = BikePbCpaRates.cpaRateFor(insurerId, pbCpaRates)
    val originalWithInsurerCpa = if (isBundleActive && !isZextraPaid && bundleNet > 0 && pbCpa > 0) {
        netPremium + pbCpa
    } else {
        null
    }
    val savings = if (isBundleActive && !isZextraPaid && bundleNet > 0 && pbCpa > bundleNet) {
        pbCpa - bundleNet
    } else {
        null
    }

    val isAlacarte = addonMode?.trim().equals("ALACARTE", ignoreCase = true)
    val isBuffet = addonMode?.trim().equals("BUFFET", ignoreCase = true)
    val addonPrices = if (isAlacarte) {
        parseBikeAlacartePrices().mapValues { it.value.roundToInt() }
    } else {
        parseBikeAddonPrices()
    }
    val cardMinIdv = customRequest?.get("vehicle_min_idv").toIntOrZero().takeIf { it > 0 } ?: minIdv
    val cardMaxIdv = customRequest?.get("vehicle_max_idv").toIntOrZero().takeIf { it > 0 } ?: maxIdv
    val plusName = plusInsurer?.let { pi ->
        pi.name?.takeIf { it.isNotBlank() } ?: pi.code?.takeIf { it.isNotBlank() }
    }
    val plusLogo = plusInsurer?.let { pi ->
        pi.logoUrl?.takeIf { it.isNotBlank() } ?: insurerWebpLogoUrl(pi.logoName)
    }

    return BikeQuote(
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
        originalPremium = originalWithInsurerCpa,
        zextraDiscountAmount = savings,
        zextraBundlePremium = bundleNet.takeIf { it > 0 },
        zextraBundleTax = bundleTax,
        zextraBundleFinal = bundleFinal,
        zextraSwitchCoverPrice = bundleNet,
        isZextraPaymentDone = isZextraPaid,
        plusInsurerName = plusName,
        plusInsurerLogoUrl = plusLogo,
        plusInsurerLogoBackupUrl = insurerWebpLogoUrl(plusInsurer?.logoName),
        isZextraPlusQuote = isZextraPlusActive || plusInsurer != null,
        addOns = plan?.addonBreakup.orEmpty().toBikeAddOns()
            .filter { !isAlacarte || it.id in addonPrices },
        addonPrices = addonPrices,
        additionalCoverPrices = parseBikeAdditionalCoverPrices(breakup, plan?.fullPremiumBreakup),
        idvValue = customRequest?.get("vehicle_expected_idv").toIntOrZero(),
        minIdv = cardMinIdv,
        maxIdv = cardMaxIdv,
        buyNowUrl = plan?.proposalUrl,
        breakupSnapshot = buildBikeBreakupSnapshot(
            primary = plan?.fullPremiumBreakup,
            fallback = premiumBreakup,
            addonPrices = addonPrices,
            planAddonPremium = if (isBuffet) (plan?.addonPremium ?: 0.0) else null,
            bundleNet = if (isBundleActive && !isZextraPaid) bundleNet else 0,
            bundleTax = if (isBundleActive && !isZextraPaid) bundleTax else 0,
            bundleFinal = if (isBundleActive && !isZextraPaid) bundleFinal else 0
        ),
        alacarteBase = if (isAlacarte) toBikeAlacarteBase() else null,
        buffetPlans = if (addonMode?.trim().equals("BUFFET", ignoreCase = true)) toBikeBuffetPlans() else emptyList()
    )
}

private fun BikeInsurerPremiumDto.toBikeDeclinedInsurer(errorMaster: Map<String, String>): DeclinedInsurer {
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

private fun BikeInsurerPremiumDto.logoUrl(): String? =
    insurer?.logoUrl?.takeIf { it.isNotBlank() } ?: insurerWebpLogoUrl(insurer?.logoName)

private fun BikeInsurerPremiumDto.displayName(): String =
    insurer?.name?.takeIf { it.isNotBlank() }
        ?: insurer?.code?.takeIf { it.isNotBlank() }
        ?: "Insurer ${insurerId ?: ""}".trim()

private fun bikeAddonTitle(code: String): String =
    BikeQuoteFilterData.addOnItems.firstOrNull { it.id == code }?.title
        ?: code.removePrefix("addon_").removeSuffix("_cover")
            .split('_').filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.replaceFirstChar { it.titlecase(Locale.ENGLISH) } }

private fun Map<String, JsonElement>.toBikeAddOns(): List<MotorAddOn> = mapNotNull { (code, value) ->
    val price = value.toIntOrZero().takeIf { it > 0 } ?: return@mapNotNull null
    MotorAddOn(id = code, name = bikeAddonTitle(code), price = price, isSelected = true)
}

private fun buildBikeBreakupSnapshot(
    primary: PremiumBreakupDto?,
    fallback: PremiumBreakupDto?,
    addonPrices: Map<String, Int>,
    planAddonPremium: Double?,
    bundleNet: Int = 0,
    bundleTax: Int = 0,
    bundleFinal: Int = 0
): BikeBreakupSnapshot {
    fun amount(primaryMap: Map<String, JsonElement>?, fallbackMap: Map<String, JsonElement>?, key: String): Int =
        primaryMap?.get(key)?.toIntOrZero() ?: fallbackMap?.get(key).toIntOrZero()

    val pOd = primary?.ownDamage
    val fOd = fallback?.ownDamage
    val pLiab = primary?.liability
    val fLiab = fallback?.liability

    val addonItems = addonPrices.entries
        .filter { it.value > 0 }
        .map { (code, price) -> MotorAddOn(id = code, name = bikeAddonTitle(code), price = price, isSelected = true) }
    val addonTotal = if (planAddonPremium != null) {
        planAddonPremium.roundToInt().coerceAtLeast(0)
    } else {
        addonItems.sumOf { it.price }
    }

    val net = ((primary?.netPremium ?: fallback?.netPremium) ?: 0.0).roundToInt().coerceAtLeast(0) + bundleNet
    val tax = ((primary?.serviceTax ?: fallback?.serviceTax) ?: 0.0).roundToInt().coerceAtLeast(0) + bundleTax
    val baseFinal = ((primary?.finalPremium ?: fallback?.finalPremium) ?: ((net - bundleNet) + (tax - bundleTax)).toDouble()).roundToInt().coerceAtLeast(0)
    val finalTotal = baseFinal + bundleFinal

    return BikeBreakupSnapshot(
        odFinalPremium = amount(pOd, fOd, "od_final_premium"),
        odBasic = amount(pOd, fOd, "od_basic"),
        odDiscount = amount(pOd, fOd, "od_disc"),
        odNcbDiscount = amount(pOd, fOd, "od_disc_ncb"),
        odElectricalAccessories = amount(pOd, fOd, "od_elect_access"),
        odNonElectricalAccessories = amount(pOd, fOd, "od_non_elect_access"),
        odAntiTheftDiscount = amount(pOd, fOd, "od_disc_anti_theft"),
        odVoluntaryDiscount = amount(pOd, fOd, "od_disc_vol_deduct"),
        odBiFuel = amount(pOd, fOd, "od_bifuel"),
        tpFinalPremium = amount(pLiab, fLiab, "tp_final_premium"),
        tpBasic = amount(pLiab, fLiab, "tp_basic"),
        tpBiFuelLiability = amount(pLiab, fLiab, "tp_cover_bifuel"),
        tpOwnerDriverPa = amount(pLiab, fLiab, "tp_cover_owner_driver_pa"),
        tpOccupantsLl = amount(pLiab, fLiab, "tp_cover_occupants_ll")
            .takeIf { it > 0 } ?: amount(pLiab, fLiab, "tp_cover_paid_driver_ll"),
        tpOccupantsPa = amount(pLiab, fLiab, "tp_cover_occupants_pa")
            .takeIf { it > 0 } ?: amount(pLiab, fLiab, "tp_cover_unnamed_passenger_pa"),
        bundleNetPremium = bundleNet,
        bundleServiceTax = bundleTax,
        bundleFinalPremium = bundleFinal,
        addonItems = addonItems,
        addonTotalPremium = addonTotal,
        netPremium = net,
        serviceTax = tax,
        finalPremium = finalTotal
    )
}

private fun parseBikeAppliedAddonIds(addonRequest: JsonElement?): Set<String> {
    val root = addonRequest as? JsonObject ?: return emptySet()
    val standalone = root["addon_standalone"] as? JsonObject ?: return emptySet()
    return standalone.entries
        .filter { (_, v) -> (v as? JsonPrimitive)?.content?.trim()?.equals("yes", ignoreCase = true) == true }
        .map { it.key }
        .toSet()
}

private fun BikeInsurerPremiumDto.parseBikeAddonPrices(): Map<String, Int> {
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

private fun BikeInsurerPremiumDto.parseBikeAlacartePrices(): Map<String, Double> =
    (addonList as? JsonObject).orEmpty().mapNotNull { (key, value) ->
        val primitive = value as? JsonPrimitive ?: return@mapNotNull null
        val price = primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull()
        price?.takeIf { it.isFinite() && it > 0.0 }?.let { key to it }
    }.toMap()

private fun BikeInsurerPremiumDto.toBikeAlacarteBase(): BikeAlacartePriceBase? {
    val net = premiumBreakup?.netPremium ?: return null
    val tax = premiumBreakup.serviceTax ?: return null
    val addonPrices = parseBikeAlacartePrices()
    val od = premiumBreakup.ownDamage["od_final_premium"].toDoubleOrZero()
    val tp = premiumBreakup.liability["tp_final_premium"].toDoubleOrZero()
    val includedAddonIds = if (od > 0.0 || tp > 0.0) {
        val bakedDiff = net - (od + tp)
        if (bakedDiff > 1.0) {
            addonPrices.entries
                .firstOrNull { (_, price) -> kotlin.math.abs(price - bakedDiff) <= 2.0 }
                ?.let { setOf(it.key) }
                .orEmpty()
        } else {
            emptySet()
        }
    } else {
        emptySet()
    }
    return BikeAlacartePriceBase(
        netPremium = net,
        serviceTax = tax,
        addonPrices = addonPrices,
        includedAddonIds = includedAddonIds
    )
}

private fun BikeInsurerPremiumDto.toBikeBuffetPlans(): List<BikeBuffetPlan> = planList.map { plan ->
    val addOns = plan.addonBreakup.mapNotNull { (code, value) ->
        val price = value.toIntOrZero().takeIf { it > 0 } ?: return@mapNotNull null
        MotorAddOn(id = code, name = bikeAddonTitle(code), price = price, isSelected = true)
    }
    val base = plan.fullPremiumBreakup?.takeIf { it.netPremium != null && it.serviceTax != null } ?: premiumBreakup
    // Buffet mode: use Plan_Addon_Premium directly (default 0.0); never sum Plan_Addon_Breakup.
    val addonPremium = plan.addonPremium?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
    BikeBuffetPlan(
        planName = plan.planName,
        addOns = addOns,
        addonPremium = addonPremium,
        netPremium = base?.netPremium,
        serviceTax = base?.serviceTax,
        proposalUrl = plan.proposalUrl,
        breakupSnapshot = buildBikeBreakupSnapshot(
            primary = plan.fullPremiumBreakup,
            fallback = premiumBreakup,
            addonPrices = addOns.associate { it.id to it.price },
            planAddonPremium = addonPremium
        )
    )
}

private fun parseBikeAdditionalCoverPrices(
    breakup: PremiumBreakupDto?,
    planBreakup: PremiumBreakupDto?
): Map<String, Int> {
    if (breakup == null && planBreakup == null) return emptyMap()
    fun positiveFrom(map: Map<String, JsonElement>?, key: String): Int? {
        val raw = map?.get(key) ?: return null
        val primitive = raw as? JsonPrimitive ?: return null
        val amount = primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull() ?: return null
        return if (amount > 0.0) amount.roundToInt().takeIf { it > 0 } else null
    }
    fun pick(primary: Map<String, JsonElement>?, fallback: Map<String, JsonElement>?, key: String): Int? =
        positiveFrom(primary, key) ?: positiveFrom(fallback, key)

    val result = mutableMapOf<String, Int>()
    pick(breakup?.liability, planBreakup?.liability, "tp_cover_owner_driver_pa")
        ?.let { result[BikeQuoteFilterData.COVER_OWNER_DRIVER_PA] = it }
    (pick(breakup?.liability, planBreakup?.liability, "tp_cover_occupants_ll")
        ?: pick(breakup?.liability, planBreakup?.liability, "tp_cover_paid_driver_ll"))
        ?.let { result[BikeQuoteFilterData.COVER_OCCUPANTS_LL] = it }
    (pick(breakup?.liability, planBreakup?.liability, "tp_cover_occupants_pa")
        ?: pick(breakup?.liability, planBreakup?.liability, "tp_cover_unnamed_passenger_pa"))
        ?.let { result["occupant_pa"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_elect_access")
        ?.let { result["electrical_accessories"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_non_elect_access")
        ?.let { result["non_electrical_accessories"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_anti_theft")
        ?.let { result["anti_theft"] = it }
    pick(breakup?.ownDamage, planBreakup?.ownDamage, "od_disc_vol_deduct")
        ?.let { result["voluntary_excess"] = it }
    return result
}

private fun JsonElement?.toYesBoolean(): Boolean =
    (this as? JsonPrimitive)?.content?.trim()?.equals("yes", ignoreCase = true) == true

private fun JsonElement?.toDoubleOrZero(): Double {
    val primitive = this as? JsonPrimitive ?: return 0.0
    return primitive.doubleOrNull ?: primitive.content.trim().toDoubleOrNull() ?: 0.0
}

private fun JsonElement?.toIntOrZero(): Int = toDoubleOrZero().roundToInt()
