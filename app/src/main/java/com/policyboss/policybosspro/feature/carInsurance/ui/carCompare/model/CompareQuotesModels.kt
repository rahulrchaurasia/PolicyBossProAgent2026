package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class CompareQuoteColumn(
    val quote: MotorQuote,
    val insurerName: String,
    val insurerLogoUrl: String?,
    val finalPremium: Int,
    val formattedFinalPremium: String,
    val idv: Int?,
    val formattedIdv: String,
    val insurerLogoBackupUrl: String? = null
)

@Immutable
data class CompareGridRowModel(
    val id: String,
    val label: String,
    val inlineLabel: String? = null,
    val values: List<String>
)

@Immutable
data class CompareAccordionSectionModel(
    val id: String,
    val title: String,
    val totals: List<String>,
    val rows: List<CompareGridRowModel>
)

@Immutable
data class ComparePdfVehicleInfo(
    val makeModel: String = "N/A",
    val fuel: String = "N/A",
    val variant: String = "N/A",
    val rto: String = "N/A",
    val regDate: String = "N/A",
    val expiryDate: String = "N/A",
    val lastClaimStatus: String = "No",
    val lastYearNcb: String = "0%",
    val newNcb: String = "20%",
    val quoteDate: String = "",
    val pdfDate: String = ""
)

@Immutable
data class ComparePdfPospInfo(
    val name: String = "",
    val email: String = "",
    val mobile: String = ""
)

@Immutable
data class CompareQuotesUiState(
    val crnNumber: String = "",
    val columns: List<CompareQuoteColumn> = emptyList(),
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
        label = "Service Tax/GST (D)",
        values = emptyList()
    ),
    val expandedSectionIds: Set<String> = emptySet(),
    val vehicleInfo: ComparePdfVehicleInfo = ComparePdfVehicleInfo(),
    val pospInfo: ComparePdfPospInfo = ComparePdfPospInfo(),
    val activePdfAction: ComparePdfAction? = null,
    val pdfErrorMessage: String? = null,
    val isPolicyDetailPdf: Boolean = false
) {
    val isPdfGenerating: Boolean get() = activePdfAction != null

    companion object {
        const val SECTION_OD = "od"
        const val SECTION_TP = "tp"
        const val SECTION_ADDONS = "addons"
    }
}

enum class ComparePdfAction { DOWNLOAD, SHARE }

sealed interface CompareQuotesUiEvent {
    data object NavigateBack : CompareQuotesUiEvent
    data class OpenBuyNow(val quote: MotorQuote) : CompareQuotesUiEvent
    data class PdfDownloaded(val uriString: String, val fileName: String) : CompareQuotesUiEvent
    data class SharePdfReady(val uriString: String) : CompareQuotesUiEvent
    data class ShowMessage(val message: String) : CompareQuotesUiEvent
}

/**
 * Maps selected [MotorQuote]s and [NewCarUiState] into a multi-column comparison model
 * by reusing [PolicyBreakupDetails.fromQuote] and the synced 1..17 Card Quote add-on sequence.
 */
object CompareQuotesMapper {

