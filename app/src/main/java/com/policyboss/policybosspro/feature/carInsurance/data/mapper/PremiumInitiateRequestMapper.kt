package com.policyboss.policybosspro.feature.carInsurance.data.mapper

import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest.Companion.NO
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest.Companion.YES
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateInput
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale

// =====================================================================
// premium_initiate: input -> request
// =====================================================================

/**
 * Builds the `quote/premium_initiate` body from the vahan lookup ([PremiumInitiateInput.vehicle])
 * and the form choices. Pure: [today] is passed in so the expiry-date rules are testable.
 */
fun buildPremiumInitiateRequest(
    input: PremiumInitiateInput,
    ssId: String,
    appVersion: String,
    today: LocalDate,
    fbaId: String = ""
): PremiumInitiateRequest {
    val vehicle = input.vehicle
    val premium = vehicle.premiumData
    val name = splitCustomerName(input.customerName)
    val registrationNo = formatRegistrationNumber(vehicle.registrationNumber)
    val ccRange = vahanCcRange(premium.vahanCcSlab)

    // The form field is pre-filled from Pyp_Policy_Expiry_Date and may have been edited;
    // clamp multi-year TP expiry dates (>12 months ahead) to year-end to match web parity.
    val rawExpiryDate = VehicleDateFormatter.toApiDate(input.policyExpiryDate)
    val expiryDate = normalizePolicyExpiryDate(rawExpiryDate, today)
    // Break-in: previous policy expiry is before today
    val isBreakin = isPolicyExpired(expiryDate, today).yesNo()

    val isTpRequote = input.policyType == PolicyType.TP_ONLY && input.crn > 0L

    return PremiumInitiateRequest(
        // 0 for a new search or a variant change; otherwise the CRN of the previous response
        // (results-screen re-quotes and the Edit flow keep the same customer)
        crn = input.crn,
        // = crn once a CRN exists (re-quotes, filters, Edit); 0 for a variant change;
        // left out for a first quote / new search
        prevCrn = input.prevCrn,
        // Same rules as crn: left out for a new search / variant change, else the latest SRN
        searchReferenceNumber = input.searchReferenceNumber.ifBlank { null },
        vehicleId = vehicle.variantId.toIntOrZero(),
        rtoId = vehicle.rtoCode.toIntOrZero(),
        vehicleRegistrationDate = premium.registrationDateApi
            .ifBlank { VehicleDateFormatter.toApiDate(vehicle.registrationDate) },
        vehicleManfDate = premium.manufactureDateApi
            .ifBlank { manufactureApiDate(null, vehicle.manufacturingMonth, vehicle.manufacturingYear) },
        policyExpiryDate = expiryDate,
        prevInsurerId = input.previousInsurerId.toIntOrZero(),
        vehicleRegistrationType = when (input.ownershipType) {
            OwnershipType.INDIVIDUAL -> "individual"
            OwnershipType.COMPANY -> "corporate"
        },
        vehicleNcbCurrent = input.ncbPercent.filter { it.isDigit() }.ifBlank { "0" },
        isClaimExists = input.hasClaim.yesNo(),
        isPaOd = if (input.ownershipType == OwnershipType.COMPANY) NO else input.isPaOd.yesNo(),
        paOwnerDriverSi = if (input.crn == 0L) {
            1_500_000
        } else if (input.ownershipType == OwnershipType.COMPANY || !input.isPaOd) {
            0
        } else {
            input.paOwnerDriverSi
        },
        isLlpd = input.isLlpd.yesNo(),
        isLlOccupants = input.isLlOccupants.yesNo(),
        isPaOccupants = input.isPaOccupants.yesNo(),
        isAntitheftFit = input.isAntitheftFit.yesNo(),
        isAaiMember = input.isAaiMember.yesNo(),
        isGarageBenefit = input.isGarageBenefit.yesNo(),
        payAsYouDrive = input.payAsYouDrive.yesNo(),
        odometerRed = input.odometerRed,
        insuredNoOfKms = input.insuredNoOfKms,
        voluntaryDeductible = input.voluntaryDeductible,
        isOptedStandaloneCpa = input.isOptedStandaloneCpa.yesNo(),
        isBundleCpaRsa = if (input.ownershipType == OwnershipType.COMPANY) NO else input.isBundleCpaRsa.yesNo(),
        isZextraPaymentDone = input.isZextraPaymentDone.yesNo(),
        paPaidDriverSi = input.paPaidDriverSi,
        isTppd = input.isTppd.yesNo(),
        paUnnamedPassengerSi = input.paUnnamedPassengerSi,
        electricalAccessory = input.electricalAccessory,
        nonElectricalAccessory = input.nonElectricalAccessory,
        isFastlaneRto = premium.isFastlaneRto.yesNo(),
        registrationNo = registrationNo,
        regnoRtoCode = registrationNo.split('-').take(2).takeIf { it.size == 2 }?.joinToString("-").orEmpty(),
        fuelType = vehicle.fuelType,
        firstName = name.first,
        middleName = name.middle,
        lastName = name.last,
        ssId = ssId.toIntOrZero(),
        fbaId = fbaId.toIntOrZero(),
        subFbaId = 0,
        appVersion = appVersion,
        vehicleInsuranceSubtype = input.policyType.apiSubtype,
        isBreakin = isBreakin,
        // Expiry date is only filled when "Do you have existing policy?" is Yes
        isPolicyExist = expiryDate.isNotBlank().yesNo(),
        isTpPolicyExists = if (input.policyType == PolicyType.OD_ONLY) null else NO,
        isLlEmp = if (isTpRequote) NO else null,
        isRecommendedVehicle = if (isTpRequote) NO else null,
        pospErpId = if (isTpRequote) "" else null,
        quoteOdDiscount = if (isTpRequote) "0" else null,
        chassisNumber = premium.chassisNumber,
        enginNumber = premium.engineNumber,
        isFastlaneManufacture = premium.isFastlaneManufacture.yesNo(),
        isFastlaneRegistration = premium.isFastlaneRegistration.yesNo(),
        puccNumber = premium.pucNumber,
        puccEndDate = premium.pucExpiryDateApi,
        tpInsurerId = if (input.policyType == PolicyType.OD_ONLY) {
            input.tpInsurerId.toIntOrZero().takeIf { it > 0 }
        } else {
            null
        },
        customerName = input.customerName.trim(),
        permanentPincode = premium.permanentPincode,
        previousPolicyNumber = premium.previousPolicyNumber,
        addonApplied = input.addonApplied.yesNo(),
        zdNoOfClaim = input.zdNoOfClaim,
        vehicleExpectedIdv = input.vehicleExpectedIdv,
        vahanCcMin = ccRange.first,
        vahanCcMax = ccRange.second,
        vahanCcNormal = premium.vahanCubicCapacity.toIntOrZero(),
        vahanCcSlab = premium.vahanCcSlab,
        vahanSource = premium.vahanSource,
        vahanFull = premium.vahanFull,
        matchVehicleFull = premium.matchVehicleFull
    )
}

