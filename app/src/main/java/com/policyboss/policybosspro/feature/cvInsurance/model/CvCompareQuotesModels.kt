package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareAccordionSectionModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareGridRowModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfPospInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfVehicleInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class CvCompareQuoteColumn(
    val quote: CvQuote,
    val insurerName: String,
    val insurerLogoUrl: String?,
    val insurerLogoBackupUrl: String?,
    val netPremium: Int,
    val finalPremium: Int,
    val formattedFinalPremium: String,
    val idv: Int?,
    val formattedIdv: String
)

@Immutable
data class CvCompareQuotesUiState(
    val crnNumber: String = "",
    val columns: List<CvCompareQuoteColumn> = emptyList(),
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
    val addonSection: CompareAccordionSectionModel? = null,
    val gstRow: CompareGridRowModel = CompareGridRowModel(
        id = "gst",
        label = "GST",
        values = emptyList()
    ),
    val expandedSectionIds: Set<String> = setOf(SECTION_OD, SECTION_TP, SECTION_ADDONS),
    val vehicleInfo: ComparePdfVehicleInfo = ComparePdfVehicleInfo(),
    val pospInfo: ComparePdfPospInfo = ComparePdfPospInfo()
) {
    companion object {
        const val SECTION_OD = "od"
        const val SECTION_TP = "tp"
        const val SECTION_ADDONS = "addons"
    }
}

object CvCompareQuotesMapper {

    fun map(
        selectedQuotes: List<CvQuote>,
        uiState: CvUiState,
        pospInfo: ComparePdfPospInfo = ComparePdfPospInfo()
    ): CvCompareQuotesUiState {
        val breakups = selectedQuotes.map { CvPolicyBreakupDetails.fromQuote(it, uiState) }

        val columns = selectedQuotes.zip(breakups).map { (quote, breakup) ->
            val idvValue = if (uiState.isTpOnlyFilter) null else quote.idvValue
            val finalTotal = if (breakup.finalPremium > 0) breakup.finalPremium else quote.netPremium
            CvCompareQuoteColumn(
                quote = quote,
                insurerName = breakup.insurerName,
                insurerLogoUrl = quote.insurerLogoUrl,
                insurerLogoBackupUrl = quote.insurerLogoBackupUrl,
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
            groups: List<PremiumBreakupGroup?>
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
            groups.forEach { group ->
                group?.items?.forEach { item ->
                    if (item.label !in orderedLabels) orderedLabels += item.label
                }
            }
            val rows = orderedLabels.map { rowLabel ->
                CompareGridRowModel(
                    id = "${id}_$rowLabel",
                    label = rowLabel,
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
            id = CvCompareQuotesUiState.SECTION_OD,
            title = "Own Damage Premium (A)",
            groups = breakups.map { it.baseCoverGroup }
        )

        val tpSection = buildGroupSection(
            id = CvCompareQuotesUiState.SECTION_TP,
            title = "Third Party Premium (B)",
            groups = breakups.map { it.thirdPartyGroup }
        )

        val addonGroups = breakups.map { it.addonGroup }
        val addonSection = if (!uiState.isTpOnlyFilter && addonGroups.any { it != null }) {
            buildGroupSection(
                id = CvCompareQuotesUiState.SECTION_ADDONS,
                title = "Addon Details",
                groups = addonGroups
            )
        } else {
            null
        }

        val gstRow = CompareGridRowModel(
            id = "gst",
            label = "GST",
            values = breakups.map { breakup ->
                val gst = breakup.taxesGroup.totalAmount
                if (gst > 0) "₹${MotorQuote.formatIndianCurrency(gst)}" else "N/A"
            }
        )

        val todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH))
        val vehicleInfo = ComparePdfVehicleInfo(
            makeModel = listOf(uiState.displayMake, uiState.displayModel).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "N/A" },
            fuel = uiState.displayFuel.ifBlank { "DIESEL" },
            variant = uiState.vehicleDropdownLabel.takeIf { it != "Select Variant" } ?: "N/A",
            rto = uiState.rtoDisplay.ifBlank { "N/A" },
            regDate = uiState.registrationDate.ifBlank { "N/A" },
            expiryDate = if (uiState.isNewCv) "N/A" else uiState.policyExpiryDate.ifBlank { "N/A" },
            lastClaimStatus = if (uiState.isNewCv || uiState.isTpOnlyFilter) "N/A" else if (uiState.hasClaim) "Yes" else "No",
            lastYearNcb = if (uiState.isNewCv || uiState.isTpOnlyFilter) "N/A" else uiState.ncbPercent,
            newNcb = uiState.displayNewNcb,
            quoteDate = todayStr,
            pdfDate = todayStr
        )

        return CvCompareQuotesUiState(
            crnNumber = uiState.crn,
            columns = columns,
            odSection = odSection,
            tpSection = tpSection,
            addonSection = addonSection,
            gstRow = gstRow,
            vehicleInfo = vehicleInfo,
            pospInfo = pospInfo
        )
    }
}
