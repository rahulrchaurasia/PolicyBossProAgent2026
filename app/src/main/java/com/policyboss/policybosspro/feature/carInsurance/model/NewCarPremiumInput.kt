package com.policyboss.policybosspro.feature.carInsurance.model

import androidx.compose.runtime.Immutable

// =====================================================================
// NEW CAR quote input (CarEntryMode.NEW_CAR)
//
// Kept apart from the renewal input on purpose: renewal is priced from the vahan lookup
// ([PremiumInitiateInput] + `buildPremiumInitiateRequest`), a new car from the form only
// ([NewCarPremiumInput] + `buildNewCarPremiumInitiateRequest`). Nothing here changes renewal.
// =====================================================================

/**
 * The two policy choices for a new car and their `vehicle_insurance_subtype`, as the
 * PolicyBoss website sends them (`motor-adv2.js`, Product_id 1, ProductTypeNewrenew "new").
 * [quoteFilterType] drives the results-screen filters (TP shows Additional Cover only).
 */
enum class NewCarPolicyType(
    val label: String,
    val apiSubtype: String,
    val quoteFilterType: PolicyType
) {
    /** Third party for 3 years. */
    TP_3_YEAR("TP (3 Yr)", "0CH_3TP", PolicyType.TP_ONLY),

    /** Own damage for 1 year + third party for 3 years (the default). */
    OD_1_YEAR_TP_3_YEAR("OD (1 Yr) + TP (3 Yr)", "1CH_2TP", PolicyType.COMPREHENSIVE);

    companion object {
        val DEFAULT = OD_1_YEAR_TP_3_YEAR

        /** Form label -> type; an unknown label falls back to the filter type, then the default. */
        fun from(label: String?, filterType: PolicyType): NewCarPolicyType =
            entries.firstOrNull { it.label.equals(label?.trim(), ignoreCase = true) }
                ?: if (filterType == PolicyType.TP_ONLY) TP_3_YEAR else DEFAULT
    }
}

/** What the New Car form says about the vehicle (there is no vahan record for a new car). */
@Immutable
data class NewCarVehicle(
    /** `vehicle_id`: the variant picked in Car Details. */
    val variantId: Int,
    /** `rto_id`: `VehicleCity_Id` of the RTO picked from rto_list. */
    val rtoId: Int,
    /** RTO code as listed (`MH01`, `MH-01`); turned into `MH-01` for the request. */
    val rtoCode: String,
    val fuelType: String,
    /** Form registration date, `dd-MMM-yyyy`. */
    val registrationDate: String,
    /** Form manufacturing month (`Dec`) and year (`2026`). */
    val manufacturingMonth: String,
    val manufacturingYear: String
)

/**
 * Everything `quote/premium_initiate` needs for a new car. The cover / filter / CPA / CRN
 * values are the same user choices renewal sends, read from the same state.
 */
@Immutable
data class NewCarPremiumInput(
    val vehicle: NewCarVehicle,
    val customerName: String,
    val ownershipType: OwnershipType,
    val policyType: NewCarPolicyType,
    val isPaOd: Boolean = false,
    val paOwnerDriverSi: Int = 0,
    val isBundleCpaRsa: Boolean = false,
    val isOptedStandaloneCpa: Boolean = false,
    val isLlpd: Boolean = false,
    val isLlOccupants: Boolean = false,
    val isLlEmp: Boolean = false,
    val externalBifuelType: String = "",
    val externalBifuelValue: String = "0",
    val isPaOccupants: Boolean = false,
    val paPaidDriverSi: String = "0",
    val isTppd: Boolean = false,
    val paUnnamedPassengerSi: String = "0",
    val electricalAccessory: Int = 0,
    val nonElectricalAccessory: Int = 0,
    val vehicleExpectedIdv: Int = 0,
    val addonApplied: Boolean = false,
    val zdNoOfClaim: String = "0",
    val isAntitheftFit: Boolean = false,
    val isAaiMember: Boolean = false,
    val isGarageBenefit: Boolean = false,
    val payAsYouDrive: Boolean = false,
    val odometerRed: Int = 0,
    val insuredNoOfKms: String = "0",
    val voluntaryDeductible: String = "0",
    val crn: Long = 0,
    val prevCrn: Long? = null,
    val searchReferenceNumber: String = ""
)

/**
 * Builds the new-car input from the form, or null when the form has no numeric variant id or
 * no RTO id (the request cannot be priced without them; nothing is filled in).
 *
 * The cover / filter / CPA / CRN choices are taken from [toPremiumInitiateInput] so new car and
 * renewal follow one set of rules for them. Its vehicle-based values (NCB, claim, expiry,
 * insurer) are NOT used: a new car has no previous policy.
 */
