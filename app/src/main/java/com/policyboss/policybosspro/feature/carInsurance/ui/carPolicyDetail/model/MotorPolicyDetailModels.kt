package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyBreakupSnapshot
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class PolicyVehicleInfo(
    val carModel: String,
    /** Null for TP-only: a third-party policy has no car value. */
    val idv: Int?,
    val crn: String,
    val regDate: String,
    /** Null for TP-only: NCB applies to own damage only. */
    val newNcb: String?,
    val planName: String
)

@Immutable
@Serializable
data class PremiumBreakupItem(
    val label: String,
    val amount: Int,
    val isDeduction: Boolean = false,
    val inlineLabel: String? = null,
    val amountDisplayOverride: String? = null,
    /** The add-on's id; null for every other row. */
    val addOnId: String? = null
) {
    val formattedAmount: String
        get() = amountDisplayOverride
            ?: "${if (isDeduction && amount > 0) "- " else ""}₹${MotorQuote.formatIndianCurrency(amount)}"
}

@Immutable
@Serializable
data class PremiumBreakupGroup(
    val id: String,
    val categoryCaption: String,
    val title: String,
    val totalAmount: Int,
    val items: List<PremiumBreakupItem> = emptyList(),
    val isExpandable: Boolean = true,
    val standaloneItem: PremiumBreakupItem? = null,
    val totalAmountDisplayOverride: String? = null
) {
    val formattedTotalAmount: String
        get() = totalAmountDisplayOverride ?: "₹${MotorQuote.formatIndianCurrency(totalAmount)}"
}

