package com.policyboss.policybosspro.feature.bikeInsurance.data.mapper

import com.policyboss.policybosspro.feature.bikeInsurance.data.api.BikeInsuranceApi
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumInitiateRequest.Companion.NO
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumInitiateRequest.Companion.YES
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyType
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeRenewPremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikePremiumInput
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.VehicleDateFormatter
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.formatRegistrationNumber
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.splitCustomerName
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import java.time.LocalDate
import java.util.Locale
import kotlinx.serialization.json.JsonPrimitive

private const val NEW_BIKE_INSURANCE_TYPE = "new"
private const val RENEW_BIKE_INSURANCE_TYPE = "renew"
private const val NEW_BIKE_REGISTRATION_SUFFIX = "-AA-1234"
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * Builds `quote/premium_initiate` payload for **Renew Bike** (`product_id = 10`, `vehicle_insurance_type = "renew"`),
 * matching `docs/bike_insurance_spec.md` field names and JSON value types.
 */
fun buildBikeRenewPremiumInitiateRequest(
    input: BikeRenewPremiumInput,
    ssId: String,
    appVersion: String,
    today: LocalDate = LocalDate.now()
): BikePremiumInitiateRequest {
    val vehicle = input.vehicle
    val premium = vehicle.premiumData
    val name = splitCustomerName(input.customerName)
    val regNo = formatRegistrationNumber(vehicle.registrationNumber)
    val expiryApiDate = VehicleDateFormatter.toApiDate(input.policyExpiryDate)
    val isBreakin = isBikePolicyExpired(expiryApiDate, today)
    val isCompany = input.ownershipType == OwnershipType.COMPANY
    val isTpOnly = input.policyType.isTpOnly
    val isOdOnly = input.policyType.isOdOnly

    val prevInsurerInt = input.previousInsurerId.trim().toIntOrNull()
    val prevInsurerJson = if (prevInsurerInt != null && prevInsurerInt > 0) {
        JsonPrimitive(prevInsurerInt)
    } else {
        JsonPrimitive(0)
    }

    val tpInsurerInt = input.tpInsurerId.trim().toIntOrNull()
    val tpInsurerJson = when {
        !isOdOnly -> null
        tpInsurerInt != null && tpInsurerInt > 0 -> JsonPrimitive(tpInsurerInt)
        input.tpInsurerId.isNotBlank() -> JsonPrimitive(input.tpInsurerId.trim())
        else -> null
    }

    val expectedIdvJson = if (input.isIdvExplicitlyChanged && input.vehicleExpectedIdv > 0) {
        JsonPrimitive(input.vehicleExpectedIdv.toString())
    } else {
        JsonPrimitive(0)
    }

    val (ccMin, ccMax) = parseBikeCcBounds(premium.vahanCcSlab, premium.vahanCubicCapacity)
    val isZextraPlus = !isCompany && input.isZextraPlus
    val isPaOd = !isCompany && !isZextraPlus && !input.isBundleCpaRsa && input.isPaOd
    val hasExplicitCpaModeFlag =
        input.quoteZextraSwitch || input.quoteInsurerCpa || input.quoteNoCpa
    val effectiveCrn = if (isZextraPlus) 0L else input.crn

    return BikePremiumInitiateRequest(
        productId = BikeInsuranceApi.BIKE_PRODUCT_ID,
        vehicleId = vehicle.variantId.toIntOrZero(),
        rtoId = vehicle.rtoCode.toIntOrZero(),
        vehicleInsuranceType = RENEW_BIKE_INSURANCE_TYPE,
        vehicleRegistrationDate = premium.registrationDateApi
            .ifBlank { VehicleDateFormatter.toApiDate(vehicle.registrationDate) },
        vehicleManfDate = premium.manufactureDateApi
            .ifBlank { bikeManufactureApiDate(vehicle.manufacturingMonth, vehicle.manufacturingYear) },
        policyExpiryDate = expiryApiDate,
        prevInsurerId = prevInsurerJson,
        vehicleRegistrationType = if (isCompany) "corporate" else "individual",
        vehicleNcbCurrent = if (isTpOnly) "0" else input.ncbPercent.filter { it.isDigit() }.ifBlank { "0" },
        isClaimExists = input.hasClaim.yesNo(),
        electricalAccessory = input.electricalAccessory,
        nonElectricalAccessory = input.nonElectricalAccessory,
        isFastlaneRto = premium.isFastlaneRto.yesNo(),
        registrationNo = regNo,
        regnoRtoCode = regNo.split('-').take(2).takeIf { it.size == 2 }?.joinToString("-").orEmpty(),
        isAntitheftFit = input.isAntitheftFit.yesNo(),
        fuelType = vehicle.fuelType.ifBlank { "PETROL" },
        paOwnerDriverSi = if (input.isBundleCpaRsa || input.crn == 0L || isPaOd) 1_500_000 else 0,
        isPaOd = if (input.isBundleCpaRsa) NO else isPaOd.yesNo(),
        isBundleCpaRsa = input.isBundleCpaRsa.yesNo(),
        isZextraPaymentDone = input.isZextraPaymentDone.yesNo(),
        isZextraPlus = NO,
        isOptedStandaloneCpa = if (input.isBundleCpaRsa) NO else input.isOptedStandaloneCpa.yesNo(),
        isLlOccupants = if (isOdOnly) NO else input.isLlOccupants.yesNo(),
        isPaOccupants = if (isOdOnly) NO else input.isPaOccupants.yesNo(),
        paUnnamedPassengerSi = if (isOdOnly) "0" else input.paUnnamedPassengerSi,
        firstName = name.first.ifBlank { "NO" },
        middleName = name.middle,
        lastName = name.last.ifBlank { if (name.first.isBlank()) "NAME" else "" },
        crn = input.crn,
        prevCrn = input.prevCrn,
        searchReferenceNumber = input.searchReferenceNumber.ifBlank { null },
        ssId = ssId.toIntOrZero(),
        appVersion = appVersion,
        vehicleInsuranceSubtype = input.policyType.apiSubtype,
        isBreakin = isBreakin.yesNo(),
        isPolicyExist = expiryApiDate.isNotBlank().yesNo(),
        isTpPolicyExists = if (isOdOnly && tpInsurerJson != null) YES else NO,
        isRecommendedVehicle = if (input.crn > 0L) NO else null,
        pospErpId = if (input.crn > 0L) 0 else null,
        quoteOdDiscount = if (input.crn > 0L) "0" else null,
        odDiscPerc = if (input.crn > 0L) 0 else null,
        chassisNumber = premium.chassisNumber,
        enginNumber = premium.engineNumber,
        isFastlaneManufacture = premium.isFastlaneManufacture.yesNo(),
        isFastlaneRegistration = premium.isFastlaneRegistration.yesNo(),
        addonApplied = input.addonApplied.yesNo(),
        vehicleExpectedIdv = expectedIdvJson,
        voluntaryDeductible = input.voluntaryDeductible,
        tpInsurerId = tpInsurerJson,
        customerName = input.customerName.trim(),
        permanentPincode = premium.permanentPincode,
        previousPolicyNumber = premium.previousPolicyNumber,
        vahanCcMin = ccMin,
        vahanCcMax = ccMax,
        vahanCcNormal = premium.vahanCubicCapacity.toIntOrZero(),
        vahanCcSlab = premium.vahanCcSlab,
        vahanSource = premium.vahanSource,
        vahanFull = premium.vahanFull,
        matchVehicleFull = premium.matchVehicleFull
    )
}

