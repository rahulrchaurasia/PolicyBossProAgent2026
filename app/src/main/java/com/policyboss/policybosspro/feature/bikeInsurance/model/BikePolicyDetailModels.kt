package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyVehicleInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupItem

@Immutable
data class BikeBreakupRow(
    val label: String,
    val subtitle: String? = null,
    val amount: Int = 0,
    val amountDisplayOverride: String? = null,
    val isDeduction: Boolean = false,
    /** The add-on's id; null for every other row. */
    val addOnId: String? = null
) {
    val formattedAmount: String
        get() = amountDisplayOverride ?: "₹${MotorQuote.formatIndianCurrency(amount)}"
}

@Immutable
data class BikeBreakupSection(
    val id: String,
    val caption: String,
    val title: String,
    val subtitle: String? = null,
    val totalAmount: Int,
    val totalAmountDisplayOverride: String? = null,
    val rows: List<BikeBreakupRow>,
    val isExpandable: Boolean = true,
    val defaultExpanded: Boolean = true
) {
    val formattedTotalAmount: String
        get() = totalAmountDisplayOverride ?: "₹${MotorQuote.formatIndianCurrency(totalAmount)}"
}

/**
 * Policy Details ("Premium Breakup") model for Two-Wheeler / Bike Insurance,
 * matching the exact PolicyBoss Bike web **Premium Breakup** structure (Sections I–IV + Taxes).
 */