@Immutable
@Serializable
data class PolicyBreakupDetails(
    val insurerName: String,
    val insurerLogoType: String,
    /** Logo URL from the quote API (`Insurer_Logo_Name_Whatsapp`). */
    val insurerLogoUrl: String? = null,
    val insurerLogoBackupUrl: String? = null,
    val vehicleInfo: PolicyVehicleInfo,
    /** Own Damage premium (Section IV) with its discounts, NCB and add-ons; null for TP-only. */
    val baseCoverGroup: PremiumBreakupGroup?,
    /** Section I: Liability to Third Parties. */
    val thirdPartyGroup: PremiumBreakupGroup,
    val bundleGroup: PremiumBreakupGroup?,
    /** Separate Addons group; null when add-ons are folded into Section IV or for TP-only. */
    val addonGroup: PremiumBreakupGroup?,
    val taxesGroup: PremiumBreakupGroup,
    val finalPremium: Int,
    val showNoPaDisclaimer: Boolean = false,
    /** Section II: Legal Liability to Occupants / Pillion Rider. */
    val sectionIIGroup: PremiumBreakupGroup? = null,
    /** Section III: Personal Accident Cover. */
    val sectionIIIGroup: PremiumBreakupGroup? = null,
    /** Net Insurance Premium (Excl. GST) displayed above Taxes. */
    val netInsurancePremium: Int? = null,
    /** Optional suffix appended to the Premium Breakup notice subtitle. */
    val pricingNoticeSuffix: String? = null,
    /** The applied add-ons on their own; [baseCoverGroup] lists and counts them too. */
    val addOnItems: List<PremiumBreakupItem> = emptyList(),
    val addOnTotal: Int = 0
) {
    val formattedFinalPremium: String
        get() = "₹${MotorQuote.formatIndianCurrency(finalPremium)}"

    /**
     * One line per part of [finalPremium]. Sections II and III only when they cost something; the
     * Zextra bundle is not part of it.
     */
    val summaryRows: List<Pair<String, String>>
        get() = listOfNotNull(
            baseCoverGroup,
            thirdPartyGroup,
            sectionIIGroup?.takeIf { it.totalAmount > 0 },
            sectionIIIGroup?.takeIf { it.totalAmount > 0 },
            addonGroup,
            taxesGroup
        ).map { it.title to it.formattedTotalAmount }

    companion object {
        fun fromQuote(
            quote: MotorQuote?,
            uiState: NewCarUiState?
        ): PolicyBreakupDetails {
            // Without a server breakup only the known premium is shown, the parts stay 0 or N/A
            val snapshot = quote?.breakupSnapshot
                ?: PolicyBreakupSnapshot(finalPremium = quote?.finalPremium ?: 0)
            val isTpOnly = uiState?.isTpOnlyFilter == true

            val carModelText = listOfNotNull(
                uiState?.make?.takeIf { it.isNotBlank() },
                uiState?.model?.takeIf { it.isNotBlank() },
                uiState?.fuel?.takeIf { it.isNotBlank() },
                uiState?.variant?.takeIf { it.isNotBlank() } ?: uiState?.selectedVariant?.label
            ).joinToString(", ")

            val vehicleInfo = PolicyVehicleInfo(
                carModel = carModelText,
                idv = if (isTpOnly) null else quote?.idvValue,
                crn = uiState?.crnNumber.orEmpty(),
                regDate = uiState?.registrationDate.orEmpty(),
                newNcb = if (isTpOnly) null else uiState?.newNcbText,
                planName = quote?.planName?.takeIf { it.isNotBlank() } ?: if (isTpOnly) "TP" else "Basic"
            )

            val selectedFilterAddOnIds = uiState?.appliedQuoteFilter?.selectedAddOnIds.orEmpty()
            val buffet = quote?.buffetSelection
            val addonItems = if (quote != null && !isTpOnly && selectedFilterAddOnIds.isNotEmpty()) {
                val selectedItems = buildAddonBreakupItems(
                    selectedFilterAddOnIds = selectedFilterAddOnIds,
                    addonPrices = buildAddonPriceMap(quote = quote, snapshot = snapshot),
                    fallbackAddOns = buildFallbackSelectedAddOns(quote = quote, snapshot = snapshot)
                )
                selectedItems + buffet?.extraAddOns.orEmpty().map {
                    toAddonBreakupItem(id = it.id, title = it.name, price = it.price)
                }
            } else {
                emptyList()
            }
            val addonTotal = when {
                buffet != null -> buffet.addonPremium
                addonItems.isNotEmpty() -> addonItems.sumOf { it.amount }
                else -> 0
            }
            val unavailableAddonCount = addonItems.count { it.amountDisplayOverride == "N/A" }

            val sectionITotal = (snapshot.tpBasic + snapshot.tpCngLpg - snapshot.tpTppd).coerceAtLeast(0)
            val thirdPartyGroup = PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Section I",
                title = "Liability to Third Parties",
                totalAmount = sectionITotal,
                items = listOf(
                    PremiumBreakupItem("Basic Third Party Premium", snapshot.tpBasic, inlineLabel = "Mandatory"),
                    PremiumBreakupItem(
                        "Bi Fuel Kit Liability",
                        snapshot.tpCngLpg,
                        inlineLabel = "Included",
                        amountDisplayOverride = if (snapshot.tpCngLpg <= 0) "N/A" else null
                    ),
                    PremiumBreakupItem(
                        "TPPD Discount",
                        snapshot.tpTppd,
                        isDeduction = true,
                        inlineLabel = "Deduction",
                        amountDisplayOverride = if (snapshot.tpTppd <= 0) "N/A" else null
                    )
                )
            )

            val sectionIITotal =
                (snapshot.tpOccupantsLl + snapshot.tpPaidDriverLl + snapshot.tpEmployeeLl).coerceAtLeast(0)
            val sectionIIGroup = PremiumBreakupGroup(
                id = "section_ii",
                categoryCaption = "Section II",
                title = "Legal Liability to Occupants / Pillion Rider",
                totalAmount = sectionIITotal,
                items = listOfNotNull(
                    PremiumBreakupItem(
                        "Legal Liability to Occupants / Pillion Rider",
                        snapshot.tpOccupantsLl,
                        inlineLabel = "Choice pending · excluded from initial estimate"
                    ),
                    PremiumBreakupItem(
                        "Legal Liability to Paid Driver",
                        snapshot.tpPaidDriverLl,
                        inlineLabel = if (snapshot.tpPaidDriverLl <= 0) "Not selected" else null
                    ),
                    snapshot.tpEmployeeLl.takeIf { it > 0 }
                        ?.let { PremiumBreakupItem("Legal Liability to Employee", it) }
                )
            )

            val occupantsPa = maxOf(snapshot.tpOccupantsPa, snapshot.tpUnnamedPassengerPa)
            val sectionIIITotal = (snapshot.tpOwnerDriverPa + occupantsPa + snapshot.tpPaidDriverPa).coerceAtLeast(0)
            val sectionIIIGroup = PremiumBreakupGroup(
                id = "section_iii",
                categoryCaption = "Section III",
                title = "Personal Accident Cover",
                totalAmount = sectionIIITotal,
                items = listOf(
                    PremiumBreakupItem(
                        "III (i) Mandatory Personal Accident Cover For Owner-Insured",
                        snapshot.tpOwnerDriverPa,
                        inlineLabel = "Insurer CPA"
                    ),
                    PremiumBreakupItem(
                        "III (ii) PA Cover for Occupants / Pillion Rider",
                        occupantsPa,
                        inlineLabel = "Choice pending · excluded from initial estimate",
                        amountDisplayOverride = if (occupantsPa <= 0) "N/A" else null
                    ),
                    PremiumBreakupItem(
                        "PA Cover for Paid Driver",
                        snapshot.tpPaidDriverPa,
                        inlineLabel = if (snapshot.tpPaidDriverPa <= 0) "Not selected" else null
                    )
                )
            )

            val sectionIVTotal = if (isTpOnly) 0 else (snapshot.ownDamageFromRows() + addonTotal).coerceAtLeast(0)
            val baseCoverGroup = if (isTpOnly) {
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Section IV",
                    title = "Loss of or Damage to the Vehicle Insured",
                    totalAmount = 0,
                    totalAmountDisplayOverride = "N/A",
                    items = listOf(PremiumBreakupItem("OD Discount", snapshot.odDiscount, inlineLabel = "Deduction"))
                )
            } else {
                val baseItems = buildList {
                    add(PremiumBreakupItem("Basic OD", snapshot.odBasic, inlineLabel = "Illustrative"))
                    add(PremiumBreakupItem("OD Discount", snapshot.odDiscount, isDeduction = true, inlineLabel = "Deduction"))
                    add(PremiumBreakupItem("No Claim Bonus", snapshot.odNcbDiscount, isDeduction = true, inlineLabel = "Deduction"))
                    add(
                        PremiumBreakupItem(
                            "Non Electrical Accessories",
                            snapshot.odNonElectricalAccessories,
                            inlineLabel = "Included",
                            amountDisplayOverride = if (snapshot.odNonElectricalAccessories <= 0) "N/A" else null
                        )
                    )
                    add(
                        PremiumBreakupItem(
                            "Electrical Accessories",
                            snapshot.odElectricalAccessories,
                            inlineLabel = "Included",
                            amountDisplayOverride = if (snapshot.odElectricalAccessories <= 0) "N/A" else null
                        )
                    )
                    add(
                        PremiumBreakupItem(
                            "Bi Fuel Kit",
                            snapshot.odCngLpg,
                            inlineLabel = "Included",
                            amountDisplayOverride = if (snapshot.odCngLpg <= 0) "N/A" else null
                        )
                    )
                    add(
                        PremiumBreakupItem(
                            "Anti Theft Discount",
                            snapshot.odAntiTheftDiscount,
                            isDeduction = true,
                            inlineLabel = "Deduction",
                            amountDisplayOverride = if (snapshot.odAntiTheftDiscount <= 0) "N/A" else null
                        )
                    )
                    add(
                        PremiumBreakupItem(
                            "Voluntary Discount",
                            snapshot.odVoluntaryDiscount,
                            isDeduction = true,
                            inlineLabel = "Deduction",
                            amountDisplayOverride = if (snapshot.odVoluntaryDiscount <= 0) "N/A" else null
                        )
                    )
                    // Only when given, so the rows always add up to the section total
                    if (snapshot.odGarageDiscount > 0) {
                        add(
                            PremiumBreakupItem(
                                "Garage Benefit Discount",
                                snapshot.odGarageDiscount,
                                isDeduction = true,
                                inlineLabel = "Deduction"
                            )
                        )
                    }
                    if (snapshot.odPaydDiscount > 0) {
                        add(
                            PremiumBreakupItem(
                                "Pay As You Drive Discount",
                                snapshot.odPaydDiscount,
                                isDeduction = true,
                                inlineLabel = "Deduction"
                            )
                        )
                    }
                    addAll(addonItems)
                }
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Section IV",
                    title = "Loss of or Damage to the Vehicle Insured",
                    totalAmount = sectionIVTotal,
                    totalAmountDisplayOverride = if (sectionIVTotal <= 0) "N/A" else null,
                    items = baseItems
                )
            }

            // Zextra is charged on top of the insurer's premium: not in Net, GST or Final
            val bundleGroup = if (snapshot.bundleNetPremium > 0) {
                PremiumBreakupGroup(
                    id = "bundle",
                    categoryCaption = "Bundle · not included in Final Premium",
                    title = "Bundle Details",
                    totalAmount = snapshot.bundleNetPremium,
                    items = listOf(PremiumBreakupItem("Zextra Switch Cover", snapshot.bundleNetPremium))
                )
            } else {
                null
            }

            // Net + GST = Final, all three the insurer's own amounts
            val netInsurancePremium = (snapshot.finalPremium - snapshot.serviceTax)
                .takeIf { it > 0 && snapshot.serviceTax > 0 }
                ?: (sectionITotal + sectionIITotal + sectionIIITotal + sectionIVTotal).takeIf { it > 0 }
                ?: snapshot.netPremium.takeIf { it > 0 }

            val taxesGroup = PremiumBreakupGroup(
                id = "taxes",
                categoryCaption = "Taxes",
                title = "Applicable GST (illustrative 18%)",
                totalAmount = snapshot.serviceTax,
                items = listOf(PremiumBreakupItem("Motor Insurance GST", snapshot.serviceTax)),
                isExpandable = true
            )

            // Only for an individual who chose No CPA: Zextra and Insurer CPA both include a PA cover
            val declinedPa = uiState != null && !uiState.isCompany && !uiState.isOdOnlyFilter &&
                uiState.cpaCoverageOption == CpaCoverageOption.NO_CPA && snapshot.tpOwnerDriverPa <= 0

            return PolicyBreakupDetails(
                insurerName = quote?.insurerName.orEmpty(),
                insurerLogoType = quote?.insurerLogoType.orEmpty(),
                insurerLogoUrl = quote?.insurerLogoUrl,
                insurerLogoBackupUrl = quote?.insurerLogoBackupUrl,
                vehicleInfo = vehicleInfo,
                baseCoverGroup = baseCoverGroup,
                thirdPartyGroup = thirdPartyGroup,
                bundleGroup = bundleGroup,
                addonGroup = null,
                taxesGroup = taxesGroup,
                finalPremium = snapshot.finalPremium,
                showNoPaDisclaimer = declinedPa,
                sectionIIGroup = sectionIIGroup,
                sectionIIIGroup = sectionIIIGroup,
                netInsurancePremium = netInsurancePremium,
                pricingNoticeSuffix = if (unavailableAddonCount > 0) {
                    "$unavailableAddonCount selected add-on(s) unavailable"
                } else {
                    null
                },
                addOnItems = addonItems,
                addOnTotal = if (isTpOnly) 0 else addonTotal
            )
        }

        /** Sample values for previews and tests only; live screens use [fromQuote]. */
        fun createSample(
            quote: MotorQuote? = null,
            uiState: NewCarUiState? = null
        ): PolicyBreakupDetails {
            val q = quote ?: MotorQuote(
                id = "TATA-01",
                insurerName = "Tata AIG",
                insurerLogoType = "tata",
                finalPremium = 4122,
                idvValue = 110831,
                zextraSwitchCoverPrice = 400
            )

            val carModelText = run {
                val make = uiState?.make?.ifBlank { null } ?: "Maruti"
                val model = uiState?.model?.ifBlank { null } ?: "Wagon R"
                val fuel = uiState?.fuel?.ifBlank { null } ?: "Petrol"
                val variant = uiState?.variant?.ifBlank { null }
                    ?: uiState?.selectedVariant?.label
                    ?: "1.0 VXI PLUS (998 CC)"
                listOf(make, model, fuel, variant).joinToString(", ")
            }

            val crn = uiState?.crnNumber.orEmpty()
            val regDate = uiState?.registrationDate?.ifBlank { null } ?: "18 Oct, 2011"
            val planName = if (q.id == uiState?.recommendedQuote?.id) "GOLD" else "Basic"
            // Third-party-only: no own damage, so no IDV, NCB, OD discounts or add-ons
            val isTpOnly = uiState?.isTpOnlyFilter == true

            val vehicleInfo = PolicyVehicleInfo(
                carModel = carModelText,
                idv = if (isTpOnly) null else q.idvValue,
                crn = crn,
                regDate = regDate,
                newNcb = if (isTpOnly) null else "20%",
                planName = planName
            )

            // Base Cover Breakdown:
            val basicOd = 373
            val odDiscount = 0
            val ncbDiscount = 75
            val netOd = (basicOd - odDiscount - ncbDiscount).coerceAtLeast(0)

            val baseCoverGroup = if (isTpOnly) {
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Section IV",
                    title = "Loss of or Damage to the Vehicle Insured",
                    totalAmount = 0,
                    totalAmountDisplayOverride = "N/A",
                    items = listOf(PremiumBreakupItem("OD Discount", 0, inlineLabel = "Deduction"))
                )
            } else {
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Section IV",
                    title = "Loss of or Damage to the Vehicle Insured",
                    totalAmount = netOd, // 298
                    items = listOf(
                        PremiumBreakupItem("Basic OD", basicOd, inlineLabel = "Illustrative"),
                        PremiumBreakupItem("OD Discount", odDiscount, isDeduction = true, inlineLabel = "Deduction"),
                        PremiumBreakupItem("No Claim Bonus", ncbDiscount, isDeduction = true, inlineLabel = "Deduction")
                    )
                )
            }

            // Third Party Cover Breakdown:
            val tpAmount = 2094
            val thirdPartyGroup = PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Section I",
                title = "Liability to Third Parties",
                totalAmount = tpAmount,
                items = listOf(
                    PremiumBreakupItem("Basic Third Party Premium", tpAmount, inlineLabel = "Mandatory"),
                    PremiumBreakupItem("III (i) Mandatory Personal Accident Cover For Owner-Insured", 0, inlineLabel = "Insurer CPA")
                )
            )

            // Bundle Cover Breakdown:
            val bundleAmount = q.zextraSwitchCoverPrice.coerceAtLeast(400)
            val bundleGroup = PremiumBreakupGroup(
                id = "bundle",
                categoryCaption = "Bundle",
                title = "Bundle Details",
                totalAmount = bundleAmount,
                items = listOf(
                    PremiumBreakupItem("Zextra Switch Cover", bundleAmount)
                )
            )

            // Add-ons Cover Breakdown:
            val selectedFilterAddOnIds = uiState?.appliedQuoteFilter?.selectedAddOnIds.orEmpty()
            val sampleFallbackAddOns = if (q.addOns.isNotEmpty()) {
                q.addOns
            } else {
                listOf(
                    MotorAddOn(MotorQuoteFilterData.ZERO_DEP_ADDON_ID, "Zero Depreciation", 501, isSelected = true),
                    MotorAddOn("addon_consumable_cover", "Consumables", 200, isSelected = true)
                )
            }
            val addOnItems = buildAddonBreakupItems(
                selectedFilterAddOnIds = selectedFilterAddOnIds,
                addonPrices = q.addonPrices,
                fallbackAddOns = sampleFallbackAddOns
            )
            val addonTotal = if (selectedFilterAddOnIds.isNotEmpty()) {
                addOnItems.sumOf { it.amount }
            } else {
                addOnItems.sumOf { it.amount }.takeIf { it > 0 } ?: 701
            }
            val addonGroup = if (isTpOnly) null else PremiumBreakupGroup(
                id = "addons",
                categoryCaption = "Addons",
                title = "Addon Details",
                totalAmount = addonTotal,
                items = addOnItems
            )

            // Net Premium = 298 + 2094 + 400 + 701 = 3493
            // GST @ 18% = ~629
            // Final = 4122
            val netPremium = (baseCoverGroup?.totalAmount ?: 0) + tpAmount + bundleAmount + (addonGroup?.totalAmount ?: 0)
            val gstAmount = (netPremium * 0.18).toInt().coerceAtLeast(629)
            val calculatedFinal = netPremium + gstAmount

            val taxesGroup = PremiumBreakupGroup(
                id = "taxes",
                categoryCaption = "Taxes",
                title = "Applicable GST (illustrative 18%)",
                totalAmount = gstAmount,
                items = emptyList(),
                isExpandable = false
            )

            return PolicyBreakupDetails(
                insurerName = q.insurerName.ifBlank { "Tata AIG" },
                insurerLogoType = q.insurerLogoType,
                insurerLogoUrl = q.insurerLogoUrl,
                insurerLogoBackupUrl = q.insurerLogoBackupUrl,
                vehicleInfo = vehicleInfo,
                baseCoverGroup = baseCoverGroup,
                thirdPartyGroup = thirdPartyGroup,
                bundleGroup = bundleGroup,
                addonGroup = addonGroup,
                taxesGroup = taxesGroup,
                finalPremium = if (q.finalPremium > 0) q.finalPremium else calculatedFinal,
                addOnItems = addonGroup?.items.orEmpty(),
                addOnTotal = addonGroup?.totalAmount ?: 0
            )
        }

        private fun buildAddonPriceMap(
            quote: MotorQuote,
            snapshot: PolicyBreakupSnapshot
        ): Map<String, Int> = buildMap {
            snapshot.addonItems.forEach { item ->
                if (item.price > 0) put(item.id, item.price)
            }
            quote.addonPrices.forEach { (id, price) ->
                if (price > 0) put(id, price)
            }
        }

        private fun buildFallbackSelectedAddOns(
            quote: MotorQuote,
            snapshot: PolicyBreakupSnapshot
        ): List<MotorAddOn> {
            val deselectedIds = quote.addOns.filter { !it.isSelected }.mapTo(mutableSetOf()) { it.id }
            return buildList {
                addAll(quote.addOns.filter { it.isSelected })
                val seenIds = mapTo(mutableSetOf()) { it.id }
                snapshot.addonItems.forEach { item ->
                    if (item.id !in seenIds && item.id !in deselectedIds) {
                        add(item)
                    }
                }
            }
        }

        /**
         * Syncs Addon Details with Card Quote's selected add-ons in the exact 1..17
         * [MotorQuoteFilterData.addOnItems] sequence, displaying `N/A` when unavailable or zero.
         */
        private fun buildAddonBreakupItems(
            selectedFilterAddOnIds: Set<String>,
            addonPrices: Map<String, Int>,
            fallbackAddOns: List<MotorAddOn>
        ): List<PremiumBreakupItem> {
            val selectedFallback = fallbackAddOns.filter { it.isSelected }
            val priceById = buildMap {
                selectedFallback.forEach { addOn ->
                    if (addOn.price > 0) put(addOn.id, addOn.price)
                }
                addonPrices.forEach { (id, price) ->
                    if (price > 0) put(id, price)
                }
            }

            if (selectedFilterAddOnIds.isNotEmpty()) {
                return MotorQuoteFilterData.addOnItems
                    .filter { it.id in selectedFilterAddOnIds }
                    .map { item ->
                        val price = priceById[item.id] ?: 0
                        toAddonBreakupItem(
                            id = item.id,
                            title = item.title,
                            price = price
                        )
                    }
            }

            return MotorQuoteFilterData.addOnItems.mapNotNull { filterItem ->
                val matched = selectedFallback.firstOrNull { addOn ->
                    addOn.id == filterItem.id ||
                        addOn.name.trim().equals(filterItem.title, ignoreCase = true)
                } ?: return@mapNotNull null
                val price = priceById[filterItem.id] ?: matched.price
                toAddonBreakupItem(
                    id = filterItem.id,
                    title = filterItem.title,
                    price = price
                )
            }
        }

        private fun toAddonBreakupItem(
            id: String,
            title: String,
            price: Int
        ): PremiumBreakupItem {
            val resolvedPrice = price.coerceAtLeast(0)
            val displayTitle = when (id) {
                MotorQuoteFilterData.ROAD_ASSIST_ADDON_ID -> "Roadside Assistance"
                "addon_emergency_transport_hotel" -> "Emergency Transport & Hotel"
                else -> title
            }
            val inlineStatus = when {
                id == MotorQuoteFilterData.ZERO_DEP_ADDON_ID -> "1 Claim"
                resolvedPrice <= 0 -> "Unavailable in captured insurer plan"
                else -> "Selected"
            }
            return PremiumBreakupItem(
                label = displayTitle,
                amount = resolvedPrice,
                inlineLabel = inlineStatus,
                amountDisplayOverride = if (resolvedPrice <= 0) "N/A" else null,
                addOnId = id
            )
        }
    }
}

/** Own damage as its visible rows add up; the insurer's own total when it sent no rows. */
private fun PolicyBreakupSnapshot.ownDamageFromRows(): Int {
    val rows = odBasic - odDiscount - odNcbDiscount + odNonElectricalAccessories +
        odElectricalAccessories + odCngLpg - odAntiTheftDiscount - odVoluntaryDiscount -
        odGarageDiscount - odPaydDiscount
    return if (rows > 0) rows else odFinalPremium
}
