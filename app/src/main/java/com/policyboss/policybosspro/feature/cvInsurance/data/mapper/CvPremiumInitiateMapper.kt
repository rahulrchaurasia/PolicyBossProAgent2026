package com.policyboss.policybosspro.feature.cvInsurance.data.mapper

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.VehicleDateFormatter
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.formatRegistrationNumber
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.splitCustomerName
import com.policyboss.policybosspro.feature.carInsurance.model.MotorFormRules
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.VehiclePremiumData
import com.policyboss.policybosspro.feature.cvInsurance.data.api.CvInsuranceApi
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumInitiateRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumInitiateRequest.Companion.NO
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumInitiateRequest.Companion.YES
import com.policyboss.policybosspro.feature.cvInsurance.model.CvRenewPremiumInput
import com.policyboss.policybosspro.feature.cvInsurance.model.NewCvPremiumInput
import java.time.LocalDate
import java.util.Locale
import kotlinx.serialization.json.JsonPrimitive

private const val NEW_CV_INSURANCE_TYPE = "new"
private const val RENEW_CV_INSURANCE_TYPE = "renew"
private const val NO_NUMBER_REGISTRATION_SUFFIX = "-AA-1234"
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * Builds `quote/premium_initiate` payload for **Renew CV** (`product_id = 12`, `vehicle_insurance_type = "renew"`),
 * strictly matching `docs/cv_insurance_spec.md`.
 */