fun NewCarUiState.toNewCarPremiumInput(): NewCarPremiumInput? {
    val variant = numericVariantId() ?: return null
    val (rtoId, rtoCode) = formRto() ?: return null

    val choices = toPremiumInitiateInput(NO_VAHAN_VEHICLE)
    return NewCarPremiumInput(
        vehicle = NewCarVehicle(
            variantId = variant,
            rtoId = rtoId,
            rtoCode = rtoCode,
            fuelType = fuel,
            registrationDate = registrationDate,
            manufacturingMonth = manufacturingMonth,
            manufacturingYear = manufacturingYear
        ),
        customerName = customerName.trim(),
        ownershipType = ownershipType,
        policyType = NewCarPolicyType.from(selectedPolicyType, policyType),
        isPaOd = choices.isPaOd,
        paOwnerDriverSi = choices.paOwnerDriverSi,
        isBundleCpaRsa = choices.isBundleCpaRsa,
        isOptedStandaloneCpa = choices.isOptedStandaloneCpa,
        isLlpd = choices.isLlpd,
        isLlOccupants = choices.isLlOccupants,
        isLlEmp = choices.isLlEmp,
        externalBifuelType = choices.externalBifuelType,
        externalBifuelValue = choices.externalBifuelValue,
        isPaOccupants = choices.isPaOccupants,
        paPaidDriverSi = choices.paPaidDriverSi,
        isTppd = choices.isTppd,
        paUnnamedPassengerSi = choices.paUnnamedPassengerSi,
        electricalAccessory = choices.electricalAccessory,
        nonElectricalAccessory = choices.nonElectricalAccessory,
        vehicleExpectedIdv = choices.vehicleExpectedIdv,
        addonApplied = choices.addonApplied,
        zdNoOfClaim = choices.zdNoOfClaim,
        isAntitheftFit = choices.isAntitheftFit,
        isAaiMember = choices.isAaiMember,
        isGarageBenefit = choices.isGarageBenefit,
        payAsYouDrive = choices.payAsYouDrive,
        odometerRed = choices.odometerRed,
        insuredNoOfKms = choices.insuredNoOfKms,
        voluntaryDeductible = choices.voluntaryDeductible,
        crn = choices.crn,
        prevCrn = choices.prevCrn,
        searchReferenceNumber = choices.searchReferenceNumber
    )
}

private fun NewCarUiState.numericVariantId(): Int? =
    variantId.trim().takeIf { id -> id.isNotEmpty() && id.all { it.isDigit() } }?.toIntOrNull()

/** `VehicleCity_Id` and RTO code (`MH01`) of the RTO picked on the form; null without a usable id. */
private fun NewCarUiState.formRto(): Pair<Int, String>? {
    val rto = selectedRtoItem?.takeIf { it.vehicleCityId > 0 }
    val rtoId = rto?.vehicleCityId
        ?: selectedRto?.value?.trim()?.toIntOrNull()?.takeIf { it > 0 }
        ?: return null
    val rtoCode = rto?.vehicleCityRtoCode ?: selectedRto?.label?.substringBefore(" ").orEmpty()
    return rtoId to rtoCode
}

/**
 * "Continue without car number" (an existing car, so `renew`): the vehicle for
 * [toPremiumInitiateInput] built from the form alone. There is no vahan record, so no vahan
 * value is set and the registration number is the website's `<RTO>-AA-1234`. Null when the form
 * has no numeric variant id or RTO id; nothing is filled in.
 */
fun NewCarUiState.toFormVehicleInfo(): VehicleInfoDomain? {
    val variant = numericVariantId() ?: return null
    val (rtoId, rtoCode) = formRto() ?: return null
    return NO_VAHAN_VEHICLE.copy(
        registrationNumber = rtoCode.uppercase().filter { it.isLetterOrDigit() }
            .let { if (it.isBlank()) "" else "${it}AA1234" },
        makeName = make,
        modelName = model,
        variantName = this.variant,
        fuelType = fuel,
        modelId = modelId,
        variantId = variant.toString(),
        fuelId = fuelId,
        cubicCapacity = cubicCapacity,
        rtoCode = rtoId.toString(),
        rtoName = selectedRtoItem?.rtoCity.orEmpty(),
        registrationDate = registrationDate,
        manufacturingMonth = manufacturingMonth,
        manufacturingYear = manufacturingYear
    )
}

/**
 * Only used to read the user's cover choices through [toPremiumInitiateInput]; every vehicle
 * value is blank and none of it reaches the new-car request. Also the blank base of
 * [toFormVehicleInfo].
 */
private val NO_VAHAN_VEHICLE = VehicleInfoDomain(
    registrationNumber = "",
    vahanSummary = "",
    ownerName = "",
    makeName = "",
    modelName = "",
    variantName = "",
    fuelType = "",
    modelId = "",
    variantId = "",
    fuelId = "",
    cubicCapacity = "",
    rtoCode = "",
    rtoName = "",
    registrationDate = "",
    manufacturingMonth = "",
    manufacturingYear = "",
    previousInsurerId = "",
    previousInsurerName = "",
    policyExpiryDate = "",
    vehicleDetailId = ""
)
