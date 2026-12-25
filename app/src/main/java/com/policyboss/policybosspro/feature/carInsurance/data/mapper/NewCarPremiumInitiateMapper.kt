package com.policyboss.policybosspro.feature.carInsurance.data.mapper

import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest.Companion.NO
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest.Companion.YES
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarPremiumInput
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType

// =====================================================================
// premium_initiate for a NEW CAR (CarEntryMode.NEW_CAR)
//
// Separate from the renewal builder (`buildPremiumInitiateRequest`), which stays unchanged.
// Values follow the PolicyBoss website's new-car request (motor-adv2.js, ProductTypeNewrenew
// "new"): no previous policy, no break-in, NCB 0, no vahan data.
// =====================================================================

/** `vehicle_insurance_type` for a new car (renewal sends `renew`). */
const val NEW_CAR_INSURANCE_TYPE = "new"

/** The website's registration number for a car without one: `<RTO>-AA-1234`. */
private const val NEW_CAR_REGISTRATION_SUFFIX = "-AA-1234"

/** Builds the `quote/premium_initiate` body for a new car from the form ([input]). Pure. */
fun buildNewCarPremiumInitiateRequest(
    input: NewCarPremiumInput,
    ssId: String,
    appVersion: String,
    fbaId: String = ""
): PremiumInitiateRequest {
    val vehicle = input.vehicle
    val name = splitCustomerName(input.customerName)
    val rtoCode = formatNewCarRtoCode(vehicle.rtoCode)
    val isCompany = input.ownershipType == OwnershipType.COMPANY

    return PremiumInitiateRequest(
        vehicleId = vehicle.variantId,
        rtoId = vehicle.rtoId,
        vehicleInsuranceType = NEW_CAR_INSURANCE_TYPE,
        vehicleInsuranceSubtype = input.policyType.apiSubtype,
        vehicleRegistrationDate = VehicleDateFormatter.toApiDate(vehicle.registrationDate),
        vehicleManfDate = manufactureApiDate(null, vehicle.manufacturingMonth, vehicle.manufacturingYear),
        // No previous policy for a new car
        policyExpiryDate = "",
        prevInsurerId = 0,
        tpInsurerId = null,
        isTpPolicyExists = null,
        // Left out unless the car has an externally fitted kit
        isExternalBifuel = if (input.externalBifuelType.isNotBlank()) YES else null,
        externalBifuelType = input.externalBifuelType,
        externalBifuelValue = input.externalBifuelValue,
        previousPolicyNumber = "",
        isPolicyExist = NO,
        isBreakin = NO,
        isClaimExists = NO,
        vehicleNcbCurrent = "0",
        vehicleRegistrationType = if (isCompany) "corporate" else "individual",
        // No registration number yet: the backend expects the RTO code with AA-1234
        registrationNo = if (rtoCode.isBlank()) "" else rtoCode + NEW_CAR_REGISTRATION_SUFFIX,
        regnoRtoCode = rtoCode,
        // No vahan record
        isFastlaneRto = NO,
        isFastlaneManufacture = NO,
        isFastlaneRegistration = NO,
        chassisNumber = "",
        enginNumber = "",
        permanentPincode = "",
        vahanCcMin = null,
        vahanCcMax = null,
        vahanCcNormal = null,
        vahanCcSlab = null,
        vahanSource = null,
        vahanFull = null,
        matchVehicleFull = null,
        fuelType = vehicle.fuelType,
        firstName = name.first,
        middleName = name.middle,
        lastName = name.last,
        customerName = input.customerName.trim(),
        ssId = ssId.trim().toIntOrNull() ?: 0,
        fbaId = fbaId.trim().toIntOrNull() ?: 0,
        appVersion = appVersion,
        // Cover choices: same rules as renewal
        crn = input.crn,
        prevCrn = input.prevCrn,
        searchReferenceNumber = input.searchReferenceNumber.ifBlank { null },
        isPaOd = if (isCompany) NO else input.isPaOd.yesNo(),
        paOwnerDriverSi = if (input.crn == 0L) {
            1_500_000
        } else if (isCompany || !input.isPaOd) {
            0
        } else {
            input.paOwnerDriverSi
        },
        isBundleCpaRsa = if (isCompany) NO else input.isBundleCpaRsa.yesNo(),
        isOptedStandaloneCpa = input.isOptedStandaloneCpa.yesNo(),
        isLlpd = input.isLlpd.yesNo(),
        isLlOccupants = input.isLlOccupants.yesNo(),
        isLlEmp = if (input.isLlEmp) YES else null,
        isPaOccupants = input.isPaOccupants.yesNo(),
        paPaidDriverSi = input.paPaidDriverSi,
        isTppd = input.isTppd.yesNo(),
        paUnnamedPassengerSi = input.paUnnamedPassengerSi,
        electricalAccessory = input.electricalAccessory,
        nonElectricalAccessory = input.nonElectricalAccessory,
        vehicleExpectedIdv = input.vehicleExpectedIdv,
        addonApplied = input.addonApplied.yesNo(),
        zdNoOfClaim = input.zdNoOfClaim,
        isAntitheftFit = input.isAntitheftFit.yesNo(),
        isAaiMember = input.isAaiMember.yesNo(),
        isGarageBenefit = input.isGarageBenefit.yesNo(),
        payAsYouDrive = input.payAsYouDrive.yesNo(),
        odometerRed = input.odometerRed,
        insuredNoOfKms = input.insuredNoOfKms,
        voluntaryDeductible = input.voluntaryDeductible
    )
}

/** `MH01`, `MH-01`, `mh 1` -> `MH-01`; anything else is returned compacted and upper-cased. */
fun formatNewCarRtoCode(raw: String): String {
    val compact = raw.uppercase().filter { it.isLetterOrDigit() }
    val match = Regex("^([A-Z]{2})(\\d{1,2})$").find(compact) ?: return compact
    val (state, district) = match.destructured
    return "$state-${district.padStart(2, '0')}"
}

private fun Boolean.yesNo(): String = if (this) YES else NO
