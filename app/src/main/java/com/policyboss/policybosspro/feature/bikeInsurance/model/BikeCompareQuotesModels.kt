package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareAccordionSectionModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareGridRowModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfPospInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfVehicleInfo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class BikeCompareQuoteColumn(
    val quote: BikeQuote,
    val insurerName: String,
    val insurerLogoUrl: String?,
    val insurerLogoBackupUrl: String?,
    val plusInsurerName: String? = null,
    val plusInsurerLogoUrl: String? = null,
    val plusInsurerLogoBackupUrl: String? = null,
    val isZextraPlusQuote: Boolean = false,
    val netPremium: Int,
    val finalPremium: Int,
    val formattedFinalPremium: String,
    val idv: Int?,
    val formattedIdv: String
)

@Immutable
data class BikeCompareQuotesUiState(
    val crnNumber: String = "",
    val columns: List<BikeCompareQuoteColumn> = emptyList(),
    val odSection: CompareAccordionSectionModel = CompareAccordionSectionModel(
        id = SECTION_OD,
        title = "Own Damage Premium (A)",
        totals = emptyList(),
        rows = emptyList()
    ),
    val tpSection: CompareAccordionSectionModel = CompareAccordionSectionModel(
        id = SECTION_TP,
        title = "Third Party Premium (B)",
        totals = emptyList(),
        rows = emptyList()
    ),
    val bundleSection: CompareAccordionSectionModel? = null,
    val addonSection: CompareAccordionSectionModel? = null,
    val gstRow: CompareGridRowModel = CompareGridRowModel(
        id = "gst",
        label = "Service Tax/GST (D)",
        values = emptyList()
    ),
    val expandedSectionIds: Set<String> = setOf(SECTION_OD, SECTION_TP, SECTION_BUNDLE, SECTION_ADDONS),
    val vehicleInfo: ComparePdfVehicleInfo = ComparePdfVehicleInfo(),
    val pospInfo: ComparePdfPospInfo = ComparePdfPospInfo()
) {
    companion object {
        const val SECTION_OD = "od"
        const val SECTION_TP = "tp"
        const val SECTION_BUNDLE = "bundle"
        const val SECTION_ADDONS = "addons"
    }
}

object BikeCompareQuotesMapper {

