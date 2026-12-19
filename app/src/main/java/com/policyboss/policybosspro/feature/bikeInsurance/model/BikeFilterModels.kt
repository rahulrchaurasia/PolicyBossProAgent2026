package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.AddOnFilterItem
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.LiabilityCoverItem

enum class BikeFilterCategory(val displayName: String) {
    SET_IDV("Set IDV"),
    ADD_ONS("Add-ons"),
    ADDITIONAL_COVER("Additional Cover"),
    DISCOUNTS("Discounts")
}

@Immutable
data class BikeQuoteFilterState(
    // Set IDV
    val selectedIdv: Float = 64447f,
    val defaultIdv: Float = 64447f,
    val minIdv: Float = 46436f,
    val maxIdv: Float = 114266f,
    val isIdvExplicitlyChanged: Boolean = false,

    // Add-ons (7 Bike add-ons)
    val selectedAddOnIds: Set<String> = emptySet(),

    // Additional Cover
    val selectedLiabilityCoverIds: Set<String> = emptySet(),
    val selectedOccupantPaCover: String = "No",
    val electricalAccessoriesAmount: String = "0",
    val nonElectricalAccessoriesAmount: String = "0",

    // Discounts
    val antiTheftDevice: Boolean = false,
    val voluntaryExcess: String = "No"
) {
    val electricalAmountInt: Int
        get() = electricalAccessoriesAmount.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isElectricalValid: Boolean
        get() {
            val amount = electricalAmountInt
            return amount == 0 || amount in BikeQuoteFilterData.ACCESSORY_MIN..BikeQuoteFilterData.ACCESSORY_MAX
        }

    val isElectricalActive: Boolean
        get() = electricalAmountInt in BikeQuoteFilterData.ACCESSORY_MIN..BikeQuoteFilterData.ACCESSORY_MAX

    val nonElectricalAmountInt: Int
        get() = nonElectricalAccessoriesAmount.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isNonElectricalValid: Boolean
        get() {
            val amount = nonElectricalAmountInt
            return amount == 0 || amount in BikeQuoteFilterData.ACCESSORY_MIN..BikeQuoteFilterData.ACCESSORY_MAX
        }

    val isNonElectricalActive: Boolean
        get() = nonElectricalAmountInt in BikeQuoteFilterData.ACCESSORY_MIN..BikeQuoteFilterData.ACCESSORY_MAX

    val isAccessoriesValid: Boolean
        get() = isElectricalValid && isNonElectricalValid

    val isIdvActive: Boolean
        get() = isIdvExplicitlyChanged || (selectedIdv != defaultIdv)

    val isOwnerDriverPaSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(BikeQuoteFilterData.COVER_OWNER_DRIVER_PA)

    val isOccupantsLlSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(BikeQuoteFilterData.COVER_OCCUPANTS_LL)

    val accessoriesFilterCount: Int
        get() = (if (isElectricalActive) 1 else 0) + (if (isNonElectricalActive) 1 else 0)

    fun additionalCoverFilterCount(isCompany: Boolean, isOdOnly: Boolean = false): Int {
        if (isOdOnly) return accessoriesFilterCount
        val liabilityCount = if (isCompany) {
            (selectedLiabilityCoverIds - BikeQuoteFilterData.COVER_OWNER_DRIVER_PA).size
        } else {
            selectedLiabilityCoverIds.size
        }
        val occupantPaCount = if (selectedOccupantPaCover != "No") 1 else 0
        return liabilityCount + occupantPaCount + accessoriesFilterCount
    }

    fun activeFilterCount(
        isTpOnly: Boolean,
        isOdOnly: Boolean,
        isCompany: Boolean
    ): Int = when {
        isTpOnly -> additionalCoverFilterCount(isCompany = isCompany, isOdOnly = false)
        isOdOnly -> {
            var count = 0
            if (isIdvActive) count++
            count += selectedAddOnIds.size
            count += accessoriesFilterCount
            if (antiTheftDevice) count++
            if (voluntaryExcess != "No") count++
            count
        }
        else -> {
            var count = 0
            if (isIdvActive) count++
            count += selectedAddOnIds.size
            count += additionalCoverFilterCount(isCompany = isCompany, isOdOnly = false)
            if (antiTheftDevice) count++
            if (voluntaryExcess != "No") count++
            count
        }
    }

    fun sanitizeForOwnership(isCompany: Boolean): BikeQuoteFilterState =
        if (isCompany && isOwnerDriverPaSelected) {
            copy(selectedLiabilityCoverIds = selectedLiabilityCoverIds - BikeQuoteFilterData.COVER_OWNER_DRIVER_PA)
        } else {
            this
        }

    fun resetForTpOnly(): BikeQuoteFilterState = copy(
        selectedLiabilityCoverIds = emptySet(),
        selectedOccupantPaCover = "No",
        electricalAccessoriesAmount = "0",
        nonElectricalAccessoriesAmount = "0"
    )
}