    fun map(
        selectedQuotes: List<MotorQuote>,
        uiState: NewCarUiState?,
        pospInfo: ComparePdfPospInfo = ComparePdfPospInfo(),
        today: LocalDate = LocalDate.now()
    ): CompareQuotesUiState {
        val limitedQuotes = selectedQuotes.take(3)
        val breakups = limitedQuotes.map { quote ->
            quote to PolicyBreakupDetails.fromQuote(quote = quote, uiState = uiState)
        }

        val columns = breakups.map { (quote, breakup) ->
            val idv = breakup.vehicleInfo.idv?.takeIf { it > 0 }
            CompareQuoteColumn(
                quote = quote,
                insurerName = breakup.insurerName.ifBlank { quote.insurerName },
                insurerLogoUrl = breakup.insurerLogoUrl ?: quote.insurerLogoUrl,
                finalPremium = breakup.finalPremium,
                formattedFinalPremium = formatCurrencyOrNa(breakup.finalPremium),
                idv = idv,
                formattedIdv = idv?.let { "₹${MotorQuote.formatIndianCurrency(it)}" } ?: "N/A",
                insurerLogoBackupUrl = quote.insurerLogoBackupUrl
            )
        }

        val odSection = CompareAccordionSectionModel(
            id = CompareQuotesUiState.SECTION_OD,
            title = "Own Damage Premium (A)",
            // The insurer's own damage only: the base cover group also counts the add-ons, which are section (C) here
            totals = breakups.map { (quote, breakup) ->
                formatCurrencyOrNa(
                    if (uiState?.isTpOnlyFilter == true) 0
                    else quote.breakupSnapshot?.odFinalPremium ?: breakup.baseCoverGroup?.totalAmount ?: 0
                )
            },
            rows = listOf(
                rowFromBreakup("od_basic", "Basic OD", breakups) { q, b ->
                    findItemAmount(b.baseCoverGroup, "Basic OD") ?: q.breakupSnapshot?.odBasic ?: 0
                },
                rowFromBreakup("od_disc", "O.D. Discount", breakups) { q, b ->
                    findItemAmount(b.baseCoverGroup, "OD Discount") ?: q.breakupSnapshot?.odDiscount ?: 0
                },
                rowFromBreakup("od_cng_lpg", "Bi Fuel Kit", breakups) { q, _ ->
                    q.breakupSnapshot?.odCngLpg ?: 0
                },
                rowFromBreakup("od_elect", "Electrical Accessories", breakups) { q, b ->
                    findItemAmount(b.baseCoverGroup, "Electrical Accessories")
                        ?: q.breakupSnapshot?.odElectricalAccessories
                        ?: 0
                },
                rowFromBreakup("od_non_elect", "Non Electrical Accessories", breakups) { q, b ->
                    findItemAmount(b.baseCoverGroup, "Non Electrical Accessories")
                        ?: q.breakupSnapshot?.odNonElectricalAccessories
                        ?: 0
                },
                rowFromBreakup("od_anti_theft", "Anti Theft Discount", breakups) { q, _ ->
                    q.breakupSnapshot?.odAntiTheftDiscount ?: 0
                },
                rowFromBreakup("od_payd", "Pay As You Drive Discount", breakups) { q, _ ->
                    q.breakupSnapshot?.odPaydDiscount ?: 0
                },
                rowFromBreakup("od_garage", "Garage Benefit Discount", breakups) { q, _ ->
                    q.breakupSnapshot?.odGarageDiscount ?: 0
                },
                rowFromBreakup("od_aai", "Member of Auto Mobile Association", breakups) { q, _ ->
                    q.breakupSnapshot?.odAaiDiscount ?: 0
                },
                rowFromBreakup("od_voluntary", "Voluntary Discount", breakups) { q, _ ->
                    q.breakupSnapshot?.odVoluntaryDiscount ?: 0
                },
                rowFromBreakup("od_ncb", "No Claim Bonus", breakups) { q, b ->
                    findItemAmount(b.baseCoverGroup, "No Claim Bonus") ?: q.breakupSnapshot?.odNcbDiscount ?: 0
                }
            )
        )

        val tpSection = CompareAccordionSectionModel(
            id = CompareQuotesUiState.SECTION_TP,
            title = "Third Party Premium (B)",
            // All liability and personal accident covers listed below, not only the breakup's Section I
            totals = breakups.map { (quote, breakup) ->
                formatCurrencyOrNa(quote.breakupSnapshot?.tpFinalPremium ?: breakup.thirdPartyGroup.totalAmount)
            },
            rows = listOfNotNull(
                rowFromBreakup("tp_basic", "Basic 3rd Party Premium", breakups) { q, b ->
                    findItemAmount(b.thirdPartyGroup, "Basic Third Party Premium") ?: q.breakupSnapshot?.tpBasic ?: 0
                },
                rowFromBreakup("tp_cng_lpg", "Bi Fuel Kit Liability", breakups) { q, _ ->
                    q.breakupSnapshot?.tpCngLpg ?: 0
                },
                rowFromBreakup("tp_pa_owner", "PA Owner Driver", breakups) { q, b ->
                    findItemAmount(b.sectionIIIGroup, "III (i) Mandatory Personal Accident Cover For Owner-Insured")
                        ?: q.breakupSnapshot?.tpOwnerDriverPa
                        ?: 0
                },
                rowFromBreakup("tp_pa_unnamed", "PA for Unnamed Passenger", breakups) { q, b ->
                    findItemAmount(b.sectionIIIGroup, "III (ii) PA Cover for Occupants / Pillion Rider")
                        ?: q.breakupSnapshot?.tpUnnamedPassengerPa
                        ?: 0
                },
                rowFromBreakup("tp_pa_paid_driver", "PA Cover For Paid Driver", breakups) { q, b ->
                    findItemAmount(b.thirdPartyGroup, "PA Cover For Paid Driver")
                        ?: q.breakupSnapshot?.tpPaidDriverPa
                        ?: 0
                },
                rowFromBreakup("tp_ll_paid_driver", "Legal Liability To Paid Driver", breakups) { q, b ->
                    findItemAmount(b.thirdPartyGroup, "Legal Liability To Paid Driver")
                        ?: q.breakupSnapshot?.tpPaidDriverLl
                        ?: 0
                },
                rowFromBreakup("tp_ll_occupants", "Legal Liability To Occupants", breakups) { q, _ ->
                    q.breakupSnapshot?.tpOccupantsLl ?: 0
                }.takeIf { breakups.any { (quote, _) -> (quote.breakupSnapshot?.tpOccupantsLl ?: 0) > 0 } },
                rowFromBreakup("tp_ll_employee", "Legal Liability To Employee", breakups) { q, _ ->
                    q.breakupSnapshot?.tpEmployeeLl ?: 0
                },
                rowFromBreakup("tp_tppd", "Third Party Property Damage", breakups) { q, b ->
                    findItemAmount(b.thirdPartyGroup, "TPPD Discount") ?: q.breakupSnapshot?.tpTppd ?: 0
                }
            )
        )

        val addonRows = MotorQuoteFilterData.addOnItems.mapNotNull { filterItem ->
            val anyPresent = breakups.any { (_, breakup) ->
                breakup.addOnItems.any { it.addOnId == filterItem.id }
            }
            if (!anyPresent) {
                null
            } else {
                val values = breakups.map { (_, breakup) ->
                    formatCurrencyOrNa(breakup.addOnItems.firstOrNull { it.addOnId == filterItem.id }?.amount ?: 0)
                }
                CompareGridRowModel(
                    id = filterItem.id,
                    label = filterItem.title,
                    inlineLabel = if (filterItem.id == MotorQuoteFilterData.ZERO_DEP_ADDON_ID) {
                        "As per policy wording"
                    } else {
                        null
                    },
                    values = values
                )
            }
        }

        val addonSection = CompareAccordionSectionModel(
            id = CompareQuotesUiState.SECTION_ADDONS,
            title = "Addon Details (C)",
            totals = breakups.map { (_, breakup) ->
                formatCurrencyOrNa(breakup.addOnTotal)
            },
            rows = addonRows
        )

        val gstRow = CompareGridRowModel(
            id = "gst",
            label = "Service Tax/GST (D)",
            values = breakups.map { (_, breakup) ->
                formatCurrencyOrNa(breakup.taxesGroup.totalAmount)
            }
        )

        val crn = uiState?.crnNumber?.takeIf { it.isNotBlank() }
            ?: uiState?.premiumQuoteList?.crn?.takeIf { it.isNotBlank() }
            ?: breakups.firstOrNull()?.second?.vehicleInfo?.crn.orEmpty()

        return CompareQuotesUiState(
            crnNumber = crn,
            columns = columns,
            odSection = odSection,
            tpSection = tpSection,
            addonSection = addonSection,
            gstRow = gstRow,
            vehicleInfo = buildPdfVehicleInfo(uiState = uiState, today = today),
            pospInfo = pospInfo
        )
    }