/** Name parts for `first_name` / `middle_name` / `last_name`. */
data class CustomerNameParts(val first: String, val middle: String, val last: String)

/**
 * `VIJAYKUMAR` -> (VIJAYKUMAR, "", ""); `VIJAYKUMAR PAWAR` -> (VIJAYKUMAR, "", PAWAR);
 * `VIJAYKUMAR J PAWAR` -> (VIJAYKUMAR, J, PAWAR). Inner words all go to middle.
 */
fun splitCustomerName(fullName: String): CustomerNameParts {
    val words = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when (words.size) {
        0 -> CustomerNameParts("", "", "")
        1 -> CustomerNameParts(words[0], "", "")
        2 -> CustomerNameParts(words[0], "", words[1])
        else -> CustomerNameParts(words.first(), words.subList(1, words.lastIndex).joinToString(" "), words.last())
    }
}

/** `MH01BB0197` -> `MH-01-BB-0197`; unrecognised formats are returned compacted. */
fun formatRegistrationNumber(raw: String): String {
    val compact = raw.compactRegistration()
    val match = Regex("^([A-Z]{2})(\\d{1,2})([A-Z]{0,3})(\\d{1,4})$").find(compact) ?: return compact
    val (state, district, series, number) = match.destructured
    return listOf(state, district.padStart(2, '0'), series, number).filter { it.isNotBlank() }.joinToString("-")
}