    fun map(
        selectedQuotes: List<BikeQuote>,
        uiState: BikeUiState,
        pospInfo: ComparePdfPospInfo = ComparePdfPospInfo()
    ): BikeCompareQuotesUiState {
        val breakups = selectedQuotes.map { BikePolicyBreakupDetails.fromQuote(it, uiState) }

        val columns = selectedQuotes.zip(breakups).map { (quote, breakup) ->
            val idvValue = if (uiState.isTpOnlyFilter) null else quote.idvValue
            val finalTotal = if (breakup.finalPremium > 0) breakup.finalPremium else quote.effectivePremium(uiState.isZextraActive)
            BikeCompareQuoteColumn(
                quote = quote,
                insurerName = breakup.insurerName,
                insurerLogoUrl = quote.insurerLogoUrl,
                insurerLogoBackupUrl = quote.insurerLogoBackupUrl,
                plusInsurerName = quote.plusInsurerName,
                plusInsurerLogoUrl = quote.plusInsurerLogoUrl,
                plusInsurerLogoBackupUrl = quote.plusInsurerLogoBackupUrl,
                isZextraPlusQuote = quote.isZextraPlusQuote,
                netPremium = breakup.netPremium,
                finalPremium = finalTotal,
                formattedFinalPremium = "₹${MotorQuote.formatIndianCurrency(finalTotal)}",
                idv = idvValue,
                formattedIdv = idvValue?.takeIf { it > 0 }?.let { "₹${MotorQuote.formatIndianCurrency(it)}" } ?: "N/A"
            )
        }

        fun buildGroupSection(
            id: String,
            title: String,
            groups: List<com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup?>
        ): CompareAccordionSectionModel {
            val totals = groups.map { group ->
                val override = group?.totalAmountDisplayOverride
                when {
                    override != null -> override
                    group != null && group.totalAmount > 0 -> "₹${MotorQuote.formatIndianCurrency(group.totalAmount)}"
                    else -> "N/A"
                }
            }
            val orderedLabels = mutableListOf<String>()
            val inlineByLabel = mutableMapOf<String, String?>()
            groups.forEach { group ->
                group?.items?.forEach { item ->
                    if (item.label !in orderedLabels) orderedLabels += item.label
                    if (!item.inlineLabel.isNullOrBlank()) inlineByLabel[item.label] = item.inlineLabel
                }
            }
            val rows = orderedLabels.map { rowLabel ->
                CompareGridRowModel(
                    id = "${id}_$rowLabel",
                    label = rowLabel,
                    inlineLabel = inlineByLabel[rowLabel],
                    values = groups.map { group ->
                        val item = group?.items?.firstOrNull { it.label == rowLabel }
                        when {
                            item == null -> "N/A"
                            item.amountDisplayOverride != null -> item.amountDisplayOverride
                            item.amount > 0 -> "₹${MotorQuote.formatIndianCurrency(item.amount)}"
                            else -> "N/A"
                        }
                    }
                )
            }
            return CompareAccordionSectionModel(id = id, title = title, totals = totals, rows = rows)
        }

        val odSection = buildGroupSection(
            id = BikeCompareQuotesUiState.SECTION_OD,
            title = "Own Damage Premium (A)",
            groups = breakups.map { it.baseCoverGroup }
        )

        val tpSection = buildGroupSection(
            id = BikeCompareQuotesUiState.SECTION_TP,
            title = "Third Party Premium (B)",
            groups = breakups.map { it.thirdPartyGroup }
        )

        val bundleGroups = breakups.map { it.bundleGroup }
        val bundleSection = if (bundleGroups.any { it != null }) {
            buildGroupSection(
                id = BikeCompareQuotesUiState.SECTION_BUNDLE,
                title = "Bundle Details",
                groups = bundleGroups
            )
        } else {
            null
        }

        val addonGroups = breakups.map { it.addonGroup }
        val addonSection = if (!uiState.isTpOnlyFilter && uiState.appliedQuoteFilter.selectedAddOnIds.isNotEmpty()) {
            buildGroupSection(
                id = BikeCompareQuotesUiState.SECTION_ADDONS,
                title = "Addon Details (C)",
                groups = addonGroups
            )
        } else {
            null
        }

        val gstRow = CompareGridRowModel(
            id = "gst",
            label = "Service Tax/GST (D)",
            values = breakups.map { breakup ->
                val gst = breakup.taxesGroup.totalAmount
                if (gst > 0) "₹${MotorQuote.formatIndianCurrency(gst)}" else "N/A"
            }
        )

        val todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))
        val vehicleInfo = ComparePdfVehicleInfo(
            makeModel = listOf(uiState.make, uiState.model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "N/A" },
            fuel = uiState.fuel.ifBlank { "PETROL" },
            variant = uiState.quoteVariantDisplayText.ifBlank { uiState.variant.ifBlank { "N/A" } },
            rto = uiState.selectedRtoItem?.displayText ?: uiState.selectedRto?.label ?: "N/A",
            regDate = uiState.registrationDate.ifBlank { "N/A" },
            expiryDate = uiState.displayExpiryDate,
            lastClaimStatus = uiState.displayClaimStatus,
            lastYearNcb = uiState.displayPreviousNcb,
            newNcb = uiState.displayNewNcb,
            quoteDate = todayStr,
            pdfDate = todayStr
        )

        return BikeCompareQuotesUiState(
            crnNumber = uiState.crnNumber,
            columns = columns,
            odSection = odSection,
            tpSection = tpSection,
            bundleSection = bundleSection,
            addonSection = addonSection,
            gstRow = gstRow,
            vehicleInfo = vehicleInfo,
            pospInfo = pospInfo
        )
    }
}