@Immutable
data class BikePolicyBreakupDetails(
    val insurerName: String,
    val insurerLogoType: String,
    val insurerLogoUrl: String?,
    val insurerLogoBackupUrl: String?,
    val vehicleInfo: PolicyVehicleInfo,
    val subtitle: String,
    val sectionI: BikeBreakupSection,
    val sectionII: BikeBreakupSection,
    val sectionIII: BikeBreakupSection,
    val sectionIV: BikeBreakupSection?,
    val bundleSection: BikeBreakupSection? = null,
    val taxesSection: BikeBreakupSection,
    val netPremium: Int,
    val finalPremium: Int,
    val showNoPaDisclaimer: Boolean = true,
    /** Own damage without any add-on; [sectionIV] counts the add-ons too. */
    val ownDamagePremium: Int = 0,
    /** Only the add-ons that are part of the premium, not everything the insurer has a price for. */
    val chargedAddOnRows: List<BikeBreakupRow> = emptyList(),
    val chargedAddOnTotal: Int = 0
) {
    val formattedNetPremium: String
        get() = "₹${MotorQuote.formatIndianCurrency(netPremium)}"

    val formattedFinalPremium: String
        get() = "₹${MotorQuote.formatIndianCurrency(finalPremium)}"

    /** Compat groups for BikeCompareQuotesModels and BikeQuoteBottomSheets. */
    val baseCoverGroup: PremiumBreakupGroup?
        get() = sectionIV?.let { sec ->
            PremiumBreakupGroup(
                id = "base_cover",
                categoryCaption = "Base Cover",
                title = "Own Damage Premium (A)",
                totalAmount = ownDamagePremium,
                totalAmountDisplayOverride = if (ownDamagePremium > 0) null else "N/A",
                items = sec.rows.filter { it.addOnId == null }.map { r ->
                    PremiumBreakupItem(r.label, r.amount, amountDisplayOverride = r.amountDisplayOverride, isDeduction = r.isDeduction)
                }
            )
        }

    val thirdPartyGroup: PremiumBreakupGroup
        get() {
            val combinedRows = sectionI.rows + sectionII.rows + sectionIII.rows
            return PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Third Party Cover",
                title = "Third Party Premium (B)",
                totalAmount = sectionI.totalAmount + sectionII.totalAmount + sectionIII.totalAmount,
                items = combinedRows.map { r ->
                    PremiumBreakupItem(r.label, r.amount, amountDisplayOverride = r.amountDisplayOverride)
                }
            )
        }

    val bundleGroup: PremiumBreakupGroup?
        get() = bundleSection?.let { sec ->
            PremiumBreakupGroup(
                id = sec.id,
                categoryCaption = sec.caption,
                title = sec.title,
                totalAmount = sec.totalAmount,
                items = sec.rows.map { r -> PremiumBreakupItem(r.label, r.amount, amountDisplayOverride = r.amountDisplayOverride) }
            )
        }

    val addonGroup: PremiumBreakupGroup?
        get() = if (sectionIV == null || (chargedAddOnRows.isEmpty() && chargedAddOnTotal <= 0)) {
            null
        } else {
            PremiumBreakupGroup(
                id = "addons",
                categoryCaption = "Addons",
                title = "Addon Details",
                totalAmount = chargedAddOnTotal,
                items = chargedAddOnRows.map { r ->
                    PremiumBreakupItem(r.label, r.amount, inlineLabel = r.subtitle, amountDisplayOverride = r.amountDisplayOverride)
                }
            )
        }

    val taxesGroup: PremiumBreakupGroup
        get() = PremiumBreakupGroup(
            id = "taxes",
            categoryCaption = taxesSection.caption,
            title = taxesSection.title,
            totalAmount = taxesSection.totalAmount,
            items = taxesSection.rows.map { r -> PremiumBreakupItem(r.label, r.amount) }
        )

    companion object {
        private data class AddonRowSpec(
            val id: String,
            val title: String,
            val onlyIfPresentInPlan: Boolean = false,
            val selectedWhenUnavailable: Boolean = false
        )

        private val BREAKUP_ADDON_SPECS = listOf(
            AddonRowSpec("addon_zero_dep_cover", "Zero Depreciation"),
            AddonRowSpec("addon_road_assist_cover", "RoadSide Assistance", onlyIfPresentInPlan = true),
            AddonRowSpec("addon_engine_protector_cover", "Engine Protection", onlyIfPresentInPlan = true),
            AddonRowSpec("addon_consumable_cover", "Consumables", onlyIfPresentInPlan = true),
            AddonRowSpec("addon_tyre_cover", "Tyre Cover", selectedWhenUnavailable = true),
            AddonRowSpec("addon_ncb_protect_cover", "NCB Protect"),
            AddonRowSpec("addon_invoice_price_cover", "Invoice Cover"),
            AddonRowSpec("addon_daily_allowance_cover", "Daily Allowance"),
            AddonRowSpec("addon_loss_of_personal_belonging_cover", "Loss of Personal Belonging", selectedWhenUnavailable = true),
            AddonRowSpec("addon_emergency_transport_cover", "Emergency Transport & Hotel"),
            AddonRowSpec("addon_accident_shield_cover", "Accident Shield"),
            AddonRowSpec("addon_hydrostatic_lock_cover", "Hydrostatic Lock"),
            AddonRowSpec("addon_inconvenience_allowance_cover", "Inconvenience Allowance"),
            AddonRowSpec("addon_mandatory_deduction_protect_cover", "Mandatory Deduction Protect"),
            AddonRowSpec("addon_passenger_assistance_cover", "Passenger Assistance"),
            AddonRowSpec("addon_legal_assistance_cover", "Legal Assistance")
        )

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

            // Section I — Liability to Third Parties
            val sectionITotal = snapshot.tpBasic + snapshot.tpBiFuelLiability
            val sectionI = BikeBreakupSection(
                id = "section_i",
                caption = "Section I",
                title = "Liability to Third Parties",
                subtitle = "Mandatory",
                totalAmount = sectionITotal,
                rows = listOf(
                    BikeBreakupRow(
                        label = "Basic Third Party Premium",
                        subtitle = "Mandatory",
                        amount = snapshot.tpBasic
                    ),
                    BikeBreakupRow(
                        label = "Bi Fuel Kit Liability",
                        subtitle = "Included",
                        amount = snapshot.tpBiFuelLiability
                    )
                ),
                defaultExpanded = true
            )

            // Section II — Legal Liability to Occupants / Pillion Rider
            val sectionII = BikeBreakupSection(
                id = "section_ii",
                caption = "Section II",
                title = "Legal Liability to Occupants / Pillion Rider",
                subtitle = "Choice pending",
                totalAmount = snapshot.tpOccupantsLl + snapshot.tpPaidDriverLl,
                rows = listOf(
                    BikeBreakupRow(
                        label = "Legal Liability to Occupants / Pillion Rider",
                        subtitle = "Choice pending · excluded from initial estimate",
                        amount = snapshot.tpOccupantsLl,
                        amountDisplayOverride = if (snapshot.tpOccupantsLl > 0) null else "N/A"
                    ),
                    BikeBreakupRow(
                        label = "Legal Liability To Paid Driver",
                        amount = snapshot.tpPaidDriverLl,
                        amountDisplayOverride = if (snapshot.tpPaidDriverLl > 0) null else "N/A"
                    )
                ),
                defaultExpanded = true
            )

            // Section III — Personal Accident Cover
            val sectionIIITotal = snapshot.tpOwnerDriverPa + snapshot.tpOccupantsPa + snapshot.tpUnnamedPassengerPa
            val sectionIII = BikeBreakupSection(
                id = "section_iii",
                caption = "Section III",
                title = "Personal Accident Cover",
                subtitle = "Choice pending",
                totalAmount = sectionIIITotal,
                rows = listOf(
                    BikeBreakupRow(
                        label = "III (i) Mandatory Personal Accident Cover For Owner-Insured",
                        subtitle = "Insurer CPA",
                        amount = snapshot.tpOwnerDriverPa,
                        amountDisplayOverride = if (snapshot.tpOwnerDriverPa > 0) null else "N/A"
                    ),
                    BikeBreakupRow(
                        label = "III (ii) PA Cover for Occupants / Pillion Rider",
                        subtitle = "Choice pending · excluded from initial estimate",
                        amount = snapshot.tpOccupantsPa,
                        amountDisplayOverride = if (snapshot.tpOccupantsPa > 0) null else "N/A"
                    ),
                    BikeBreakupRow(
                        label = "III (iii) PA Cover for Unnamed Passenger",
                        amount = snapshot.tpUnnamedPassengerPa,
                        amountDisplayOverride = if (snapshot.tpUnnamedPassengerPa > 0) null else "N/A"
                    )
                ),
                defaultExpanded = true
            )

            // Section IV — Loss of or Damage to the Vehicle Insured (+ Add-on rows)
            val selectedAddOnIds = uiState.appliedQuoteFilter.selectedAddOnIds
            var unavailableAddonCount = 0
            var chargedAddOnRows = emptyList<BikeBreakupRow>()
            val sectionIV = if (isTpOnly) {
                null
            } else {
                val addonRows = buildList {
                    BREAKUP_ADDON_SPECS.forEach { spec ->
                        val price = quote.addonPrices[spec.id]
                            ?: snapshot.addonItems.firstOrNull { it.id == spec.id }?.price
                            ?: 0
                        val isSelected = spec.id in selectedAddOnIds
                        if (spec.onlyIfPresentInPlan && price <= 0 && !isSelected) {
                            return@forEach
                        }
                        if (price <= 0) {
                            unavailableAddonCount++
                        }
                        val rowSubtitle = when {
                            spec.id == "addon_zero_dep_cover" && price > 0 -> "1 Claim"
                            price > 0 -> null
                            isSelected || spec.selectedWhenUnavailable -> "Selected"
                            else -> "Unavailable in captured insurer plan"
                        }
                        add(
                            BikeBreakupRow(
                                label = spec.title,
                                subtitle = rowSubtitle,
                                amount = price,
                                amountDisplayOverride = if (price > 0) null else "N/A",
                                addOnId = spec.id
                            )
                        )
                    }
                }
                // A Buffet plan charges for all its add-ons; otherwise the chosen ones and any the insurer already included
                val chargedAddOnIds = if (quote.buffetSelection != null) {
                    quote.addonPrices.keys
                } else {
                    selectedAddOnIds + quote.alacarteBase?.includedAddonIds.orEmpty()
                }
                chargedAddOnRows = addonRows.filter { it.amount > 0 && it.addOnId in chargedAddOnIds }
                val includedAddonsTotal = quote.buffetSelection?.addonPremium ?: addonRows.sumOf { it.amount }
                val sectionIVTotal = snapshot.odFinalPremium + includedAddonsTotal

                val odRows = buildList {
                    add(
                        BikeBreakupRow(
                            label = "Basic OD",
                            subtitle = "Illustrative",
                            amount = snapshot.odBasic
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "OD Discount",
                            subtitle = "Deduction",
                            amount = snapshot.odDiscount,
                            isDeduction = true
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "No Claim Bonus",
                            subtitle = "Deduction",
                            amount = snapshot.odNcbDiscount,
                            amountDisplayOverride = if (snapshot.odNcbDiscount > 0) null else "N/A",
                            isDeduction = true
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "Non Electrical Accessories",
                            subtitle = "Included",
                            amount = snapshot.odNonElectricalAccessories,
                            amountDisplayOverride = if (snapshot.odNonElectricalAccessories > 0) null else "N/A"
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "Electrical Accessories",
                            subtitle = "Included",
                            amount = snapshot.odElectricalAccessories,
                            amountDisplayOverride = if (snapshot.odElectricalAccessories > 0) null else "N/A"
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "Bi Fuel Kit",
                            subtitle = "Included",
                            amount = snapshot.odBiFuel,
                            amountDisplayOverride = if (snapshot.odBiFuel > 0) null else "N/A"
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "Anti Theft Discount",
                            subtitle = "Deduction",
                            amount = snapshot.odAntiTheftDiscount,
                            amountDisplayOverride = if (snapshot.odAntiTheftDiscount > 0) null else "N/A",
                            isDeduction = true
                        )
                    )
                    add(
                        BikeBreakupRow(
                            label = "Voluntary Discount",
                            subtitle = "Deduction",
                            amount = snapshot.odVoluntaryDiscount,
                            amountDisplayOverride = if (snapshot.odVoluntaryDiscount > 0) null else "N/A",
                            isDeduction = true
                        )
                    )
                    addAll(addonRows)
                }

                BikeBreakupSection(
                    id = "section_iv",
                    caption = "Section IV",
                    title = "Loss of or Damage to the Vehicle Insured",
                    subtitle = "Included",
                    totalAmount = sectionIVTotal,
                    totalAmountDisplayOverride = if (sectionIVTotal > 0) null else "N/A",
                    rows = odRows,
                    defaultExpanded = true
                )
            }

            // Optional Bundle Details (Zextra Switch)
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
            val bundleSection = if (effectiveBundleNet > 0) {
                BikeBreakupSection(
                    id = "bundle",
                    caption = "Bundle",
                    title = "Bundle Details",
                    totalAmount = effectiveBundleNet,
                    rows = listOf(BikeBreakupRow("Zextra Switch Cover", amount = effectiveBundleNet)),
                    defaultExpanded = true
                )
            } else {
                null
            }

            val totalServiceTax = snapshot.serviceTax.takeIf { it > 0 }
                ?: (((quote.netPremium * 0.18).toInt()) + effectiveBundleTax)
            val taxesSection = BikeBreakupSection(
                id = "taxes",
                caption = "Taxes",
                title = "Applicable GST (illustrative 18%)",
                totalAmount = totalServiceTax,
                rows = listOf(
                    BikeBreakupRow(
                        label = "Motor Insurance GST",
                        amount = totalServiceTax
                    )
                ),
                isExpandable = true,
                defaultExpanded = true
            )

            // Only for an individual who chose No CPA: a company and an OD policy have no owner's PA cover
            val declinedPa = !uiState.isCompany && !uiState.isOdOnlyFilter &&
                uiState.cpaOption == BikeCpaOption.NO_CPA && snapshot.tpOwnerDriverPa <= 0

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

            val subtitleText = buildString {
                append("Illustrative premium breakup · Not an insurer quotation")
                if (unavailableAddonCount > 0) {
                    append(" · $unavailableAddonCount selected add-on(s) unavailable")
                }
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
                subtitle = subtitleText,
                sectionI = sectionI,
                sectionII = sectionII,
                sectionIII = sectionIII,
                sectionIV = sectionIV,
                bundleSection = bundleSection,
                taxesSection = taxesSection,
                netPremium = displayNet,
                finalPremium = displayFinal,
                showNoPaDisclaimer = declinedPa,
                ownDamagePremium = if (isTpOnly) 0 else snapshot.odFinalPremium,
                chargedAddOnRows = chargedAddOnRows,
                chargedAddOnTotal = if (isTpOnly) 0 else {
                    quote.buffetSelection?.addonPremium ?: chargedAddOnRows.sumOf { it.amount }
                }
            )
        }

        fun formatRupeeOrNa(amount: Int): String =
            if (amount > 0) "₹${MotorQuote.formatIndianCurrency(amount)}" else "N/A"
    }
}
