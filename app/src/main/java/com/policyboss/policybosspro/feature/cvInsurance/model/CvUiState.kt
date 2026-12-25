package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.DeclinedInsurer
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorFormRules
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.QuotesUpdatedNotice
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import java.time.LocalDate

@Immutable
data class ValidationAlert(
    val title: String,
    val message: String
)

@Immutable
data class CvUiState(
    val entryMode: CvEntryMode = CvEntryMode.WITH_CV_NUMBER,
    val cvNumber: String = "",
    val vehicleLookupState: VehicleLookupState = VehicleLookupState.Idle,
    val vehicleInfo: VehicleInfoDomain? = null,
    val vahanData: String = "",
    val isEditingFromResults: Boolean = false,

    // Form fields
    val customerName: String = "",
    val customerNameError: String? = null,
    val vehicleClassError: String? = null,
    val cvDetailsError: String? = null,
    val rtoError: String? = null,
    val ownershipType: OwnershipType = OwnershipType.INDIVIDUAL,
    val policyType: CvPolicyType = CvPolicyType.COMPREHENSIVE,
    val registrationDate: String = CvInsuranceData.defaultRegistrationDate(),
    val manufacturingMonth: String = CvInsuranceData.currentMonthShort(),
    val manufacturingYear: String = CvInsuranceData.currentYearString(),
    val activeDatePicker: DatePickerType? = null,
    val hasExistingPolicy: Boolean = true,
    val policyExpiryDate: String = "",
    val previousInsurerId: String = "",
    val previousInsurerName: String = "",
    val hasClaim: Boolean = false,
    val ncbPercent: String = "0%",
    val consentAccepted: Boolean = true,
    val validationAlert: ValidationAlert? = null,

    // CV-specific Master Data & Cascading 3-Step Selector (`Make Model` -> `Fuel` -> `Variant`)
    val vehicleClasses: List<String> = CvVehicleClassDefaults.allClasses,
    val makeModelByClass: Map<String, List<CvMakeModelItem>> = emptyMap(),
    val isLoadingMakeModelClass: Boolean = false,
    val makeModelClassError: String? = null,
    val selectedVehicleClass: String = "",
    val selectedMakeModel: CvMakeModelItem? = null,
    val availableFuels: List<String> = emptyList(),
    val selectedFuel: String = "",
    val availableVariants: List<CvVariant> = emptyList(),
    val selectedVariant: CvVariant? = null,
    val fuelVariantState: FuelVariantState = FuelVariantState.Idle,
    /** Value of an externally fitted CNG / LPG kit; asked only when [showExternalKitField]. */
    val externalKitValue: String = "",
    val externalKitError: String? = null,

    // 3-step CV Details bottom sheet state (exact mirror of BikeDetailsBottomSheet)
    val isCvDetailsSheetOpen: Boolean = false,
    val sheetStep: CvDetailsStep = CvDetailsStep.MAKE_MODEL,
    val sheetNavigationDirection: NavigationDirection = NavigationDirection.FORWARD,
    val sheetSearchQuery: String = "",
    val draftMakeModel: CvMakeModelItem? = null,
    val draftFuel: String? = null,

    // Resolved CV classification slugs (passed in `premium_initiate` and `cv_beta_GetFuelVariant`)
    val vehicleClassSlug: String = "",
    val vehicleSubClassSlug: String = "",
    val vehicleClassCode: Int? = null,
    val vehicleSubClassType: String = "",
    val vahanGvw: Int = 0,
    val puccNumber: String = "",
    val puccEndDate: String = "",

    // RTO & Previous Insurers
    val rtoList: List<RtoItem> = emptyList(),
    val selectedRto: RtoItem? = null,
    val rtoSearchQuery: String = "",
    val isLoadingRto: Boolean = false,
    val previousInsurers: List<DropdownOption<String>> = emptyList(),
    val isLoadingInsurers: Boolean = false,

    // Quote Initiate / Polling / Results
    val quoteFetchState: QuoteFetchState = QuoteFetchState.Idle,
    val isInitiatingQuotes: Boolean = false,
    val isRefreshingQuotesInPlace: Boolean = false,
    val isQuoteRefreshFailed: Boolean = false,
    val quoteRefreshError: String? = null,
    val initiateError: AppError? = null,
    val searchReferenceNumber: String = "",
    val crn: String = "",
    val quoteValidUpto: String = "",
    val progress: PremiumProgress = PremiumProgress(),
    val pollStatus: PremiumPollStatus = PremiumPollStatus.POLLING,
    val quotes: List<CvQuote> = emptyList(),
    val declinedInsurers: List<DeclinedInsurer> = emptyList(),
    val newNcbPercent: String? = null,
    val sortOrder: CvQuoteSortOrder = CvQuoteSortOrder.LOW_TO_HIGH,
    val selectedCpaOption: CvCpaOption = CvCpaOption.INSURER_CPA,
    val showNoCpaConsentDialog: Boolean = false,
    val showSortSheet: Boolean = false,
    val showFeedbackDialog: Boolean = false,
    val feedbackRating: Int = 0,
    val feedbackText: String = "",
    val isSubmittingFeedback: Boolean = false,
    /** Royal Sundaram has quoted this vehicle: only then the Mudguard cover is offered. */
    val hasRoyalSundaram: Boolean = false,
    val activeControlInfo: ValidationAlert? = null,
    val quotesUpdatedNotice: QuotesUpdatedNotice? = null,
    val scrollToTopTrigger: Long = 0L,
    val scrollToTopImmediate: Boolean = false,

    // Quotes screen variant picker
    val quoteVariantItems: List<CvVariant> = emptyList(),
    val quoteVariantLoadState: FuelVariantState = FuelVariantState.Idle,
    val pendingQuoteVariant: CvVariant? = null,
    val showVariantConfirmDialog: Boolean = false,

    // Filter State
    val draftFilterCategory: CvFilterCategory = CvFilterCategory.SET_IDV,
    val draftQuoteFilter: CvQuoteFilterState = CvQuoteFilterState(),
    val appliedQuoteFilter: CvQuoteFilterState = CvQuoteFilterState(),

    // Compare, Buy Now & Policy Details
    val compareSelectedIds: Set<String> = emptySet(),
    val selectedQuoteForDetail: CvQuote? = null,
    val buyNowConfirmQuote: CvQuote? = null
) {
    val isNewCv: Boolean
        get() = entryMode == CvEntryMode.NEW_CV

    val isContinueWithCvNumber: Boolean
        get() = entryMode == CvEntryMode.WITH_CV_NUMBER

    val isVehicleLookupInProgress: Boolean
        get() = isContinueWithCvNumber &&
            (vehicleLookupState is VehicleLookupState.Loading || vehicleLookupState is VehicleLookupState.Error)

    val showVahanBanner: Boolean
        get() = isContinueWithCvNumber && vahanData.isNotBlank()

    val headerTitle: String
        get() = when (entryMode) {
            CvEntryMode.NEW_CV -> "New vehicle"
            CvEntryMode.WITH_CV_NUMBER -> "Continue with CV"
            CvEntryMode.WITHOUT_CV_NUMBER -> "Commercial Vehicle"
        }

    val isTpOnlyFilter: Boolean
        get() = policyType.isTpOnly

    val isCompany: Boolean
        get() = ownershipType == OwnershipType.COMPANY

    val availableFilterCategories: List<CvFilterCategory>
        get() = if (isTpOnlyFilter) {
            listOf(CvFilterCategory.ADDITIONAL_COVER)
        } else {
            CvFilterCategory.entries
        }

    val showFilterCategoryRail: Boolean
        get() = availableFilterCategories.size > 1

    val displayMake: String
        get() = selectedVariant?.makeName?.takeIf { it.isNotBlank() }
            ?: selectedMakeModel?.make?.takeIf { it.isNotBlank() }
            ?: vehicleInfo?.makeName.orEmpty()

    val displayModel: String
        get() = selectedVariant?.modelName?.takeIf { it.isNotBlank() }
            ?: selectedMakeModel?.model?.takeIf { it.isNotBlank() }
            ?: vehicleInfo?.modelName.orEmpty()

    val displayFuel: String
        get() = selectedFuel.takeIf { it.isNotBlank() }
            ?: selectedVariant?.fuelName?.takeIf { it.isNotBlank() }
            ?: vehicleInfo?.fuelType.orEmpty()

    val vehicleDisplayName: String
        get() = selectedVariant?.let { variant ->
            if (showExternalKitField) variant.copy(fuelName = selectedFuel).combinedLabel else variant.combinedLabel
        }
            ?: vehicleInfo?.carDetailsSummary
                ?.replace(Regex("\\s*\\(0\\s*CC\\)", RegexOption.IGNORE_CASE), "")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            ?: listOf(displayMake, displayModel, displayFuel).filter { it.isNotBlank() }.joinToString(", ")

    val vehicleDropdownLabel: String
        get() = selectedVariant?.quotesDropdownLabel
            ?: vehicleInfo?.variantName?.takeIf { it.isNotBlank() }
            ?: "Select Variant"

    val rtoDisplay: String
        get() = selectedRto?.displayText
            ?: rtoSearchQuery.ifBlank { vehicleInfo?.rtoName.orEmpty() }

    val displayNewNcb: String
        get() = when {
            isTpOnlyFilter || isNewCv -> "N/A"
            !newNcbPercent.isNullOrBlank() -> if (newNcbPercent.endsWith("%")) newNcbPercent else "$newNcbPercent%"
            else -> "N/A"
        }

    val manufacturingMonths: List<String>
        get() = CvInsuranceData.months

    /** Months offered: in the registration year only up to the registration month. */
    val selectableManufacturingMonths: List<String>
        get() = if (areDatesLocked) {
            manufacturingMonths
        } else {
            NewCarDateRules.parseFormDate(registrationDate)
                ?.let { NewCarDateRules.manufacturingMonths(manufacturingYear, it) }
                ?: manufacturingMonths
        }

    val manufacturingYears: List<String>
        get() = when {
            areDatesLocked -> CvInsuranceData.manufacturingYears
            else -> NewCarDateRules.parseFormDate(registrationDate)?.let(NewCarDateRules::manufacturingYears)
                ?: if (isNewCv) CvInsuranceData.newCvManufacturingYears else CvInsuranceData.manufacturingYears
        }

    /** The lookup returned every date, so they can't be changed. */
    val areDatesLocked: Boolean
        get() = isContinueWithCvNumber && vehicleInfo != null &&
            vehicleInfo.registrationDate.isNotBlank() &&
            vehicleInfo.manufacturingMonth.isNotBlank() &&
            vehicleInfo.manufacturingYear.isNotBlank()

    /** Not asked for TP Only, without an existing policy, or when it expired over 90 days ago. */
    val shouldShowClaimAndNcb: Boolean
        get() = !isNewCv && hasExistingPolicy && !isTpOnlyFilter &&
            !MotorFormRules.isExpiredOver90Days(policyExpiryDate, LocalDate.now())

    val showExternalKitField: Boolean
        get() = FuelVariantCatalog.isExternalFitted(selectedFuel)

    val resolvedClassSlug: String
        get() = vehicleClassSlug.ifBlank { selectedVariant?.resolvedVehicleClassSlug.orEmpty() }
            .ifBlank { CvVehicleClassDefaults.expectedProductTypeFor(selectedVehicleClass).orEmpty().lowercase() }

    val resolvedSubClassSlug: String
        get() = vehicleSubClassSlug.ifBlank { selectedVariant?.resolvedSubClassSlug.orEmpty() }

    val coverVisibility: CvCoverVisibility
        get() = CvCoverVisibility.of(resolvedClassSlug, isTpOnlyFilter, hasRoyalSundaram)

    /** Everything the website requires before quoting; new and renew forms ask different things. */
    val hasRequiredFormData: Boolean
        get() {
            val hasVehicle = selectedVariant != null || (vehicleInfo?.variantId?.toIntOrNull() ?: 0) > 0
            val hasRto = selectedRto != null || (vehicleInfo?.rtoCode?.toIntOrNull() ?: 0) > 0
            val hasDates = registrationDate.isNotBlank() && manufacturingMonth.isNotBlank() && manufacturingYear.isNotBlank()
            val hasPreviousPolicy = isNewCv || !hasExistingPolicy ||
                (policyExpiryDate.isNotBlank() && (previousInsurerId.toIntOrNull() ?: 0) > 0)
            return customerName.isNotBlank() && hasVehicle && hasRto && hasDates && hasPreviousPolicy
        }

    val policyTypeOptions: List<String>
        get() = CvInsuranceData.policyTypes

    val ncbOptions: List<DropdownOption<String>>
        get() = CvInsuranceData.ncbPercentages.map { DropdownOption(it.filter(Char::isDigit), it) }

    val selectedNcbOption: DropdownOption<String>
        get() = DropdownOption(ncbPercent.filter(Char::isDigit).ifBlank { "0" }, ncbPercent.ifBlank { "0%" })

    val selectedInsurerOption: DropdownOption<String>?
        get() = if ((previousInsurerId.toIntOrNull() ?: 0) > 0) {
            DropdownOption(previousInsurerId, previousInsurerName.ifBlank { previousInsurerId })
        } else {
            null
        }

    val filteredMakeModels: List<CvMakeModelItem>
        get() {
            val all = makeModelByClass[selectedVehicleClass].orEmpty()
            val q = sheetSearchQuery.trim()
            return if (q.isBlank()) all else all.filter {
                it.make.contains(q, ignoreCase = true) ||
                    it.model.contains(q, ignoreCase = true) ||
                    it.displayName.contains(q, ignoreCase = true)
            }
        }

    val filteredFuelTypes: List<String>
        get() {
            val q = sheetSearchQuery.trim()
            val fuels = CvFormRules.selectableFuels(availableFuels, resolvedSubClassSlug)
            return if (q.isBlank()) fuels else fuels.filter { it.contains(q, ignoreCase = true) }
        }

    val filteredVariants: List<CvVariant>
        get() {
            val fuelFilter = CvFormRules.variantFuel(draftFuel ?: selectedFuel)
            val base = if (fuelFilter.isNotBlank()) {
                availableVariants.filter { it.fuelName.equals(fuelFilter, ignoreCase = true) }
                    .ifEmpty { availableVariants }
            } else {
                availableVariants
            }
            val q = sheetSearchQuery.trim()
            return if (q.isBlank()) base else base.filter {
                it.variantName.contains(q, ignoreCase = true) ||
                    it.displayLabel.contains(q, ignoreCase = true)
            }
        }

    val quoteVariantOptions: List<DropdownOption<String>>
        get() = quoteVariantItems.map { DropdownOption(it.vehicleId.toString(), it.displayLabel) }

    val selectedQuoteVariantOption: DropdownOption<String>?
        get() = selectedVariant?.let { DropdownOption(it.vehicleId.toString(), it.displayLabel) }

    val totalQuotesCount: Int
        get() = quotes.size

    val minPremium: Int
        get() = quotes.minOfOrNull { it.netPremium } ?: 0

    val sortedQuotes: List<CvQuote>
        get() = when (sortOrder) {
            CvQuoteSortOrder.LOW_TO_HIGH -> quotes.sortedBy { it.netPremium }
            CvQuoteSortOrder.HIGH_TO_LOW -> quotes.sortedByDescending { it.netPremium }
        }

    val selectedCompareQuotes: List<CvQuote>
        get() = quotes.filter { it.id in compareSelectedIds }.take(3)

    val activeFilterCount: Int
        get() = appliedQuoteFilter.onlyOffered(coverVisibility).activeFilterCount(isTpOnly = isTpOnlyFilter, isCompany = isCompany)

    fun coerceFilterCategory(category: CvFilterCategory): CvFilterCategory =
        if (category in availableFilterCategories) category else availableFilterCategories.first()
}