    fun resolveSelectedQuotes(uiState: NewCarUiState): List<MotorQuote> {
        val availableQuotes = uiState.sortedQuotes
        return uiState.selectedQuotesForComparison
            .mapNotNull { id -> availableQuotes.firstOrNull { it.id == id } }
            .take(3)
    }

    private fun rowFromBreakup(
        id: String,
        label: String,
        breakups: List<Pair<MotorQuote, PolicyBreakupDetails>>,
        extractor: (MotorQuote, PolicyBreakupDetails) -> Int
    ): CompareGridRowModel = CompareGridRowModel(
        id = id,
        label = label,
        values = breakups.map { (quote, breakup) ->
            formatCurrencyOrNa(extractor(quote, breakup))
        }
    )

    private fun findItemAmount(group: PremiumBreakupGroup?, label: String): Int? =
        group?.items?.firstOrNull { it.label.equals(label, ignoreCase = true) }?.amount

    internal fun formatCurrencyOrNa(amount: Int): String =
        if (amount > 0) "₹${MotorQuote.formatIndianCurrency(amount)}" else "N/A"

    private fun buildPdfVehicleInfo(
        uiState: NewCarUiState?,
        today: LocalDate
    ): ComparePdfVehicleInfo {
        val formatter = DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH)
        val formattedToday = today.format(formatter)

