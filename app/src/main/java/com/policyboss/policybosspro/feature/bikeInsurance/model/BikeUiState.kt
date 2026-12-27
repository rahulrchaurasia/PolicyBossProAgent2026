package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.core.AppConfig
import com.policyboss.policybosspro.feature.carInsurance.model.CarBrandModelItem
import com.policyboss.policybosspro.feature.carInsurance.model.CarDetailsStep
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.ModelListState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorFormRules
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteControlInfo
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteValidationAlert
import com.policyboss.policybosspro.feature.carInsurance.model.QuotesUpdatedNotice
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import java.time.LocalDate
import java.util.Locale

enum class BikeBottomSheet {
    NONE,
    RTO,
    INSURER,
    TP_INSURER,
    NCB
}

sealed interface BikeQuotePopup {
    data class ZextraBundleConsent(val target: BikeCpaOption) : BikeQuotePopup
    data class NoCpaConsent(val target: BikeCpaOption) : BikeQuotePopup
}

enum class BikeQuoteSortOrder(val label: String) {
    LOW_TO_HIGH("Low to High"),
    HIGH_TO_LOW("High to Low")
}

@Immutable
data class BikeUiState(
    val entryMode: BikeEntryMode = BikeEntryMode.WITHOUT_BIKE_NUMBER,
    val headerTitle: String = "Renew Bike",
    val registrationNumber: String = "",
    val vahanData: String = "",
    val showVahanBanner: Boolean = false,
    val bikeDetailsSummary: String = "",

    // Customer Name & Conditional Pincode (New Bike 1CH_4TP)
    val customerName: String = "",
    val customerNameError: String? = null,
    val pincode: String = "",
    val pincodeError: String? = null,

    // Registration Place (RTO)
    val selectedRto: DropdownOption<String>? = null,
    val rtoList: List<RtoItem> = emptyList(),
    val rtoSearchQuery: String = "",
    val selectedRtoItem: RtoItem? = null,
    val rtoError: String? = null,

    // Ownership
    val ownershipType: OwnershipType = OwnershipType.INDIVIDUAL,

    // Policy Type
    val policyType: BikePolicyType = BikePolicyType.COMPREHENSIVE,
    val selectedPolicyType: String = BikePolicyType.COMPREHENSIVE.displayName,
    val policyTypeOptions: List<String> = BikeInsuranceData.renewBikePolicyTypes,

    // Existing Policy Section
    val hasExistingPolicy: Boolean = true,
    val selectedInsurer: DropdownOption<String>? = null,
    val insurerOptions: List<DropdownOption<String>> = emptyList(),
    val selectedTpInsurer: DropdownOption<String>? = null,
    val tpInsurerOptions: List<DropdownOption<String>> = emptyList(),
    val policyExpiryDate: String = "",

    // Bike Specs
    val make: String = "",
    val makeId: String = "",
    val model: String = "",
    val modelId: String = "",
    val fuel: String = "PETROL",
    val fuelId: String = "1",
    val variant: String = "",
    val variantId: String = "",
    val cubicCapacity: String = "",
    val seatingCapacity: String = "2",
    val exShowroomPrice: String = "",

    // Bike Details Bottom Sheet Draft State
    val isBikeDetailsSheetOpen: Boolean = false,
    val sheetStep: CarDetailsStep = CarDetailsStep.MAKE_MODEL,
    val sheetNavigationDirection: NavigationDirection = NavigationDirection.FORWARD,
    val draftBrandModel: CarBrandModelItem? = null,
    val draftFuel: String? = null,
    val draftVariant: CarVariantItem? = null,
    val sheetSearchQuery: String = "",

    // Catalog & Lookup States
    val brandModels: List<CarBrandModelItem> = emptyList(),
    val modelListState: ModelListState = ModelListState.Idle,
    val vehicleLookupState: VehicleLookupState = VehicleLookupState.Idle,
    val fuelVariantState: FuelVariantState = FuelVariantState.Idle,
    val fuelVariantCatalog: FuelVariantCatalog? = null,

    // Dates
    /** The lookup returned every date, so they can't be changed. */
    val areDatesLocked: Boolean = false,
    val registrationDate: String = "",
    val manufacturingMonth: String = "",
    val manufacturingYear: String = "",
    val manufacturingMonths: List<String> = BikeInsuranceData.months,
    val manufacturingYears: List<String> = BikeInsuranceData.renewBikeYears(),

    // Claims & NCB
    val hasClaim: Boolean = false,
    val selectedNcb: DropdownOption<String>? = DropdownOption("0", "0%"),
    val ncbOptions: List<DropdownOption<String>> = BikeInsuranceData.ncbOptions,
    val apiNewNcbPercent: String? = null,

    // User context
    val ssId: Int = 0,

    // Consent
    val consentGiven: Boolean = true,

    // Active Pickers
    val activeDatePicker: DatePickerType? = null,

    // Quote Results & Polling State
    val quoteState: QuoteFetchState = QuoteFetchState.Idle,
    val crnNumber: String = "",
    val quoteValidUpto: String = "",
    val requestCrn: Long = 0,
    val requestSearchReference: String = "",
    val isEditingFromResults: Boolean = false,
    val isVariantRestart: Boolean = false,
    val quotes: List<BikeQuote> = emptyList(),
    val declinedInsurers: List<DeclinedInsurer> = emptyList(),
    val premiumPollStatus: PremiumPollStatus? = null,
    val premiumProgress: PremiumProgress? = null,
    val quoteList: BikeQuoteList? = null,
    val isRefreshingQuotesInPlace: Boolean = false,
    val quoteRefreshError: String? = null,
    val quotesUpdatedNotice: QuotesUpdatedNotice? = null,
    val validationAlert: QuoteValidationAlert? = null,
    val errorMessage: String? = null,

    // Sorting, Compare, Details, CPA
    val cpaOption: BikeCpaOption = BikeCpaOption.ZEXTRA_SWITCH,
    val sortOrder: BikeQuoteSortOrder = BikeQuoteSortOrder.LOW_TO_HIGH,
    val selectedCompareQuoteIds: Set<String> = emptySet(),
    val selectedPolicyDetailQuoteId: String? = null,
    val activeControlInfo: QuoteControlInfo? = null,
    val showRemoveZextraSheet: Boolean = false,
    val activeQuotePopup: BikeQuotePopup? = null,
    val showSortSheet: Boolean = false,
    val buyNowConfirmQuote: BikeQuote? = null,
    val showFeedbackDialog: Boolean = false,
    val feedbackRating: Int = 0,
    val feedbackText: String = "",
    val isSubmittingFeedback: Boolean = false,
    val scrollToTopTrigger: Long = 0L,
    val scrollToTopImmediate: Boolean = false,
    val hasBundlePaymentDone: Boolean = false,

    // Filter Draft / Applied State
    val selectedFilterCategory: BikeFilterCategory = BikeFilterCategory.SET_IDV,
    val draftQuoteFilter: BikeQuoteFilterState = BikeQuoteFilterState(),
    val appliedQuoteFilter: BikeQuoteFilterState = BikeQuoteFilterState(),
    val pendingQuoteVariant: CarVariantItem? = null,
    val showVariantConfirmDialog: Boolean = false
) {
    val isContinueWithBikeNumber: Boolean
        get() = entryMode == BikeEntryMode.WITH_BIKE_NUMBER

    val isNewBike: Boolean
        get() = entryMode == BikeEntryMode.NEW_BIKE

    val isCompany: Boolean
        get() = ownershipType == OwnershipType.COMPANY

    val isTpOnlyFilter: Boolean
        get() = policyType.isTpOnly

    val isOdOnlyFilter: Boolean
        get() = policyType.isOdOnly

    val shouldShowExistingPolicyCard: Boolean
        get() = !isNewBike

    val shouldShowExpiryDate: Boolean
        get() = !isNewBike && hasExistingPolicy

    val shouldShowPreviousInsurer: Boolean
        get() = !isNewBike && hasExistingPolicy

    val shouldShowTpInsurer: Boolean
        get() = isOdOnlyFilter

    val shouldShowPincode: Boolean
        get() = isNewBike && policyType == BikePolicyType.NEW_COMPREHENSIVE_1_5

    val shouldShowClaimAndNcb: Boolean
        get() = !isNewBike && !isTpOnlyFilter && hasExistingPolicy &&
            !MotorFormRules.isExpiredOver90Days(policyExpiryDate, LocalDate.now())

    /** Website wording: a TP policy is any policy, the other types ask for a comprehensive one. */
    val existingPolicyQuestion: String
        get() = if (isTpOnlyFilter) "Do You Have Existing Policy?" else "Do You Have Existing Comprehensive Policy?"

    val showOdOnlyNote: Boolean
        get() = !isNewBike && isOdOnlyFilter

    /** Registration year and the 2 before it; the full list until a registration date is known. */
    val selectableManufacturingYears: List<String>
        get() = if (areDatesLocked) {
            manufacturingYears
        } else {
            NewCarDateRules.parseFormDate(registrationDate)?.let(NewCarDateRules::manufacturingYears) ?: manufacturingYears
        }

    /** In the registration year only up to the registration month. */
    val selectableManufacturingMonths: List<String>
        get() = if (areDatesLocked) {
            manufacturingMonths
        } else {
            NewCarDateRules.parseFormDate(registrationDate)
                ?.let { NewCarDateRules.manufacturingMonths(manufacturingYear, it) }
                ?: manufacturingMonths
        }

    val showFilterCategoryRail: Boolean
        get() = !isTpOnlyFilter

    val availableFilterCategories: List<BikeFilterCategory>
        get() = if (isTpOnlyFilter) {
            listOf(BikeFilterCategory.ADDITIONAL_COVER)
        } else {
            BikeFilterCategory.entries
        }

    fun coerceFilterCategory(requested: BikeFilterCategory): BikeFilterCategory =
        if (requested in availableFilterCategories) requested else availableFilterCategories.first()

    val isVehicleLookupInProgress: Boolean
        get() = vehicleLookupState !is VehicleLookupState.Idle

    val isQuoteRefreshInProgress: Boolean
        get() = isRefreshingQuotesInPlace || premiumPollStatus == PremiumPollStatus.POLLING

    val isQuoteRefreshFailed: Boolean
        get() = !quoteRefreshError.isNullOrBlank() && !isRefreshingQuotesInPlace

    val formattedBikeDetails: String
        get() = if (make.isNotBlank() && model.isNotBlank() && fuel.isNotBlank() && variant.isNotBlank()) {
            val ccText = cubicCapacity.trim()
            val variantDisplay = if (ccText.isNotBlank() && !variant.endsWith("CC)", ignoreCase = true)) {
                "$variant (${ccText}CC)"
            } else {
                variant
            }
            "$make, $model, $fuel, $variantDisplay"
        } else {
            bikeDetailsSummary
        }

    val quoteVariantDisplayText: String
        get() {
            val name = variant.trim()
            if (name.isBlank()) return ""
            val cc = cubicCapacity.trim()
            return if (cc.isNotBlank() && !name.endsWith("CC)", ignoreCase = true)) "$name (${cc}CC)" else name
        }

    val quoteVariantItems: List<CarVariantItem>
        get() {
            val catalogue = fuelVariantCatalog
                ?.takeIf { it.modelId.equals(modelId, ignoreCase = true) }
                ?.variantsFor(fuel)
                .orEmpty()
            val committed = if (variant.isNotBlank() && catalogue.none {
                    it.variantId.equals(variantId, ignoreCase = true) || it.variantName.equals(variant, ignoreCase = true)
                }
            ) {
                CarVariantItem(
                    variantId = variantId.ifBlank { variant },
                    variantName = variant,
                    fuelType = fuel,
                    modelId = modelId,
                    fuelId = fuelId,
                    cubicCapacity = cubicCapacity,
                    seatingCapacity = seatingCapacity,
                    exShowroomPrice = exShowroomPrice
                )
            } else {
                null
            }
            return listOfNotNull(committed) + catalogue
        }

    val quoteVariantOptions: List<DropdownOption<String>>
        get() = quoteVariantItems.map { DropdownOption(it.variantId, it.displayLabel) }

    val selectedQuoteVariantOption: DropdownOption<String>?
        get() {
            val items = quoteVariantItems
            val match = items.firstOrNull { it.variantId.equals(variantId, ignoreCase = true) }
                ?: items.firstOrNull { it.variantName.equals(variant, ignoreCase = true) }
            return match?.let { DropdownOption(it.variantId, it.displayLabel) }
        }

    val quoteVariantLoadState: FuelVariantState
        get() = when {
            fuelVariantCatalog?.modelId?.equals(modelId, ignoreCase = true) == true -> FuelVariantState.Success
            fuelVariantState is FuelVariantState.Success -> FuelVariantState.Idle
            else -> fuelVariantState
        }

    val popularBrandModels: List<CarBrandModelItem>
        get() {
            val popular = brandModels.filter { it.isPopular }
            if (sheetSearchQuery.isBlank()) return popular
            val q = sheetSearchQuery.trim().lowercase(Locale.ENGLISH)
            return popular.filter {
                it.displayName.lowercase(Locale.ENGLISH).contains(q) ||
                    it.vehicleName.lowercase(Locale.ENGLISH).contains(q)
            }
        }

    val filteredBrandModels: List<CarBrandModelItem>
        get() {
            if (sheetSearchQuery.isBlank()) return brandModels
            val q = sheetSearchQuery.trim().lowercase(Locale.ENGLISH)
            return brandModels.filter {
                it.displayName.lowercase(Locale.ENGLISH).contains(q) ||
                    it.vehicleName.lowercase(Locale.ENGLISH).contains(q)
            }
        }

    val highlightedBrandModel: CarBrandModelItem?
        get() = draftBrandModel ?: brandModels.firstOrNull {
            it.modelId.equals(modelId, ignoreCase = true) ||
                (it.makeName.equals(make, ignoreCase = true) && it.modelName.equals(model, ignoreCase = true))
        }

    val sheetModelId: String
        get() = draftBrandModel?.modelId ?: modelId

    val activeFuelVariantCatalog: FuelVariantCatalog?
        get() = fuelVariantCatalog?.takeIf { it.modelId.equals(sheetModelId, ignoreCase = true) }

    val filteredFuelTypes: List<String>
        get() {
            val fuels = activeFuelVariantCatalog?.fuels.orEmpty()
            if (sheetSearchQuery.isBlank()) return fuels
            val q = sheetSearchQuery.trim().lowercase(Locale.ENGLISH)
            return fuels.filter { it.lowercase(Locale.ENGLISH).contains(q) }
        }

    val filteredVariants: List<CarVariantItem>
        get() {
            val chosenFuel = draftFuel ?: fuel
            val items = activeFuelVariantCatalog?.variantsFor(chosenFuel).orEmpty()
            if (sheetSearchQuery.isBlank()) return items
            val q = sheetSearchQuery.trim().lowercase(Locale.ENGLISH)
            return items.filter { it.displayLabel.lowercase(Locale.ENGLISH).contains(q) }
        }

    /** Bike number, or the RTO code ("MH05") of a renewal without a number. */
    val registrationOrRto: String
        get() = registrationNumber.ifBlank { selectedRtoItem?.vehicleCityRtoCode.orEmpty() }

    val hasValidRtoSelection: Boolean
        get() = if (selectedRtoItem != null) {
            selectedRtoItem.vehicleCityId > 0
        } else {
            selectedRto != null
        }

    val isFormValid: Boolean
        get() {
            if (customerName.trim().isEmpty()) return false
            if (shouldShowPincode && !PINCODE_REGEX.matches(pincode.trim())) return false
            if (!hasValidRtoSelection) return false
            if (!consentGiven) return false

            val hasBikeDetails = formattedBikeDetails.isNotBlank() ||
                (make.isNotBlank() && model.isNotBlank() && variant.isNotBlank())
            if (!hasBikeDetails) return false
            if (registrationDate.isBlank()) return false
            if (manufacturingMonth.isBlank() || manufacturingYear.isBlank()) return false

            if (!isNewBike) {
                if (shouldShowExpiryDate && policyExpiryDate.isBlank()) return false
                if (shouldShowPreviousInsurer && selectedInsurer == null) return false
            }
            if (shouldShowTpInsurer && selectedTpInsurer == null) return false
            return true
        }

    val sortedQuotes: List<BikeQuote>
        get() = when (sortOrder) {
            BikeQuoteSortOrder.LOW_TO_HIGH -> quotes.sortedBy { it.effectivePremium(isZextraActive) }
            BikeQuoteSortOrder.HIGH_TO_LOW -> quotes.sortedByDescending { it.effectivePremium(isZextraActive) }
        }

    val selectedCompareQuotes: List<BikeQuote>
        get() = quotes.filter { it.id in selectedCompareQuoteIds }

    val selectedPolicyDetailQuote: BikeQuote?
        get() = quotes.firstOrNull { it.id == selectedPolicyDetailQuoteId }

    val isZextraActive: Boolean
        get() = !isCompany && !isTpOnlyFilter && cpaOption.isZextraActive

    val canShowZextraPlus: Boolean
        get() = !isCompany && isNewBike && policyType == BikePolicyType.NEW_COMPREHENSIVE_1_5 && ssId > 0

    val availableCpaOptions: List<BikeCpaOption>
        get() = when {
            isCompany -> emptyList()
            canShowZextraPlus -> listOf(
                BikeCpaOption.ZEXTRA_SWITCH,
                BikeCpaOption.ZEXTRA_PLUS,
                BikeCpaOption.INSURER_CPA,
                BikeCpaOption.NO_CPA
            )
            else -> listOf(
                BikeCpaOption.ZEXTRA_SWITCH,
                BikeCpaOption.INSURER_CPA,
                BikeCpaOption.NO_CPA
            )
        }

    val cpaNoticeText: String?
        get() = when {
            isCompany -> "PA Owner Driver cover is not applicable for Company owned bikes."
            cpaOption == BikeCpaOption.INSURER_CPA -> "₹15 Lakh PA Owner Driver cover included."
            cpaOption == BikeCpaOption.NO_CPA -> "Quotes displayed without PA Owner Driver cover."
            else -> null
        }

    val totalQuotesCount: Int
        get() = quotes.size

    val minPremium: Int
        get() = quotes.minOfOrNull { it.effectivePremium(isZextraActive) } ?: 0

    val minPremiumFormatted: String
        get() = "₹${MotorQuote.formatIndianCurrency(minPremium)}"

    val displayNewNcb: String
        get() = when {
            isNewBike || isTpOnlyFilter -> "N/A"
            !apiNewNcbPercent.isNullOrBlank() -> "${apiNewNcbPercent}%"
            hasClaim -> "0%"
            else -> computeNextNcb(selectedNcb?.value)
        }

    val displayPreviousNcb: String
        get() = if (isNewBike || isTpOnlyFilter) "N/A" else (selectedNcb?.label ?: "0%")

    val displayClaimStatus: String
        get() = if (isNewBike || isTpOnlyFilter) "N/A" else if (hasClaim) "Yes" else "No"

    val displayExpiryDate: String
        get() = if (isNewBike || !hasExistingPolicy || policyExpiryDate.isBlank()) "N/A" else policyExpiryDate

    companion object {
        val PINCODE_REGEX = Regex("^\\d{6}$")

        fun computeNextNcb(currentNcbValue: String?): String = when (currentNcbValue?.filter { it.isDigit() }) {
            "0" -> "20%"
            "20" -> "25%"
            "25" -> "35%"
            "35" -> "45%"
            "45", "50" -> "50%"
            else -> "20%"
        }
    }
}
