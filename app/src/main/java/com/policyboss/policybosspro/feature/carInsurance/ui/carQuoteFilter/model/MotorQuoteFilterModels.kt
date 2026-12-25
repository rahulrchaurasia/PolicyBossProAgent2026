package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model

import androidx.compose.runtime.Immutable

enum class FilterCategory(val displayName: String) {
    SET_IDV("Set IDV"),
    ADD_ONS("Add-ons"),
    ADDITIONAL_COVER("Additional Cover"),
    DISCOUNTS("Discounts")
}

enum class ZeroDepClaimLimit(val displayName: String, val shortLabel: String) {
    ONE_CLAIM("1 Claim", "1"),
    TWO_CLAIMS("2 Claim(s)", "2"),
    UNLIMITED_CLAIMS("Unlimited Claim(s)", "Unlimited")
}

@Immutable
data class AddOnFilterItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String
)

@Immutable
data class LiabilityCoverItem(
    val id: String,
    val title: String,
    val minBound: Float = 100f,
    val maxBound: Float = 5000f
)

@Immutable
data class InfoCalloutItem(
    val title: String,
    val description: String
)

@Immutable
data class QuoteFilterState(
    // Set IDV
    val selectedIdv: Float = 71414f,
    val defaultIdv: Float = 71414f,
    val minIdv: Float = 71414f,
    val maxIdv: Float = 234780f,
    val isIdvExplicitlyChanged: Boolean = false,

    // Add-ons
    val selectedAddOnIds: Set<String> = emptySet(),
    val expandedAddOnIds: Set<String> = setOf(MotorQuoteFilterData.ZERO_DEP_ADDON_ID),
    val selectedZeroDepClaimLimit: ZeroDepClaimLimit = ZeroDepClaimLimit.ONE_CLAIM,

    // Liability Covers / Additional Cover
    val selectedLiabilityCoverIds: Set<String> = emptySet(),
    val liabilityCoverRanges: Map<String, ClosedFloatingPointRange<Float>> = mapOf(
        "owner_driver_pa" to 300f..4000f,
        "paid_driver_liability" to 300f..4000f,
        "paid_driver_pa" to 300f..4000f,
        "limited_tp_damage" to 300f..4000f
    ),
    val selectedUnNamedPassengerCover: String? = "No",
    val electricalAccessoriesAmount: String = "0",
    val nonElectricalAccessoriesAmount: String = "0",

    // Discounts
    val antiTheftDevice: Boolean = false,
    val isAaiMember: Boolean = false,
    val garageBenefit: Boolean = false,
    val payAsYouDrive: Boolean = false,
    val odometerReading: String = "",
    val insuredNoOfKms: String = "Upto 5000",
    val voluntaryExcess: String = "No"
) {
    val electricalAmountInt: Int
        get() = electricalAccessoriesAmount.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isElectricalValid: Boolean
        get() {
            val amount = electricalAmountInt
            return amount == 0 || amount in 10000..50000
        }

    val isElectricalActive: Boolean
        get() = electricalAmountInt in 10000..50000

    val nonElectricalAmountInt: Int
        get() = nonElectricalAccessoriesAmount.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isNonElectricalValid: Boolean
        get() {
            val amount = nonElectricalAmountInt
            return amount == 0 || amount in 10000..50000
        }

    val isNonElectricalActive: Boolean
        get() = nonElectricalAmountInt in 10000..50000

    val isAccessoriesValid: Boolean
        get() = isElectricalValid && isNonElectricalValid

    val isOdometerValid: Boolean
        get() = !payAsYouDrive || (
            odometerReading.all { it.isDigit() } &&
                odometerReading.length <= 7
            )

    val isDiscountsValid: Boolean
        get() = !payAsYouDrive || (isOdometerValid && insuredNoOfKms in MotorQuoteFilterData.insuredKmsOptions)

    val isIdvActive: Boolean
        get() = isIdvExplicitlyChanged || (selectedIdv != defaultIdv)

    /** Filters visible in TP-only mode: liability covers and un-named passenger cover. */
    val additionalCoverFilterCount: Int
        get() = additionalCoverFilterCount(isCompany = false)

    fun additionalCoverFilterCount(isCompany: Boolean): Int {
        val visibleLiabilityCount =
            (selectedLiabilityCoverIds - MotorQuoteFilterData.hiddenCoverId(isCompany)).size
        return visibleLiabilityCount +
            if (!selectedUnNamedPassengerCover.isNullOrBlank() && selectedUnNamedPassengerCover != "No") 1 else 0
    }

    val accessoriesFilterCount: Int
        get() = (if (isElectricalActive) 1 else 0) + (if (isNonElectricalActive) 1 else 0)

    /** Count for the Apply button; TP-only counts just Additional Cover, OD-only excludes liability/passenger. */
    fun activeFilterCount(
        additionalCoverOnly: Boolean,
        odOnly: Boolean = false,
        isCompany: Boolean = false
    ): Int = when {
        additionalCoverOnly -> additionalCoverFilterCount(isCompany = isCompany)
        odOnly -> {
            var count = 0
            if (isIdvActive) count++
            count += selectedAddOnIds.size
            count += accessoriesFilterCount
            if (antiTheftDevice) count++
            if (isAaiMember) count++
            if (garageBenefit) count++
            if (payAsYouDrive) count++
            if (voluntaryExcess != "No") count++
            count
        }
        else -> {
            val base = activeFilterCount
            if (MotorQuoteFilterData.hiddenCoverId(isCompany) in selectedLiabilityCoverIds) base - 1 else base
        }
    }

    /** Additional Cover cleared, every other category untouched (Reset in TP-only mode). */
    fun resetAdditionalCover(isCompany: Boolean = false): QuoteFilterState = copy(
        selectedLiabilityCoverIds = emptySet(),
        selectedUnNamedPassengerCover = "No",
        electricalAccessoriesAmount = "0",
        nonElectricalAccessoriesAmount = "0"
    )

    val isOwnerDriverPaCover: Boolean
        get() = selectedLiabilityCoverIds.contains("owner_driver_pa")

    fun sanitizeForOwnership(isCompany: Boolean): QuoteFilterState =
        copy(selectedLiabilityCoverIds = selectedLiabilityCoverIds - MotorQuoteFilterData.hiddenCoverId(isCompany))

    val activeFilterCount: Int
        get() {
            var count = 0
            if (isIdvActive) count++
            count += selectedAddOnIds.size
            count += selectedLiabilityCoverIds.size
            if (!selectedUnNamedPassengerCover.isNullOrBlank() && selectedUnNamedPassengerCover != "No") count++
            if (isElectricalActive) count++
            if (isNonElectricalActive) count++
            if (antiTheftDevice) count++
            if (isAaiMember) count++
            if (garageBenefit) count++
            if (payAsYouDrive) count++
            if (voluntaryExcess != "No") count++
            return count
        }
}