/**
 * `vahan_cc_min` / `vahan_cc_max` for an IRDAI private-car TP slab:
 * `0_TO_1000` -> 600..1000, `1000_TO_1500` -> 1000..1500, `1500_ABOVE` / `1500_TO_9999` -> 1500..null.
 * Any other `<min>_TO_<max>` slab is parsed as-is; unknown -> 0..0.
 */
fun vahanCcRange(slab: String): Pair<Int, Int?> {
    val value = slab.trim().uppercase(Locale.ENGLISH)
    return when (value) {
        "0_TO_1000" -> 600 to 1000
        "1000_TO_1500" -> 1000 to 1500
        "1500_ABOVE", "1500_TO_9999" -> 1500 to null
        else -> Regex("^(\\d+)_TO_(\\d+)$").find(value)
            ?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() }
            ?: (0 to 0)
    }
}

/**
 * Clamps multi-year TP expiry dates (more than 12 months in the future, e.g. 2028-07-03 on a
 * 2025 car) to the end of the current year (`YYYY-12-31`), matching the PolicyBoss web flow.
 */
internal fun normalizePolicyExpiryDate(expiryDateApi: String, today: LocalDate): String {
    if (expiryDateApi.isBlank()) return ""
    return try {
        val parsed = LocalDate.parse(expiryDateApi)
        if (parsed.isAfter(today.plusMonths(12))) {
            LocalDate.of(today.year, 12, 31).toString()
        } else {
            expiryDateApi
        }
    } catch (_: DateTimeParseException) {
        expiryDateApi
    }
}

/** True when [expiryDateApi] (`yyyy-MM-dd`) is before [today]; blank/invalid -> false. */
fun isPolicyExpired(expiryDateApi: String, today: LocalDate): Boolean {
    if (expiryDateApi.isBlank()) return false
    return try {
        LocalDate.parse(expiryDateApi).isBefore(today)
    } catch (_: DateTimeParseException) {
        false
    }
}

private fun Boolean.yesNo(): String = if (this) YES else NO

private fun String.toIntOrZero(): Int = trim().toIntOrNull() ?: trim().toDoubleOrNull()?.toInt() ?: 0

// =====================================================================
// premium_initiate: response -> result
// =====================================================================

/**
 * Keeps only the search reference and CRN. Returns null without a `Request_Unique_Id`,
 * since premium_summary / premium_list_db cannot be called without it.
 */
fun PremiumInitiateResponseDto.toPremiumInitiateResult(): PremiumInitiateResult? {
    val searchReference = summary?.requestUniqueId?.trim().orEmpty()
    if (searchReference.isBlank()) return null
    return PremiumInitiateResult(
        crn = summary?.crn?.takeIf { it > 0 }?.toString().orEmpty(),
        requestUniqueId = searchReference
    )
}

data class InitiateValidationError(
    val title: String,
    val message: String,
    val referenceToken: String? = null
)

/**
 * Extracts business validation error details when `premium_initiate` returns
 * `"Status": "VALIDATION"` (e.g. searching for renewal more than a month before expiry).
 * Separates any `TOKEN-*` correlation entry from the user-facing message.
 */
fun PremiumInitiateResponseDto.toInitiateValidationError(): InitiateValidationError? {
    if (!status.equals("VALIDATION", ignoreCase = true)) return null

    val entries: List<String> = when (val raw = details) {
        is JsonArray -> raw.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
        is JsonPrimitive -> listOfNotNull(raw.contentOrNull?.trim())
        else -> emptyList()
    }.filter { it.isNotBlank() }

    val referenceToken = entries.firstOrNull { it.startsWith("TOKEN-", ignoreCase = true) }
    val userLines = entries.filterNot { it.startsWith("TOKEN-", ignoreCase = true) }
    val rawMsg = msg?.trim()?.takeIf { it.isNotBlank() }
    val message = userLines.joinToString("\n")
        .ifBlank { rawMsg.orEmpty() }
        .ifBlank { MotorQuoteMessages.VALIDATION_FALLBACK }
    val title = rawMsg
        ?.takeUnless { it.equals("Not Valid Request", ignoreCase = true) }
        ?: MotorQuoteMessages.TITLE_VALIDATION

    return InitiateValidationError(
        title = title,
        message = message,
        referenceToken = referenceToken
    )
}
