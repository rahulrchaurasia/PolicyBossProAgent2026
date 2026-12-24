package com.policyboss.policybosspro.feature.cvInsurance.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.QuotesUpdatedNotice
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.feature.cvInsurance.model.ValidationAlert
import com.policyboss.policybosspro.feature.cvInsurance.data.repository.CvInsuranceRepository
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCompareQuotesMapper
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCompareQuotesUiState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCpaOption
import com.policyboss.policybosspro.feature.cvInsurance.model.CvDetailsStep
import com.policyboss.policybosspro.feature.cvInsurance.model.CvEntryMode
import com.policyboss.policybosspro.feature.cvInsurance.model.CvFilterCategory
import com.policyboss.policybosspro.feature.cvInsurance.model.CvLoadingUiEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvMakeModelItem
import com.policyboss.policybosspro.feature.cvInsurance.model.CvPolicyType
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterData
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuotePollEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvRenewPremiumInput
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVariant
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVehicleClassDefaults
import com.policyboss.policybosspro.feature.cvInsurance.model.NewCvPremiumInput
import com.policyboss.policybosspro.feature.cvInsurance.model.NewCvVehicle
import com.policyboss.policybosspro.feature.cvInsurance.model.priceQuotes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CvViewModel @Inject constructor(
    private val repository: CvInsuranceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CvUiState())
    val uiState: StateFlow<CvUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<CvUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private val _loadingEvent = Channel<CvLoadingUiEvent>(Channel.BUFFERED)
    val loadingEvent = _loadingEvent.receiveAsFlow()

    private var pollJob: Job? = null
    private var initiateJob: Job? = null
    private var vehicleLookupJob: Job? = null
    private var latestApiQuotes: List<CvQuote> = emptyList()
    private var pendingCvNumber: String? = null
    private var initialized = false
    private var noticeSeq = 0L

    fun initForMode(entryMode: CvEntryMode, cvNumber: String?) {
        val cleanNumber = cvNumber?.trim()?.takeIf { it.isNotBlank() }
        if (initialized && pendingCvNumber == cleanNumber && _uiState.value.entryMode == entryMode) return
        initialized = true
        pendingCvNumber = cleanNumber

        _uiState.update {
            it.copy(
                entryMode = entryMode,
                cvNumber = cleanNumber.orEmpty(),
                vehicleLookupState = if (entryMode == CvEntryMode.WITH_CV_NUMBER && cleanNumber != null) {
                    VehicleLookupState.Loading
                } else {
                    VehicleLookupState.Idle
                },
                selectedCpaOption = CvCpaOption.INSURER_CPA,
                appliedQuoteFilter = CvQuoteFilterState(
                    selectedLiabilityCoverIds = setOf(CvQuoteFilterData.COVER_OWNER_DRIVER_PA)
                ),
                draftQuoteFilter = CvQuoteFilterState(
                    selectedLiabilityCoverIds = setOf(CvQuoteFilterData.COVER_OWNER_DRIVER_PA)
                )
            )
        }

        loadMakeModelClassMap(force = false)
        loadRtoList(force = false)
        loadPreviousInsurers()

        if (entryMode == CvEntryMode.WITH_CV_NUMBER && cleanNumber != null) {
            fetchVehicleInfo(cleanNumber)
        }
    }

    fun onAction(action: CvAction) {
        when (action) {
            is CvAction.Initialize -> initForMode(action.entryMode, action.cvNumber)
            CvAction.RetryVehicleLookup -> pendingCvNumber?.let { fetchVehicleInfo(it) }
            CvAction.CancelVehicleLookup -> {
                vehicleLookupJob?.cancel()
                _uiState.update { it.copy(vehicleLookupState = VehicleLookupState.Idle) }
                sendUiEvent(CvUiEvent.NavigateBack)
            }

            // Form inputs
            is CvAction.CustomerNameChanged -> _uiState.update {
                it.copy(customerName = action.value, customerNameError = null)
            }
            is CvAction.OwnershipChanged -> handleOwnershipChanged(action.ownership)
            is CvAction.PolicyTypeChanged -> _uiState.update { it.copy(policyType = action.policyType) }
            is CvAction.VehicleClassSelected -> handleVehicleClassSelected(action.vehicleClass)
            CvAction.RetryMakeModelClass -> loadMakeModelClassMap(force = true)
            CvAction.OnRtoSheetOpened -> if (_uiState.value.rtoList.isEmpty()) loadRtoList(force = true)
            is CvAction.RtoSelected -> handleRtoSelected(action.rto)
            CvAction.OnInsurerSheetOpened -> if (_uiState.value.previousInsurers.isEmpty()) loadPreviousInsurers()
            is CvAction.PreviousInsurerSelected -> _uiState.update {
                it.copy(previousInsurerId = action.option.value, previousInsurerName = action.option.label)
            }
            is CvAction.HasExistingPolicyChanged -> _uiState.update { it.copy(hasExistingPolicy = action.value) }
            is CvAction.ClaimStatusChanged -> _uiState.update {
                it.copy(hasClaim = action.hasClaim, ncbPercent = if (action.hasClaim) "0%" else it.ncbPercent)
            }
            is CvAction.NcbSelected -> _uiState.update { it.copy(ncbPercent = action.option.label) }
            is CvAction.ConsentChanged -> _uiState.update { it.copy(consentAccepted = action.accepted) }
            CvAction.OnNoticeForConsentClick -> sendUiEvent(
                CvUiEvent.OpenWebView("https://www.policyboss.com/consent_aspd", "Notice for Consent")
            )
            is CvAction.OnOpenDatePicker -> _uiState.update { it.copy(activeDatePicker = action.type) }
            CvAction.OnDismissDatePicker -> _uiState.update { it.copy(activeDatePicker = null) }
            is CvAction.OnDateSelected -> handleDateSelected(action.dateString)
            is CvAction.ManufacturingMonthChanged -> _uiState.update { it.copy(manufacturingMonth = action.value) }
            is CvAction.ManufacturingYearChanged -> _uiState.update { it.copy(manufacturingYear = action.value) }
            CvAction.SubmitForm -> submitForm()

            // 3-step CV Details bottom sheet
            CvAction.OpenCvDetailsSheet -> handleOpenCvDetailsSheet()
            CvAction.DismissCvDetailsSheet -> _uiState.update {
                it.copy(isCvDetailsSheetOpen = false, sheetSearchQuery = "")
            }
            is CvAction.OnSheetStepClick -> handleSheetStepClick(action.step)
            CvAction.OnSheetBackClick -> handleSheetBackClick()
            is CvAction.OnSheetSearchQueryChange -> _uiState.update { it.copy(sheetSearchQuery = action.query) }
            is CvAction.OnDraftMakeModelSelected -> handleDraftMakeModelSelected(action.item)
            is CvAction.OnDraftFuelSelected -> handleDraftFuelSelected(action.fuel)
            is CvAction.OnDraftVariantSelected -> handleDraftVariantSelected(action.variant)
            CvAction.RetryFuelVariants -> {
                val target = _uiState.value.draftMakeModel ?: _uiState.value.selectedMakeModel
                if (target != null) loadFuelVariantsForModel(target)
            }

            // Navigation & Loading lifecycle
            CvAction.OnOpenEditFromResults -> _uiState.update { it.copy(isEditingFromResults = true) }
            CvAction.OnCancelEditFromResults -> _uiState.update { it.copy(isEditingFromResults = false) }
            CvAction.OnCancelQuoteLoading -> {
                initiateJob?.cancel()
                pollJob?.cancel()
                _uiState.update { it.copy(isInitiatingQuotes = false, quoteFetchState = QuoteFetchState.Idle) }
                sendLoadingEvent(CvLoadingUiEvent.CloseLoading)
            }
            CvAction.OnQuoteNavigationHandled -> _uiState.update {
                it.copy(quoteFetchState = QuoteFetchState.Idle)
            }
            CvAction.OnLeaveQuoteResults -> pollJob?.cancel()
            CvAction.RetryQuoteInitiation -> initiateQuotes(
                isInitialLandingCall = _uiState.value.crn.isBlank(),
                inPlaceRefresh = false
            )
            CvAction.RetryQuoteRefresh -> initiateQuotes(
                isInitialLandingCall = false,
                inPlaceRefresh = true
            )

            // Quotes controls
            is CvAction.OnShowSortSheet -> _uiState.update { it.copy(showSortSheet = action.show) }
            is CvAction.SortOrderSelected -> _uiState.update { it.copy(sortOrder = action.order) }
            is CvAction.OnShowFeedbackDialog -> _uiState.update { it.copy(showFeedbackDialog = action.show) }
            is CvAction.OnControlHeaderClick -> {
                val parts = action.titleAndMessage.split("|", limit = 2)
                _uiState.update {
                    it.copy(
                        activeControlInfo = ValidationAlert(
                            title = parts.getOrNull(0).orEmpty(),
                            message = parts.getOrNull(1).orEmpty()
                        )
                    )
                }
            }
            CvAction.OnDismissControlInfo -> _uiState.update { it.copy(activeControlInfo = null) }
            CvAction.OnDismissValidationAlert -> _uiState.update { it.copy(validationAlert = null) }
            CvAction.OnConsumeQuotesUpdatedNotice -> _uiState.update { it.copy(quotesUpdatedNotice = null) }

            // CPA controls (Insurer CPA / No CPA — NO Zextra on CV)
            is CvAction.CpaOptionSelected -> handleCpaOptionSelected(action.option)
            CvAction.OnConfirmNoCpaConsent -> applyCpaOption(CvCpaOption.NO_CPA)
            CvAction.OnDismissNoCpaConsent -> _uiState.update { it.copy(showNoCpaConsentDialog = false) }

            // Quotes variant picker
            CvAction.OnOpenQuoteVariantSheet -> loadQuoteVariants()
            CvAction.OnRetryQuoteVariants -> loadQuoteVariants()
            is CvAction.OnPickQuoteVariant -> _uiState.update {
                it.copy(pendingQuoteVariant = action.variant, showVariantConfirmDialog = true)
            }
            CvAction.OnConfirmQuoteVariantChange -> {
                val picked = _uiState.value.pendingQuoteVariant
                _uiState.update { it.copy(showVariantConfirmDialog = false, pendingQuoteVariant = null) }
                if (picked != null) {
                    applyVariantToState(picked)
                    initiateQuotes(isInitialLandingCall = false, inPlaceRefresh = true)
                }
            }
            CvAction.OnDismissQuoteVariantConfirm -> _uiState.update {
                it.copy(showVariantConfirmDialog = false, pendingQuoteVariant = null)
            }

            // Filter controls
            is CvAction.OpenFilterScreen -> _uiState.update { s ->
                s.copy(
                    draftFilterCategory = s.coerceFilterCategory(action.category),
                    draftQuoteFilter = s.appliedQuoteFilter
                )
            }
            is CvAction.FilterCategorySelected -> _uiState.update {
                it.copy(draftFilterCategory = action.category)
            }
            is CvAction.DraftFilterUpdated -> _uiState.update {
                it.copy(draftQuoteFilter = action.filter)
            }
            CvAction.ResetCurrentFilterCategory -> resetCurrentFilterCategory()
            CvAction.DiscardDraftFilter -> _uiState.update {
                it.copy(draftQuoteFilter = it.appliedQuoteFilter)
            }
            CvAction.ApplyDraftFilter -> applyDraftFilter()

            // Compare, Buy Now & Policy Details
            is CvAction.ToggleCompareQuote -> toggleCompareQuote(action.quoteId)
            CvAction.ClearCompareSelection -> _uiState.update { it.copy(compareSelectedIds = emptySet()) }
            is CvAction.SelectQuoteForDetail -> _uiState.update { it.copy(selectedQuoteForDetail = action.quote) }
            is CvAction.OnRequestBuyNow -> _uiState.update { it.copy(buyNowConfirmQuote = action.quote) }
            CvAction.OnDismissBuyNow -> _uiState.update { it.copy(buyNowConfirmQuote = null) }
        }
    }

    fun buildCompareUiState(): CvCompareQuotesUiState =
        CvCompareQuotesMapper.map(_uiState.value.selectedCompareQuotes, _uiState.value)

    private fun loadMakeModelClassMap(force: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMakeModelClass = true, makeModelClassError = null) }
            when (val res = repository.getMakeModelClassMap(forceRefresh = force)) {
                is Resource.Success -> {
                    val classes = res.data.keys.toList().ifEmpty { CvVehicleClassDefaults.allClasses }
                    _uiState.update { s ->
                        val inferredClass = s.selectedVehicleClass.ifBlank {
                            s.vehicleInfo?.let { v ->
                                inferVehicleClass(
                                    makeModelByClass = res.data,
                                    makeName = s.selectedVariant?.makeName ?: v.makeName,
                                    modelName = s.selectedVariant?.modelName ?: v.modelName,
                                    variantHint = s.selectedVariant?.variantName ?: v.variantName,
                                    bodyTypeHint = s.selectedVariant?.bodyType.orEmpty()
                                )
                            }.orEmpty()
                        }
                        s.copy(
                            isLoadingMakeModelClass = false,
                            vehicleClasses = classes,
                            makeModelByClass = res.data,
                            selectedVehicleClass = inferredClass,
                            vehicleSubClassType = inferredClass.ifBlank { s.vehicleSubClassType }
                        )
                    }
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoadingMakeModelClass = false, makeModelClassError = res.message)
                }
            }
        }
    }

    private fun loadRtoList(force: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRto = true) }
            when (val res = repository.getRtoList(forceRefresh = force)) {
                is Resource.Success -> {
                    _uiState.update { s ->
                        val autoMatched = s.selectedRto ?: matchRtoFromVehicleInfo(s, res.data)
                        s.copy(
                            isLoadingRto = false,
                            rtoList = res.data,
                            selectedRto = autoMatched,
                            rtoSearchQuery = autoMatched?.displayText ?: s.rtoSearchQuery
                        )
                    }
                }
                is Resource.Error -> _uiState.update { it.copy(isLoadingRto = false) }
            }
        }
    }

    private fun loadPreviousInsurers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInsurers = true) }
            when (val res = repository.getPreviousInsurers()) {
                is Resource.Success -> _uiState.update {
                    it.copy(isLoadingInsurers = false, previousInsurers = res.data)
                }
                is Resource.Error -> _uiState.update { it.copy(isLoadingInsurers = false) }
            }
        }
    }

    private fun fetchVehicleInfo(regNo: String) {
        vehicleLookupJob?.cancel()
        vehicleLookupJob = viewModelScope.launch {
            _uiState.update { it.copy(vehicleLookupState = VehicleLookupState.Loading) }
            when (val res = repository.getVehicleInfo(regNo)) {
                is Resource.Success -> {
                    val lookup = res.data
                    val v = lookup.domain
                    val preMatchedVariant = lookup.matchedVariant
                    val effectiveVahanGvw = lookup.vahanGvw.takeIf { it > 0 }
                        ?: preMatchedVariant?.grossVehicleWeight
                        ?: 0
                    val rawVahanBanner = v.vahanSummary.ifBlank { v.carDetailsSummary }
                    val formattedVahanBanner = if (effectiveVahanGvw > 0 && rawVahanBanner.isNotBlank()) {
                        rawVahanBanner.replace(
                            Regex("\\s*\\(\\d+\\s*CC\\)", RegexOption.IGNORE_CASE),
                            ", ${effectiveVahanGvw}GVW"
                        )
                    } else {
                        rawVahanBanner
                    }
                    _uiState.update { s ->
                        val matchedRto = matchRtoFromCode(v.rtoCode, v.rtoName, s.rtoList)
                        val inferredClass = inferVehicleClass(
                            makeModelByClass = s.makeModelByClass,
                            makeName = preMatchedVariant?.makeName ?: v.makeName,
                            modelName = preMatchedVariant?.modelName ?: v.modelName,
                            variantHint = preMatchedVariant?.variantName ?: v.variantName,
                            bodyTypeHint = preMatchedVariant?.bodyType.orEmpty()
                        ).ifBlank { s.selectedVehicleClass }
                        val resolvedSubClass = preMatchedVariant?.resolvedSubClassSlug
                            ?.takeIf { it.isNotBlank() }
                            ?: lookup.subProduct.takeIf { it.isNotBlank() }
                            ?: s.vehicleSubClassSlug
                        val resolvedClassSlug = preMatchedVariant?.resolvedVehicleClassSlug
                            ?.takeIf { it.isNotBlank() }
                            ?: when {
                                resolvedSubClass.startsWith("gcv") -> "gcv"
                                resolvedSubClass.startsWith("pcv") -> "pcv"
                                else -> s.vehicleClassSlug
                            }
                        val resolvedClassCode = preMatchedVariant?.subCategoryCode?.takeIf { it > 0 }
                            ?: when (resolvedClassSlug) {
                                "gcv" -> 24
                                "pcv" -> 41
                                else -> s.vehicleClassCode
                            }
                        s.copy(
                            vehicleLookupState = VehicleLookupState.Idle,
                            vehicleInfo = v,
                            vahanData = formattedVahanBanner,
                            vahanGvw = lookup.vahanGvw,
                            puccNumber = lookup.puccNumber,
                            puccEndDate = lookup.puccEndDate,
                            selectedVariant = preMatchedVariant ?: s.selectedVariant,
                            selectedFuel = preMatchedVariant?.fuelName?.ifBlank { s.selectedFuel } ?: s.selectedFuel,
                            vehicleClassSlug = resolvedClassSlug,
                            vehicleSubClassSlug = resolvedSubClass,
                            vehicleClassCode = resolvedClassCode,
                            customerName = v.ownerName.ifBlank { s.customerName },
                            selectedVehicleClass = inferredClass,
                            vehicleSubClassType = inferredClass.ifBlank { s.vehicleSubClassType },
                            selectedRto = matchedRto ?: s.selectedRto,
                            rtoSearchQuery = matchedRto?.displayText
                                ?: v.rtoName.ifBlank { v.rtoCode }.ifBlank { s.rtoSearchQuery },
                            registrationDate = v.registrationDate.ifBlank { s.registrationDate },
                            manufacturingMonth = v.manufacturingMonth.ifBlank { s.manufacturingMonth },
                            manufacturingYear = v.manufacturingYear.ifBlank { s.manufacturingYear },
                            policyExpiryDate = v.policyExpiryDate.ifBlank { s.policyExpiryDate },
                            previousInsurerId = v.previousInsurerId.ifBlank { s.previousInsurerId },
                            previousInsurerName = v.previousInsurerName.ifBlank { s.previousInsurerName },
                            hasExistingPolicy = v.hasExistingPolicy
                        )
                    }
                    if (preMatchedVariant == null) {
                        enrichRenewVariantDetails(
                            makeName = v.makeName,
                            modelName = v.modelName,
                            modelId = v.modelId,
                            variantId = v.variantId.toIntOrNull(),
                            subProduct = lookup.subProduct
                        )
                    }
                }
                is Resource.Error -> _uiState.update {
                    it.copy(
                        vehicleLookupState = VehicleLookupState.Error(
                            message = res.message,
                            title = res.title,
                            kind = res.kind,
                            code = res.code
                        )
                    )
                }
            }
        }
    }

    private fun enrichRenewVariantDetails(
        makeName: String,
        modelName: String,
        modelId: String = "",
        variantId: Int?,
        subProduct: String = ""
    ) {
        if (makeName.isBlank()) return
        viewModelScope.launch {
            val classCode = when {
                subProduct.startsWith("pcv", ignoreCase = true) -> 41
                else -> 24
            }
            val subClass = subProduct.lowercase(Locale.ENGLISH).ifBlank { "gcv_public_otthw" }
            val result = if (modelId.isNotBlank() && modelId != "0") {
                val byId = repository.getFuelVariantsQuotes(
                    modelId = modelId,
                    classCode = classCode,
                    subClass = subClass,
                    makeName = makeName
                )
                if (byId is Resource.Success && byId.data.variants.isNotEmpty()) {
                    byId
                } else {
                    repository.getFuelVariantsAdv(modelName = modelName, makeName = makeName)
                }
            } else {
                repository.getFuelVariantsAdv(modelName = modelName, makeName = makeName)
            }
            when (result) {
                is Resource.Success -> {
                    val matched = (variantId?.let { id -> result.data.variants.firstOrNull { it.vehicleId == id } })
                        ?: result.data.variants.firstOrNull()
                        ?: return@launch
                    _uiState.update { s ->
                        val inferredClass = inferVehicleClass(
                            makeModelByClass = s.makeModelByClass,
                            makeName = matched.makeName,
                            modelName = matched.modelName,
                            variantHint = matched.variantName,
                            bodyTypeHint = matched.bodyType
                        ).ifBlank { s.selectedVehicleClass }
                        val effectiveVahanGvw = s.vahanGvw.takeIf { it > 0 } ?: matched.grossVehicleWeight
                        val updatedVahanData = if (effectiveVahanGvw > 0 && s.vahanData.isNotBlank()) {
                            s.vahanData.replace(
                                Regex("\\s*\\(\\d+\\s*CC\\)", RegexOption.IGNORE_CASE),
                                ", ${effectiveVahanGvw}GVW"
                            )
                        } else {
                            s.vahanData
                        }
                        s.copy(
                            selectedVariant = matched,
                            vahanData = updatedVahanData,
                            selectedFuel = matched.fuelName.ifBlank { s.selectedFuel },
                            selectedVehicleClass = inferredClass,
                            vehicleClassSlug = matched.resolvedVehicleClassSlug.ifBlank { s.vehicleClassSlug },
                            vehicleSubClassSlug = matched.resolvedSubClassSlug.ifBlank { s.vehicleSubClassSlug },
                            vehicleClassCode = matched.subCategoryCode.takeIf { it > 0 } ?: s.vehicleClassCode,
                            vehicleSubClassType = inferredClass.ifBlank { s.vehicleSubClassType }
                        )
                    }
                }
                is Resource.Error -> Unit
            }
        }
    }

    private fun inferVehicleClass(
        makeModelByClass: Map<String, List<CvMakeModelItem>>,
        makeName: String,
        modelName: String,
        variantHint: String,
        bodyTypeHint: String
    ): String {
        fun matchKeyword(text: String, preferTruckOverTanker: Boolean): String? {
            val upper = text.uppercase(Locale.ENGLISH)
            val truckMatched = listOf("TRUCK", "CABIN", "CARGO", "CHASSIS", "HAULAGE", "COWL", "MAV", "CONTAINER", "FLATBED", "LOAD BODY")
                .any { upper.contains(it) }
            val tankerMatched = upper.contains("TANKER")
            return when {
                preferTruckOverTanker && truckMatched -> "Truck"
                tankerMatched -> "Tanker"
                upper.contains("TIPPER") || upper.contains("DUMPER") -> "Dumper Tipper"
                upper.contains("TRAILER") -> "Trailer"
                upper.contains("SCHOOL") -> "School Bus"
                upper.contains("BUS") -> "Other Bus"
                upper.contains("TAXI") -> "Taxi"
                upper.contains("TRACTOR") -> "Goods Carrying Tractor"
                upper.contains("PICK UP") || upper.contains("PICKUP") -> "Pick Up Van"
                truckMatched -> "Truck"
                else -> null
            }
        }
        // Prefer variant name first (e.g. "37 TANKER" -> Tanker), then bodyType (e.g. "Truck / Tanker" -> Truck).
        val keywordClass = matchKeyword(variantHint, preferTruckOverTanker = false)
            ?: matchKeyword(bodyTypeHint, preferTruckOverTanker = true)
        if (keywordClass != null) {
            return makeModelByClass.keys.firstOrNull { it.equals(keywordClass, ignoreCase = true) }
                ?: keywordClass
        }
        val cleanMake = makeName.trim()
        val cleanModel = modelName.trim()
        if (cleanMake.isBlank() || cleanModel.isBlank()) return ""
        val matchingClasses = makeModelByClass.entries
            .filter { (_, items) ->
                items.any {
                    it.make.equals(cleanMake, ignoreCase = true) &&
                        it.model.equals(cleanModel, ignoreCase = true)
                }
            }
            .map { it.key }
        return matchingClasses.firstOrNull { it.equals("Truck", ignoreCase = true) }
            ?: matchingClasses.firstOrNull().orEmpty()
    }

    private fun handleVehicleClassSelected(vehicleClass: String) {
        _uiState.update {
            it.copy(
                selectedVehicleClass = vehicleClass,
                vehicleSubClassType = vehicleClass,
                vehicleClassError = null,
                cvDetailsError = null,
                // Reset cascading CV details whenever Vehicle Class changes
                selectedMakeModel = null,
                draftMakeModel = null,
                availableFuels = emptyList(),
                selectedFuel = "",
                draftFuel = null,
                availableVariants = emptyList(),
                selectedVariant = null,
                fuelVariantState = FuelVariantState.Idle,
                vehicleClassSlug = "",
                vehicleSubClassSlug = "",
                vehicleClassCode = null
            )
        }
    }

    private fun handleRtoSelected(rto: RtoItem) {
        _uiState.update {
            it.copy(
                selectedRto = rto,
                rtoSearchQuery = rto.displayText,
                rtoError = null
            )
        }
    }

    private fun handleOpenCvDetailsSheet() {
        val s = _uiState.value
        if (s.selectedVehicleClass.isBlank()) {
            _uiState.update {
                it.copy(vehicleClassError = "Please select a Vehicle Class first.")
            }
            sendUiEvent(CvUiEvent.ShowSnackbar("Please select a Vehicle Class first"))
            return
        }
        if (s.makeModelByClass.isEmpty() && !s.isLoadingMakeModelClass) {
            loadMakeModelClassMap(force = true)
        }
        _uiState.update {
            it.copy(
                isCvDetailsSheetOpen = true,
                sheetStep = CvDetailsStep.MAKE_MODEL,
                sheetNavigationDirection = NavigationDirection.FORWARD,
                sheetSearchQuery = "",
                draftMakeModel = it.selectedMakeModel,
                draftFuel = it.selectedFuel.takeIf(String::isNotBlank)
            )
        }
    }

    private fun handleSheetStepClick(step: CvDetailsStep) {
        val current = _uiState.value.sheetStep
        val direction = if (step.stepNumber >= current.stepNumber) NavigationDirection.FORWARD else NavigationDirection.BACKWARD
        _uiState.update {
            it.copy(
                sheetStep = step,
                sheetNavigationDirection = direction,
                sheetSearchQuery = ""
            )
        }
    }

    private fun handleSheetBackClick() {
        val prev = when (_uiState.value.sheetStep) {
            CvDetailsStep.VARIANT -> CvDetailsStep.FUEL
            CvDetailsStep.FUEL -> CvDetailsStep.MAKE_MODEL
            CvDetailsStep.MAKE_MODEL -> return
        }
        _uiState.update {
            it.copy(
                sheetStep = prev,
                sheetNavigationDirection = NavigationDirection.BACKWARD,
                sheetSearchQuery = ""
            )
        }
    }

    private fun handleDraftMakeModelSelected(item: CvMakeModelItem) {
        _uiState.update {
            it.copy(
                draftMakeModel = item,
                draftFuel = null,
                availableFuels = emptyList(),
                availableVariants = emptyList(),
                sheetSearchQuery = "",
                sheetStep = CvDetailsStep.FUEL,
                sheetNavigationDirection = NavigationDirection.FORWARD,
                fuelVariantState = FuelVariantState.Loading
            )
        }
        loadFuelVariantsForModel(item)
    }

    private fun loadFuelVariantsForModel(item: CvMakeModelItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(fuelVariantState = FuelVariantState.Loading) }
            when (val res = repository.getFuelVariantsAdv(item.model, item.make)) {
                is Resource.Success -> {
                    val expectedType = CvVehicleClassDefaults.expectedProductTypeFor(_uiState.value.selectedVehicleClass)
                    // Prioritize variants matching the selected Vehicle Class's GCV/PCV type while keeping all available.
                    val sortedVariants = res.data.variants.sortedByDescending { v ->
                        expectedType != null && v.productType.equals(expectedType, ignoreCase = true)
                    }
                    val fuels = res.data.fuels.ifEmpty {
                        sortedVariants.mapNotNull { it.fuelName.takeIf(String::isNotBlank) }.distinct()
                    }
                    val autoFuel = fuels.singleOrNull()
                    _uiState.update { s ->
                        s.copy(
                            fuelVariantState = FuelVariantState.Idle,
                            availableFuels = fuels,
                            availableVariants = sortedVariants,
                            draftFuel = autoFuel ?: s.draftFuel,
                            sheetStep = if (autoFuel != null && s.sheetStep == CvDetailsStep.FUEL) {
                                CvDetailsStep.VARIANT
                            } else {
                                s.sheetStep
                            },
                            sheetSearchQuery = if (autoFuel != null) "" else s.sheetSearchQuery
                        )
                    }
                }
                is Resource.Error -> _uiState.update {
                    it.copy(fuelVariantState = FuelVariantState.Error(res.message))
                }
            }
        }
    }

    private fun handleDraftFuelSelected(fuel: String) {
        _uiState.update {
            it.copy(
                draftFuel = fuel,
                sheetSearchQuery = "",
                sheetStep = CvDetailsStep.VARIANT,
                sheetNavigationDirection = NavigationDirection.FORWARD
            )
        }
    }

    private fun handleDraftVariantSelected(variant: CvVariant) {
        val modelItem = _uiState.value.draftMakeModel ?: _uiState.value.selectedMakeModel
        applyVariantToState(variant)
        _uiState.update {
            it.copy(
                selectedMakeModel = modelItem,
                isCvDetailsSheetOpen = false,
                sheetSearchQuery = "",
                cvDetailsError = null
            )
        }
    }

    private fun applyVariantToState(variant: CvVariant) {
        _uiState.update {
            it.copy(
                selectedVariant = variant,
                selectedFuel = variant.fuelName.ifBlank { it.selectedFuel },
                vehicleClassSlug = variant.resolvedVehicleClassSlug.ifBlank { it.vehicleClassSlug },
                vehicleSubClassSlug = variant.resolvedSubClassSlug.ifBlank { it.vehicleSubClassSlug },
                vehicleClassCode = variant.subCategoryCode.takeIf { c -> c > 0 } ?: it.vehicleClassCode,
                vehicleSubClassType = it.selectedVehicleClass.ifBlank { it.vehicleSubClassType }
            )
        }
    }

    private fun loadQuoteVariants() {
        val s = _uiState.value
        val modelId = s.selectedVariant?.modelId?.takeIf { it.isNotBlank() }
            ?: s.vehicleInfo?.modelId?.takeIf { it.isNotBlank() }
        val classCode = s.vehicleClassCode ?: s.selectedVariant?.subCategoryCode ?: 0
        val subClass = s.vehicleSubClassSlug.ifBlank { s.selectedVariant?.resolvedSubClassSlug.orEmpty() }
        val makeName = s.displayMake

        viewModelScope.launch {
            _uiState.update { it.copy(quoteVariantLoadState = FuelVariantState.Loading) }
            val result = if (modelId != null && classCode > 0 && subClass.isNotBlank() && makeName.isNotBlank()) {
                repository.getFuelVariantsQuotes(
                    modelId = modelId,
                    classCode = classCode,
                    subClass = subClass,
                    makeName = makeName
                )
            } else if (s.displayModel.isNotBlank() && makeName.isNotBlank()) {
                repository.getFuelVariantsAdv(modelName = s.displayModel, makeName = makeName)
            } else {
                _uiState.update { it.copy(quoteVariantLoadState = FuelVariantState.Idle) }
                return@launch
            }
            when (result) {
                is Resource.Success -> _uiState.update {
                    it.copy(
                        quoteVariantLoadState = FuelVariantState.Idle,
                        quoteVariantItems = result.data.variants
                    )
                }
                is Resource.Error -> _uiState.update {
                    it.copy(quoteVariantLoadState = FuelVariantState.Error(result.message))
                }
            }
        }
    }

    private fun handleOwnershipChanged(ownership: OwnershipType) {
        _uiState.update { s ->
            val isCompany = ownership == OwnershipType.COMPANY
            s.copy(
                ownershipType = ownership,
                selectedCpaOption = if (isCompany) CvCpaOption.NO_CPA else CvCpaOption.INSURER_CPA,
                appliedQuoteFilter = s.appliedQuoteFilter.sanitizeForOwnership(isCompany),
                draftQuoteFilter = s.draftQuoteFilter.sanitizeForOwnership(isCompany)
            )
        }
    }

    private fun handleDateSelected(dateString: String) {
        val date = runCatching {
            java.time.LocalDate.parse(dateString, DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH))
        }.getOrNull() ?: run {
            _uiState.update { it.copy(activeDatePicker = null) }
            return
        }
        val formatted = date.format(DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))
        _uiState.update { s ->
            when (s.activeDatePicker) {
                DatePickerType.REGISTRATION -> s.copy(
                    registrationDate = formatted,
                    manufacturingMonth = s.manufacturingMonths[date.monthValue - 1],
                    manufacturingYear = date.year.toString(),
                    activeDatePicker = null
                )
                DatePickerType.POLICY_EXPIRY -> s.copy(
                    policyExpiryDate = formatted,
                    activeDatePicker = null
                )
                else -> s.copy(activeDatePicker = null)
            }
        }
    }

    private fun submitForm() {
        val s = _uiState.value
        val nameErr = if (s.isNewCv && s.customerName.isBlank()) "Please enter customer name" else null
        val classErr = if ((s.isNewCv || s.entryMode == CvEntryMode.WITHOUT_CV_NUMBER) && s.selectedVehicleClass.isBlank()) {
            "Please select Vehicle Class"
        } else null
        val detailsErr = if ((s.isNewCv || s.entryMode == CvEntryMode.WITHOUT_CV_NUMBER) && s.selectedVariant == null) {
            "Please select Make, Model, Fuel and Variant"
        } else null
        val rtoErr = if ((s.isNewCv || s.entryMode == CvEntryMode.WITHOUT_CV_NUMBER) && s.selectedRto == null) {
            "Please fill required data"
        } else null

        if (nameErr != null || classErr != null || detailsErr != null || rtoErr != null) {
            _uiState.update {
                it.copy(
                    customerNameError = nameErr,
                    vehicleClassError = classErr,
                    cvDetailsError = detailsErr,
                    rtoError = rtoErr
                )
            }
            return
        }
        if (!s.consentAccepted) {
            _uiState.update {
                it.copy(
                    validationAlert = ValidationAlert(
                        title = "Consent Required",
                        message = "Please accept the Notice for Consent checkbox to continue."
                    )
                )
            }
            return
        }
        if (s.vehicleInfo == null && s.selectedVariant == null) {
            _uiState.update {
                it.copy(cvDetailsError = "Please select Commercial Vehicle details.")
            }
            return
        }

        val wasEditing = s.isEditingFromResults
        _uiState.update {
            it.copy(
                customerNameError = null,
                vehicleClassError = null,
                cvDetailsError = null,
                rtoError = null,
                isEditingFromResults = false
            )
        }
        sendUiEvent(CvUiEvent.NavigateToQuoteLoading)
        initiateQuotes(
            isInitialLandingCall = !wasEditing && s.crn.isBlank(),
            inPlaceRefresh = false
        )
    }

    private fun handleCpaOptionSelected(option: CvCpaOption) {
        val s = _uiState.value
        if (s.isCompany || s.selectedCpaOption == option) return
        if (option == CvCpaOption.NO_CPA) {
            _uiState.update { it.copy(showNoCpaConsentDialog = true) }
        } else {
            applyCpaOption(CvCpaOption.INSURER_CPA)
        }
    }

    private fun applyCpaOption(option: CvCpaOption) {
        val s = _uiState.value
        val updatedCovers = if (option == CvCpaOption.INSURER_CPA) {
            s.appliedQuoteFilter.selectedLiabilityCoverIds + CvQuoteFilterData.COVER_OWNER_DRIVER_PA
        } else {
            s.appliedQuoteFilter.selectedLiabilityCoverIds - CvQuoteFilterData.COVER_OWNER_DRIVER_PA
        }
        _uiState.update {
            it.copy(
                selectedCpaOption = option,
                showNoCpaConsentDialog = false,
                appliedQuoteFilter = it.appliedQuoteFilter.copy(selectedLiabilityCoverIds = updatedCovers),
                draftQuoteFilter = it.draftQuoteFilter.copy(selectedLiabilityCoverIds = updatedCovers)
            )
        }
        initiateQuotes(isInitialLandingCall = false, inPlaceRefresh = true)
    }

    private fun resetCurrentFilterCategory() {
        _uiState.update { s ->
            val draft = s.draftQuoteFilter
            val next = when (s.draftFilterCategory) {
                CvFilterCategory.SET_IDV -> draft.copy(
                    selectedIdv = draft.defaultIdv,
                    isIdvExplicitlyChanged = false
                )
                CvFilterCategory.ADD_ONS -> draft.copy(selectedAddOnIds = emptySet())
                CvFilterCategory.ADDITIONAL_COVER -> draft.copy(
                    selectedLiabilityCoverIds = emptySet(),
                    cleanerLl = false,
                    geographicalAreaExt = false,
                    additionalTowing = false,
                    fibreGlassTankFitted = false,
                    imt23 = false,
                    empPa = false,
                    coolieLl = false,
                    conductorLl = false,
                    selectedUnnamedPassengerPa = "No",
                    electricalAccessoriesAmount = "0",
                    nonElectricalAccessoriesAmount = "0"
                )
                CvFilterCategory.DISCOUNTS -> draft.copy(
                    antiTheftDevice = false,
                    otherUse = false,
                    ownPremises = false,
                    voluntaryExcess = "No"
                )
            }
            s.copy(draftQuoteFilter = next)
        }
    }

    private fun applyDraftFilter() {
        val s = _uiState.value
        if (!s.draftQuoteFilter.isAccessoriesValid) {
            sendUiEvent(CvUiEvent.ShowSnackbar("Accessories value must be 0 or between ₹10,000 and ₹50,000."))
            return
        }
        val next = s.draftQuoteFilter.sanitizeForOwnership(s.isCompany)
        val cpa = if (!s.isCompany && next.isOwnerDriverPaSelected) CvCpaOption.INSURER_CPA else CvCpaOption.NO_CPA
        _uiState.update {
            it.copy(
                appliedQuoteFilter = next,
                selectedCpaOption = cpa
            )
        }
        viewModelScope.launch {
            if (s.searchReferenceNumber.isNotBlank() && next.selectedAddOnIds.isNotEmpty()) {
                repository.saveAddonFilter(s.searchReferenceNumber, next.selectedAddOnIds)
            }
            sendUiEvent(CvUiEvent.NavigateBackFromFilter)
            initiateQuotes(isInitialLandingCall = false, inPlaceRefresh = true)
        }
    }

    private fun toggleCompareQuote(quoteId: String) {
        _uiState.update { s ->
            val current = s.compareSelectedIds
            val next = when {
                quoteId in current -> current - quoteId
                current.size < 3 -> current + quoteId
                else -> {
                    sendUiEvent(CvUiEvent.ShowSnackbar("You can compare up to 3 insurers at a time."))
                    current
                }
            }
            s.copy(compareSelectedIds = next)
        }
    }

    private fun initiateQuotes(isInitialLandingCall: Boolean, inPlaceRefresh: Boolean) {
        initiateJob?.cancel()
        pollJob?.cancel()
        initiateJob = viewModelScope.launch {
            val s = _uiState.value
            val filter = s.appliedQuoteFilter
            val isPaOd = !s.isCompany && s.selectedCpaOption == CvCpaOption.INSURER_CPA
            val addonIds = filter.selectedAddOnIds.toList()
            val crnLong = s.crn.toLongOrNull() ?: 0L

            _uiState.update {
                it.copy(
                    isInitiatingQuotes = true,
                    isRefreshingQuotesInPlace = inPlaceRefresh,
                    isQuoteRefreshFailed = false,
                    quoteRefreshError = null,
                    initiateError = null,
                    quoteFetchState = if (inPlaceRefresh) it.quoteFetchState else QuoteFetchState.Loading,
                    quotes = if (inPlaceRefresh) it.quotes else emptyList(),
                    declinedInsurers = if (inPlaceRefresh) it.declinedInsurers else emptyList(),
                    compareSelectedIds = if (inPlaceRefresh) it.compareSelectedIds else emptySet()
                )
            }

            val result = if (s.isNewCv || (s.vehicleInfo == null && s.selectedVariant != null)) {
                val variant = s.selectedVariant ?: return@launch
                val rto = s.selectedRto ?: return@launch
                repository.premiumInitiateNewCv(
                    NewCvPremiumInput(
                        vehicle = NewCvVehicle(
                            variantId = variant.vehicleId,
                            rtoId = rto.vehicleCityId,
                            rtoCode = rto.vehicleCityRtoCode,
                            registrationDate = s.registrationDate,
                            manufacturingMonth = s.manufacturingMonth,
                            manufacturingYear = s.manufacturingYear,
                            fuelType = s.displayFuel.ifBlank { "DIESEL" },
                            vehicleClass = s.vehicleClassSlug.ifBlank { variant.resolvedVehicleClassSlug },
                            vehicleSubClass = s.vehicleSubClassSlug.ifBlank { variant.resolvedSubClassSlug },
                            vehicleClassCode = s.vehicleClassCode ?: variant.subCategoryCode.takeIf { it > 0 },
                            vehicleSubClassType = s.vehicleSubClassType.ifBlank { s.selectedVehicleClass }
                        ),
                        customerName = s.customerName,
                        ownershipType = s.ownershipType,
                        policyType = s.policyType,
                        crn = crnLong,
                        searchReferenceNumber = s.searchReferenceNumber,
                        isPaOd = isPaOd,
                        isInitialLandingCall = isInitialLandingCall,
                        isLlpd = filter.isPaidDriverLlSelected,
                        paPaidDriverSi = if (filter.isPaidDriverPaSelected) "100000" else "0",
                        isTppd = filter.isTppdSelected,
                        paUnnamedPassengerSi = CvQuoteFilterData.unnamedPaToApiAmount(filter.selectedUnnamedPassengerPa),
                        electricalAccessory = if (filter.isElectricalActive) filter.electricalAmountInt else 0,
                        nonElectricalAccessory = if (filter.isNonElectricalActive) filter.nonElectricalAmountInt else 0,
                        vehicleExpectedIdv = filter.selectedIdv.toInt(),
                        isIdvExplicitlyChanged = filter.isIdvExplicitlyChanged,
                        addonApplied = addonIds.isNotEmpty(),
                        selectedAddons = addonIds,
                        isAntitheftFit = filter.antiTheftDevice,
                        otherUse = filter.otherUse,
                        ownPremises = filter.ownPremises,
                        voluntaryDeductible = CvQuoteFilterData.voluntaryExcessToApiAmount(filter.voluntaryExcess),
                        imt23 = filter.imt23,
                        cleanerLl = filter.cleanerLl,
                        coolieLl = filter.coolieLl,
                        conductorLl = filter.conductorLl,
                        empPa = filter.empPa,
                        geographicalAreaExt = filter.geographicalAreaExt,
                        additionalTowing = filter.additionalTowing,
                        fibreGlassTankFitted = filter.fibreGlassTankFitted
                    )
                )
            } else {
                val vehicle = s.vehicleInfo ?: return@launch
                repository.premiumInitiateRenew(
                    CvRenewPremiumInput(
                        vehicle = vehicle,
                        customerName = s.customerName,
                        ownershipType = s.ownershipType,
                        policyType = s.policyType,
                        ncbPercent = s.ncbPercent,
                        policyExpiryDate = s.policyExpiryDate,
                        previousInsurerId = s.previousInsurerId,
                        hasClaim = s.hasClaim,
                        hasExistingPolicy = s.hasExistingPolicy,
                        crn = crnLong,
                        searchReferenceNumber = s.searchReferenceNumber,
                        vehicleClass = s.vehicleClassSlug.ifBlank { s.selectedVariant?.resolvedVehicleClassSlug.orEmpty() },
                        vehicleSubClass = s.vehicleSubClassSlug.ifBlank { s.selectedVariant?.resolvedSubClassSlug.orEmpty() },
                        vehicleClassCode = s.vehicleClassCode ?: s.selectedVariant?.subCategoryCode?.takeIf { it > 0 },
                        vehicleSubClassType = s.vehicleSubClassType.ifBlank { s.selectedVehicleClass },
                        grossVehicleWeight = s.selectedVariant?.grossVehicleWeight ?: 0,
                        vahanGvw = s.vahanGvw,
                        puccNumber = s.puccNumber,
                        puccEndDate = s.puccEndDate,
                        isPaOd = isPaOd,
                        isLlpd = filter.isPaidDriverLlSelected,
                        paPaidDriverSi = if (filter.isPaidDriverPaSelected) "100000" else "0",
                        isTppd = filter.isTppdSelected,
                        paUnnamedPassengerSi = CvQuoteFilterData.unnamedPaToApiAmount(filter.selectedUnnamedPassengerPa),
                        electricalAccessory = if (filter.isElectricalActive) filter.electricalAmountInt else 0,
                        nonElectricalAccessory = if (filter.isNonElectricalActive) filter.nonElectricalAmountInt else 0,
                        vehicleExpectedIdv = filter.selectedIdv.toInt(),
                        isIdvExplicitlyChanged = filter.isIdvExplicitlyChanged,
                        addonApplied = addonIds.isNotEmpty(),
                        selectedAddons = addonIds,
                        isAntitheftFit = filter.antiTheftDevice,
                        otherUse = filter.otherUse,
                        ownPremises = filter.ownPremises,
                        voluntaryDeductible = CvQuoteFilterData.voluntaryExcessToApiAmount(filter.voluntaryExcess),
                        imt23 = filter.imt23,
                        cleanerLl = filter.cleanerLl,
                        coolieLl = filter.coolieLl,
                        conductorLl = filter.conductorLl,
                        empPa = filter.empPa,
                        geographicalAreaExt = filter.geographicalAreaExt,
                        additionalTowing = filter.additionalTowing,
                        fibreGlassTankFitted = filter.fibreGlassTankFitted
                    )
                )
            }

            when (result) {
                is Resource.Success -> {
                    val srn = result.data.requestUniqueId
                    val newCrn = result.data.crn.takeIf { it.isNotBlank() } ?: s.crn
                    val validUpto = LocalDate.now().plusDays(1)
                        .format(DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH)) + " 23:59:59"
                    _uiState.update {
                        it.copy(
                            isInitiatingQuotes = false,
                            searchReferenceNumber = srn,
                            crn = newCrn,
                            quoteValidUpto = validUpto,
                            pollStatus = PremiumPollStatus.POLLING
                        )
                    }
                    startPolling(srn, inPlaceRefresh)
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isInitiatingQuotes = false,
                            isRefreshingQuotesInPlace = false,
                            isQuoteRefreshFailed = inPlaceRefresh,
                            quoteRefreshError = if (inPlaceRefresh) result.message else null,
                            initiateError = result.appError,
                            quoteFetchState = if (inPlaceRefresh) it.quoteFetchState else QuoteFetchState.Error(
                                message = result.message,
                                title = result.title,
                                kind = result.kind,
                                code = result.code
                            )
                        )
                    }
                }
            }
        }
    }

    private fun startPolling(searchReferenceNumber: String, inPlaceRefresh: Boolean) {
        pollJob?.cancel()
        var navigatedToResults = inPlaceRefresh
        pollJob = viewModelScope.launch {
            repository.pollPremiumQuotes(searchReferenceNumber).collect { event ->
                when (event) {
                    is CvQuotePollEvent.Update -> {
                        val list = event.quotes
                        latestApiQuotes = list.quotes
                        val finished = event.status != PremiumPollStatus.POLLING
                        _uiState.update { s ->
                            val priced = s.priceQuotes(list.quotes)
                            val minIdv = list.minIdv.toFloat().takeIf { it > 0f } ?: s.appliedQuoteFilter.minIdv
                            val maxIdv = list.maxIdv.toFloat().takeIf { it > 0f } ?: s.appliedQuoteFilter.maxIdv
                            val defaultIdv = if (s.appliedQuoteFilter.isIdvExplicitlyChanged) {
                                s.appliedQuoteFilter.defaultIdv
                            } else {
                                list.vehicleExpectedIdv.toFloat().takeIf { it > 0f }
                                    ?: priced.firstOrNull()?.idvValue?.toFloat()?.takeIf { it > 0f }
                                    ?: minIdv
                            }
                            val nextFilter = s.appliedQuoteFilter.copy(
                                minIdv = minIdv,
                                maxIdv = maxIdv,
                                defaultIdv = defaultIdv,
                                selectedIdv = if (s.appliedQuoteFilter.isIdvExplicitlyChanged) {
                                    s.appliedQuoteFilter.selectedIdv
                                } else {
                                    defaultIdv
                                }
                            )
                            s.copy(
                                crn = list.crn.ifBlank { s.crn },
                                progress = list.progress,
                                pollStatus = event.status,
                                isRefreshingQuotesInPlace = if (finished) false else s.isRefreshingQuotesInPlace,
                                quotes = priced,
                                declinedInsurers = list.declinedInsurers,
                                newNcbPercent = list.newNcbPercent ?: s.newNcbPercent,
                                vehicleClassSlug = list.vehicleClass.ifBlank { s.vehicleClassSlug },
                                vehicleSubClassSlug = list.vehicleSubClass.ifBlank { s.vehicleSubClassSlug },
                                vehicleClassCode = list.vehicleClassCode ?: s.vehicleClassCode,
                                vehicleSubClassType = list.vehicleSubClassType.ifBlank { s.vehicleSubClassType },
                                appliedQuoteFilter = nextFilter,
                                quotesUpdatedNotice = if (inPlaceRefresh && finished && priced.isNotEmpty()) {
                                    QuotesUpdatedNotice(id = ++noticeSeq, message = "Quotes updated")
                                } else {
                                    s.quotesUpdatedNotice
                                },
                                scrollToTopTrigger = if (inPlaceRefresh && finished) s.scrollToTopTrigger + 1 else s.scrollToTopTrigger
                            )
                        }
                        if (!navigatedToResults && (list.quotes.isNotEmpty() || finished)) {
                            navigatedToResults = true
                            _uiState.update {
                                it.copy(
                                    quoteFetchState = QuoteFetchState.Success(
                                        quoteId = searchReferenceNumber,
                                        quoteUrl = null,
                                        quotesCount = list.quotes.size
                                    )
                                )
                            }
                            sendLoadingEvent(CvLoadingUiEvent.NavigateToQuotes(searchReferenceNumber))
                        }
                    }
                    is CvQuotePollEvent.Failed -> {
                        _uiState.update {
                            it.copy(
                                isRefreshingQuotesInPlace = false,
                                isQuoteRefreshFailed = inPlaceRefresh,
                                quoteRefreshError = if (inPlaceRefresh) event.message else null,
                                pollStatus = PremiumPollStatus.STOPPED_ON_ERROR,
                                initiateError = event.error,
                                quoteFetchState = if (inPlaceRefresh) it.quoteFetchState else QuoteFetchState.Error(
                                    message = event.message,
                                    title = event.error.title,
                                    kind = event.error.kind,
                                    code = event.error.code
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun matchRtoFromVehicleInfo(state: CvUiState, rtos: List<RtoItem>): RtoItem? {
        val info = state.vehicleInfo ?: return null
        return matchRtoFromCode(info.rtoCode, info.rtoName, rtos)
    }

    private fun matchRtoFromCode(code: String, name: String, rtos: List<RtoItem>): RtoItem? {
        if (rtos.isEmpty()) return null
        val compactCode = code.filter { it.isLetterOrDigit() }.uppercase()
        if (compactCode.isNotBlank()) {
            rtos.firstOrNull { it.vehicleCityId.toString() == compactCode }?.let { return it }
            rtos.firstOrNull { it.vehicleCityRtoCode.filter(Char::isLetterOrDigit).uppercase() == compactCode }?.let { return it }
        }
        val cleanName = name.trim()
        if (cleanName.isNotBlank()) {
            rtos.firstOrNull { it.displayText.contains(cleanName, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun sendUiEvent(event: CvUiEvent) {
        viewModelScope.launch { _uiEvent.send(event) }
    }

    private fun sendLoadingEvent(event: CvLoadingUiEvent) {
        viewModelScope.launch { _loadingEvent.send(event) }
    }
}