object MotorQuoteFilterData {
    const val ZERO_DEP_ADDON_ID = "addon_zero_dep_cover"

    /** Legal liability to the company's employees (`is_ll_emp`). */
    const val EMPLOYEE_LIABILITY_ID = "ll_employee"

    /** RoadSide Assistance: already part of the Zextra bundle (CPA + RSA), so the two never stay on together. */
    const val ROAD_ASSIST_ADDON_ID = "addon_road_assist_cover"

    val addOnItems = listOf(
        AddOnFilterItem(
            id = "addon_zero_dep_cover",
            title = "Zero Depreciation",
            description = "Pays the full repair cost—no depreciation cuts during claims",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = "addon_road_assist_cover",
            title = "RoadSide Assistance",
            description = "24x7 emergency roadside assistance, towing, and flat tyre service.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = "addon_engine_protector_cover",
            title = "Engine Protection",
            description = "Covers damage to internal engine parts caused by lubrication failure or water ingress.",
            category = "Engine/Mechanical"
        ),
        AddOnFilterItem(
            id = "addon_consumable_cover",
            title = "Consumables",
            description = "Covers consumable items like engine oil, nuts, bolts during repairs.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = "addon_key_lock_cover",
            title = "Key Cover",
            description = "Reimburses cost of key replacement and locksmith charges.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = "addon_tyre_coverage_cover",
            title = "Tyre Cover",
            description = "Covers accidental tyre damage, puncture, and replacement.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = "addon_ncb_protection_cover",
            title = "NCB Protect",
            description = "Protects your No Claim Bonus discount even after a claim.",
            category = "Discount Protection"
        ),
        AddOnFilterItem(
            id = "addon_invoice_price_cover",
            title = "Invoice Cover",
            description = "Return to invoice cover pays the original car invoice value upon total loss.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = "addon_daily_allowance_cover",
            title = "Daily Allowance",
            description = "Provides daily conveyance allowance while your car is in the garage.",
            category = "Convenience"
        ),
        AddOnFilterItem(
            id = "addon_personal_belonging_loss_cover",
            title = "Loss of Personal Belonging",
            description = "Covers loss or damage to personal belongings inside the insured car.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = "addon_emergency_transport_hotel",
            title = "Emerg Transport & Hotel",
            description = "Covers emergency transport and overnight hotel expenses after breakdown or accident.",
            category = "Convenience"
        ),
        AddOnFilterItem(
            id = "addon_accident_shield_cover",
            title = "Accident Shield",
            description = "Provides additional financial protection against accidental injuries.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = "addon_hydrostatic_lock_cover",
            title = "Hydrostatic Lock",
            description = "Protects against water ingress causing hydrostatic lock in the engine.",
            category = "Engine/Mechanical"
        ),
        AddOnFilterItem(
            id = "addon_inconvenience_allowance_cover",
            title = "Inconvenience Allowance",
            description = "Compensates for travel inconvenience during vehicle repair.",
            category = "Convenience"
        ),
        AddOnFilterItem(
            id = "addon_mandatory_deduction_protect",
            title = "Mandatory Deduction Protect",
            description = "Waives mandatory deductible charges during claim settlement.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = "addon_passenger_assistance_cover",
            title = "Passenger Assistance",
            description = "Provides medical and travel assistance for passengers in an emergency.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = "addon_legal_assistance_cover",
            title = "Legal Assistance",
            description = "Covers legal advice and representation expenses following an accident.",
            category = "Protection"
        )
    )