fun buildCvRenewPremiumInitiateRequest(
    input: CvRenewPremiumInput,
    ssId: String,
    fbaId: String = "0",
    appVersion: String,
    today: LocalDate = LocalDate.now()
): CvPremiumInitiateRequest {
    val premium = input.lookup?.premiumData ?: VehiclePremiumData()
    val name = splitCustomerName(input.customerName)
    val formattedRto = formatCvRtoCode(input.rtoCode)
    val lookupRegNo = formatRegistrationNumber(input.lookup?.registrationNumber.orEmpty())
    val regNo = when {
        lookupRegNo.isNotBlank() -> lookupRegNo
        formattedRto.isBlank() -> ""
        else -> formattedRto + NO_NUMBER_REGISTRATION_SUFFIX
    }
    val isCompany = input.ownershipType == OwnershipType.COMPANY
    val isTpOnly = input.policyType.isTpOnly
    val isPaOd = !isCompany && input.isPaOd

    val previousPolicy = MotorFormRules.previousPolicy(
        hasExistingPolicy = input.hasExistingPolicy,
        expiryDate = input.policyExpiryDate,
        previousInsurerId = input.previousInsurerId,
        ncbPercent = input.ncbPercent,
        hasClaim = input.hasClaim,
        isTpOnly = isTpOnly,
        today = today
    )
    // The lookup's exact day is kept while the month and year on screen are still the lookup's.
    val manufactureDate = cvManufactureApiDate(input.manufacturingMonth, input.manufacturingYear).let { onScreen ->
        premium.manufactureDateApi.takeIf { onScreen.isBlank() || it.take(7) == onScreen.take(7) } ?: onScreen
    }

    val expectedIdvJson = if (input.isIdvExplicitlyChanged && input.vehicleExpectedIdv > 0) {
        JsonPrimitive(input.vehicleExpectedIdv.toString())
    } else {
        JsonPrimitive(0)
    }

    return CvPremiumInitiateRequest(
        productId = CvInsuranceApi.CV_PRODUCT_ID,
        vehicleId = input.variantId,
        rtoId = input.rtoId,
        vehicleInsuranceType = RENEW_CV_INSURANCE_TYPE,
        vehicleRegistrationDate = VehicleDateFormatter.toApiDate(input.registrationDate)
            .ifBlank { premium.registrationDateApi },
        vehicleManfDate = manufactureDate,
        policyExpiryDate = previousPolicy.expiryDateApi,
        prevInsurerId = JsonPrimitive(previousPolicy.insurerId),
        vehicleRegistrationType = if (isCompany) "corporate" else "individual",
        vehicleNcbCurrent = previousPolicy.ncb,
        isClaimExists = previousPolicy.hasClaim.yesNo(),
        electricalAccessory = input.electricalAccessory,
        nonElectricalAccessory = input.nonElectricalAccessory,
        isFastlaneRto = premium.isFastlaneRto.yesNo(),
        registrationNo = regNo,
        regnoRtoCode = regNo.split('-').take(2).takeIf { it.size == 2 }?.joinToString("-").orEmpty(),
        isLlpd = input.isLlpd.yesNo(),
        isAntitheftFit = input.isAntitheftFit.yesNo(),
        fuelType = input.fuelType,
        isLlEmp = isCompany.yesNo(),
        isExternalBifuel = input.externalBifuelType.isNotBlank().yesNo(),
        externalBifuelType = input.externalBifuelType,
        externalBifuelValue = input.externalBifuelValue,
        paOwnerDriverSi = JsonPrimitive(if (isPaOd || input.crn == 0L) 1_500_000 else 0),
        isPaOd = isPaOd.yesNo(),
        isHavingValidDl = isPaOd.yesNo(),
        isOptedStandaloneCpa = (!isPaOd).yesNo(),
        paPaidDriverSi = input.paPaidDriverSi,
        paUnnamedPassengerSi = input.paUnnamedPassengerSi,
        firstName = name.first.ifBlank { "NO" },
        middleName = name.middle,
        lastName = name.last.ifBlank { if (name.first.isBlank()) "NAME" else "" },
        crn = input.crn,
        prevCrn = input.prevCrn,
        searchReferenceNumber = input.searchReferenceNumber.ifBlank { null },
        ssId = ssId.toIntOrZero(),
        fbaId = fbaId.toIntOrZero(),
        appVersion = appVersion,
        vehicleInsuranceSubtype = input.policyType.apiSubtype,
        isBreakin = previousPolicy.isBreakin.yesNo(),
        isPolicyExist = previousPolicy.exists.yesNo(),
        isTpPolicyExists = NO,
        isRecommendedVehicle = if (input.crn > 0L) NO else null,
        pospErpId = if (input.crn > 0L) 0 else null,
        quoteOdDiscount = if (input.crn > 0L) "0" else null,
        chassisNumber = premium.chassisNumber,
        enginNumber = premium.engineNumber,
        isFastlaneManufacture = premium.isFastlaneManufacture.yesNo(),
        isFastlaneRegistration = premium.isFastlaneRegistration.yesNo(),
        addonApplied = input.addonApplied.yesNo(),
        selectedAddons = input.selectedAddons.takeIf { it.isNotEmpty() },
        vehicleExpectedIdv = expectedIdvJson,
        voluntaryDeductible = input.voluntaryDeductible,
        isTppd = input.isTppd.yesNo(),
        puccNumber = input.puccNumber,
        puccEndDate = VehicleDateFormatter.toApiDate(input.puccEndDate).ifBlank { input.puccEndDate },
        customerName = input.customerName.trim(),
        permanentPincode = premium.permanentPincode.takeIf { it.isNotBlank() },
        previousPolicyNumber = premium.previousPolicyNumber.takeIf { it.isNotBlank() },
        // CV-specific fields
        imt23 = input.imt23.yesNo(),
        cleanerLl = input.cleanerLl.yesNo(),
        coolieLl = input.coolieLl.yesNo(),
        conductorLl = input.conductorLl.yesNo(),
        empPa = input.empPa.yesNo(),
        otherUse = input.otherUse.yesNo(),
        ownPremises = input.ownPremises.yesNo(),
        geographicalareaext = input.geographicalAreaExt.yesNo(),
        additionaltowing = input.additionalTowing.yesNo(),
        fibreglasstankfitted = input.fibreGlassTankFitted.yesNo(),
        fairingPayingPassenger = input.fairPayingPassenger.yesNo(),
        nonFairingPayingPassenger = input.nonFairPayingPassenger.yesNo(),
        mudguard = input.mudguard?.yesNo(),
        vehicleClass = input.vehicleClass,
        vehicleSubClass = input.vehicleSubClass,
        vehicleClassCode = input.vehicleClassCode,
        vehicleSubClassType = input.vehicleSubClassType,
        vahanSource = premium.vahanSource.takeIf { it.isNotBlank() },
        vahanFull = premium.vahanFull.takeIf { it.isNotBlank() }?.let { raw ->
            val vahanWeight = input.vahanGvw.takeIf { it > 0 } ?: input.grossVehicleWeight
            if (vahanWeight > 0) {
                raw.replace(Regex("\\|\\d+\\s*CC$", RegexOption.IGNORE_CASE), "|${vahanWeight}GVW")
            } else {
                raw
            }
        },
        matchVehicleFull = premium.matchVehicleFull.takeIf { it.isNotBlank() }?.let { raw ->
            if (input.grossVehicleWeight > 0) {
                raw.replace(Regex("\\|\\d+\\s*CC$", RegexOption.IGNORE_CASE), "|${input.grossVehicleWeight} GVW")
            } else {
                raw
            }
        }
    )
}

