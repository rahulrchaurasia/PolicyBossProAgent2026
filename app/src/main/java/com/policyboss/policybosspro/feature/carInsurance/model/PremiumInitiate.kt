package com.policyboss.policybosspro.feature.carInsurance.model

import androidx.compose.runtime.Immutable

/**
 * The form values `quote/premium_initiate` needs on top of the vahan lookup.
 * Built from [NewCarUiState] by [NewCarUiState.toPremiumInitiateInput].
 */
@Immutable
data class PremiumInitiateInput(
    val vehicle: VehicleInfoDomain,
    val customerName: String,
    val ownershipType: OwnershipType,
    val policyType: PolicyType,
    /** NCB percent without the sign: `0`, `20`, `25` ... */
    val ncbPercent: String,
    /** Previous-policy expiry as shown on the form (`dd-MMM-yyyy`); blank when unknown. */
    val policyExpiryDate: String,
    val previousInsurerId: String,
    val tpInsurerId: String,
    val hasExistingPolicy: Boolean = true,
    /**
     * Value for `is_claim_exists`: the "made any claim" radio for OD / Comprehensive,
     * always true for TP Only, expired > 90 days, or when there is no existing policy.
     */
    val hasClaim: Boolean = false,
    val isPaOd: Boolean = false,
    val paOwnerDriverSi: Int = 0,
    val isBundleCpaRsa: Boolean = false,
    val isZextraPaymentDone: Boolean = false,
    val isLlpd: Boolean = false,
    val isLlOccupants: Boolean = false,
    /** Employee Legal Liability, company cars only. */
    val isLlEmp: Boolean = false,
    /** Externally fitted kit: `cng` / `lpg`; blank when there is none. */
    val externalBifuelType: String = "",
    val externalBifuelValue: String = "0",
    val isPaOccupants: Boolean = false,
    val isOptedStandaloneCpa: Boolean = false,
    val paPaidDriverSi: String = "0",
    val isTppd: Boolean = false,
    val paUnnamedPassengerSi: String = "0",
    val electricalAccessory: Int = 0,
    val nonElectricalAccessory: Int = 0,
    val vehicleExpectedIdv: Int = 0,
    val addonApplied: Boolean = false,
    /** Zero Dep claim limit: "1", "2", "Unlimited", or "0" when Zero Dep is not selected. */
    val zdNoOfClaim: String = "0",
    val isAntitheftFit: Boolean = false,
    val isAaiMember: Boolean = false,
    val isGarageBenefit: Boolean = false,
    val payAsYouDrive: Boolean = false,
    val odometerRed: Int = 0,
    val insuredNoOfKms: String = "0",
    val voluntaryDeductible: String = "0",
    /**
     * `crn` for premium_initiate: 0 starts a new customer (new search, variant change);
     * otherwise the CRN from the previous premium_initiate response is reused.
     */
    val crn: Long = 0,
    /**
     * `prev_crn`: same as [crn] once a CRN exists; 0 for a variant change; null = left out
     * (first quote, new search).
     */
    val prevCrn: Long? = null,
    /** `search_reference_number`: the latest response's SRN; blank = field left out. */
    val searchReferenceNumber: String = ""
)

/**
 * `is_pa_od` for premium_initiate: Insurer CPA is priced into the quotes only for an individual
 * owner with the Insurer CPA option (OD Only included: the toggle value is sent as-is and the
 * view model moves OD back to No CPA after the call). A change of this value needs a re-quote.
 */
fun NewCarUiState.sendsInsurerCpa(): Boolean =
    !isCompany && cpaCoverageOption == CpaCoverageOption.INSURER_CPA

