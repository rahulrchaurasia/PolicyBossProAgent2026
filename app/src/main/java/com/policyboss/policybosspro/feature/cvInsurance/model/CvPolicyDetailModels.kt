package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyVehicleInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupItem

/**
 * Policy Details ("Premium Breakup") model for Commercial Vehicle (CV) Insurance (`product_id = 12`).
 * Strictly mirrors the live PolicyBoss CV web **Premium Breakup** modal captured from Chrome DevTools:
 * - **Base Cover** -> `Own Damage Premium (A)` (`Basic OD`, `O.D. Discount`, `IMT 23`, ...)
 * - **Third Party Cover** -> `Third Party Premium (B)` (`Basic 3rd Party Premium`,
 *   `Mandatory Personal Accident Cover For Owner-Insured`, `PA Cover For Paid Driver`, ...)
 * - **Addons** -> `Addon Details` (exact selected CV add-ons, `₹X,XXX` or `N/A`)
 * - **Taxes** -> `GST` (exact server `service_tax` — blended slab for GCV, NOT hardcoded 18%)
 * - **Final Premium** -> exact server `final_premium`
 * - **Red Note:** `"Note: By opting <Zero Depreciation, Engine Protection> you confirm that you have all these covers in your existing policy"`
 */
@Immutable
data class CvPolicyBreakupDetails(
    val insurerName: String,
    val insurerLogoType: String,
    val insurerLogoUrl: String?,
    val insurerLogoBackupUrl: String?,
    val vehicleInfo: PolicyVehicleInfo,
    val baseCoverGroup: PremiumBreakupGroup?,
    val thirdPartyGroup: PremiumBreakupGroup,
    val addonGroup: PremiumBreakupGroup?,
    val taxesGroup: PremiumBreakupGroup,
    val netPremium: Int,
    val finalPremium: Int,
    val existingCoverNote: String? = null,
    val showNoPaDisclaimer: Boolean = false
) {
    val formattedNetPremium: String
        get() = "₹${MotorQuote.formatIndianCurrency(netPremium)}"

    val formattedFinalPremium: String
        get() = "₹${MotorQuote.formatIndianCurrency(finalPremium)}"

    companion object {
        private val EXISTING_COVER_ADDON_IDS = setOf(
            CvQuoteFilterData.ZERO_DEP_ADDON_ID,
            CvQuoteFilterData.ENGINE_ADDON_ID,
            CvQuoteFilterData.CONSUMABLES_ADDON_ID,
            CvQuoteFilterData.TYRE_ADDON_ID,
            CvQuoteFilterData.INVOICE_ADDON_ID
        )

        fun fromQuote(
            quote: CvQuote,
            uiState: CvUiState
        ): CvPolicyBreakupDetails {
            val isTpOnly = uiState.isTpOnlyFilter
            val s = quote.breakupSnapshot ?: CvBreakupSnapshot(
                netPremium = quote.netPremium,
                finalPremium = quote.netPremium
            )

            val cvModelText = listOf(
                uiState.displayMake,
                uiState.displayModel,
                uiState.displayFuel,
                uiState.vehicleDropdownLabel.takeIf { it != "Select Variant" } ?: uiState.vehicleInfo?.variantName.orEmpty()
            ).filter { it.isNotBlank() }.joinToString(", ")

            val vehicleInfo = PolicyVehicleInfo(
                carModel = cvModelText,
                idv = if (isTpOnly) null else quote.idvValue,
                crn = uiState.crn,
                regDate = uiState.registrationDate.ifBlank { "N/A" },
                newNcb = if (isTpOnly || uiState.isNewCv) "N/A" else uiState.displayNewNcb,
                planName = quote.planName?.takeIf { it.isNotBlank() } ?: "Basic"
            )

            // 1. Base Cover -> Own Damage Premium (A)
            val baseCoverGroup = if (isTpOnly) {
                null
            } else {
                val odItems = buildList {
                    add(PremiumBreakupItem("Basic OD", s.odBasic))
                    if (s.odDiscount > 0) add(PremiumBreakupItem("O.D. Discount", s.odDiscount, isDeduction = true))
                    if (s.odNcbDiscount > 0) add(PremiumBreakupItem("No Claim Bonus", s.odNcbDiscount, isDeduction = true))
                    if (s.odElectricalAccessories > 0) add(PremiumBreakupItem("Electrical Accessories", s.odElectricalAccessories))
                    if (s.odNonElectricalAccessories > 0) add(PremiumBreakupItem("Non Electrical Accessories", s.odNonElectricalAccessories))
                    if (s.odBiFuel > 0) add(PremiumBreakupItem("Bi Fuel Kit", s.odBiFuel))
                    if (s.odAntiTheftDiscount > 0) add(PremiumBreakupItem("Anti Theft Discount", s.odAntiTheftDiscount, isDeduction = true))
                    if (s.odVoluntaryDiscount > 0) add(PremiumBreakupItem("Voluntary Discount", s.odVoluntaryDiscount, isDeduction = true))
                    if (s.odAaiDiscount > 0) add(PremiumBreakupItem("Automobile Association Discount", s.odAaiDiscount, isDeduction = true))
                    if (s.odOwnPremisesDiscount > 0) add(PremiumBreakupItem("Own Premises Discount", s.odOwnPremisesDiscount, isDeduction = true))
                    if (s.odGeoExt > 0) add(PremiumBreakupItem("Geographical Area Extended", s.odGeoExt))
                    if (s.odMudguard > 0) add(PremiumBreakupItem("Mudguard", s.odMudguard))
                    if (s.odTowing > 0) add(PremiumBreakupItem("Additional Towing", s.odTowing))
                    // Shriram General quirk: IMT 23 arrives under own_damage.tp_cover_imt23
                    if (s.odImt23 > 0) add(PremiumBreakupItem("IMT 23", s.odImt23))
                    if (s.odFibreGlassTank > 0) add(PremiumBreakupItem("Fibre Glass Fuel Tank Fitted", s.odFibreGlassTank))
                }
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Base Cover",
                    title = "Own Damage Premium (A)",
                    totalAmount = s.odFinalPremium,
                    items = odItems,
                    isExpandable = true
                )
            }

            // 2. Third Party Cover -> Third Party Premium (B)
            val tpItems = buildList {
                add(PremiumBreakupItem("Basic 3rd Party Premium", s.tpBasic))
                if (s.tpBiFuelLiability > 0) add(PremiumBreakupItem("Bi Fuel Kit Liability", s.tpBiFuelLiability))
                if (s.tpOwnerDriverPa > 0) {
                    add(PremiumBreakupItem("Mandatory Personal Accident Cover For Owner-Insured", s.tpOwnerDriverPa))
                }
                if (s.tpPaidDriverLl > 0) add(PremiumBreakupItem("Paid Driver Legal Liability", s.tpPaidDriverLl))
                if (s.tpPaidDriverPa > 0) add(PremiumBreakupItem("PA Cover For Paid Driver", s.tpPaidDriverPa))
                if (s.tpTppd > 0) add(PremiumBreakupItem("Limited 3rd Party Damage of 6,000", s.tpTppd, isDeduction = true))
                if (s.tpUnnamedPassengerPa > 0) add(PremiumBreakupItem("Un-Named Passenger Cover", s.tpUnnamedPassengerPa))
                if (s.tpCleanerLl > 0) add(PremiumBreakupItem("Legal Liability to Paid Cleaner", s.tpCleanerLl))
                if (s.tpConductorLl > 0) add(PremiumBreakupItem("Legal Liability to Conductor", s.tpConductorLl))
                if (s.tpCoolieLl > 0) add(PremiumBreakupItem("Legal Liability to Paid Coolie", s.tpCoolieLl))
                if (s.tpEmpPa > 0) add(PremiumBreakupItem("Personal Accident Cover For Employee", s.tpEmpPa))
                if (s.tpEmployeeLl > 0) add(PremiumBreakupItem("Legal Liability to Employee", s.tpEmployeeLl))
                if (s.tpFairingPayingPassenger > 0) add(PremiumBreakupItem("Fare Paying Passenger", s.tpFairingPayingPassenger))
                if (s.tpNonFairingPayingPassenger > 0) add(PremiumBreakupItem("Non-Fare Paying Passenger", s.tpNonFairingPayingPassenger))
                if (s.tpGeoExt > 0) add(PremiumBreakupItem("Geographical Area Extended", s.tpGeoExt))
                if (s.tpAdditionalTowing > 0) add(PremiumBreakupItem("Additional Towing", s.tpAdditionalTowing))
                if (s.tpFibreGlassTank > 0) add(PremiumBreakupItem("Fibre Glass Fuel Tank Fitted", s.tpFibreGlassTank))
                if (s.tpImt23 > 0) add(PremiumBreakupItem("IMT 23", s.tpImt23))
                if (s.tpOtherUse > 0) add(PremiumBreakupItem("Other Use", s.tpOtherUse))
            }
            val thirdPartyGroup = PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Third Party Cover",
                title = "Third Party Premium (B)",
                totalAmount = s.tpFinalPremium,
                items = tpItems,
                isExpandable = true
            )

            // 3. Addons -> Addon Details
            val selectedAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds
            val addonGroup = if (!isTpOnly && (selectedAddOnIds.isNotEmpty() || s.addonItems.isNotEmpty())) {
                val items = if (selectedAddOnIds.isNotEmpty()) {
                    CvQuoteFilterData.addOnItems
                        .filter { it.id in selectedAddOnIds }
                        .map { spec ->
                            val price = quote.addonPrices[spec.id] ?: 0
                            PremiumBreakupItem(
                                label = spec.title,
                                amount = price,
                                amountDisplayOverride = if (price > 0) null else "N/A"
                            )
                        }
                } else {
                    s.addonItems.map { addOn ->
                        PremiumBreakupItem(
                            label = addOn.name,
                            amount = addOn.price,
                            amountDisplayOverride = if (addOn.price > 0) null else "N/A"
                        )
                    }
                }
                val addonSum = quote.buffetSelection?.addonPremium
                    ?: items.sumOf { it.amount }.takeIf { it > 0 }
                    ?: s.addonTotalPremium
                PremiumBreakupGroup(
                    id = "addons",
                    categoryCaption = "Addons",
                    title = "Addon Details",
                    totalAmount = addonSum,
                    items = items,
                    isExpandable = true
                )
            } else {
                null
            }

            // 4. Taxes -> GST (exact server service_tax — NEVER hardcoded 18%!)
            val displayNet = if (s.netPremium > 0) s.netPremium else quote.netPremium
            val displayTax = s.serviceTax
            val displayFinal = if (s.finalPremium > 0) s.finalPremium else displayNet + displayTax
            val taxesGroup = PremiumBreakupGroup(
                id = "taxes",
                categoryCaption = "Taxes",
                title = "GST",
                totalAmount = displayTax,
                items = listOf(PremiumBreakupItem("GST", displayTax)),
                isExpandable = false
            )

            // Red footer note matching live CV web
            val optedExistingTitles = if (!isTpOnly) {
                CvQuoteFilterData.addOnItems
                    .filter { it.id in selectedAddOnIds && it.id in EXISTING_COVER_ADDON_IDS }
                    .map { it.title }
            } else {
                emptyList()
            }
            val existingCoverNote = if (optedExistingTitles.isNotEmpty()) {
                "Note: By opting ${optedExistingTitles.joinToString(", ")} you confirm that you have all these covers in your existing policy"
            } else {
                null
            }

            // Only for an individual who chose No CPA: a company can't take the owner's PA cover
            val declinedPa = !uiState.isCompany && uiState.selectedCpaOption == CvCpaOption.NO_CPA && s.tpOwnerDriverPa <= 0

            return CvPolicyBreakupDetails(
                insurerName = quote.insurerName,
                insurerLogoType = quote.insurerLogoType,
                insurerLogoUrl = quote.insurerLogoUrl,
                insurerLogoBackupUrl = quote.insurerLogoBackupUrl,
                vehicleInfo = vehicleInfo,
                baseCoverGroup = baseCoverGroup,
                thirdPartyGroup = thirdPartyGroup,
                addonGroup = addonGroup,
                taxesGroup = taxesGroup,
                netPremium = displayNet,
                finalPremium = displayFinal,
                existingCoverNote = existingCoverNote,
                showNoPaDisclaimer = declinedPa
            )
        }
    }
}
