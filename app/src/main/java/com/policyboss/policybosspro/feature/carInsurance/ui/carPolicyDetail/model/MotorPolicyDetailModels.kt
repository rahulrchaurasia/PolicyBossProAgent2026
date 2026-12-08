package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.sendsInsurerCpa
import kotlinx.serialization.Serializable
import java.util.Locale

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

            val ncbValue = uiState?.selectedNcb?.label?.takeIf { it.isNotBlank() }
                ?: uiState?.selectedNcb?.value?.takeIf { it.isNotBlank() }?.let { "$it%" }

            val vehicleInfo = PolicyVehicleInfo(
                carModel = carModelText,
                idv = if (isTpOnly) null else quote.idvValue,
                crn = uiState?.crnNumber.orEmpty(),
                regDate = uiState?.registrationDate.orEmpty(),
                newNcb = if (isTpOnly) null else ncbValue,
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
                    add(PremiumBreakupItem("Garage Benefit Discount", snapshot.odGarageDiscount, isDeduction = true))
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

            val addonGroup = if (!isTpOnly && snapshot.addonTotalPremium > 0) {
                PremiumBreakupGroup(
                    id = "addons",
                    categoryCaption = "Addons",
                    title = "Addon Details",
                    totalAmount = snapshot.addonTotalPremium,
                    items = buildAddonBreakupItems(
                        rawItems = snapshot.addonItems.map { it.name to it.price }
                    )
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
            val planName = if (q.isRecommended) "GOLD" else "Basic"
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
            val garageBenefitDiscount = 0
            val ncbDiscount = 75
            val netOd = (basicOd - odDiscount - garageBenefitDiscount - ncbDiscount).coerceAtLeast(0)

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
                        PremiumBreakupItem("Garage Benefit Discount", garageBenefitDiscount, isDeduction = true),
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
            val rawAddOnItems = if (q.addOns.isNotEmpty()) {
                q.addOns.filter { it.isSelected }.map { it.name to it.price }
            } else {
                listOf(
                    "Zero Depreciation" to 501,
                    "Consumables" to 200
                )
            }
            val addOnItems = buildAddonBreakupItems(rawItems = rawAddOnItems)
            val addonTotal = addOnItems.sumOf { it.amount }.takeIf { it > 0 } ?: 701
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
                vehicleInfo = vehicleInfo,
                baseCoverGroup = baseCoverGroup,
                thirdPartyGroup = thirdPartyGroup,
                bundleGroup = bundleGroup,
                addonGroup = addonGroup,
                taxesGroup = taxesGroup,
                finalPremium = if (q.finalPremium > 0) q.finalPremium else calculatedFinal
            )
        }

        private fun buildAddonBreakupItems(
            rawItems: List<Pair<String, Int>>
        ): List<PremiumBreakupItem> {
            val mapped = rawItems.map { (name, price) ->
                val normalized = name.trim().lowercase(Locale.ENGLISH)
                when (normalized) {
                    "zero depreciation" -> PremiumBreakupItem(
                        label = name,
                        amount = price,
                        inlineLabel = "As per policy wording"
                    )
                    "roadside assistance" -> PremiumBreakupItem(
                        label = "RoadSide Assistance",
                        amount = price,
                        amountDisplayOverride = if (price <= 0) "N/A" else null
                    )
                    else -> PremiumBreakupItem(name, price)
                }
            }.toMutableList()

            val hasRsa = mapped.any { it.label.equals("RoadSide Assistance", ignoreCase = true) }
            if (!hasRsa) {
                val zeroDepIndex = mapped.indexOfFirst { it.label.equals("Zero Depreciation", ignoreCase = true) }
                val rsaItem = PremiumBreakupItem(
                    label = "RoadSide Assistance",
                    amount = 0,
                    amountDisplayOverride = "N/A"
                )
                if (zeroDepIndex >= 0) {
                    mapped.add(zeroDepIndex + 1, rsaItem)
                } else {
                    mapped.add(0, rsaItem)
                }
            }
            return mapped
        }
    }
}
