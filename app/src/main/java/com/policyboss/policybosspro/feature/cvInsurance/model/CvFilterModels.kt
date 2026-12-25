package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.AddOnFilterItem
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.LiabilityCoverItem

enum class CvFilterCategory(val displayName: String) {
    SET_IDV("Set IDV"),
    ADD_ONS("Add-ons"),
    ADDITIONAL_COVER("Additional Cover"),
    DISCOUNTS("Discounts")
}

@Immutable
data class CvQuoteFilterState(
    // Set IDV
    val selectedIdv: Float = 0f,
    val defaultIdv: Float = 0f,
    val minIdv: Float = 0f,
    val maxIdv: Float = 0f,
    val isIdvExplicitlyChanged: Boolean = false,

    // Add-ons (7 CV add-ons, Tyre Cover instead of Bike's Hydrostatic Lock)
    val selectedAddOnIds: Set<String> = emptySet(),

    // Additional Covers (15 CV controls)
    val selectedLiabilityCoverIds: Set<String> = emptySet(),
    val cleanerLl: Boolean = false,
    val geographicalAreaExt: Boolean = false,
    val additionalTowing: Boolean = false,
    val fibreGlassTankFitted: Boolean = false,
    val imt23: Boolean = false,
    val empPa: Boolean = false,
    val coolieLl: Boolean = false,
    val conductorLl: Boolean = false,
    val fairPayingPassenger: Boolean = false,
    val nonFairPayingPassenger: Boolean = false,
    val selectedUnnamedPassengerPa: String = "No",
    val electricalAccessoriesAmount: String = "0",
    val nonElectricalAccessoriesAmount: String = "0",

    // Discounts (exact live web CV Discounts: Anti Theft Device, Other Use, Own Premises, Voluntary Excess)
    val antiTheftDevice: Boolean = false,
    val otherUse: Boolean = false,
    val ownPremises: Boolean = false,
    val voluntaryExcess: String = "No"
) {
    val electricalAmountInt: Int
        get() = electricalAccessoriesAmount.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isElectricalValid: Boolean
        get() {
            val amount = electricalAmountInt
            return amount == 0 || amount in CvQuoteFilterData.ACCESSORY_MIN..CvQuoteFilterData.ACCESSORY_MAX
        }

    val isElectricalActive: Boolean
        get() = electricalAmountInt in CvQuoteFilterData.ACCESSORY_MIN..CvQuoteFilterData.ACCESSORY_MAX

    val nonElectricalAmountInt: Int
        get() = nonElectricalAccessoriesAmount.filter { it.isDigit() }.toIntOrNull() ?: 0

    val isNonElectricalValid: Boolean
        get() {
            val amount = nonElectricalAmountInt
            return amount == 0 || amount in CvQuoteFilterData.ACCESSORY_MIN..CvQuoteFilterData.ACCESSORY_MAX
        }

    val isNonElectricalActive: Boolean
        get() = nonElectricalAmountInt in CvQuoteFilterData.ACCESSORY_MIN..CvQuoteFilterData.ACCESSORY_MAX

    val isAccessoriesValid: Boolean
        get() = isElectricalValid && isNonElectricalValid

    val isIdvActive: Boolean
        get() = isIdvExplicitlyChanged || (defaultIdv > 0f && selectedIdv != defaultIdv)

    val isOwnerDriverPaSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(CvQuoteFilterData.COVER_OWNER_DRIVER_PA)

    val isPaidDriverLlSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(CvQuoteFilterData.COVER_PAID_DRIVER_LL)

    val isPaidDriverPaSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(CvQuoteFilterData.COVER_PAID_DRIVER_PA)

    val isTppdSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(CvQuoteFilterData.COVER_LIMITED_TP_DAMAGE)

    val isMudguardSelected: Boolean
        get() = selectedLiabilityCoverIds.contains(CvQuoteFilterData.COVER_MUDGUARD)

    val accessoriesFilterCount: Int
        get() = (if (isElectricalActive) 1 else 0) + (if (isNonElectricalActive) 1 else 0)

    fun additionalCoverFilterCount(isCompany: Boolean): Int {
        val liabilityCount = if (isCompany) {
            (selectedLiabilityCoverIds - CvQuoteFilterData.COVER_OWNER_DRIVER_PA).size
        } else {
            selectedLiabilityCoverIds.size
        }
        val radioCoversCount = listOf(
            cleanerLl,
            geographicalAreaExt,
            additionalTowing,
            fibreGlassTankFitted,
            imt23,
            empPa,
            coolieLl,
            conductorLl,
            fairPayingPassenger,
            nonFairPayingPassenger
        ).count { it }
        val unnamedCount = if (selectedUnnamedPassengerPa != "No") 1 else 0
        return liabilityCount + radioCoversCount + unnamedCount + accessoriesFilterCount
    }

    fun activeFilterCount(isTpOnly: Boolean, isCompany: Boolean): Int = when {
        isTpOnly -> additionalCoverFilterCount(isCompany = isCompany)
        else -> {
            var count = 0
            if (isIdvActive) count++
            count += selectedAddOnIds.size
            count += additionalCoverFilterCount(isCompany = isCompany)
            if (antiTheftDevice) count++
            if (otherUse) count++
            if (ownPremises) count++
            if (voluntaryExcess != "No") count++
            count
        }
    }

    fun sanitizeForOwnership(isCompany: Boolean): CvQuoteFilterState =
        if (isCompany && isOwnerDriverPaSelected) {
            copy(selectedLiabilityCoverIds = selectedLiabilityCoverIds - CvQuoteFilterData.COVER_OWNER_DRIVER_PA)
        } else {
            this
        }
}