/**
 * Builds `quote/premium_initiate` payload for **New Bike** (`product_id = 10`, `vehicle_insurance_type = "new"`),
 * supporting `1CH_4TP` (`OD (1 Yr) + TP (5 Yr)`), `0CH_5TP` (`TP (5 Yr)`), and `1OD_0TP` (`OD (1 Yr)`).
 */
fun buildNewBikePremiumInitiateRequest(
    input: NewBikePremiumInput,
    ssId: String,
    appVersion: String
): BikePremiumInitiateRequest {
    val vehicle = input.vehicle
    val name = splitCustomerName(input.customerName)
    val formattedRto = formatBikeRtoCode(vehicle.rtoCode)
    val isCompany = input.ownershipType == OwnershipType.COMPANY
    val isOdOnly = input.policyType.isOdOnly
    val isZextraPlus = !isCompany && input.isZextraPlus
    val isPaOd = !isCompany && !isZextraPlus && !input.isBundleCpaRsa && input.isPaOd
    val hasExplicitCpaModeFlag =
        input.quoteZextraSwitch || input.quoteInsurerCpa || input.quoteNoCpa
    val effectiveCrn = if (isZextraPlus) 0L else input.crn

    val tpInsurerInt = input.tpInsurerId.trim().toIntOrNull()
    val tpInsurerJson = when {
        !isOdOnly -> null
        tpInsurerInt != null && tpInsurerInt > 0 -> JsonPrimitive(tpInsurerInt)
        input.tpInsurerId.isNotBlank() -> JsonPrimitive(input.tpInsurerId.trim())
        else -> null
    }

    val expectedIdvJson = if (input.isIdvExplicitlyChanged && input.vehicleExpectedIdv > 0) {
        JsonPrimitive(input.vehicleExpectedIdv.toString())
    } else {
        JsonPrimitive(0)
    }

    return BikePremiumInitiateRequest(
        productId = BikeInsuranceApi.BIKE_PRODUCT_ID,
        vehicleId = vehicle.variantId,
        rtoId = vehicle.rtoId,
        vehicleInsuranceType = NEW_BIKE_INSURANCE_TYPE,
        vehicleRegistrationDate = VehicleDateFormatter.toApiDate(vehicle.registrationDate),
        vehicleManfDate = bikeManufactureApiDate(vehicle.manufacturingMonth, vehicle.manufacturingYear),
        policyExpiryDate = "",
        prevInsurerId = JsonPrimitive("0"),
        vehicleRegistrationType = if (isCompany) "corporate" else "individual",
        vehicleNcbCurrent = "0",
        isClaimExists = NO,
        electricalAccessory = input.electricalAccessory,
        nonElectricalAccessory = input.nonElectricalAccessory,
        isFastlaneRto = NO,
        registrationNo = if (formattedRto.isBlank()) "" else formattedRto + NEW_BIKE_REGISTRATION_SUFFIX,
        regnoRtoCode = formattedRto,
        isAntitheftFit = input.isAntitheftFit.yesNo(),
        fuelType = vehicle.fuelType.ifBlank { "PETROL" },
        paOwnerDriverSi = when {
            isZextraPlus -> 0
            input.isBundleCpaRsa || effectiveCrn == 0L || isPaOd -> 1_500_000
            else -> 0
        },
        isPaOd = isPaOd.yesNo(),
        isBundleCpaRsa = if (isZextraPlus) NO else input.isBundleCpaRsa.yesNo(),
        isZextraPaymentDone = input.isZextraPaymentDone.yesNo(),
        isZextraPlus = isZextraPlus.yesNo(),
        zextraUdid = if (isZextraPlus) "" else null,
        odPolicyCrn = if (isZextraPlus) 0L else null,
        odPolicyUdid = if (isZextraPlus) 0L else null,
        odPolicySrn = if (isZextraPlus) 0L else null,
        insurerSelected = if (isZextraPlus) "" else null,
        quoteZextraSwitch = when {
            isZextraPlus -> NO
            hasExplicitCpaModeFlag -> input.quoteZextraSwitch.yesNo()
            else -> null
        },
        quoteInsurerCpa = when {
            isZextraPlus -> NO
            hasExplicitCpaModeFlag -> input.quoteInsurerCpa.yesNo()
            else -> null
        },
        quoteNoCpa = when {
            isZextraPlus -> NO
            hasExplicitCpaModeFlag -> input.quoteNoCpa.yesNo()
            else -> null
        },
        isOptedStandaloneCpa = when {
            isZextraPlus || input.isBundleCpaRsa -> NO
            else -> input.isOptedStandaloneCpa.yesNo()
        },
        isLlOccupants = if (isOdOnly) NO else input.isLlOccupants.yesNo(),
        isPaOccupants = if (isOdOnly) NO else input.isPaOccupants.yesNo(),
        paUnnamedPassengerSi = if (isOdOnly) "0" else input.paUnnamedPassengerSi,
        firstName = name.first.ifBlank { "NO" },
        middleName = name.middle,
        lastName = name.last.ifBlank { if (name.first.isBlank()) "NAME" else "" },
        crn = effectiveCrn,
        prevCrn = input.prevCrn,
        searchReferenceNumber = input.searchReferenceNumber.ifBlank { null },
        ssId = ssId.toIntOrZero(),
        appVersion = appVersion,
        vehicleInsuranceSubtype = input.policyType.apiSubtype,
        isBreakin = NO,
        isPolicyExist = NO,
        isTpPolicyExists = if (isOdOnly && tpInsurerJson != null) YES else NO,
        isRecommendedVehicle = if (effectiveCrn > 0L) NO else null,
        pospErpId = if (effectiveCrn > 0L) 0 else null,
        quoteOdDiscount = if (effectiveCrn > 0L) "0" else null,
        odDiscPerc = if (effectiveCrn > 0L) 0 else null,
        addonApplied = input.addonApplied.yesNo(),
        vehicleExpectedIdv = expectedIdvJson,
        voluntaryDeductible = input.voluntaryDeductible,
        tpInsurerId = tpInsurerJson,
        customerName = input.customerName.trim(),
        permanentPincode = if (
            input.policyType == BikePolicyType.NEW_COMPREHENSIVE_1_5 &&
            input.permanentPincode.isNotBlank()
        ) {
            input.permanentPincode.trim()
        } else {
            null
        }
    )
}