    val liabilityCallouts = listOf(
        InfoCalloutItem(
            title = "Owner Driver PA Cover",
            description = "Financial cover for the owner-driver in case of accidental death or permanent disability."
        ),
        InfoCalloutItem(
            title = "Paid Driver Cover",
            description = "Protects your hired driver against accidental bodily injuries during duty."
        ),
        InfoCalloutItem(
            title = "Passenger Protection",
            description = "Safeguards all named or unnamed passengers riding in the insured vehicle."
        ),
        InfoCalloutItem(
            title = "Third Party Property Damage",
            description = "Limits or enhances liability coverage for damages caused to third party property."
        )
    )

    val additionalCoverItems = listOf(
        LiabilityCoverItem("owner_driver_pa", "Mandatory Personal Accident Cover For Owner-Insured"),
        LiabilityCoverItem("ll_occupants", "Legal Liability For Occupants"),
        LiabilityCoverItem(EMPLOYEE_LIABILITY_ID, "Employee Legal Liability")
    )

    /** Owner-driver PA is for an individual owner only, employee liability for a company only. */
    fun hiddenCoverId(isCompany: Boolean): String =
        if (isCompany) "owner_driver_pa" else EMPLOYEE_LIABILITY_ID

    fun additionalCoverItemsFor(isCompany: Boolean): List<LiabilityCoverItem> =
        additionalCoverItems.filter { it.id != hiddenCoverId(isCompany) }

    val liabilityItems = additionalCoverItems

    val unNamedPassengerOptions = listOf("No", "₹ 50,000", "₹ 1,00,000", "₹ 2,00,000")

    val insuredKmsOptions = listOf("Upto 5000", "Upto 7500", "Upto 10000", "Unlimited")

    val voluntaryExcessOptions = listOf("No", "2,500", "5,000", "7,500", "15,000")
}