fun NewCarUiState.toPremiumInitiateInput(vehicle: VehicleInfoDomain): PremiumInitiateInput =
    PremiumInitiateInput(
        vehicle = vehicle,
        customerName = customerName.trim().ifBlank { vehicle.ownerName },
        ownershipType = ownershipType,
        policyType = policyType,
        hasExistingPolicy = shouldShowExistingPolicySection && hasExistingPolicy,
        ncbPercent = if (shouldShowClaimAndNcb) selectedNcb?.value.orEmpty().ifBlank { "0" } else "0",
        policyExpiryDate = if (shouldShowExpiryDate) policyExpiryDate else "",
        previousInsurerId = if (shouldShowPreviousInsurer) {
            selectedInsurer?.value.orEmpty().ifBlank { vehicle.previousInsurerId }
        } else {
            "0"
        },
        tpInsurerId = if (shouldShowTpInsurer) selectedTpInsurer?.value.orEmpty() else "",
        hasClaim = when {
            !shouldShowExistingPolicySection -> false // new car
            !hasExistingPolicy -> true // web parity: Existing Policy = No sends is_claim_exists = "yes"
            isPolicyExpiredOver90Days -> true // web parity: expired > 90 days sends is_claim_exists = "yes"
            policyType == PolicyType.TP_ONLY -> true
            else -> shouldShowClaimAndNcb && hasClaim
        },
        isPaOd = sendsInsurerCpa(),
        paOwnerDriverSi = if (sendsInsurerCpa()) 1_500_000 else 0,
        isBundleCpaRsa = !isCompany && cpaCoverageOption == CpaCoverageOption.ZEXTRA_SWITCH,
        isZextraPaymentDone = false,
        isLlpd = if (isOdOnlyFilter) false else appliedQuoteFilter.selectedLiabilityCoverIds.contains("paid_driver_liability"),
        isLlOccupants = if (isOdOnlyFilter) false else appliedQuoteFilter.selectedLiabilityCoverIds.contains("ll_occupants"),
        isLlEmp = isCompany && !isOdOnlyFilter &&
            appliedQuoteFilter.selectedLiabilityCoverIds.contains(
                com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData.EMPLOYEE_LIABILITY_ID
            ),
        externalBifuelType = when {
            fuel.trim().equals(FuelVariantCatalog.EXTERNAL_FITTED_CNG, ignoreCase = true) -> "cng"
            fuel.trim().equals(FuelVariantCatalog.EXTERNAL_FITTED_LPG, ignoreCase = true) -> "lpg"
            else -> ""
        },
        externalBifuelValue = if (showExternalKitField) externalKitValue.ifBlank { "0" } else "0",
        isPaOccupants = if (isOdOnlyFilter) false else {
            !appliedQuoteFilter.selectedUnNamedPassengerCover.isNullOrBlank() &&
                !appliedQuoteFilter.selectedUnNamedPassengerCover.equals("No", ignoreCase = true)
        },
        isOptedStandaloneCpa = cpaCoverageOption != CpaCoverageOption.NO_CPA,
        paPaidDriverSi = if (!isOdOnlyFilter && appliedQuoteFilter.selectedLiabilityCoverIds.contains("paid_driver_pa")) {
            "100000"
        } else {
            "0"
        },
        isTppd = if (isOdOnlyFilter) false else appliedQuoteFilter.selectedLiabilityCoverIds.contains("limited_tp_damage"),
        paUnnamedPassengerSi = if (isOdOnlyFilter) "0" else {
            appliedQuoteFilter.selectedUnNamedPassengerCover
                ?.takeIf { !it.equals("No", ignoreCase = true) }
                ?.filter { it.isDigit() }
                ?.ifBlank { "0" } ?: "0"
        },
        electricalAccessory = appliedQuoteFilter.electricalAmountInt,
        nonElectricalAccessory = appliedQuoteFilter.nonElectricalAmountInt,
        vehicleExpectedIdv = if (appliedQuoteFilter.isIdvExplicitlyChanged) {
            appliedQuoteFilter.selectedIdv.toInt()
        } else {
            0
        },
        addonApplied = appliedQuoteFilter.selectedAddOnIds.isNotEmpty(),
        zdNoOfClaim = if (appliedQuoteFilter.selectedAddOnIds.contains(
                com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData.ZERO_DEP_ADDON_ID
            )
        ) {
            appliedQuoteFilter.selectedZeroDepClaimLimit.shortLabel
        } else {
            "0"
        },
        isAntitheftFit = if (isTpOnlyFilter) false else appliedQuoteFilter.antiTheftDevice,
        isAaiMember = if (isTpOnlyFilter) false else appliedQuoteFilter.isAaiMember,
        isGarageBenefit = if (isTpOnlyFilter) false else appliedQuoteFilter.garageBenefit,
        payAsYouDrive = if (isTpOnlyFilter) false else appliedQuoteFilter.payAsYouDrive,
        odometerRed = if (!isTpOnlyFilter && appliedQuoteFilter.payAsYouDrive) {
            appliedQuoteFilter.odometerReading.filter { it.isDigit() }.toIntOrNull() ?: 0
        } else {
            0
        },
        insuredNoOfKms = if (!isTpOnlyFilter && appliedQuoteFilter.payAsYouDrive) {
            when (appliedQuoteFilter.insuredNoOfKms) {
                "Upto 5000" -> "5000"
                "Upto 7500" -> "7500"
                "Upto 10000" -> "10000"
                "Unlimited" -> "Unlimited"
                else -> "0"
            }
        } else {
            "0"
        },
        voluntaryDeductible = if (isTpOnlyFilter) {
            "0"
        } else {
            appliedQuoteFilter.voluntaryExcess
                .takeIf { !it.equals("No", ignoreCase = true) }
                ?.filter { it.isDigit() }
                ?.ifBlank { "0" } ?: "0"
        },
        crn = requestCrn,
        prevCrn = when {
            requestCrn > 0L -> requestCrn
            isVariantRestart -> 0L
            else -> null
        },
        searchReferenceNumber = requestSearchReference
    )

/**
 * What the app keeps from `quote/premium_initiate`: the search reference for the follow-up
 * quote APIs and the CRN shown on the results screen.
 */
@Immutable
data class PremiumInitiateResult(
    val crn: String,
    val requestUniqueId: String
)