fun formatBikeRtoCode(raw: String): String {
    val compact = raw.uppercase(Locale.ENGLISH).filter { it.isLetterOrDigit() }
    val match = Regex("^([A-Z]{2})(\\d{1,2})").find(compact) ?: return compact
    val (state, district) = match.destructured
    return "$state-${district.padStart(2, '0')}"
}

fun bikeManufactureApiDate(month: String, year: String): String {
    val cleanMonth = month.trim()
    val monthNumber = cleanMonth.toIntOrNull()?.takeIf { it in 1..12 }
        ?: (MONTHS.indexOfFirst { cleanMonth.startsWith(it, ignoreCase = true) } + 1).takeIf { it in 1..12 }
        ?: return ""
    val cleanYear = year.trim().takeIf { it.length == 4 && it.all(Char::isDigit) } ?: return ""
    return "%s-%02d-01".format(Locale.ENGLISH, cleanYear, monthNumber)
}

/** Resolves Two-Wheeler CC range (`0..75`, `75..150`, `150..350`, `350..0`) for Vahan variant filtering. */
fun resolveBikeCcRange(ccRaw: String?): Pair<Int, Int>? {
    val cc = Regex("\\d+(\\.\\d+)?").find(ccRaw.orEmpty())?.value?.toDoubleOrNull() ?: return null
    return when {
        cc <= 0.0 -> null
        cc <= 75.0 -> 0 to 75
        cc <= 150.0 -> 75 to 150
        cc <= 350.0 -> 150 to 350
        else -> 350 to 1000
    }
}

private fun parseBikeCcBounds(slab: String, ccRaw: String): Pair<Int, Int> {
    val toMatch = Regex("(\\d+)_TO_(\\d+)", RegexOption.IGNORE_CASE).find(slab.trim())
    if (toMatch != null) {
        return toMatch.groupValues[1].toInt() to toMatch.groupValues[2].toInt()
    }
    return resolveBikeCcRange(ccRaw) ?: (0 to 0)
}

private fun isBikePolicyExpired(expiryApiDate: String, today: LocalDate): Boolean {
    if (expiryApiDate.isBlank()) return false
    val parsed = runCatching { LocalDate.parse(expiryApiDate) }.getOrNull() ?: return false
    return parsed.isBefore(today)
}

private fun Boolean.yesNo(): String = if (this) YES else NO
private fun String.toIntOrZero(): Int = trim().toIntOrNull() ?: 0
