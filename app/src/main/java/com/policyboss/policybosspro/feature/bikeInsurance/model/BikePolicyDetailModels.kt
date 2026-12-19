package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyVehicleInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupItem

/**
 * Policy Details ("Premium Breakup") mapping for Bike Insurance, matching
 * `docs/bike_insurance_spec.md` and Car mobile card styling:
 * - Section A: Own Damage Premium (`Basic OD`, `O.D. Discount`, `Electrical Accessories`,
 *   `Non Electrical Accessories`, `Anti Theft Discount`, `Voluntary Discount`, `No Claim Bonus`)
 * - Section B: Third Party Premium (`Basic 3rd Party Premium`, `PA Owner Driver`,
 *   `Legal Liability For Occupants`, `PA Cover for Occupants`)
 * - Section C: Addon Details (synced with Quote Card selected add-ons in exact order, `N/A` if unavailable)
 * - Taxes: `GST@18`
 * - `Final Premium`
 */
@Immutable
data class BikePolicyBreakupDetails(
    val insurerName: String,
    val insurerLogoType: String,
    val insurerLogoUrl: String?,
    val insurerLogoBackupUrl: String?,
    val vehicleInfo: PolicyVehicleInfo,
    val baseCoverGroup: PremiumBreakupGroup?,
    val thirdPartyGroup: PremiumBreakupGroup,
    val bundleGroup: PremiumBreakupGroup? = null,
    val addonGroup: PremiumBreakupGroup?,
    val taxesGroup: PremiumBreakupGroup,
    val netPremium: Int,
    val finalPremium: Int,
    val showNoPaDisclaimer: Boolean = true
) {
    companion object {
        fun fromQuote(
            quote: BikeQuote,
            uiState: BikeUiState
        ): BikePolicyBreakupDetails {
            val isTpOnly = uiState.isTpOnlyFilter
            val snapshot = quote.breakupSnapshot ?: BikeBreakupSnapshot(netPremium = quote.netPremium)

            val bikeModelText = listOf(
                uiState.make,
                uiState.model,
                uiState.fuel,
                uiState.quoteVariantDisplayText.ifBlank { uiState.variant }
            ).filter { it.isNotBlank() }.joinToString(", ")

            val vehicleInfo = PolicyVehicleInfo(
                carModel = bikeModelText,
                idv = if (isTpOnly) null else quote.idvValue,
                crn = uiState.crnNumber,
                regDate = uiState.registrationDate.ifBlank { "N/A" },
                newNcb = if (isTpOnly || uiState.isNewBike) "N/A" else uiState.displayNewNcb,
                planName = quote.planName?.takeIf { it.isNotBlank() } ?: "Basic"
            )

            val baseCoverGroup = if (isTpOnly) {
                null
            } else {
                val baseItems = buildList {
                    add(PremiumBreakupItem("Basic OD", snapshot.odBasic))
                    add(PremiumBreakupItem("O.D. Discount", snapshot.odDiscount, isDeduction = true))
                    if (snapshot.odElectricalAccessories > 0) {
                        add(PremiumBreakupItem("Electrical Accessories", snapshot.odElectricalAccessories))
                    }
                    if (snapshot.odNonElectricalAccessories > 0) {
                        add(PremiumBreakupItem("Non Electrical Accessories", snapshot.odNonElectricalAccessories))
                    }
                    if (snapshot.odAntiTheftDiscount > 0) {
                        add(PremiumBreakupItem("Anti Theft Discount", snapshot.odAntiTheftDiscount, isDeduction = true))
                    }
                    if (snapshot.odVoluntaryDiscount > 0) {
                        add(PremiumBreakupItem("Voluntary Discount", snapshot.odVoluntaryDiscount, isDeduction = true))
                    }
                    add(
                        PremiumBreakupItem(
                            label = "No Claim Bonus",
                            amount = snapshot.odNcbDiscount,
                            amountDisplayOverride = if (snapshot.odNcbDiscount <= 0) "N/A" else null,
                            isDeduction = true
                        )
                    )
                }
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Base Cover",
                    title = "Own Damage Premium (A)",
                    totalAmount = snapshot.odFinalPremium,
                    totalAmountDisplayOverride = if (snapshot.odFinalPremium <= 0) "N/A" else null,
                    items = baseItems
                )
            }

            val thirdPartyItems = buildList {
                add(PremiumBreakupItem("Basic 3rd Party Premium", snapshot.tpBasic))
                add(
                    PremiumBreakupItem(
                        label = "PA Owner Driver",
                        amount = snapshot.tpOwnerDriverPa,
                        amountDisplayOverride = if (snapshot.tpOwnerDriverPa <= 0) "N/A" else null
                    )
                )
                if (snapshot.tpOccupantsLl > 0 || uiState.appliedQuoteFilter.isOccupantsLlSelected) {
                    add(
                        PremiumBreakupItem(
                            label = "Legal Liability For Occupants",
                            amount = snapshot.tpOccupantsLl,
                            amountDisplayOverride = if (snapshot.tpOccupantsLl <= 0) "N/A" else null
                        )
                    )
                }
                if (snapshot.tpOccupantsPa > 0 || uiState.appliedQuoteFilter.selectedOccupantPaCover != "No") {
                    add(
                        PremiumBreakupItem(
                            label = "PA Cover for Occupants",
                            amount = snapshot.tpOccupantsPa,
                            amountDisplayOverride = if (snapshot.tpOccupantsPa <= 0) "N/A" else null
                        )
                    )
                }
            }

            val thirdPartyGroup = PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Third Party Cover",
                title = "Third Party Premium (B)",
                totalAmount = snapshot.tpFinalPremium,
                totalAmountDisplayOverride = if (snapshot.tpFinalPremium <= 0) "N/A" else null,
                items = thirdPartyItems
            )

            val effectiveBundleNet = if (
                uiState.cpaOption == BikeCpaOption.ZEXTRA_SWITCH && !quote.isZextraPaymentDone
            ) {
                snapshot.bundleNetPremium.takeIf { it > 0 } ?: (quote.zextraBundlePremium ?: 0)
            } else {
                0
            }
            val effectiveBundleTax = if (effectiveBundleNet > 0) {
                snapshot.bundleServiceTax.takeIf { it > 0 } ?: quote.zextraBundleTax
            } else {
                0
            }
            val bundleGroup = if (effectiveBundleNet > 0) {
                PremiumBreakupGroup(
                    id = "bundle",
                    categoryCaption = "Bundle",
                    title = "Bundle Details",
                    totalAmount = effectiveBundleNet,
                    items = listOf(PremiumBreakupItem("Zextra Switch Cover", effectiveBundleNet))
                )
            } else {
                null
            }

            val selectedAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds
            val addonGroup = if (!isTpOnly && selectedAddOnIds.isNotEmpty()) {
                val selectedItems = BikeQuoteFilterData.addOnItems
                    .filter { it.id in selectedAddOnIds }
                    .map { item ->
                        val price = quote.addonPrices[item.id]
                            ?: snapshot.addonItems.firstOrNull { it.id == item.id }?.price
                            ?: 0
                        PremiumBreakupItem(
                            label = item.title,
                            amount = price,
                            inlineLabel = if (item.id == BikeQuoteFilterData.ZERO_DEP_ADDON_ID) "1 Claim" else null,
                            amountDisplayOverride = if (price <= 0) "N/A" else null
                        )
                    }
                val extraItems = quote.buffetSelection?.extraAddOns.orEmpty().map { extra ->
                    PremiumBreakupItem(
                        label = extra.name,
                        amount = extra.price,
                        amountDisplayOverride = if (extra.price <= 0) "N/A" else null
                    )
                }
                val allItems = selectedItems + extraItems
                val totalAddons = quote.buffetSelection?.addonPremium
                    ?: allItems.sumOf { it.amount }
                PremiumBreakupGroup(
                    id = "addons",
                    categoryCaption = "Addons",
                    title = "Addon Details",
                    totalAmount = totalAddons,
                    totalAmountDisplayOverride = if (totalAddons <= 0) "N/A" else null,
                    items = allItems
                )
            } else {
                null
            }

            val totalServiceTax = snapshot.serviceTax.takeIf { it > 0 }
                ?: (((quote.netPremium * 0.18).toInt()) + effectiveBundleTax)
            val taxesGroup = PremiumBreakupGroup(
                id = "taxes",
                categoryCaption = "Taxes",
                title = "GST@18",
                totalAmount = totalServiceTax,
                items = emptyList(),
                isExpandable = false
            )

            val isPaChosen = (!uiState.isCompany && (
                uiState.cpaOption == BikeCpaOption.INSURER_CPA ||
                    uiState.cpaOption == BikeCpaOption.ZEXTRA_SWITCH ||
                    uiState.cpaOption == BikeCpaOption.ZEXTRA_PLUS
                )) || snapshot.tpOwnerDriverPa > 0

            val displayNet = if (snapshot.netPremium > 0) {
                snapshot.netPremium
            } else {
                quote.effectivePremium(uiState.cpaOption == BikeCpaOption.ZEXTRA_SWITCH)
            }
            val displayFinal = if (snapshot.finalPremium > 0) {
                snapshot.finalPremium
            } else {
                displayNet + totalServiceTax
            }

            val displayInsurerName = if (quote.isZextraPlusQuote && !quote.plusInsurerName.isNullOrBlank()) {
                "${quote.insurerName} + ${quote.plusInsurerName}"
            } else {
                quote.insurerName
            }

            return BikePolicyBreakupDetails(
                insurerName = displayInsurerName,
                insurerLogoType = quote.insurerLogoType,
                insurerLogoUrl = quote.insurerLogoUrl,
                insurerLogoBackupUrl = quote.insurerLogoBackupUrl,
                vehicleInfo = vehicleInfo,
                baseCoverGroup = baseCoverGroup,
                thirdPartyGroup = thirdPartyGroup,
                bundleGroup = bundleGroup,
                addonGroup = addonGroup,
                taxesGroup = taxesGroup,
                netPremium = displayNet,
                finalPremium = displayFinal,
                showNoPaDisclaimer = !isPaChosen
            )
        }

        fun formatRupeeOrNa(amount: Int): String =
            if (amount > 0) "₹${MotorQuote.formatIndianCurrency(amount)}" else "N/A"
    }
}

object BikePolicyDetailModelsCompat {
    fun breakupFor(quote: BikeQuote, uiState: BikeUiState): BikePolicyBreakupDetails =
        BikePolicyBreakupDetails.fromQuote(quote, uiState)

    fun toCarBreakupDetails(
        src: BikePolicyBreakupDetails
    ): com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails =
        com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails(
            insurerName = src.insurerName,
            insurerLogoType = src.insurerLogoType,
            insurerLogoUrl = src.insurerLogoUrl,
            insurerLogoBackupUrl = src.insurerLogoBackupUrl,
            vehicleInfo = src.vehicleInfo,
            baseCoverGroup = src.baseCoverGroup,
            thirdPartyGroup = src.thirdPartyGroup,
            bundleGroup = src.bundleGroup,
            addonGroup = src.addonGroup,
            taxesGroup = src.taxesGroup,
            finalPremium = src.finalPremium,
            showNoPaDisclaimer = src.showNoPaDisclaimer
        )
}
