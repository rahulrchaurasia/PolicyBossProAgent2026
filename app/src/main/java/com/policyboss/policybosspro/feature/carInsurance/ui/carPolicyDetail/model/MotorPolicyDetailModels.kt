package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyBreakupSnapshot
import com.policyboss.policybosspro.feature.carInsurance.model.sendsInsurerCpa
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
    val amountDisplayOverride: String? = null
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
    /** Own Damage premium with its discounts and NCB; null for TP-only. */
    val baseCoverGroup: PremiumBreakupGroup?,
    val thirdPartyGroup: PremiumBreakupGroup,
    val bundleGroup: PremiumBreakupGroup?,
    /** Add-ons; null for TP-only or when addon total is 0. */
    val addonGroup: PremiumBreakupGroup?,
    val taxesGroup: PremiumBreakupGroup,
    val finalPremium: Int,
    val showNoPaDisclaimer: Boolean = false
) {
    val formattedFinalPremium: String
        get() = "₹${MotorQuote.formatIndianCurrency(finalPremium)}"

    companion object {
        fun fromQuote(
            quote: MotorQuote?,
            uiState: NewCarUiState?
        ): PolicyBreakupDetails {
            val snapshot = quote?.breakupSnapshot ?: return createSample(quote = quote, uiState = uiState)
            val isTpOnly = uiState?.isTpOnlyFilter == true

            val carModelText = listOfNotNull(
                uiState?.make?.takeIf { it.isNotBlank() },
                uiState?.model?.takeIf { it.isNotBlank() },
                uiState?.fuel?.takeIf { it.isNotBlank() },
                uiState?.variant?.takeIf { it.isNotBlank() } ?: uiState?.selectedVariant?.label
            ).joinToString(", ")

            val vehicleInfo = PolicyVehicleInfo(
                carModel = carModelText,
                idv = if (isTpOnly) null else quote.idvValue,
                crn = uiState?.crnNumber.orEmpty(),
                regDate = uiState?.registrationDate.orEmpty(),
                newNcb = if (isTpOnly) null else uiState?.newNcbText,
                planName = quote.planName?.takeIf { it.isNotBlank() } ?: if (isTpOnly) "TP" else "Basic"
            )

            val baseCoverGroup = if (isTpOnly) {
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Base Cover",
                    title = "Own Damage Premium (A)",
                    totalAmount = 0,
                    totalAmountDisplayOverride = "N/A",
                    items = listOf(PremiumBreakupItem("O.D. Discount", snapshot.odDiscount))
                )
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
                    add(PremiumBreakupItem("No Claim Bonus", snapshot.odNcbDiscount, isDeduction = true))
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
                add(PremiumBreakupItem("PA Owner Driver", snapshot.tpOwnerDriverPa))
                if (snapshot.tpUnnamedPassengerPa > 0) {
                    add(PremiumBreakupItem("PA for Unnamed Passenger", snapshot.tpUnnamedPassengerPa))
                }
                if (snapshot.tpPaidDriverPa > 0) {
                    add(PremiumBreakupItem("PA Cover For Paid Driver", snapshot.tpPaidDriverPa))
                }
                if (snapshot.tpPaidDriverLl > 0) {
                    add(PremiumBreakupItem("Legal Liability To Paid Driver", snapshot.tpPaidDriverLl))
                }
                if (snapshot.tpTppd > 0) {
                    add(PremiumBreakupItem("TPPD Discount", snapshot.tpTppd))
                }
            }
            val thirdPartyGroup = PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Third Party Cover",
                title = "Third Party Premium (B)",
                totalAmount = snapshot.tpFinalPremium,
                items = thirdPartyItems
            )

            val bundleGroup = if (snapshot.bundleNetPremium > 0) {
                PremiumBreakupGroup(
                    id = "bundle",
                    categoryCaption = "Bundle",
                    title = "Bundle Details",
                    totalAmount = snapshot.bundleNetPremium,
                    items = listOf(PremiumBreakupItem("Zextra Switch Cover", snapshot.bundleNetPremium))
                )
            } else {
                null
            }

            val selectedFilterAddOnIds = uiState?.appliedQuoteFilter?.selectedAddOnIds.orEmpty()
            // Add-ons follow the applied filter only, same as the quote card: the insurer's
            // add-on price list is not what the agent asked for.
            val addonGroup = if (!isTpOnly && selectedFilterAddOnIds.isNotEmpty()) {
                val selectedItems = buildAddonBreakupItems(
                    selectedFilterAddOnIds = selectedFilterAddOnIds,
                    addonPrices = buildAddonPriceMap(quote = quote, snapshot = snapshot),
                    fallbackAddOns = buildFallbackSelectedAddOns(quote = quote, snapshot = snapshot)
                )
                // BUFFET: the plan's extras are paid for too, so they are listed and counted
                val buffet = quote.buffetSelection
                val addonItems = selectedItems + buffet?.extraAddOns.orEmpty().map {
                    toAddonBreakupItem(id = it.id, title = it.name, price = it.price)
                }
                PremiumBreakupGroup(
                    id = "addons",
                    categoryCaption = "Addons",
                    title = "Addon Details",
                    // Only the applied add-ons count, not every price the insurer listed
                    totalAmount = buffet?.addonPremium ?: addonItems.sumOf { it.amount },
                    items = addonItems
                )
            } else {
                null
            }

            val taxesGroup = PremiumBreakupGroup(
                id = "taxes",
                categoryCaption = "Taxes",
                title = "GST@18",
                totalAmount = snapshot.serviceTax,
                items = emptyList(),
                isExpandable = false
            )

            val isPaChosen = (uiState?.sendsInsurerCpa() == true) || snapshot.tpOwnerDriverPa > 0

            return PolicyBreakupDetails(
                insurerName = quote.insurerName,
                insurerLogoType = quote.insurerLogoType,
                insurerLogoUrl = quote.insurerLogoUrl,
                insurerLogoBackupUrl = quote.insurerLogoBackupUrl,
                vehicleInfo = vehicleInfo,
                baseCoverGroup = baseCoverGroup,
                thirdPartyGroup = thirdPartyGroup,
                bundleGroup = bundleGroup,
                addonGroup = addonGroup,
                taxesGroup = taxesGroup,
                finalPremium = snapshot.finalPremium,
                showNoPaDisclaimer = !isPaChosen
            )
        }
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
                    categoryCaption = "Base Cover",
                    title = "Own Damage Premium (A)",
                    totalAmount = 0,
                    totalAmountDisplayOverride = "N/A",
                    items = listOf(PremiumBreakupItem("O.D. Discount", 0))
                )
            } else {
                PremiumBreakupGroup(
                    id = "base_cover",
                    categoryCaption = "Base Cover",
                    title = "Own Damage Premium (A)",
                    totalAmount = netOd, // 298
                    items = listOf(
                        PremiumBreakupItem("Basic OD", basicOd),
                        PremiumBreakupItem("O.D. Discount", odDiscount, isDeduction = true),
                        PremiumBreakupItem("No Claim Bonus", ncbDiscount, isDeduction = true)
                    )
                )
            }

            // Third Party Cover Breakdown:
            val tpAmount = 2094
            val thirdPartyGroup = PremiumBreakupGroup(
                id = "third_party",
                categoryCaption = "Third Party Cover",
                title = "Third Party Premium (B)",
                totalAmount = tpAmount,
                items = listOf(
                    PremiumBreakupItem("Basic 3rd Party Premium", tpAmount),
                    PremiumBreakupItem("PA Owner Driver", 0)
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
                title = "GST@18",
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
                finalPremium = if (q.finalPremium > 0) q.finalPremium else calculatedFinal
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
            return PremiumBreakupItem(
                label = title,
                amount = resolvedPrice,
                inlineLabel = if (id == MotorQuoteFilterData.ZERO_DEP_ADDON_ID) {
                    "As per policy wording"
                } else {
                    null
                },
                amountDisplayOverride = if (resolvedPrice <= 0) "N/A" else null
            )
        }
    }
}