object BikeQuoteFilterData {
    const val ACCESSORY_MIN = 5_000
    const val ACCESSORY_MAX = 50_000

    const val COVER_OWNER_DRIVER_PA = "owner_driver_pa"
    const val COVER_OCCUPANTS_LL = "occupants_ll"

    const val ZERO_DEP_ADDON_ID = "addon_zero_dep_cover"
    const val ROAD_ASSIST_ADDON_ID = "addon_road_assist_cover"
    const val INVOICE_ADDON_ID = "addon_invoice_price_cover"
    const val HYDROSTATIC_ADDON_ID = "addon_hydrostatic_lock_cover"
    const val ENGINE_ADDON_ID = "addon_engine_protector_cover"
    const val CONSUMABLES_ADDON_ID = "addon_consumable_cover"
    const val LEGAL_ASSISTANCE_ADDON_ID = "addon_legal_assistance_cover"

    /**
     * Exact 7 Bike add-ons captured from the web "Addons: Select Addons" list in display order.
     */
    val addOnItems: List<AddOnFilterItem> = listOf(
        AddOnFilterItem(
            id = ZERO_DEP_ADDON_ID,
            title = "Zero Depreciation",
            description = "Covers full cost of replaced bike parts without deducting depreciation.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = ROAD_ASSIST_ADDON_ID,
            title = "RoadSide Assistance",
            description = "24x7 emergency roadside assistance, towing, and flat tyre help.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = INVOICE_ADDON_ID,
            title = "Invoice Cover",
            description = "Return to invoice cover pays original on-road price on total loss or theft.",
            category = "Protection"
        ),
        AddOnFilterItem(
            id = HYDROSTATIC_ADDON_ID,
            title = "Hydrostatic Lock",
            description = "Covers engine damage caused by water ingress or hydrostatic lock.",
            category = "Engine/Mechanical"
        ),
        AddOnFilterItem(
            id = ENGINE_ADDON_ID,
            title = "Engine Protection",
            description = "Covers consequential damage to internal engine and gearbox parts.",
            category = "Engine/Mechanical"
        ),
        AddOnFilterItem(
            id = CONSUMABLES_ADDON_ID,
            title = "Consumables",
            description = "Covers engine oil, nuts, bolts, washers, and other consumables during repairs.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = LEGAL_ASSISTANCE_ADDON_ID,
            title = "Legal Assistance",
            description = "Covers legal advice and representation expenses after an accident.",
            category = "Protection"
        )
    )

    val additionalCoverItems: List<LiabilityCoverItem> = listOf(
        LiabilityCoverItem(
            id = COVER_OWNER_DRIVER_PA,
            title = "Mandatory Personal Accident Cover For Owner-Insured"
        ),
        LiabilityCoverItem(
            id = COVER_OCCUPANTS_LL,
            title = "Legal Liability For Occupants"
        )
    )

    val occupantPaOptions: List<String> = listOf("No", "₹ 50,000", "₹ 1,00,000", "₹ 2,00,000")

    val voluntaryExcessOptions: List<String> = listOf("No", "₹500", "₹750", "₹1,000", "₹1,500", "₹3,000")

    fun occupantPaToApiAmount(option: String?): String = when {
        option.isNullOrBlank() || option.equals("No", ignoreCase = true) -> "0"
        option.contains("50") -> "50000"
        option.contains("1,00") || option.contains("100") -> "100000"
        option.contains("2,00") || option.contains("200") -> "200000"
        else -> "0"
    }

    fun voluntaryExcessToApiAmount(option: String?): String = when {
        option.isNullOrBlank() || option.equals("No", ignoreCase = true) -> "0"
        else -> option.filter { it.isDigit() }.ifBlank { "0" }
    }
}