        val make = uiState?.make?.trim().orEmpty()
        val model = uiState?.model?.trim().orEmpty()
            .ifBlank { uiState?.selectedModel?.label?.trim().orEmpty() }
        val makeModel = listOf(make, model).filter { it.isNotBlank() }.distinct().joinToString(" ")
            .ifBlank { uiState?.formattedVehicleTitle?.takeIf { it.isNotBlank() } ?: "N/A" }

        val fuel = uiState?.fuel?.trim().orEmpty()
            .ifBlank { uiState?.selectedFuel?.label?.trim().orEmpty() }
            .ifBlank { "N/A" }

        val variant = uiState?.variant?.trim().orEmpty()
            .ifBlank { uiState?.selectedVariant?.label?.trim().orEmpty() }
            .ifBlank { "N/A" }

        val rto = extractRtoCode(uiState)
        val regDate = uiState?.registrationDate?.trim()?.takeIf { it.isNotBlank() } ?: "N/A"
        val expiryDate = if (uiState?.entryMode == CarEntryMode.NEW_CAR) {
            "N/A"
        } else {
            uiState?.policyExpiryDate?.trim()?.takeIf { it.isNotBlank() } ?: "N/A"
        }
        val lastClaimStatus = if (uiState?.hasClaim == true) "Yes" else "No"
        val lastYearNcb = uiState?.selectedNcb?.label?.trim()?.takeIf { it.isNotBlank() }
            ?: uiState?.selectedNcb?.value?.trim()?.takeIf { it.isNotBlank() }?.let { "$it%" }
            ?: "0%"
        // Same rule as Policy Details
        val newNcb = if (uiState == null || uiState.isTpOnlyFilter) "N/A" else uiState.newNcbText

        return ComparePdfVehicleInfo(
            makeModel = makeModel,
            fuel = fuel,
            variant = variant,
            rto = rto,
            regDate = regDate,
            expiryDate = expiryDate,
            lastClaimStatus = lastClaimStatus,
            lastYearNcb = lastYearNcb,
            newNcb = newNcb,
            quoteDate = formattedToday,
            pdfDate = formattedToday
        )
    }

    private fun extractRtoCode(uiState: NewCarUiState?): String {
        val reg = uiState?.registrationNumber?.replace("-", "")?.replace(Regex("\\s+"), "")?.uppercase().orEmpty()
        if (reg.length >= 4 && reg.take(2).all { it.isLetter() }) {
            return "${reg.substring(0, 2)}-${reg.substring(2, 4)}"
        }
        val selectedRto = uiState?.selectedRto?.label?.trim().orEmpty()
        if (selectedRto.isNotBlank()) return selectedRto
        return uiState?.selectedRto?.value?.trim()?.takeIf { it.isNotBlank() } ?: "N/A"
    }
}