/**
 * Builds `quote/premium_initiate` payload for **New CV** (`product_id = 12`, `vehicle_insurance_type = "new"`),
 * strictly matching `docs/cv_insurance_spec.md` (supports `1CH_0TP` and `0CH_1TP`).
 */
fun buildNewCvPremiumInitiateRequest(
    input: NewCvPremiumInput,
    ssId: String,
    fbaId: String = "0",
    appVersion: String
): CvPremiumInitiateRequest {
    val vehicle = input.vehicle
    val name = splitCustomerName(input.customerName)
    val formattedRto = formatCvRtoCode(vehicle.rtoCode)
    val isCompany = input.ownershipType == OwnershipType.COMPANY
    val isPaOd = !isCompany && input.isPaOd

    val expectedIdvJson = if (input.isIdvExplicitlyChanged && input.vehicleExpectedIdv > 0) {
        JsonPrimitive(input.vehicleExpectedIdv.toString())
    } else {
        JsonPrimitive(0)
    }

    // Per docs/cv_insurance_spec.md: initial New CV landing sends "100000" (string);
    // quote-screen re-init sends 1500000 (int) when CPA is active or 0 otherwise.
    val paOwnerDriverJson = if (input.isInitialLandingCall && input.crn == 0L) {
        JsonPrimitive("100000")
    } else {
        JsonPrimitive(if (isPaOd) 1_500_000 else 0)
    }

    return CvPremiumInitiateRequest(
        productId = CvInsuranceApi.CV_PRODUCT_ID,
        vehicleId = vehicle.variantId,
        rtoId = vehicle.rtoId,
        vehicleInsuranceType = NEW_CV_INSURANCE_TYPE,
        vehicleRegistrationDate = VehicleDateFormatter.toApiDate(vehicle.registrationDate),
        vehicleManfDate = cvManufactureApiDate(vehicle.manufacturingMonth, vehicle.manufacturingYear),
        policyExpiryDate = "",
        prevInsurerId = JsonPrimitive("0"),
        vehicleRegistrationType = if (isCompany) "corporate" else "individual",
        vehicleNcbCurrent = "0",
        isClaimExists = NO,
        electricalAccessory = input.electricalAccessory,
        nonElectricalAccessory = input.nonElectricalAccessory,
        isFastlaneRto = NO,
        registrationNo = if (formattedRto.isBlank()) "" else formattedRto + NO_NUMBER_REGISTRATION_SUFFIX,
        regnoRtoCode = formattedRto,
        isLlpd = input.isLlpd.yesNo(),
        isAntitheftFit = input.isAntitheftFit.yesNo(),
        fuelType = vehicle.fuelType,
        isLlEmp = isCompany.yesNo(),
        isExternalBifuel = input.externalBifuelType.isNotBlank().yesNo(),
        externalBifuelType = input.externalBifuelType,
        externalBifuelValue = input.externalBifuelValue,
        paOwnerDriverSi = paOwnerDriverJson,
        isPaOd = isPaOd.yesNo(),
        isOptedStandaloneCpa = input.isOptedStandaloneCpa.yesNo(),
        paPaidDriverSi = input.paPaidDriverSi,
        paUnnamedPassengerSi = input.paUnnamedPassengerSi,
        firstName = name.first.ifBlank { "NO" },
        middleName = name.middle,
        lastName = name.last.ifBlank { if (name.first.isBlank()) "NAME" else "" },
        crn = input.crn,
        prevCrn = input.prevCrn,
        searchReferenceNumber = input.searchReferenceNumber.ifBlank { null },
        ssId = ssId.toIntOrZero(),
        fbaId = fbaId.toIntOrZero(),
        appVersion = appVersion,
        vehicleInsuranceSubtype = input.policyType.apiSubtype,
        isBreakin = NO,
        isPolicyExist = NO,
        isTpPolicyExists = NO,
        isRecommendedVehicle = if (input.crn > 0L) NO else null,
        pospErpId = if (input.crn > 0L) 0 else null,
        quoteOdDiscount = if (input.crn > 0L) "0" else null,
        addonApplied = input.addonApplied.yesNo(),
        selectedAddons = input.selectedAddons.takeIf { it.isNotEmpty() },
        vehicleExpectedIdv = expectedIdvJson,
        voluntaryDeductible = input.voluntaryDeductible,
        isTppd = input.isTppd.yesNo(),
        customerName = input.customerName.trim(),
        // CV-specific fields
        imt23 = input.imt23.yesNo(),
        cleanerLl = input.cleanerLl.yesNo(),
        coolieLl = input.coolieLl.yesNo(),
        conductorLl = input.conductorLl.yesNo(),
        empPa = input.empPa.yesNo(),
        otherUse = input.otherUse.yesNo(),
        ownPremises = input.ownPremises.yesNo(),
        geographicalareaext = input.geographicalAreaExt.yesNo(),
        additionaltowing = input.additionalTowing.yesNo(),
        fibreglasstankfitted = input.fibreGlassTankFitted.yesNo(),
        fairingPayingPassenger = input.fairPayingPassenger.yesNo(),
        nonFairingPayingPassenger = input.nonFairPayingPassenger.yesNo(),
        mudguard = input.mudguard?.yesNo(),
        vehicleClass = if (input.crn > 0L || vehicle.vehicleClass.isNotBlank()) vehicle.vehicleClass else "",
        vehicleSubClass = if (input.crn > 0L || vehicle.vehicleSubClass.isNotBlank()) vehicle.vehicleSubClass else "",
        vehicleClassCode = if (input.crn > 0L || vehicle.vehicleClassCode != null) vehicle.vehicleClassCode else null,
        vehicleSubClassType = vehicle.vehicleSubClassType
    )
}

fun formatCvRtoCode(raw: String): String {
    val compact = raw.uppercase(Locale.ENGLISH).filter { it.isLetterOrDigit() }
    val match = Regex("^([A-Z]{2})(\\d{1,2})").find(compact) ?: return compact
    val (state, district) = match.destructured
    return "$state-${district.padStart(2, '0')}"
}

fun cvManufactureApiDate(month: String, year: String): String {
    val cleanMonth = month.trim()
    val monthNumber = cleanMonth.toIntOrNull()?.takeIf { it in 1..12 }
        ?: (MONTHS.indexOfFirst { cleanMonth.startsWith(it, ignoreCase = true) } + 1).takeIf { it in 1..12 }
        ?: return ""
    val cleanYear = year.trim().takeIf { it.length == 4 && it.all(Char::isDigit) } ?: return ""
    return "%s-%02d-01".format(Locale.ENGLISH, cleanYear, monthNumber)
}

private fun Boolean.yesNo(): String = if (this) YES else NO
private fun String.toIntOrZero(): Int = trim().toIntOrNull() ?: 0