object CvQuoteFilterData {
    /** Per `docs/cv_insurance_spec.md`, CV accessory min is 10,000 (Bike is 5,000). */
    const val ACCESSORY_MIN = 10_000
    const val ACCESSORY_MAX = 50_000

    const val COVER_OWNER_DRIVER_PA = "owner_driver_pa"
    const val COVER_PAID_DRIVER_LL = "paid_driver_liability"
    const val COVER_PAID_DRIVER_PA = "paid_driver_pa"
    const val COVER_LIMITED_TP_DAMAGE = "limited_tp_damage"
    const val COVER_MUDGUARD = "mudguard"

    const val ZERO_DEP_ADDON_ID = "addon_zero_dep_cover"
    const val ROAD_ASSIST_ADDON_ID = "addon_road_assist_cover"
    const val ENGINE_ADDON_ID = "addon_engine_protector_cover"
    const val CONSUMABLES_ADDON_ID = "addon_consumable_cover"
    const val TYRE_ADDON_ID = "addon_tyre_coverage_cover"
    const val INVOICE_ADDON_ID = "addon_invoice_price_cover"
    const val LEGAL_ASSISTANCE_ADDON_ID = "addon_legal_assistance_cover"

    /** Exact 7 CV add-ons matching PolicyBoss CV web quote card order. */
    val addOnItems: List<AddOnFilterItem> = listOf(
        AddOnFilterItem(
            id = ZERO_DEP_ADDON_ID,
            title = "Zero Depreciation",
            description = "Covers full cost of replaced commercial vehicle parts without depreciation.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = ROAD_ASSIST_ADDON_ID,
            title = "RoadSide Assistance",
            description = "24x7 emergency roadside assistance, towing, and breakdown help.",
            category = "Repairs & Wear"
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
            id = TYRE_ADDON_ID,
            title = "Tyre Cover",
            description = "Covers accidental damage, cuts, bursts, or bulges to commercial vehicle tyres.",
            category = "Repairs & Wear"
        ),
        AddOnFilterItem(
            id = INVOICE_ADDON_ID,
            title = "Invoice Cover",
            description = "Return to invoice cover pays original on-road price on total loss or theft.",
            category = "Protection"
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
            id = COVER_PAID_DRIVER_LL,
            title = "Paid Driver Legal Liability"
        ),
        LiabilityCoverItem(
            id = COVER_PAID_DRIVER_PA,
            title = "Paid Driver PA Cover"
        ),
        LiabilityCoverItem(
            id = COVER_LIMITED_TP_DAMAGE,
            title = "Limited 3rd Party Damage of 6,000"
        ),
        LiabilityCoverItem(
            id = COVER_MUDGUARD,
            title = "Mudguard"
        )
    )

    val unnamedPassengerPaOptions: List<String> = listOf("No", "₹ 50,000", "₹ 1,00,000", "₹ 2,00,000")

    val voluntaryExcessOptions: List<String> = listOf("No", "₹2,500", "₹5,000", "₹7,500", "₹15,000")

    fun unnamedPaToApiAmount(option: String?): String = when {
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
