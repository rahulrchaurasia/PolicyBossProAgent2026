package com.policyboss.policybosspro.feature.carInsurance.viewmodel

import com.policyboss.policybosspro.core.constant.LegalUrls
import com.policyboss.policybosspro.feature.carInsurance.model.QuotesUpdatedNotice
import kotlinx.coroutines.delay
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.model.QuotePopup
import com.policyboss.policybosspro.feature.carInsurance.data.repository.PremiumQuoteBundle
import com.policyboss.policybosspro.feature.carInsurance.data.repository.PremiumQuoteBundleEvent
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuotePollEvent
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.core.network.ApiCallFileLogger
import com.policyboss.policybosspro.feature.carInsurance.data.repository.CarInsuranceRepository
import com.policyboss.policybosspro.feature.carInsurance.model.CarBrandModelItem
import com.policyboss.policybosspro.feature.carInsurance.model.CarDetailsStep
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CarInsuranceData
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.ModelListState
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleModel
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.buildCarDetailsSummary
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.VehicleDateFormatter
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.isPolicyExpiredOver90Days
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.orderBrandModels
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.RtoAutoBindResult
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.resolveLockedRtoCode
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.resolveRtoAutoBind
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toInsurerOption
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toNewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toRtoOption
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.priceQuotes
import com.policyboss.policybosspro.feature.carInsurance.model.toPremiumInitiateInput
import com.policyboss.policybosspro.feature.carInsurance.model.toNewCarPremiumInput
import com.policyboss.policybosspro.feature.carInsurance.model.toFormVehicleInfo
import com.policyboss.policybosspro.feature.carInsurance.model.isOutsideVahanCcSlab
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import com.policyboss.policybosspro.feature.carInsurance.model.EXTERNAL_KIT_VALUE_RANGE
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteLoadingUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteValidationAlert
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfPospInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesMapper
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.pdf.CompareQuotePdfGenerator
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.ZeroDepClaimLimit
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class NewCarViewModel @Inject constructor(
    private val repository: CarInsuranceRepository,
    private val apiCallFileLogger: ApiCallFileLogger,
    private val appDataManager: AppDataManager?,
    private val connectivityObserver: ConnectivityObserver?
) : ViewModel() {

    constructor(repository: CarInsuranceRepository) : this(repository, ApiCallFileLogger.noOp(), null, null)

    constructor(
        repository: CarInsuranceRepository,
        connectivityObserver: ConnectivityObserver
    ) : this(repository, ApiCallFileLogger.noOp(), null, connectivityObserver)

    private val _uiState = MutableStateFlow(NewCarUiState())
    val uiState = _uiState.asStateFlow()

    private val _uiEvent = Channel<NewCarUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private val _quoteLoadingEvent = Channel<QuoteLoadingUiEvent>(Channel.BUFFERED)
    val quoteLoadingEvent = _quoteLoadingEvent.receiveAsFlow()

    private var initializedMode: CarEntryMode? = null
    private var initializedCarNumber: String? = null
    private var quoteJob: Job? = null
    /** premium_list_db polling; keeps running on the results screen after the loader closes. */
    private var premiumPollJob: Job? = null

    /** Last successful vahan lookup; drives `premium_initiate`. Cleared whenever the form resets. */
    private var vehicleInfo: VehicleInfoDomain? = null
    private var vehicleLookupJob: Job? = null
    private var modelListJob: Job? = null
    private var fuelVariantJob: Job? = null
    private var rtoListJob: Job? = null
    private var hasUserEditedRto: Boolean = false

    /** Raw catalogues kept so the sheet order can be rebuilt for the current Make. */
    private var catalogueModels: List<VehicleModel> = emptyList()
    private var preferredModels: List<VehicleModel> = emptyList()
    /** Saved when entering Edit from Results so canceling restores form values (and quotes if retry failed). */
    private var preEditUiStateSnapshot: NewCarUiState? = null

    fun initForMode(
        entryMode: CarEntryMode,
        carNumber: String? = null
    ) {
        if (initializedMode == entryMode && initializedCarNumber == carNumber) return
        initializedMode = entryMode
        initializedCarNumber = carNumber

        if (entryMode == CarEntryMode.WITH_CAR_NUMBER && !carNumber.isNullOrBlank()) {
            applyEntryMode(CarEntryMode.WITH_CAR_NUMBER, carNumber)
            startVehicleLookup(carNumber)
        } else {
            val manualMode = if (entryMode == CarEntryMode.WITH_CAR_NUMBER) CarEntryMode.WITHOUT_CAR_NUMBER else entryMode
            applyEntryMode(manualMode, carNumber = null)
            loadModelList()
            loadInsurers()
            loadRtoList()
        }
    }

    fun init(
        entryMode: CarEntryMode = CarEntryMode.WITHOUT_CAR_NUMBER,
        carNumber: String? = null
    ) {
        initForMode(entryMode = entryMode, carNumber = carNumber)
    }

    /**
     * Resets the form for [entryMode]. WITH_CAR_NUMBER starts blank and is filled by the
     * vahan lookup; nothing is pre-filled with placeholder vehicle data.
     */
    private fun applyEntryMode(entryMode: CarEntryMode, carNumber: String?) {
        cancelVehicleLookupJob()
        vehicleInfo = null
        hasUserEditedRto = false
        preEditUiStateSnapshot = null
        _uiState.update { current ->
            val keepCustomerName = current.entryMode != CarEntryMode.WITH_CAR_NUMBER
            val base = current.copy(
                entryMode = entryMode,
                registrationNumber = carNumber.orEmpty(),
                vahanData = "",
                vahanDetails = "",
                showVahanBanner = false,
                carDetailsSummary = "",
                make = "",
                makeId = "",
                model = "",
                modelId = "",
                fuel = "",
                fuelId = "",
                variant = "",
                variantId = "",
                cubicCapacity = "",
                seatingCapacity = "",
                exShowroomPrice = "",
                isCarDetailsSheetOpen = false,
                sheetStep = CarDetailsStep.MAKE_MODEL,
                draftBrandModel = null,
                draftFuel = null,
                draftVariant = null,
                sheetSearchQuery = "",
                policyType = com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.COMPREHENSIVE,
                customerName = if (keepCustomerName) current.customerName else "",
                customerNameError = null,
                carDetailsError = null,
                policyExpiryDateError = null,
                previousInsurerError = null,
                tpInsurerError = null,
                selectedRto = null,
                rtoOptions = CarInsuranceData.rtoOptions,
                rtoSearchQuery = "",
                selectedRtoItem = null,
                rtoError = null,
                lockedRtoCode = null,
                ownershipType = OwnershipType.INDIVIDUAL,
                cpaCoverageOption = CpaCoverageOption.ZEXTRA_SWITCH,
                isZextraBundleEnabled = true,
                cpaNoticeText = MotorQuoteMessages.CPA_NOTICE_ZEXTRA,
                draftQuoteFilter = QuoteFilterState(),
                appliedQuoteFilter = QuoteFilterState(),
                selectedModel = null,
                selectedVariant = null,
                selectedFuel = null,
                selectedInsurer = null,
                selectedTpInsurer = null,
                policyExpiryDate = "",
                // Full lists for every mode; New Car narrows them with NewCarDateRules below
                manufacturingMonths = CarInsuranceData.months,
                manufacturingYears = CarInsuranceData.years,
                hasClaim = false,
                selectedNcb = DropdownOption("0", "0%"),
                consentGiven = true,
                vehicleLookupState = VehicleLookupState.Idle,
                // New search = new customer
                crnNumber = "",
                requestCrn = 0,
                isVariantRestart = false,
                requestSearchReference = "",
                isEditingFromResults = false,
                externalKitValue = "",
                externalKitError = null
            )
            when (entryMode) {
                CarEntryMode.WITH_CAR_NUMBER -> base.copy(
                    headerTitle = "Continue with Car Number",
                    policyTypeOptions = CarInsuranceData.existingCarPolicyTypes,
                    selectedPolicyType = "Comprehensive",
                    registrationDate = "",
                    manufacturingMonth = "",
                    manufacturingYear = "",
                    manufacturingDate = "",
                    hasExistingPolicy = false
                )
                CarEntryMode.WITHOUT_CAR_NUMBER -> base.copy(
                    headerTitle = "Continue without car number",
                    registrationNumber = "",
                    policyTypeOptions = CarInsuranceData.existingCarPolicyTypes,
                    selectedPolicyType = "Comprehensive",
                    registrationDate = "",
                    // The agent picks these: nothing is assumed about the car
                    manufacturingMonth = "",
                    manufacturingYear = "",
                    manufacturingDate = "",
                    hasExistingPolicy = false
                )
                CarEntryMode.NEW_CAR -> {
                    val today = java.time.LocalDate.now()
                    val regFormatted = NewCarDateRules.formatFormDate(today)
                    val mfgMonth = today.format(java.time.format.DateTimeFormatter.ofPattern("MMM", java.util.Locale.ENGLISH))
                    val mfgYear = today.year.toString()
                    base.copy(
                        headerTitle = "New Car",
                        registrationNumber = "",
                        policyTypeOptions = listOf("TP (3 Yr)", "OD (1 Yr) + TP (3 Yr)"),
                        selectedPolicyType = "OD (1 Yr) + TP (3 Yr)",
                        registrationDate = regFormatted,
                        manufacturingMonth = mfgMonth,
                        manufacturingYear = mfgYear,
                        manufacturingDate = "01/$mfgMonth/$mfgYear",
                        hasExistingPolicy = false
                    ).withNewCarDateRules()
                }
            }
        }
    }

    // =====================================================================
    // Registration lookup (vehicle_info_user + model_list) & live catalogue
    // =====================================================================

    /**
     * Runs the vahan lookup and the model-list fetch concurrently while the quote loader is
     * shown. Success fills the form; failure keeps the loader in its error state so the user
     * can retry or continue manually — invalid data is never shown as a success.
     */
    private fun startVehicleLookup(carNumber: String) {
        cancelVehicleLookupJob()
        _uiState.update {
            it.copy(
                vehicleLookupState = VehicleLookupState.Loading,
                modelListState = if (it.modelListState is ModelListState.Success) it.modelListState else ModelListState.Loading
            )
        }

        vehicleLookupJob = viewModelScope.launch {
            val (infoResult, catalogueResult, insurersResult, rtoResult) = coroutineScope {
                val info = async { repository.getVehicleInfo(carNumber) }
                val catalogue = async { fetchMakeModelCatalogue() }
                val insurers = async { repository.getPreviousInsurers() }
                val rtos = async { repository.getRtoList() }
                LookupResults(info.await(), catalogue.await(), insurers.await(), rtos.await())
            }

            // Insurer master list is optional for the lookup: a failure never fails it
            applyInsurersResult(insurersResult)
            applyRtoListResult(rtoResult)

            val vahanMake = (infoResult as? Resource.Success)?.data?.makeName
            applyMakeModelCatalogue(catalogueResult, priorityMake = vahanMake)

            when (infoResult) {
                is Resource.Success -> {
                    val vehicle = infoResult.data
                    vehicleInfo = vehicle
                    _uiState.update { current ->
                        val mapped = vehicle.toNewCarUiState(current).copy(vehicleLookupState = VehicleLookupState.Idle)
                        applyRtoResolutionIfReady(mapped, vehicle, current.rtoList)
                    }
                    // Warm the fuel/variant cache so the sheet opens on the right variant
                    loadFuelVariants(vehicle.modelId, vehicle.makeName)
                    if (!vehicle.hasAllLockedFields) {
                        sendFormEvent(
                            NewCarUiEvent.ShowSnackbar(
                                "Some vehicle details weren't found. Please review and complete the form."
                            )
                        )
                    }
                }

                is Resource.Error -> {
                    _uiState.update { it.copy(vehicleLookupState = VehicleLookupState.Error(infoResult.appError)) }
                }
            }
        }
    }

    private fun retryVehicleLookup() {
        val carNumber = _uiState.value.registrationNumber.ifBlank { initializedCarNumber.orEmpty() }
        if (carNumber.isBlank()) {
            continueWithoutVehicleInfo()
            return
        }
        applyEntryMode(CarEntryMode.WITH_CAR_NUMBER, carNumber)
        startVehicleLookup(carNumber)
    }

    /** Vehicle not found / lookup failed: fall back to the manual WITHOUT_CAR_NUMBER form. */
    private fun continueWithoutVehicleInfo() {
        applyEntryMode(CarEntryMode.WITHOUT_CAR_NUMBER, carNumber = null)
        loadModelList()
        loadInsurers()
        loadRtoList()
    }

    private fun cancelVehicleLookup() {
        cancelVehicleLookupJob()
        quoteJob?.cancel()
        quoteJob = null
        cancelPremiumPolling()
        initializedMode = null
        initializedCarNumber = null
        _uiState.update {
            it.copy(
                vehicleLookupState = VehicleLookupState.Idle,
                quoteState = QuoteFetchState.Idle,
                errorMessage = null
            )
        }
        sendFormEvent(NewCarUiEvent.NavigateBack)
    }

    private fun cancelVehicleLookupJob() {
        vehicleLookupJob?.cancel()
        vehicleLookupJob = null
    }

    /**
     * Loads step 1 of the sheet: preferred Make/Models (get_preferred) + the full model_list,
     * concurrently. Both are cached in the repository, so reopening the sheet is free; a
     * failed load can be retried.
     */
    private fun loadModelList() {
        if (modelListJob?.isActive == true || vehicleLookupJob?.isActive == true) return
        val state = _uiState.value
        if (state.modelListState is ModelListState.Success && state.brandModels.isNotEmpty()) {
            // Re-order for the current Make (e.g. after a vahan lookup or a new selection)
            publishBrandModels(priorityMake = state.make)
            return
        }

        _uiState.update { it.copy(modelListState = ModelListState.Loading) }
        modelListJob = viewModelScope.launch {
            applyMakeModelCatalogue(fetchMakeModelCatalogue(), priorityMake = _uiState.value.make)
        }
    }

    private suspend fun fetchMakeModelCatalogue(): Pair<Resource<List<VehicleModel>>, Resource<List<VehicleModel>>> =
        coroutineScope {
            val models = async { repository.getModelList() }
            val preferred = async { repository.getPreferredMakeModels() }
            models.await() to preferred.await()
        }

    /** model_list is required; get_preferred is optional (its failure just hides the top list). */
    private fun applyMakeModelCatalogue(
        result: Pair<Resource<List<VehicleModel>>, Resource<List<VehicleModel>>>,
        priorityMake: String?
    ) {
        val (modelsResult, preferredResult) = result
        if (modelsResult is Resource.Success) catalogueModels = modelsResult.data
        if (preferredResult is Resource.Success) preferredModels = preferredResult.data

        if (catalogueModels.isEmpty() && preferredModels.isEmpty() && modelsResult is Resource.Error) {
            _uiState.update { it.copy(modelListState = ModelListState.Error(modelsResult.message)) }
            return
        }
        publishBrandModels(priorityMake)
    }

    private fun publishBrandModels(priorityMake: String?) {
        val ordered = orderBrandModels(preferredModels, catalogueModels, priorityMake)
        _uiState.update { it.copy(brandModels = ordered, modelListState = ModelListState.Success) }
    }

    /**
     * Step 2/3 data for one model (beta_GetFuelVariant). Skips the call when that model's
     * catalogue is already in state; the repository caches it across sheet openings.
     */
    private fun loadFuelVariants(modelId: String, makeName: String, force: Boolean = false) {
        if (modelId.isBlank() || makeName.isBlank()) return
        val state = _uiState.value
        val loadedForModel = state.fuelVariantCatalog?.modelId?.equals(modelId, ignoreCase = true) == true
        if (!force && loadedForModel && state.fuelVariantState is FuelVariantState.Success) return
        if (!force && fuelVariantJob?.isActive == true && state.fuelVariantState is FuelVariantState.Loading &&
            loadingFuelVariantModelId == modelId
        ) return

        fuelVariantJob?.cancel()
        loadingFuelVariantModelId = modelId
        _uiState.update { it.copy(fuelVariantState = FuelVariantState.Loading) }
        fuelVariantJob = viewModelScope.launch {
            when (val result = repository.getFuelVariants(modelId, makeName)) {
                is Resource.Success -> _uiState.update {
                    it.copy(fuelVariantCatalog = result.data, fuelVariantState = FuelVariantState.Success)
                }
                is Resource.Error -> _uiState.update {
                    it.copy(fuelVariantState = FuelVariantState.Error(result.message))
                }
            }
        }
    }

    private var loadingFuelVariantModelId: String? = null

    private var insurerJob: Job? = null

    /**
     * Previous/TP insurer master list (insurers/getPrevInsurer/1). Skipped when already
     * loaded or in flight; the repository caches it, so retries are cheap.
     */
    private fun loadInsurers() {
        if (insurerJob?.isActive == true || _uiState.value.insurerOptions.isNotEmpty()) return
        insurerJob = viewModelScope.launch {
            applyInsurersResult(repository.getPreviousInsurers())
        }
    }

    private fun applyInsurersResult(result: Resource<List<DropdownOption<String>>>) {
        if (result is Resource.Success && result.data.isNotEmpty()) {
            _uiState.update { it.copy(insurerOptions = result.data, tpInsurerOptions = result.data) }
        }
    }

    fun onAction(action: NewCarAction) {
        when (action) {
            is NewCarAction.UpdateEntryMode -> {
                initForMode(entryMode = action.mode)
            }

            is NewCarAction.OnRetryVehicleLookup -> retryVehicleLookup()

            is NewCarAction.OnCancelVehicleLookup -> cancelVehicleLookup()

            is NewCarAction.OnContinueWithoutVehicleInfo -> continueWithoutVehicleInfo()

            is NewCarAction.OnRetryModelList -> loadModelList()

            is NewCarAction.OnInsurerSheetOpened -> loadInsurers()

            // Results-screen variant sheet: always the committed model, never a form-sheet draft
            is NewCarAction.OnRetryQuoteVariants -> {
                val state = _uiState.value
                loadFuelVariants(modelId = state.modelId, makeName = state.make, force = true)
            }

            is NewCarAction.OnRetryFuelVariants -> {
                val state = _uiState.value
                val brandModel = state.draftBrandModel
                loadFuelVariants(
                    modelId = brandModel?.modelId ?: state.modelId,
                    makeName = brandModel?.makeName ?: state.make,
                    force = true
                )
            }

            is NewCarAction.UpdateManufacturingMonth -> {
                if (_uiState.value.isContinueWithCarNumber) return
                _uiState.update {
                    it.copy(
                        manufacturingMonth = action.month,
                        manufacturingDate = "01/${action.month}/${it.manufacturingYear}"
                    ).withNewCarDateRules()
                }
            }

            is NewCarAction.UpdateManufacturingYear -> {
                if (_uiState.value.isContinueWithCarNumber) return
                _uiState.update {
                    it.copy(
                        manufacturingYear = action.year,
                        manufacturingDate = "01/${it.manufacturingMonth}/${action.year}"
                    ).withNewCarDateRules()
                }
            }

            is NewCarAction.UpdateModel -> {
                val matched = CarInsuranceData.carModels.firstOrNull {
                    it.label.equals(action.model, ignoreCase = true) || it.value.equals(action.model, ignoreCase = true)
                } ?: DropdownOption(action.model, action.model)
                val variants = CarInsuranceData.variantsByModel[matched.value] ?: CarInsuranceData.defaultVariants
                _uiState.update {
                    val summary = "${matched.label} - ${variants.firstOrNull()?.label ?: ""} - ${it.selectedFuel?.label ?: ""}"
                    it.copy(
                        selectedModel = matched,
                        variantOptions = variants,
                        selectedVariant = variants.firstOrNull(),
                        carDetailsSummary = summary
                    )
                }
            }

            is NewCarAction.UpdateVariant -> {
                val matched = _uiState.value.variantOptions.firstOrNull {
                    it.label.equals(action.variant, ignoreCase = true) || it.value.equals(action.variant, ignoreCase = true)
                } ?: DropdownOption(action.variant, action.variant)
                _uiState.update {
                    val summary = "${it.selectedModel?.label ?: ""} - ${matched.label} - ${it.selectedFuel?.label ?: ""}"
                    it.copy(selectedVariant = matched, carDetailsSummary = summary)
                }
            }

            is NewCarAction.UpdateFuel -> {
                val matched = CarInsuranceData.fuelOptions.firstOrNull {
                    it.label.equals(action.fuel, ignoreCase = true) || it.value.equals(action.fuel, ignoreCase = true)
                } ?: DropdownOption(action.fuel, action.fuel)
                _uiState.update {
                    val summary = "${it.selectedModel?.label ?: ""} - ${it.selectedVariant?.label ?: ""} - ${matched.label}"
                    it.copy(selectedFuel = matched, carDetailsSummary = summary)
                }
            }

            is NewCarAction.OnCustomerNameChange -> {
                if (_uiState.value.isContinueWithCarNumber) return
                // Web parity (motor-adv2.js forceText + maxlength=100): letters and spaces only, max 100 chars
                val sanitized = action.name.filter { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' }.take(100)
                _uiState.update {
                    it.copy(
                        customerName = sanitized,
                        customerNameError = if (sanitized.isBlank()) "Customer name is required" else null
                    )
                }
            }

            is NewCarAction.OnRtoSelected -> {
                if (_uiState.value.isContinueWithCarNumber && _uiState.value.selectedRtoItem != null) return
                hasUserEditedRto = true
                _uiState.update {
                    it.copy(
                        selectedRto = action.option,
                        rtoSearchQuery = action.option.label,
                        rtoError = null
                    )
                }
            }

            is NewCarAction.OnRtoQueryChange -> {
                hasUserEditedRto = true
                _uiState.update {
                    it.copy(
                        rtoSearchQuery = action.query,
                        selectedRtoItem = null,
                        selectedRto = null,
                        rtoError = null
                    )
                }
            }

            is NewCarAction.OnRtoItemSelected -> {
                hasUserEditedRto = true
                val option = DropdownOption(
                    value = action.item.vehicleCityId.toString(),
                    label = action.item.displayText
                )
                _uiState.update {
                    it.copy(
                        selectedRtoItem = action.item,
                        selectedRto = option,
                        rtoSearchQuery = action.item.displayText,
                        rtoError = null
                    )
                }
            }

            is NewCarAction.OnRtoDropdownOpened -> {
                if (_uiState.value.rtoList.isEmpty()) {
                    loadRtoList()
                }
            }

            is NewCarAction.OnOwnershipSelected -> {
                val defaultCpa = if (action.type == OwnershipType.COMPANY) {
                    CpaCoverageOption.NO_CPA
                } else {
                    CpaCoverageOption.ZEXTRA_SWITCH
                }
                val zextraEnabled = (defaultCpa == CpaCoverageOption.ZEXTRA_SWITCH)
                val notice = MotorQuoteMessages.cpaNotice(defaultCpa)
                _uiState.update { current ->
                    val isCompany = action.type == OwnershipType.COMPANY
                    val sanitizedDraft = current.draftQuoteFilter.sanitizeForOwnership(isCompany)
                    val sanitizedApplied = current.appliedQuoteFilter.sanitizeForOwnership(isCompany)
                    current.copy(
                        ownershipType = action.type,
                        cpaCoverageOption = defaultCpa,
                        isZextraBundleEnabled = zextraEnabled,
                        cpaNoticeText = notice,
                        draftQuoteFilter = sanitizedDraft,
                        appliedQuoteFilter = sanitizedApplied
                    )
                }
            }

            is NewCarAction.OnPolicyTypeSelected -> {
                val resolved = com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.fromString(action.policyType)
                _uiState.update {
                    it.copy(
                        policyType = resolved,
                        selectedPolicyType = action.policyType
                    )
                }
            }

            is NewCarAction.SelectPolicyType -> {
                // A new car is only TP (3 Yr) or OD (1 Yr) + TP (3 Yr): no standalone OD
                if (_uiState.value.isNewCarQuote && action.policyType == com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.OD_ONLY) return
                val previousType = _uiState.value.policyType
                val quotesOnScreen = _uiState.value.hasQuotesOnScreen()
                _uiState.update {
                    it.copy(
                        policyType = action.policyType,
                        selectedPolicyType = action.policyType.displayName
                    )
                }
                if (quotesOnScreen && action.policyType != previousType) {
                    runPremiumQuoteBundle(QuoteBundleTrigger.FILTER_APPLY)
                }
            }

            is NewCarAction.OnExistingPolicyToggle -> {
                _uiState.update { current ->
                    if (!action.hasExisting) {
                        current.copy(
                            hasExistingPolicy = false,
                            policyExpiryDate = "",
                            selectedInsurer = null,
                            hasClaim = false,
                            selectedNcb = DropdownOption("0", "0%"),
                            policyExpiryDateError = null,
                            previousInsurerError = null
                        )
                    } else {
                        val lookup = vehicleInfo
                        val restoredExpiry = current.policyExpiryDate.ifBlank {
                            lookup?.policyExpiryDate.orEmpty()
                        }
                        val restoredInsurer = current.selectedInsurer ?: lookup?.toInsurerOption()
                        val expiredOver90 = isPolicyExpiredOver90Days(
                            VehicleDateFormatter.toApiDate(restoredExpiry),
                            java.time.LocalDate.now()
                        )
                        current.copy(
                            hasExistingPolicy = true,
                            policyExpiryDate = restoredExpiry,
                            selectedInsurer = restoredInsurer,
                            selectedNcb = if (expiredOver90) DropdownOption("0", "0%") else current.selectedNcb,
                            policyExpiryDateError = null,
                            previousInsurerError = null
                        )
                    }
                }
            }

            is NewCarAction.OnInsurerSelected -> {
                _uiState.update { it.copy(selectedInsurer = action.option, previousInsurerError = null) }
            }

            is NewCarAction.OnTpInsurerSelected -> {
                _uiState.update { it.copy(selectedTpInsurer = action.option, tpInsurerError = null) }
            }

            // Unified Car Details Selection Actions
            is NewCarAction.OpenCarDetailsSheet -> {
                // Car Details is read-only in the Edit flow (changing the car needs a new CRN)
                if (_uiState.value.isEditingFromResults) return
                loadModelList()
                val state = _uiState.value
                // Warm step 2/3 data for the current car; the sheet still starts at step 1
                if (state.model.isNotBlank()) loadFuelVariants(state.modelId, state.make)
                _uiState.update {
                    it.copy(
                        isCarDetailsSheetOpen = true,
                        sheetStep = CarDetailsStep.MAKE_MODEL,
                        sheetNavigationDirection = NavigationDirection.FORWARD,
                        draftBrandModel = null,
                        draftFuel = null,
                        draftVariant = null,
                        sheetSearchQuery = ""
                    )
                }
            }

            is NewCarAction.DismissCarDetailsSheet -> {
                _uiState.update {
                    it.copy(
                        isCarDetailsSheetOpen = false,
                        draftBrandModel = null,
                        draftFuel = null,
                        draftVariant = null,
                        sheetSearchQuery = ""
                    )
                }
            }

            is NewCarAction.OnSheetStepClick -> {
                val state = _uiState.value
                if (action.step == state.sheetStep) return
                if (action.step != CarDetailsStep.MAKE_MODEL) {
                    val brandModel = state.draftBrandModel
                    loadFuelVariants(brandModel?.modelId ?: state.modelId, brandModel?.makeName ?: state.make)
                }
                val canNavigate = when (action.step) {
                    CarDetailsStep.MAKE_MODEL -> true
                    // Strict Brand -> Fuel -> Variant: only choices made in this sheet session unlock steps
                    CarDetailsStep.FUEL -> state.draftBrandModel != null
                    CarDetailsStep.VARIANT -> state.draftBrandModel != null && !state.draftFuel.isNullOrBlank()
                }
                if (canNavigate) {
                    val direction = if (action.step.ordinal > state.sheetStep.ordinal) {
                        NavigationDirection.FORWARD
                    } else {
                        NavigationDirection.BACKWARD
                    }
                    _uiState.update {
                        it.copy(
                            sheetStep = action.step,
                            sheetNavigationDirection = direction,
                            sheetSearchQuery = ""
                        )
                    }
                }
            }

            is NewCarAction.OnSheetBackClick -> {
                val state = _uiState.value
                when (state.sheetStep) {
                    CarDetailsStep.VARIANT -> {
                        _uiState.update {
                            it.copy(
                                sheetStep = CarDetailsStep.FUEL,
                                sheetNavigationDirection = NavigationDirection.BACKWARD,
                                sheetSearchQuery = ""
                            )
                        }
                    }
                    CarDetailsStep.FUEL -> {
                        _uiState.update {
                            it.copy(
                                sheetStep = CarDetailsStep.MAKE_MODEL,
                                sheetNavigationDirection = NavigationDirection.BACKWARD,
                                sheetSearchQuery = ""
                            )
                        }
                    }
                    CarDetailsStep.MAKE_MODEL -> {
                        _uiState.update {
                            it.copy(
                                isCarDetailsSheetOpen = false,
                                draftBrandModel = null,
                                draftFuel = null,
                                draftVariant = null,
                                sheetSearchQuery = ""
                            )
                        }
                    }
                }
            }

            is NewCarAction.OnDraftBrandModelSelected -> {
                loadFuelVariants(action.item.modelId, action.item.makeName)
                _uiState.update {
                    it.copy(
                        draftBrandModel = action.item,
                        draftFuel = null,
                        draftVariant = null,
                        sheetStep = CarDetailsStep.FUEL,
                        sheetNavigationDirection = NavigationDirection.FORWARD,
                        sheetSearchQuery = ""
                    )
                }
            }

            is NewCarAction.OnDraftFuelSelected -> {
                _uiState.update {
                    it.copy(
                        draftFuel = action.fuel,
                        draftVariant = null,
                        sheetStep = CarDetailsStep.VARIANT,
                        sheetNavigationDirection = NavigationDirection.FORWARD,
                        sheetSearchQuery = ""
                    )
                }
            }

            is NewCarAction.OnDraftVariantSelected -> {
                val state = _uiState.value
                val lookedUp = vehicleInfo
                if (lookedUp != null && !state.isNewCarQuote &&
                    lookedUp.isOutsideVahanCcSlab(action.item.cubicCapacity)
                ) {
                    restoreLookedUpCar(lookedUp)
                    return
                }
                val brandModel = state.draftBrandModel ?: state.brandModels.firstOrNull {
                    it.makeId.equals(state.makeId, ignoreCase = true) && it.modelId.equals(state.modelId, ignoreCase = true)
                } ?: CarBrandModelItem(
                    makeId = state.makeId.ifBlank { state.make },
                    makeName = state.make,
                    modelId = state.modelId.ifBlank { state.model },
                    modelName = state.model
                )
                val chosenFuel = state.draftFuel ?: action.item.fuelType.ifBlank { state.fuel.ifBlank { "PETROL" } }
                val makeName = brandModel.makeName
                val makeId = brandModel.makeId
                val modelName = brandModel.modelName
                val modelId = action.item.modelId.ifBlank { brandModel.modelId }
                val variantName = action.item.variantName
                val variantId = action.item.variantId          // Vehicle_ID
                val fuelId = action.item.fuelId.ifBlank { chosenFuel }
                val cubicCapacity = action.item.cubicCapacity
                val summary = buildCarDetailsSummary(makeName, modelName, variantName, chosenFuel, cubicCapacity)

                _uiState.update {
                    it.copy(
                        make = makeName,
                        makeId = makeId,
                        model = modelName,
                        modelId = modelId,
                        fuel = chosenFuel,
                        fuelId = fuelId,
                        variant = variantName,
                        variantId = variantId,
                        cubicCapacity = cubicCapacity,
                        seatingCapacity = action.item.seatingCapacity,
                        exShowroomPrice = action.item.exShowroomPrice,
                        // A kit value belongs to the fuel it was typed for
                        externalKitValue = if (chosenFuel.equals(it.fuel, ignoreCase = true)) it.externalKitValue else "",
                        externalKitError = null,
                        selectedModel = DropdownOption(modelId, modelName),
                        selectedVariant = DropdownOption(variantId, action.item.displayLabel),
                        selectedFuel = DropdownOption(fuelId, chosenFuel),
                        carDetailsSummary = summary,
                        carDetailsError = null,
                        isCarDetailsSheetOpen = false,
                        sheetSearchQuery = "",
                        draftBrandModel = null,
                        draftFuel = null,
                        draftVariant = null
                    )
                }
            }

            is NewCarAction.OnExternalKitValueChange -> {
                _uiState.update {
                    it.copy(
                        externalKitValue = action.value.filter { c -> c.isDigit() }.take(5),
                        externalKitError = null
                    )
                }
            }

            is NewCarAction.OnSheetSearchQueryChange -> {
                _uiState.update { it.copy(sheetSearchQuery = action.query) }
            }

            is NewCarAction.OnModelSelected -> {
                val availableVariants = CarInsuranceData.variantsByModel[action.option.value]
                    ?: CarInsuranceData.defaultVariants
                _uiState.update {
                    val summary = "${action.option.label} - ${availableVariants.firstOrNull()?.label ?: ""} - ${it.selectedFuel?.label ?: ""}"
                    it.copy(
                        selectedModel = action.option,
                        variantOptions = availableVariants,
                        selectedVariant = availableVariants.firstOrNull(),
                        carDetailsSummary = summary
                    )
                }
            }

            is NewCarAction.OnVariantSelected -> {
                onQuoteVariantSelected(action.option)
            }

            is NewCarAction.OnFuelSelected -> {
                _uiState.update {
                    val summary = "${it.selectedModel?.label ?: ""} - ${it.selectedVariant?.label ?: ""} - ${action.option.label}"
                    it.copy(selectedFuel = action.option, carDetailsSummary = summary)
                }
            }

            is NewCarAction.OnOpenDatePicker -> {
                if (action.type == DatePickerType.REGISTRATION && _uiState.value.isContinueWithCarNumber) return
                _uiState.update { it.copy(activeDatePicker = action.type) }
            }

            is NewCarAction.OnDateSelected -> {
                val activeType = _uiState.value.activeDatePicker
                _uiState.update { state ->
                    when (activeType) {
                        DatePickerType.REGISTRATION -> {
                            if (state.isContinueWithCarNumber) {
                                state.copy(activeDatePicker = null)
                            } else if (state.isNewCarQuote) {
                                // New car: keep the form format and fit the manufacturing date to it
                                val picked = NewCarDateRules.parseFormDate(action.dateString)
                                state.copy(
                                    registrationDate = picked?.let(NewCarDateRules::formatFormDate) ?: action.dateString,
                                    activeDatePicker = null
                                ).withNewCarDateRules()
                            } else {
                                // Manual Renew (motor-adv2.js selectRegDate): format date and sync mfg month/year
                                val picked = NewCarDateRules.parseFormDate(action.dateString)
                                if (picked != null) {
                                    val mfgMonth = picked.format(
                                        java.time.format.DateTimeFormatter.ofPattern("MMM", java.util.Locale.ENGLISH)
                                    )
                                    val mfgYear = picked.year.toString()
                                    state.copy(
                                        registrationDate = NewCarDateRules.formatFormDate(picked),
                                        manufacturingMonth = mfgMonth,
                                        manufacturingYear = mfgYear,
                                        manufacturingDate = "01/$mfgMonth/$mfgYear",
                                        activeDatePicker = null
                                    )
                                } else {
                                    state.copy(
                                        registrationDate = action.dateString,
                                        activeDatePicker = null
                                    )
                                }
                            }
                        }
                        DatePickerType.MANUFACTURING -> state.copy(
                            manufacturingDate = action.dateString,
                            activeDatePicker = null
                        )
                        DatePickerType.POLICY_EXPIRY -> {
                            val expiredOver90 = isPolicyExpiredOver90Days(
                                VehicleDateFormatter.toApiDate(action.dateString),
                                java.time.LocalDate.now()
                            )
                            state.copy(
                                policyExpiryDate = action.dateString,
                                policyExpiryDateError = null,
                                selectedNcb = if (expiredOver90) DropdownOption("0", "0%") else state.selectedNcb,
                                activeDatePicker = null
                            )
                        }
                        null -> state.copy(activeDatePicker = null)
                    }
                }
            }

            is NewCarAction.OnDismissDatePicker -> {
                _uiState.update { it.copy(activeDatePicker = null) }
            }

            is NewCarAction.OnClaimToggle -> {
                _uiState.update { it.copy(hasClaim = action.hasClaim) }
            }

            is NewCarAction.OnNcbSelected -> {
                _uiState.update { it.copy(selectedNcb = action.option) }
            }

            is NewCarAction.OnConsentChange -> {
                _uiState.update { it.copy(consentGiven = action.isConsentGiven) }
            }

            is NewCarAction.OnNoticeForConsentClick -> {
                sendFormEvent(
                    NewCarUiEvent.OpenWebView(
                        url = LegalUrls.NOTICE_FOR_CONSENT,
                        title = LegalUrls.NOTICE_FOR_CONSENT_TITLE
                    )
                )
            }

            is NewCarAction.OnBackClick -> {
                sendFormEvent(NewCarUiEvent.NavigateBack)
            }

            is NewCarAction.OnGetQuotesClick -> {
                handleGetQuotes(isRetry = false)
            }

            is NewCarAction.OnRetryGetQuotes -> {
                handleGetQuotes(isRetry = true)
            }

            is NewCarAction.OnRetryQuoteRefresh -> {
                if (blockIfOffline()) return
                retryQuoteRefresh()
            }

            is NewCarAction.OnRetryQuotePolling -> {
                if (blockIfOffline()) return
                resumePremiumPolling()
            }

            is NewCarAction.OnPullToRefreshQuotes -> {
                val state = _uiState.value
                if (!state.isQuoteRefreshFailed && !state.isQuotePollingStopped) return
                if (blockIfOffline()) return
                if (state.isQuoteRefreshFailed) retryQuoteRefresh() else resumePremiumPolling()
            }

            is NewCarAction.OnCancelQuoteLoading -> {
                cancelQuoteLoading()
            }

            is NewCarAction.OnConfirmQuotePopup -> onConfirmQuotePopup()

            is NewCarAction.OnDismissQuotePopup -> dismissQuotePopup()

            is NewCarAction.OnLeaveQuoteResults -> {
                preEditUiStateSnapshot = null
                dismissQuotePopup()
                // An in-place re-quote may still be waiting on premium_initiate
                if (isRefreshingQuotesInPlace) {
                    quoteJob?.cancel()
                    quoteJob = null
                    isRefreshingQuotesInPlace = false
                    // Never leave Loading behind: it would block the next Get Quotes
                    _uiState.update {
                        if (it.quoteState is QuoteFetchState.Loading) it.copy(quoteState = QuoteFetchState.Idle) else it
                    }
                }
                cancelPremiumPolling()
            }

            is NewCarAction.OnQuoteNavigationHandled -> {
                preEditUiStateSnapshot = null
                _uiState.update {
                    if (it.quoteState is QuoteFetchState.Success) {
                        it.copy(quoteState = QuoteFetchState.Idle)
                    } else {
                        it
                    }
                }
            }

            // ==========================================
            // Motor Quote Results Action Handling
            // ==========================================
            is NewCarAction.ToggleZextraBundle -> {
                _uiState.update { it.copy(isZextraBundleEnabled = !it.isZextraBundleEnabled) }
            }

            is NewCarAction.ToggleAddOnsExpanded -> {
                holdRecommendedIfUsed(action.quoteId)
                _uiState.update { current ->
                    val updated = current.expandedAddOnQuoteIds.toMutableSet()
                    if (updated.contains(action.quoteId)) {
                        updated.remove(action.quoteId)
                    } else {
                        updated.add(action.quoteId)
                    }
                    current.copy(expandedAddOnQuoteIds = updated)
                }
            }

            is NewCarAction.ToggleAddOnSelected -> {
                holdRecommendedIfUsed(action.quoteId)
                _uiState.update { current ->
                    val updatedQuotes = current.quotes.map { quote ->
                        if (quote.id == action.quoteId) {
                            val updatedAddOns = quote.addOns.map { addOn ->
                                if (addOn.id == action.addOnId) {
                                    addOn.copy(isSelected = !addOn.isSelected)
                                } else {
                                    addOn
                                }
                            }
                            quote.copy(addOns = updatedAddOns)
                        } else {
                            quote
                        }
                    }
                    current.copy(quotes = updatedQuotes)
                }
            }

            is NewCarAction.ToggleCompareQuote -> {
                holdRecommendedIfUsed(action.quoteId)
                _uiState.update { current ->
                    val updated = current.selectedQuotesForComparison.toMutableSet()
                    if (updated.contains(action.quoteId)) {
                        updated.remove(action.quoteId)
                    } else {
                        if (updated.size >= 3) {
                            sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.COMPARE_LIMIT))
                            return@update current
                        }
                        updated.add(action.quoteId)
                    }
                    current.copy(selectedQuotesForComparison = updated)
                }
            }

            is NewCarAction.OnCompareQuotesClick -> {
                if (_uiState.value.selectedQuotesForComparison.isNotEmpty()) {
                    sendFormEvent(NewCarUiEvent.NavigateToCompareQuotes)
                }
            }

            is NewCarAction.ClearCompareSelection -> {
                _uiState.update { current ->
                    if (current.selectedQuotesForComparison.isEmpty()) current
                    else current.copy(selectedQuotesForComparison = emptySet())
                }
            }

            is NewCarAction.OnSortOptionSelected -> {
                _uiState.update {
                    it.copy(
                        selectedSortOption = action.option,
                        showSortSheet = false,
                        scrollToTopTrigger = it.scrollToTopTrigger + 1,
                        scrollToTopImmediate = false
                    )
                }
            }

            is NewCarAction.OnShowSortSheet -> {
                _uiState.update { it.copy(showSortSheet = action.show) }
            }

            is NewCarAction.OnShowFilterSheet -> {
                _uiState.update { it.copy(showFilterSheet = action.show) }
            }

            is NewCarAction.OnShowFeedbackDialog -> {
                _uiState.update { it.copy(showFeedbackDialog = action.show) }
            }

            is NewCarAction.OnFeedbackRatingChange -> {
                _uiState.update { it.copy(feedbackRating = action.rating) }
            }

            is NewCarAction.OnFeedbackTextChange -> {
                _uiState.update { it.copy(feedbackText = action.text) }
            }

            is NewCarAction.OnSubmitFeedback -> {
                submitFeedback()
            }

            is NewCarAction.OnCpaEditClick -> {
                sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.CPA_SETTINGS_OPENED))
            }

            is NewCarAction.OnBuyNowClick -> {
                holdRecommendedIfUsed(action.quote.id)
                // Buy Now opens the insurer's page: it can't load offline
                if (blockIfOffline()) return
                _uiState.update { it.copy(buyNowConfirmQuote = action.quote) }
            }

            is NewCarAction.OnDismissBuyNowSheet -> {
                _uiState.update { it.copy(buyNowConfirmQuote = null) }
            }

            is NewCarAction.OnConfirmBuyNow -> {
                holdRecommendedIfUsed(action.quote.id)
                if (blockIfOffline()) return
                _uiState.update { it.copy(buyNowConfirmQuote = null) }
                // Only this insurer's own link: another plan's or a general page would sell the wrong policy
                val targetUrl = action.quote.buyNowUrl?.takeIf { it.isNotBlank() }
                sendFormEvent(
                    if (targetUrl != null) {
                        NewCarUiEvent.OpenUrl(targetUrl)
                    } else {
                        NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.BUY_LINK_MISSING)
                    }
                )
            }

            is NewCarAction.OnShareQuoteClick -> {
                holdRecommendedIfUsed(action.quote.id)
                val state = _uiState.value
                if (!state.isSharingComparePdf && state.sharingQuoteId == null) {
                    sendFormEvent(NewCarUiEvent.RequestShareSingleQuotePdf(action.quote))
                }
            }

            is NewCarAction.OnSharePolicyDetailClick -> {
                val state = _uiState.value
                if (!state.isSharingComparePdf && state.sharingQuoteId == null) {
                    sendFormEvent(NewCarUiEvent.RequestSharePolicyDetailPdf(action.quote))
                }
            }

            is NewCarAction.OnShareAllQuotesClick -> {
                val state = _uiState.value
                val selectedQuotes = state.quotes.filter { it.id in state.selectedQuotesForComparison }
                if (selectedQuotes.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            validationAlert = QuoteValidationAlert(
                                title = "Compare Plans",
                                message = "Select atleast 1 Insurer"
                            )
                        )
                    }
                } else if (!state.isSharingComparePdf) {
                    sendFormEvent(NewCarUiEvent.RequestShareComparePdf)
                }
            }

            is NewCarAction.OnPolicyDetailsClick -> {
                holdRecommendedIfUsed(action.quote.id)
                _uiState.update { it.copy(selectedPolicyDetailQuote = action.quote) }
                sendFormEvent(NewCarUiEvent.NavigateToPolicyDetail)
            }

            is NewCarAction.OnEditVehicleClick -> {
                // Same customer: snapshot state so Back/Cancel returns cleanly to results,
                // keep the CRN, and lock Car Details on the form.
                preEditUiStateSnapshot = _uiState.value
                _uiState.update { it.copy(isEditingFromResults = true) }
                sendFormEvent(NewCarUiEvent.NavigateToEditForm)
            }

            is NewCarAction.OnCancelEditFromResults -> {
                val snapshot = preEditUiStateSnapshot
                preEditUiStateSnapshot = null
                if (snapshot != null) {
                    _uiState.update { current ->
                        val quotesStillLive = current.quotes.isNotEmpty() || current.premiumInitiate != null
                        if (quotesStillLive) {
                            snapshot.copy(
                                // Polling may have priced them for an edit (e.g. TP-only) now discarded
                                quotes = current.premiumQuoteList?.quotes
                                    ?.takeIf { current.quotes.isNotEmpty() }
                                    ?.let { snapshot.priceQuotes(it) }
                                    ?: current.quotes,
                                quoteValidUpto = current.quoteValidUpto,
                                premiumInitiate = current.premiumInitiate,
                                premiumProgress = current.premiumProgress,
                                premiumQuoteList = current.premiumQuoteList,
                                premiumPollStatus = current.premiumPollStatus,
                                crnNumber = current.crnNumber,
                                requestCrn = current.requestCrn,
                                isVariantRestart = current.isVariantRestart,
                                requestSearchReference = current.requestSearchReference
                            )
                        } else {
                            snapshot
                        }
                    }
                }
            }

            is NewCarAction.OpenFilterScreen -> {
                _uiState.update {
                    it.copy(
                        selectedFilterCategory = it.coerceFilterCategory(action.category),
                        draftQuoteFilter = it.appliedQuoteFilter
                    )
                }
            }

            is NewCarAction.OnSelectFilterCategory -> {
                _uiState.update { it.copy(selectedFilterCategory = it.coerceFilterCategory(action.category)) }
            }

            is NewCarAction.OnUpdateDraftIdv -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            selectedIdv = action.idv,
                            isIdvExplicitlyChanged = (action.idv != it.draftQuoteFilter.defaultIdv)
                        )
                    )
                }
            }

            is NewCarAction.OnToggleDraftAddOn -> {
                _uiState.update { current ->
                    val updated = current.draftQuoteFilter.selectedAddOnIds.toMutableSet()
                    val adding = !updated.contains(action.addOnId)
                    if (adding) {
                        updated.add(action.addOnId)
                    } else {
                        updated.remove(action.addOnId)
                    }
                    val updatedClaimLimit = if (action.addOnId == MotorQuoteFilterData.ZERO_DEP_ADDON_ID && adding) {
                        ZeroDepClaimLimit.ONE_CLAIM
                    } else {
                        current.draftQuoteFilter.selectedZeroDepClaimLimit
                    }
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(
                            selectedAddOnIds = updated,
                            selectedZeroDepClaimLimit = updatedClaimLimit
                        )
                    )
                }
            }

            is NewCarAction.OnToggleSelectAllAddOns -> {
                _uiState.update { current ->
                    val allIds = MotorQuoteFilterData.addOnItems.map { it.id }.toSet()
                    val newSelection = if (action.selectAll) allIds else emptySet()
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(
                            selectedAddOnIds = newSelection,
                            selectedZeroDepClaimLimit = if (action.selectAll) ZeroDepClaimLimit.ONE_CLAIM else current.draftQuoteFilter.selectedZeroDepClaimLimit
                        )
                    )
                }
            }

            is NewCarAction.OnSelectZeroDepClaimLimit -> {
                _uiState.update { current ->
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(
                            selectedZeroDepClaimLimit = action.claimLimit
                        )
                    )
                }
            }

            is NewCarAction.OnResetDraftFilters -> {
                _uiState.update { current ->
                    // TP-only shows Additional Cover alone, so Reset leaves the hidden categories alone
                    if (current.isTpOnlyFilter) {
                        return@update current.copy(
                            draftQuoteFilter = current.draftQuoteFilter.resetAdditionalCover(isCompany = current.isCompany)
                        )
                    }
                    current.copy(
                        draftQuoteFilter = QuoteFilterState(
                            selectedIdv = current.draftQuoteFilter.defaultIdv,
                            defaultIdv = current.draftQuoteFilter.defaultIdv,
                            minIdv = current.draftQuoteFilter.minIdv,
                            maxIdv = current.draftQuoteFilter.maxIdv,
                            isIdvExplicitlyChanged = false,
                            selectedAddOnIds = emptySet(),
                            selectedLiabilityCoverIds = emptySet(),
                            selectedUnNamedPassengerCover = "No",
                            electricalAccessoriesAmount = "0",
                            nonElectricalAccessoriesAmount = "0",
                            antiTheftDevice = false,
                            isAaiMember = false,
                            garageBenefit = false,
                            payAsYouDrive = false,
                            odometerReading = "",
                            insuredNoOfKms = "Upto 5000",
                            voluntaryExcess = "No"
                        )
                    )
                }
            }

            is NewCarAction.OnToggleDraftAddOnExpanded -> {
                _uiState.update { current ->
                    val updated = current.draftQuoteFilter.expandedAddOnIds.toMutableSet()
                    if (updated.contains(action.addOnId)) {
                        updated.remove(action.addOnId)
                    } else {
                        updated.add(action.addOnId)
                    }
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(expandedAddOnIds = updated)
                    )
                }
            }

            is NewCarAction.OnToggleDraftLiabilityCover -> {
                _uiState.update { current ->
                    if (action.coverId == MotorQuoteFilterData.hiddenCoverId(current.isCompany)) {
                        return@update current
                    }
                    val updated = current.draftQuoteFilter.selectedLiabilityCoverIds.toMutableSet()
                    if (updated.contains(action.coverId)) {
                        updated.remove(action.coverId)
                    } else {
                        updated.add(action.coverId)
                    }
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(selectedLiabilityCoverIds = updated)
                    )
                }
            }

            is NewCarAction.OnUpdateDraftLiabilityRange -> {
                _uiState.update { current ->
                    val updated = current.draftQuoteFilter.liabilityCoverRanges.toMutableMap()
                    updated[action.coverId] = action.range
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(liabilityCoverRanges = updated)
                    )
                }
            }

            is NewCarAction.OnSelectDraftUnNamedPassengerCover -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            selectedUnNamedPassengerCover = action.amount
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftElectricalAccessories -> {
                _uiState.update { current ->
                    val cleaned = action.amount.filter { it.isDigit() }.take(6)
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(
                            electricalAccessoriesAmount = cleaned
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftNonElectricalAccessories -> {
                _uiState.update { current ->
                    val cleaned = action.amount.filter { it.isDigit() }.take(6)
                    current.copy(
                        draftQuoteFilter = current.draftQuoteFilter.copy(
                            nonElectricalAccessoriesAmount = cleaned
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftAntiTheft -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            antiTheftDevice = action.enabled
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftAaiMember -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            isAaiMember = action.enabled
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftGarageBenefit -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            garageBenefit = action.enabled
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftPayAsYouDrive -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            payAsYouDrive = action.enabled,
                            odometerReading = if (action.enabled) it.draftQuoteFilter.odometerReading else "",
                            insuredNoOfKms = if (action.enabled) it.draftQuoteFilter.insuredNoOfKms else "Upto 5000"
                        )
                    )
                }
            }

            is NewCarAction.OnUpdateDraftOdometerReading -> {
                val cleaned = action.reading.filter { it.isDigit() }.take(7)
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            odometerReading = cleaned
                        )
                    )
                }
            }

            is NewCarAction.OnSelectDraftInsuredKms -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            insuredNoOfKms = action.kms
                        )
                    )
                }
            }

            is NewCarAction.OnSelectDraftVoluntaryExcess -> {
                _uiState.update {
                    it.copy(
                        draftQuoteFilter = it.draftQuoteFilter.copy(
                            voluntaryExcess = action.amount
                        )
                    )
                }
            }

            is NewCarAction.DiscardDraftFilter -> {
                _uiState.update { it.copy(draftQuoteFilter = it.appliedQuoteFilter) }
            }

            is NewCarAction.ApplyFilter -> {
                val idvBeforeApply = _uiState.value.appliedQuoteFilter.selectedIdv
                val idvChangedBeforeApply = _uiState.value.appliedQuoteFilter.isIdvExplicitlyChanged
                val addonsBeforeApply = _uiState.value.appliedQuoteFilter.selectedAddOnIds
                val claimLimitBeforeApply = _uiState.value.appliedQuoteFilter.selectedZeroDepClaimLimit
                val liabilityBeforeApply = _uiState.value.appliedQuoteFilter.selectedLiabilityCoverIds
                val unNamedBeforeApply = _uiState.value.appliedQuoteFilter.selectedUnNamedPassengerCover
                val electricalBeforeApply = _uiState.value.appliedQuoteFilter.electricalAccessoriesAmount
                val nonElectricalBeforeApply = _uiState.value.appliedQuoteFilter.nonElectricalAccessoriesAmount
                val antiTheftBeforeApply = _uiState.value.appliedQuoteFilter.antiTheftDevice
                val aaiMemberBeforeApply = _uiState.value.appliedQuoteFilter.isAaiMember
                val garageBeforeApply = _uiState.value.appliedQuoteFilter.garageBenefit
                val paydBeforeApply = _uiState.value.appliedQuoteFilter.payAsYouDrive
                val odometerBeforeApply = _uiState.value.appliedQuoteFilter.odometerReading
                val kmsBeforeApply = _uiState.value.appliedQuoteFilter.insuredNoOfKms
                val excessBeforeApply = _uiState.value.appliedQuoteFilter.voluntaryExcess
                _uiState.update { current ->
                    val clampedIdv = current.draftQuoteFilter.selectedIdv.coerceIn(
                        current.draftQuoteFilter.minIdv,
                        current.draftQuoteFilter.maxIdv
                    )
                    // Company has no CPA; OD Only hides Owner Driver PA, so it never drives the toggle
                    val liabilityCovers = if (current.isCompany || current.isOdOnlyFilter) {
                        current.draftQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                    } else {
                        current.draftQuoteFilter.selectedLiabilityCoverIds
                    }
                    val finalDraft = current.draftQuoteFilter.copy(
                        selectedIdv = clampedIdv,
                        selectedLiabilityCoverIds = liabilityCovers
                    )
                    // Two-way CPA <-> owner_driver_pa sync (Individual only)
                    val wasOwnerDriverPaChecked =
                        current.appliedQuoteFilter.selectedLiabilityCoverIds.contains("owner_driver_pa")
                    val isOwnerDriverPaChecked = liabilityCovers.contains("owner_driver_pa")
                    val ownerDriverCpa = if (!current.isCompany && !current.isOdOnlyFilter) {
                        when {
                            isOwnerDriverPaChecked -> CpaCoverageOption.INSURER_CPA
                            wasOwnerDriverPaChecked && !isOwnerDriverPaChecked -> CpaCoverageOption.NO_CPA
                            else -> current.cpaCoverageOption
                        }
                    } else {
                        current.cpaCoverageOption
                    }
                    // RoadSide Assistance is part of the Zextra bundle: applying it (OD Only or
                    // Comprehensive) turns Zextra off and moves the toggle to No CPA, without a popup.
                    // The add-ons stay as the agent picked them, RSA included.
                    val resolvedCpa = if (
                        ownerDriverCpa == CpaCoverageOption.ZEXTRA_SWITCH &&
                        !current.isCompany && !current.isTpOnlyFilter &&
                        finalDraft.selectedAddOnIds.contains(MotorQuoteFilterData.ROAD_ASSIST_ADDON_ID)
                    ) {
                        CpaCoverageOption.NO_CPA
                    } else {
                        ownerDriverCpa
                    }
                    val resolvedZextra = resolvedCpa == CpaCoverageOption.ZEXTRA_SWITCH
                    val resolvedNotice = MotorQuoteMessages.cpaNotice(resolvedCpa)
                    val updatedExpandedAddOnIds = if (
                        finalDraft.selectedAddOnIds != current.appliedQuoteFilter.selectedAddOnIds &&
                        finalDraft.selectedAddOnIds.isNotEmpty()
                    ) {
                        current.quotes.mapTo(mutableSetOf()) { it.id }
                    } else {
                        current.expandedAddOnQuoteIds
                    }
                    current.copy(
                        draftQuoteFilter = finalDraft,
                        appliedQuoteFilter = finalDraft,
                        cpaCoverageOption = resolvedCpa,
                        isZextraBundleEnabled = resolvedZextra,
                        cpaNoticeText = resolvedNotice,
                        expandedAddOnQuoteIds = updatedExpandedAddOnIds,
                        scrollToTopTrigger = current.scrollToTopTrigger + 1,
                        scrollToTopImmediate = true
                    )
                }
                val newState = _uiState.value
                val addonsNow = newState.appliedQuoteFilter.selectedAddOnIds
                val claimLimitNow = newState.appliedQuoteFilter.selectedZeroDepClaimLimit
                val addonsChanged = addonsNow != addonsBeforeApply ||
                    (addonsNow.contains(MotorQuoteFilterData.ZERO_DEP_ADDON_ID) && claimLimitNow != claimLimitBeforeApply)
                val idvNowChanged = newState.appliedQuoteFilter.isIdvExplicitlyChanged
                val idvNowValue = newState.appliedQuoteFilter.selectedIdv
                val idvChanged = idvNowChanged != idvChangedBeforeApply || (idvNowChanged && idvNowValue != idvBeforeApply)
                val additionalCoverChanged =
                    newState.appliedQuoteFilter.selectedLiabilityCoverIds != liabilityBeforeApply ||
                    newState.appliedQuoteFilter.selectedUnNamedPassengerCover != unNamedBeforeApply ||
                    newState.appliedQuoteFilter.electricalAccessoriesAmount != electricalBeforeApply ||
                    newState.appliedQuoteFilter.nonElectricalAccessoriesAmount != nonElectricalBeforeApply
                val discountsChanged =
                    newState.appliedQuoteFilter.antiTheftDevice != antiTheftBeforeApply ||
                    newState.appliedQuoteFilter.isAaiMember != aaiMemberBeforeApply ||
                    newState.appliedQuoteFilter.garageBenefit != garageBeforeApply ||
                    newState.appliedQuoteFilter.payAsYouDrive != paydBeforeApply ||
                    newState.appliedQuoteFilter.odometerReading != odometerBeforeApply ||
                    newState.appliedQuoteFilter.insuredNoOfKms != kmsBeforeApply ||
                    newState.appliedQuoteFilter.voluntaryExcess != excessBeforeApply

                if (addonsChanged) {
                    saveAddonsAndRequote(addonsNow, immediateScrollToTop = true)
                } else if (idvChanged) {
                    runPremiumQuoteBundle(QuoteBundleTrigger.IDV_CHANGE, immediateScrollToTop = true)
                } else if (additionalCoverChanged || discountsChanged) {
                    runPremiumQuoteBundle(QuoteBundleTrigger.ADDITIONAL_COVER_CHANGE, immediateScrollToTop = true)
                } else if (newState.hasQuotesOnScreen()) {
                    // Always re-quote on ApplyFilter even when Add-ons, IDV, and Additional Covers did not change
                    runPremiumQuoteBundle(QuoteBundleTrigger.FILTER_APPLY, immediateScrollToTop = true)
                }
            }

            is NewCarAction.OnSelectCpaCoverageOption -> handleSelectCpaCoverageOption(action.option)

            is NewCarAction.OnShowRemoveZextraSheet -> {
                _uiState.update { it.copy(showRemoveZextraSheet = action.show) }
            }

            is NewCarAction.OnConfirmRemoveZextraBundle -> {
                val current = _uiState.value.cpaCoverageOption
                _uiState.update { it.copy(showRemoveZextraSheet = false) }
                // The bottom sheet displays the full No-CPA declaration inline before Confirm,
                // so confirming applies the selected CPA option directly without a second popup.
                if (action.option != current) {
                    applyCpaCoverageOption(action.option)
                }
            }

            is NewCarAction.OnShowVariantSheet -> {
                if (action.show) {
                    // Normally already cached after vehicle_info_user; the sheet updates when it arrives
                    val state = _uiState.value
                    loadFuelVariants(state.modelId, state.make)
                }
                _uiState.update { it.copy(showVariantSheet = action.show) }
            }

            is NewCarAction.OnShowQuoteControlInfo -> {
                _uiState.update { it.copy(quoteControlInfo = action.info) }
            }

            is NewCarAction.OnQuotesUpdatedNoticeShown -> {
                _uiState.update { it.copy(quotesUpdatedNotice = null) }
            }

            is NewCarAction.OnDismissQuoteControlInfo -> {
                _uiState.update { it.copy(quoteControlInfo = null) }
            }

            is NewCarAction.OnDismissValidationAlert -> {
                _uiState.update { it.copy(validationAlert = null) }
            }
        }
    }

    /**
     * The picked car is in another CC slab than the vahan record: the alert shows and Car Details
     * goes back to the car the lookup returned.
     */
    private fun restoreLookedUpCar(vehicle: VehicleInfoDomain) {
        _uiState.update {
            val original = vehicle.toNewCarUiState(it)
            it.copy(
                make = original.make,
                makeId = original.makeId,
                model = original.model,
                modelId = original.modelId,
                fuel = original.fuel,
                fuelId = original.fuelId,
                variant = original.variant,
                variantId = original.variantId,
                cubicCapacity = original.cubicCapacity,
                seatingCapacity = "",
                exShowroomPrice = "",
                externalKitValue = "",
                externalKitError = null,
                selectedModel = original.selectedModel,
                selectedVariant = original.selectedVariant,
                selectedFuel = original.selectedFuel,
                carDetailsSummary = original.carDetailsSummary,
                carDetailsError = null,
                isCarDetailsSheetOpen = false,
                sheetStep = CarDetailsStep.MAKE_MODEL,
                sheetSearchQuery = "",
                draftBrandModel = null,
                draftFuel = null,
                draftVariant = null,
                validationAlert = QuoteValidationAlert(
                    title = MotorQuoteMessages.TITLE_VAHAN_CC_ALERT,
                    message = MotorQuoteMessages.VAHAN_CC_ALERT,
                    confirmLabel = "Close"
                )
            )
        }
    }

    /** Search reference and id of a rating already saved, so a retry only sends the comment. */
    private var savedFeedback: Pair<String, String>? = null

    /**
     * Saves the rating, then the comment (if any). Thanks only when the server confirmed it;
     * otherwise the dialog comes back with the agent's rating and comment still in it.
     */
    private fun submitFeedback() {
        val state = _uiState.value
        if (state.isSubmittingFeedback) return
        val searchReference = state.premiumInitiate?.requestUniqueId.orEmpty()
            .ifBlank { state.premiumQuoteList?.searchReferenceNumber.orEmpty() }
        if (searchReference.isBlank()) {
            sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.FEEDBACK_FAILED))
            return
        }
        _uiState.update { it.copy(showFeedbackDialog = false, isSubmittingFeedback = true) }
        viewModelScope.launch {
            val isPositive = QuoteFeedback.isPositiveRating(state.feedbackRating)
            val saveKey = "$searchReference|$isPositive"
            val saved = savedFeedback?.takeIf { it.first == saveKey }?.second?.let { Resource.Success(it) }
                ?: repository.saveQuoteFeedback(
                    QuoteFeedback(
                        customerName = state.customerName.trim(),
                        crn = state.crnNumber.toLongOrNull() ?: 0,
                        searchReferenceNumber = searchReference,
                        isPositive = isPositive
                    )
                )
            val result = if (saved is Resource.Success) {
                savedFeedback = saveKey to saved.data
                val remarks = state.feedbackText.trim()
                if (remarks.isBlank()) saved else repository.updateQuoteFeedback(saved.data, remarks)
            } else {
                saved
            }
            when (result) {
                is Resource.Success -> {
                    savedFeedback = null
                    _uiState.update { it.copy(isSubmittingFeedback = false, feedbackText = "") }
                    sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.FEEDBACK_THANKS))
                }
                is Resource.Error -> {
                    _uiState.update { it.copy(isSubmittingFeedback = false, showFeedbackDialog = true) }
                    sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.FEEDBACK_FAILED))
                }
            }
        }
    }

    private fun handleGetQuotes(isRetry: Boolean) {
        val state = _uiState.value

        // Prevent duplicate in-flight submissions
        if (quoteJob?.isActive == true || state.quoteState is QuoteFetchState.Loading) {
            return
        }

        if (!state.isFormValid) {
            _uiState.update { current ->
                val hasCarDetails = current.formattedCarDetails.isNotBlank() ||
                    (current.selectedModel != null && current.selectedVariant != null && current.selectedFuel != null) ||
                    (current.entryMode == CarEntryMode.WITH_CAR_NUMBER && current.carDetailsSummary.isNotBlank())
                current.copy(
                    customerNameError = if (current.customerName.isBlank()) "Customer name is required" else current.customerNameError,
                    carDetailsError = if (!hasCarDetails) "Please select car details" else null,
                    rtoError = if (!current.hasValidRtoSelection) "Please select a valid RTO from the dropdown" else current.rtoError,
                    policyExpiryDateError = if (current.shouldShowExpiryDate && current.policyExpiryDate.isBlank()) "Please select policy expiry date" else null,
                    previousInsurerError = if (current.shouldShowPreviousInsurer && current.selectedInsurer == null) "Please select previous insurer" else null,
                    tpInsurerError = if (current.shouldShowTpInsurer && current.selectedTpInsurer == null) "Please select TP insurer" else null,
                    externalKitError = if (current.showExternalKitField &&
                        current.externalKitValue.toIntOrNull() !in EXTERNAL_KIT_VALUE_RANGE
                    ) {
                        MotorQuoteMessages.EXTERNAL_KIT_VALUE_RANGE
                    } else {
                        null
                    }
                )
            }
            sendFormEvent(
                NewCarUiEvent.ShowSnackbar(state.formErrorMessage ?: MotorQuoteMessages.FILL_REQUIRED_DATA)
            )
            return
        }

        // Safety net for the results-screen variant sheet: no-op when the catalogue for this
        // model is already loaded or in flight; refetches if the post-vahan prefetch failed.
        loadFuelVariants(state.modelId, state.make)

        drainPendingQuoteLoadingEvents()
        cancelPremiumPolling()
        isRefreshingQuotesInPlace = false
        pendingCpaRollback = null

        _uiState.update {
            // New search from the form: the results screen always opens on the default CPA
            // (Individual -> Zextra Switch, Company -> No CPA). owner_driver_pa follows CPA, so
            // it is dropped too (Insurer CPA is the only option that carries it).
            val defaultCpa = if (it.isCompany) CpaCoverageOption.NO_CPA else CpaCoverageOption.ZEXTRA_SWITCH
            it.copy(
                cpaCoverageOption = defaultCpa,
                isZextraBundleEnabled = defaultCpa == CpaCoverageOption.ZEXTRA_SWITCH,
                cpaNoticeText = if (defaultCpa == CpaCoverageOption.ZEXTRA_SWITCH) {
                    MotorQuoteMessages.CPA_NOTICE_ZEXTRA
                } else {
                    MotorQuoteMessages.CPA_NOTICE_NONE
                },
                draftQuoteFilter = it.draftQuoteFilter.copy(
                    selectedLiabilityCoverIds = it.draftQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                ),
                appliedQuoteFilter = it.appliedQuoteFilter.copy(
                    selectedLiabilityCoverIds = it.appliedQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                ),
                quoteState = QuoteFetchState.Loading,
                premiumInitiate = null,
                premiumPollStatus = null,
                premiumProgress = null,
                premiumQuoteList = null,
                errorMessage = null,
                validationAlert = null,
                // Edit flow (and a retry of the same request) keeps the customer's CRN and SRN
                requestCrn = if (it.isEditingFromResults || isRetry) it.requestCrn else 0,
                isVariantRestart = if (it.isEditingFromResults || isRetry) it.isVariantRestart else false,
                requestSearchReference = if (it.isEditingFromResults || isRetry) it.requestSearchReference else ""
            )
        }

        if (!isRetry) {
            sendFormEvent(NewCarUiEvent.NavigateToQuoteLoading)
        }

        // Car number: priced from the vahan data. Without one, and for a new car, from the form.
        runPremiumQuoteBundle(QuoteBundleTrigger.GET_QUOTES)
    }

    /** What started a [PremiumQuoteBundle] run. */
    enum class QuoteBundleTrigger {
        /** Get Quotes: loader screen, then the results open on the first answer. */
        GET_QUOTES,
        /** Results-screen variant change, after the Re-calculate popup: re-quote in place. */
        VARIANT_CHANGE,
        /** Results-screen IDV change applied from the filter screen: re-quote in place. */
        IDV_CHANGE,
        /** Results-screen add-on change: save_user_data first, then re-quote in place. */
        ADDON_CHANGE,
        /** Results-screen additional cover change (liability / passenger / accessories): re-quote in place. */
        ADDITIONAL_COVER_CHANGE,
        /** Results-screen Filter Apply with discounts or unchanged pricing fields: re-quote in place. */
        FILTER_APPLY,
        /** Results-screen CPA change (Zextra Switch / No CPA / Insurer CPA): re-quote in place. */
        CPA_CHANGE
    }

    /** premium_initiate -> premium_summary -> premium_list_db, always run together. */
    private val premiumQuoteBundle = PremiumQuoteBundle(repository)

    /** True while an in-place re-quote (results screen) is waiting for its first answer. */
    private var isRefreshingQuotesInPlace = false

    /** What started the latest in-place re-quote; Retry on the results error card runs it again. */
    private var lastInPlaceTrigger: QuoteBundleTrigger? = null

    /** The latest in-place re-quote failed at save_user_data, so Retry saves the add-ons first. */
    private var retryNeedsAddonSave = false

    /**
     * Retry on the results error card. The filter values the agent applied are kept after a failure
     * (only the CPA toggle rolls back), so this re-quotes exactly what the screen shows.
     */
    private fun retryQuoteRefresh() {
        val state = _uiState.value
        if (!state.isQuoteRefreshFailed) return
        val trigger = lastInPlaceTrigger ?: QuoteBundleTrigger.FILTER_APPLY
        if (retryNeedsAddonSave) {
            saveAddonsAndRequote(state.appliedQuoteFilter.selectedAddOnIds, trigger = trigger)
        } else {
            runPremiumQuoteBundle(trigger)
        }
    }

    /**
     * The single entry point for the three quote APIs ([PremiumQuoteBundle]). Cancels any running
     * bundle / polling first.
     * - [QuoteBundleTrigger.GET_QUOTES]: handleGetQuotes has already reset the state and shown the
     *   loader; the results open on the first premium_list_db answer.
     * - Any other trigger re-quotes in place: the list empties and the results-screen loaders show
     *   until plans arrive; nothing navigates.
     *
     * The bundle collects in [premiumPollJob] so polling outlives the loader; [quoteJob] only waits
     * for the first answer, and cancelling it before then (loader closed) cancels the bundle too.
     */
    private fun runPremiumQuoteBundle(
        trigger: QuoteBundleTrigger,
        immediateScrollToTop: Boolean = false
    ) {
        val openResults = trigger == QuoteBundleTrigger.GET_QUOTES
        if (trigger != QuoteBundleTrigger.CPA_CHANGE) {
            pendingCpaRollback = null
        }

        quoteJob?.cancel()
        cancelPremiumPolling()
        drainPendingQuoteLoadingEvents()
        isRefreshingQuotesInPlace = !openResults
        if (!openResults) {
            lastInPlaceTrigger = trigger
            retryNeedsAddonSave = false
        }
        val refreshStarted = TimeSource.Monotonic.markNow()
        if (!openResults) {
            _uiState.update {
                it.copy(
                    quotesUpdatedNotice = null,
                    quoteState = QuoteFetchState.Loading,
                    premiumInitiate = null,
                    premiumProgress = null,
                    premiumQuoteList = null,
                    quotes = emptyList(),
                    expandedAddOnQuoteIds = emptySet(),
                    premiumPollStatus = PremiumPollStatus.POLLING,
                    errorMessage = null,
                    validationAlert = null,
                    scrollToTopTrigger = it.scrollToTopTrigger + 1,
                    scrollToTopImmediate = immediateScrollToTop
                )
            }
        }

        // Debug apicallLog.txt: label this premium_initiate with what started it
        apiCallFileLogger.startNewLogCycle(trigger.name)

        val state = _uiState.value
        // New car and renewal build different premium_initiate bodies; the rest is shared
        val quoteFlow = if (state.isNewCarQuote) {
            val newCarInput = state.toNewCarPremiumInput()
            if (newCarInput == null) {
                failNewCarInput(openResults)
                return
            }
            premiumQuoteBundle.runNewCar(newCarInput)
        } else {
            // Looked-up car, else ("without car number") the car as picked on the form
            val vehicle = vehicleInfo?.withFormSelections(state) ?: state.toFormVehicleInfo()
            if (vehicle == null) {
                failNewCarInput(openResults)
                return
            }
            premiumQuoteBundle.run(state.toPremiumInitiateInput(vehicle))
        }
        val firstAnswer = CompletableDeferred<Unit>()
        // OD Only: Insurer CPA is sent once (is_pa_od = yes), then the toggle moves to No CPA
        val switchOdInsurerCpaToNoCpa = trigger == QuoteBundleTrigger.CPA_CHANGE &&
            state.isOdOnlyFilter && !state.isCompany &&
            state.cpaCoverageOption == CpaCoverageOption.INSURER_CPA
        // No rollback for that case: success or failure, the toggle ends on No CPA
        if (switchOdInsurerCpaToNoCpa) pendingCpaRollback = null

        val bundleJob = viewModelScope.launch {
            try {
                var initiate: PremiumInitiateResult? = null
                var isFirst = true
                quoteFlow.collect { event ->
                    when (event) {
                        is PremiumQuoteBundleEvent.Initiated -> {
                            initiate = event.result
                            onPremiumInitiated(event.result, openResults)
                        }

                        is PremiumQuoteBundleEvent.Summary -> {
                            _uiState.update { current ->
                                current.copy(premiumProgress = event.progress)
                            }
                        }

                        is PremiumQuoteBundleEvent.Quotes -> {
                            pendingCpaRollback = null
                            val result = initiate ?: return@collect
                            if (isFirst && !openResults) holdLoaderForMinimumTime(refreshStarted)
                            applyPremiumQuotes(result, event.list, event.status, isFirst, openResults)
                            if (isFirst && !openResults) showQuotesUpdatedNotice(MotorQuoteMessages.QUOTES_UPDATED)
                            isFirst = false
                            firstAnswer.complete(Unit)
                        }

                        is PremiumQuoteBundleEvent.Failed -> {
                            if (isFirst && !openResults) holdLoaderForMinimumTime(refreshStarted)
                            failQuoteFetch(event.error, openResults)
                            firstAnswer.complete(Unit)
                        }

                        is PremiumQuoteBundleEvent.ValidationFailed -> {
                            if (isFirst && !openResults) holdLoaderForMinimumTime(refreshStarted)
                            handleQuoteValidationFailure(
                                title = event.title,
                                message = event.message,
                                referenceToken = event.referenceToken,
                                openResults = openResults
                            )
                            firstAnswer.complete(Unit)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failQuoteFetch(ErrorMessages.forThrowable(e), openResults)
            } finally {
                firstAnswer.complete(Unit)
            }
        }
        premiumPollJob = bundleJob

        quoteJob = viewModelScope.launch {
            try {
                firstAnswer.await()
                if (switchOdInsurerCpaToNoCpa && quoteJob === coroutineContext[Job]) {
                    showNoCpaAfterOdInsurerCpa()
                }
            } catch (e: CancellationException) {
                bundleJob.cancel()
                throw e
            } finally {
                // Only this job's own end clears the flag (a cancelled older job must not)
                if (!openResults && quoteJob === coroutineContext[Job]) isRefreshingQuotesInPlace = false
            }
        }
    }

    /**
     * In-place re-quote: keeps the loader up for at least [MIN_REFRESH_LOADER_MS] so a fast
     * answer doesn't just flash. No extra wait when the APIs are slower than that.
     */
    private suspend fun holdLoaderForMinimumTime(started: TimeMark) {
        val remaining = MIN_REFRESH_LOADER_MS - started.elapsedNow().inWholeMilliseconds
        if (remaining > 0) delay(remaining)
    }

    /**
     * Results-screen add-on change:
     * Step 1: save the selected add-ons via `quote/save_user_data` (needs the current search reference).
     * Step 2: re-quote in place through [runPremiumQuoteBundle] (premium_initiate -> summary -> list_db).
     * Without a search reference there is nothing to save against, so it re-quotes straight away.
     */
    private fun saveAddonsAndRequote(
        selectedAddOnIds: Set<String>,
        immediateScrollToTop: Boolean = false,
        trigger: QuoteBundleTrigger = QuoteBundleTrigger.ADDON_CHANGE
    ) {
        val state = _uiState.value
        val searchReference = state.premiumInitiate?.requestUniqueId.orEmpty()
            .ifBlank { state.premiumQuoteList?.searchReferenceNumber.orEmpty() }
        if (searchReference.isBlank()) {
            runPremiumQuoteBundle(trigger, immediateScrollToTop = immediateScrollToTop)
            return
        }

        quoteJob?.cancel()
        cancelPremiumPolling()
        drainPendingQuoteLoadingEvents()
        isRefreshingQuotesInPlace = true
        lastInPlaceTrigger = trigger
        retryNeedsAddonSave = false
        _uiState.update {
            it.copy(
                quoteState = QuoteFetchState.Loading,
                quotes = emptyList(),
                expandedAddOnQuoteIds = emptySet(),
                premiumPollStatus = PremiumPollStatus.POLLING,
                errorMessage = null,
                scrollToTopTrigger = it.scrollToTopTrigger + 1,
                scrollToTopImmediate = immediateScrollToTop
            )
        }

        quoteJob = viewModelScope.launch {
            val saveResult = try {
                repository.saveAddonFilter(searchReference, selectedAddOnIds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ErrorMessages.forThrowable(e).toResourceError()
            }
            when (saveResult) {
                // Starts a new bundle (and replaces quoteJob); this save job ends right after
                is Resource.Success -> {
                    // Add-ons are saved on the server now: a later rollback must not re-tick them
                    pendingCpaRollback = pendingCpaRollback?.copy(draftAddOnIds = null, appliedAddOnIds = null)
                    runPremiumQuoteBundle(trigger)
                }
                is Resource.Error -> {
                    isRefreshingQuotesInPlace = false
                    retryNeedsAddonSave = true
                    failQuoteFetch(saveResult.appError, openResults = false)
                }
            }
        }
    }

    /**
     * Results-screen variant sheet: a different variant is only held as pending and the
     * Re-calculate popup is shown; nothing is committed or fetched until the agent confirms.
     */
    private fun onQuoteVariantSelected(option: DropdownOption<String>) {
        val state = _uiState.value
        val item = state.quoteVariantItems.firstOrNull { it.variantId == option.value }
        val isSameVariant = item == null || item.variantId.equals(state.variantId, ignoreCase = true)
        if (isSameVariant) {
            _uiState.update { it.copy(showVariantSheet = false) }
            // Same variant after a failed fetch: retry it straight away
            if (state.quoteState is QuoteFetchState.Error) runPremiumQuoteBundle(QuoteBundleTrigger.VARIANT_CHANGE)
            return
        }
        _uiState.update {
            it.copy(
                showVariantSheet = false,
                pendingQuoteVariant = item,
                activeQuotePopup = QuotePopup.RecalculateVariant
            )
        }
    }

    /** Commits the pending variant (the fields premiums depend on) and re-quotes in place. */
    private fun commitPendingQuoteVariant() {
        val item = _uiState.value.pendingQuoteVariant
        _uiState.update { it.copy(activeQuotePopup = null, pendingQuoteVariant = null) }
        if (item == null) return
        _uiState.update {
            it.copy(
                variant = item.variantName,
                variantId = item.variantId,
                fuelId = item.fuelId.ifBlank { it.fuelId },
                cubicCapacity = item.cubicCapacity,
                seatingCapacity = item.seatingCapacity,
                exShowroomPrice = item.exShowroomPrice,
                selectedVariant = DropdownOption(item.variantId, item.displayLabel),
                carDetailsSummary = buildCarDetailsSummary(it.make, it.model, item.variantName, it.fuel, item.cubicCapacity),
                // A different variant is priced as a new customer: crn 0, prev_crn 0 and no SRN,
                // then the new ones
                crnNumber = "",
                requestCrn = 0,
                isVariantRestart = true,
                requestSearchReference = ""
            )
        }
        runPremiumQuoteBundle(QuoteBundleTrigger.VARIANT_CHANGE)
    }

    private fun handleSelectCpaCoverageOption(option: CpaCoverageOption) {
        val current = _uiState.value.cpaCoverageOption
        if (option == current) return
        // Zextra / No CPA need the agent's consent first; nothing changes (and no
        // quote API runs) until Confirm. Default selections on entry come from
        // state, never this action, so they never show a popup.
        val consent = QuotePopup.cpaConsentFor(option)
        if (consent != null) {
            _uiState.update { it.copy(activeQuotePopup = consent) }
        } else {
            applyCpaCoverageOption(option)
        }
    }

    /**
     * Applies a CPA choice: notice text, owner_driver_pa liability cover, and an in-place
     * re-quote via [runPremiumQuoteBundle]. Callers decide whether a consent popup comes first.
     */
    private fun applyCpaCoverageOption(option: CpaCoverageOption) {
        val before = _uiState.value
        pendingCpaRollback = CpaRollbackSnapshot(
            cpaCoverageOption = before.cpaCoverageOption,
            isZextraBundleEnabled = before.isZextraBundleEnabled,
            cpaNoticeText = before.cpaNoticeText,
            draftLiabilityIds = before.draftQuoteFilter.selectedLiabilityCoverIds,
            appliedLiabilityIds = before.appliedQuoteFilter.selectedLiabilityCoverIds,
            draftAddOnIds = before.draftQuoteFilter.selectedAddOnIds,
            appliedAddOnIds = before.appliedQuoteFilter.selectedAddOnIds
        )
        _uiState.update { current ->
            val zextraEnabled = option == CpaCoverageOption.ZEXTRA_SWITCH
            val notice = MotorQuoteMessages.cpaNotice(option)
            // Auto-add/remove owner_driver_pa based on CPA choice (Individual only)
            val updatedLiabilityIds = when {
                option == CpaCoverageOption.INSURER_CPA && !current.isCompany ->
                    current.draftQuoteFilter.selectedLiabilityCoverIds + "owner_driver_pa"
                option == CpaCoverageOption.NO_CPA ||
                        option == CpaCoverageOption.ZEXTRA_SWITCH ->
                    current.draftQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                else -> current.draftQuoteFilter.selectedLiabilityCoverIds
            }
            // Zextra already includes RoadSide Assistance: turning it on unticks only RSA
            val dropRsa = option == CpaCoverageOption.ZEXTRA_SWITCH
            val updatedDraft = current.draftQuoteFilter.copy(
                selectedLiabilityCoverIds = updatedLiabilityIds,
                selectedAddOnIds = if (dropRsa) {
                    current.draftQuoteFilter.selectedAddOnIds - MotorQuoteFilterData.ROAD_ASSIST_ADDON_ID
                } else {
                    current.draftQuoteFilter.selectedAddOnIds
                }
            )
            val updatedApplied = current.appliedQuoteFilter.copy(
                selectedLiabilityCoverIds = updatedLiabilityIds,
                selectedAddOnIds = if (dropRsa) {
                    current.appliedQuoteFilter.selectedAddOnIds - MotorQuoteFilterData.ROAD_ASSIST_ADDON_ID
                } else {
                    current.appliedQuoteFilter.selectedAddOnIds
                }
            )
            current.copy(
                cpaCoverageOption = option,
                isZextraBundleEnabled = zextraEnabled,
                cpaNoticeText = notice,
                draftQuoteFilter = updatedDraft,
                appliedQuoteFilter = updatedApplied,
                scrollToTopTrigger = if (current.hasQuotesOnScreen()) {
                    current.scrollToTopTrigger + 1
                } else {
                    current.scrollToTopTrigger
                },
                scrollToTopImmediate = false
            )
        }
        // Every switch between Zextra Switch, No CPA, and Insurer CPA re-quotes in place via PremiumQuoteBundle.
        val state = _uiState.value
        if (!state.hasQuotesOnScreen()) return
        val addOnsNow = state.appliedQuoteFilter.selectedAddOnIds
        if (addOnsNow != before.appliedQuoteFilter.selectedAddOnIds) {
            // RSA was removed for Zextra: save the add-ons first, then premium_initiate
            saveAddonsAndRequote(addOnsNow, trigger = QuoteBundleTrigger.CPA_CHANGE)
        } else {
            runPremiumQuoteBundle(QuoteBundleTrigger.CPA_CHANGE)
        }
    }

    /**
     * The results screen is showing a priced search. A failed in-place re-quote empties the list and
     * clears premiumInitiate, but the results are still open (STOPPED_ON_ERROR): Apply with the same
     * values and CPA changes must still re-quote then, or the agent has no way to try again.
     */
    private fun NewCarUiState.hasQuotesOnScreen() =
        premiumInitiate != null || quotes.isNotEmpty() || premiumPollStatus == PremiumPollStatus.STOPPED_ON_ERROR

    /**
     * OD Only + Insurer CPA: after the premium_initiate call (success or failure) the toggle shows
     * No CPA. State only; no second quote call.
     */
    private fun showNoCpaAfterOdInsurerCpa() {
        pendingCpaRollback = null
        _uiState.update { current ->
            if (!current.isOdOnlyFilter || current.cpaCoverageOption != CpaCoverageOption.INSURER_CPA) {
                return@update current
            }
            current.copy(
                cpaCoverageOption = CpaCoverageOption.NO_CPA,
                isZextraBundleEnabled = false,
                cpaNoticeText = MotorQuoteMessages.CPA_NOTICE_NONE,
                draftQuoteFilter = current.draftQuoteFilter.copy(
                    selectedLiabilityCoverIds = current.draftQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                ),
                appliedQuoteFilter = current.appliedQuoteFilter.copy(
                    selectedLiabilityCoverIds = current.appliedQuoteFilter.selectedLiabilityCoverIds - "owner_driver_pa"
                )
            )
        }
    }

    private var quotesUpdatedNoticeSeq = 0L

    /** Shows the results-screen "quotes updated" pill (it hides itself after a moment) and scrolls to top. */
    private fun showQuotesUpdatedNotice(message: String) {
        val notice = QuotesUpdatedNotice(message, ++quotesUpdatedNoticeSeq)
        _uiState.update {
            it.copy(
                quotesUpdatedNotice = notice,
                scrollToTopTrigger = it.scrollToTopTrigger + 1,
                scrollToTopImmediate = false
            )
        }
    }

    private fun onConfirmQuotePopup() {
        when (val popup = _uiState.value.activeQuotePopup) {
            // Shown on Home, never on the quote screens
            QuotePopup.WithoutCarNumberNotice -> Unit
            QuotePopup.RecalculateVariant -> commitPendingQuoteVariant()
            is QuotePopup.CpaConsent -> {
                _uiState.update { it.copy(activeQuotePopup = null) }
                applyCpaCoverageOption(popup.option)
            }
            null -> Unit
        }
    }

    /** X, back press or outside tap: drop whatever the popup was confirming. No API calls. */
    private fun dismissQuotePopup() {
        _uiState.update {
            it.copy(
                activeQuotePopup = null,
                pendingQuoteVariant = null,
                showRemoveZextraSheet = false
            )
        }
    }

    private data class CpaRollbackSnapshot(
        val cpaCoverageOption: CpaCoverageOption,
        val isZextraBundleEnabled: Boolean,
        val cpaNoticeText: String,
        val draftLiabilityIds: Set<String>,
        val appliedLiabilityIds: Set<String>,
        /** Null once the add-ons have been saved on the server (nothing to restore then). */
        val draftAddOnIds: Set<String>? = null,
        val appliedAddOnIds: Set<String>? = null
    )

    private var pendingCpaRollback: CpaRollbackSnapshot? = null

    private fun restorePendingCpaRollback() {
        val snapshot = pendingCpaRollback ?: return
        pendingCpaRollback = null
        _uiState.update { current ->
            current.copy(
                cpaCoverageOption = snapshot.cpaCoverageOption,
                isZextraBundleEnabled = snapshot.isZextraBundleEnabled,
                cpaNoticeText = snapshot.cpaNoticeText,
                draftQuoteFilter = current.draftQuoteFilter.copy(
                    selectedLiabilityCoverIds = snapshot.draftLiabilityIds,
                    selectedAddOnIds = snapshot.draftAddOnIds ?: current.draftQuoteFilter.selectedAddOnIds
                ),
                appliedQuoteFilter = current.appliedQuoteFilter.copy(
                    selectedLiabilityCoverIds = snapshot.appliedLiabilityIds,
                    selectedAddOnIds = snapshot.appliedAddOnIds ?: current.appliedQuoteFilter.selectedAddOnIds
                )
            )
        }
    }

    /** Error from premium_initiate or the first premium_list_db answer. */
    private fun failQuoteFetch(error: AppError, openResults: Boolean) {
        showQuoteError(error)
        if (!openResults) {
            restorePendingCpaRollback()
            // Results stay open: stop the loaders and tell the agent
            _uiState.update { it.copy(premiumPollStatus = PremiumPollStatus.STOPPED_ON_ERROR) }
            // An empty list shows the error card (title, message, Retry); a toast would repeat it.
            // Plans still on screen have no card, so the toast is the only notice there.
            if (!_uiState.value.isQuoteRefreshFailed) {
                sendFormEvent(NewCarUiEvent.ShowSnackbar(error.message))
            }
        }
    }

    /**
     * Business rule rejection (`Status = VALIDATION`) on `premium_initiate`:
     * reset loading state without clearing form inputs, populate [QuoteValidationAlert],
     * and pop back to NewCarScreen when launched from the form loader.
     */
    private fun handleQuoteValidationFailure(
        title: String,
        message: String,
        referenceToken: String?,
        openResults: Boolean
    ) {
        _uiState.update {
            it.copy(
                quoteState = QuoteFetchState.Idle,
                premiumProgress = null,
                premiumPollStatus = if (openResults) null else PremiumPollStatus.STOPPED_ON_ERROR,
                errorMessage = null,
                validationAlert = QuoteValidationAlert(
                    title = title,
                    message = message,
                    referenceToken = referenceToken
                )
            )
        }
        if (openResults) {
            sendQuoteLoadingEvent(QuoteLoadingUiEvent.NavigateBackToFormForValidation)
        } else {
            restorePendingCpaRollback()
        }
    }

    /** premium_initiate gave a search reference; premium_summary / premium_list_db follow. */
    private fun onPremiumInitiated(result: PremiumInitiateResult, openResults: Boolean) {
        _uiState.update {
            it.copy(
                premiumInitiate = result,
                crnNumber = result.crn,
                requestCrn = result.crn.toPositiveLongOrNull() ?: it.requestCrn,
                requestSearchReference = result.requestUniqueId.ifBlank { it.requestSearchReference },
                premiumProgress = null,
                // In-place re-quote keeps the results-screen loaders up until the first answer
                premiumPollStatus = if (openResults) null else PremiumPollStatus.POLLING
            )
        }
    }

    /** Binds one premium_list_db snapshot; the first one also opens the results screen. */
    private suspend fun applyPremiumQuotes(
        initiate: PremiumInitiateResult,
        list: PremiumQuoteList,
        status: PremiumPollStatus,
        isFirst: Boolean,
        openResults: Boolean = true
    ) {
        // "Recommended" is derived in NewCarUiState.recommendedQuote (cheapest shown price)
        val quoteIds = list.quotes.map { it.id }.toSet()
        val quoteId = initiate.requestUniqueId
        val isPolling = status == PremiumPollStatus.POLLING

        _uiState.update { current ->
            // Bind IDV min/max and expected IDV from API response
            val newMinIdv = list.minIdv.toFloat().takeIf { it > 0f } ?: current.draftQuoteFilter.minIdv
            val newMaxIdv = maxOf(newMinIdv, list.maxIdv.toFloat().takeIf { it > 0f } ?: current.draftQuoteFilter.maxIdv)
            val apiExpectedIdv = list.vehicleExpectedIdv.takeIf { it > 0 }?.toFloat()?.coerceIn(newMinIdv, newMaxIdv)
            val updatedDraftIdv = current.draftQuoteFilter.copy(
                minIdv = newMinIdv,
                maxIdv = newMaxIdv,
                defaultIdv = newMinIdv,
                selectedIdv = when {
                    current.draftQuoteFilter.isIdvExplicitlyChanged ->
                        current.draftQuoteFilter.selectedIdv.coerceIn(newMinIdv, newMaxIdv)
                    apiExpectedIdv != null -> apiExpectedIdv
                    else -> newMinIdv
                }
            )
            val updatedAppliedIdv = current.appliedQuoteFilter.copy(
                minIdv = newMinIdv,
                maxIdv = newMaxIdv,
                defaultIdv = newMinIdv,
                selectedIdv = when {
                    current.appliedQuoteFilter.isIdvExplicitlyChanged ->
                        current.appliedQuoteFilter.selectedIdv.coerceIn(newMinIdv, newMaxIdv)
                    apiExpectedIdv != null -> apiExpectedIdv
                    else -> newMinIdv
                }
            )
            val previousQuoteIds = current.quotes.mapTo(mutableSetOf()) { it.id }
            val newQuoteIds = quoteIds - previousQuoteIds
            val previousRecommendedId = current.recommendedQuote?.id
            val agentUsedRecommended = current.heldRecommendedQuoteId != null
            val hasFilterAddOns = updatedAppliedIdv.selectedAddOnIds.isNotEmpty()
            val next = current.copy(
                quoteState = if (isFirst) {
                    QuoteFetchState.Success(quoteId = quoteId, quoteUrl = null, quotesCount = list.quotes.size)
                } else {
                    current.quoteState
                },
                crnNumber = initiate.crn.ifBlank { list.crn },
                requestCrn = initiate.crn.ifBlank { list.crn }.toPositiveLongOrNull() ?: current.requestCrn,
                requestSearchReference = initiate.requestUniqueId
                    .ifBlank { list.searchReferenceNumber }
                    .ifBlank { current.requestSearchReference },
                premiumProgress = list.progress.takeIf { isPolling },
                premiumPollStatus = status,
                premiumQuoteList = list,
                // ALACARTE insurers: price includes the applied add-ons
                quotes = current.priceQuotes(list.quotes),
                draftQuoteFilter = updatedDraftIdv,
                appliedQuoteFilter = updatedAppliedIdv,
                // Keep what the agent expanded or ticked; when filter add-ons are active, new cards open by default
                expandedAddOnQuoteIds = if (hasFilterAddOns) {
                    current.expandedAddOnQuoteIds.intersect(quoteIds) + newQuoteIds
                } else {
                    current.expandedAddOnQuoteIds.intersect(quoteIds)
                },
                // Zextra Switch follows the CPA choice shown on the results screen
                isZextraBundleEnabled = if (isFirst) {
                    current.cpaCoverageOption == CpaCoverageOption.ZEXTRA_SWITCH
                } else {
                    current.isZextraBundleEnabled
                },
                // A new search starts unheld; once polling ends the final cheapest plan wins
                heldRecommendedQuoteId = if (isFirst || !isPolling) null else current.heldRecommendedQuoteId,
                errorMessage = null
            )
            val newRecommendedId = next.recommendedQuote?.id
            next.copy(
                expandedAddOnQuoteIds = when {
                    hasFilterAddOns -> next.expandedAddOnQuoteIds
                    // First answer: open the recommended card's add-ons
                    isFirst -> setOfNotNull(newRecommendedId)
                    // Recommended moved to a cheaper plan and the agent never touched the old one:
                    // the auto-opened add-ons follow the card on top
                    !agentUsedRecommended &&
                        newRecommendedId != null &&
                        previousRecommendedId != newRecommendedId &&
                        previousRecommendedId in next.expandedAddOnQuoteIds ->
                        next.expandedAddOnQuoteIds - previousRecommendedId.orEmpty() + newRecommendedId
                    else -> next.expandedAddOnQuoteIds
                }
            )
        }
        if (isFirst && openResults) {
            _quoteLoadingEvent.send(QuoteLoadingUiEvent.NavigateToQuotes(quoteId = quoteId, quoteUrl = null))
        }
    }

    /**
     * The agent started using the Recommended card while insurers are still answering: keep it
     * on top so it does not jump to a cheaper plan under their finger. Released when polling ends.
     */
    private fun holdRecommendedIfUsed(quoteId: String) {
        _uiState.update { state ->
            if (state.isFetchingMoreQuotes &&
                state.heldRecommendedQuoteId == null &&
                state.recommendedQuote?.id == quoteId
            ) {
                state.copy(heldRecommendedQuoteId = quoteId)
            } else {
                state
            }
        }
    }

    /**
     * Connectivity changed. Going offline only updates [NewCarUiState.isOnline] (the app-wide
     * banner tells the agent; the plans on screen stay). Coming back online re-runs what the lost
     * network broke on the results screen:
     * - an in-place re-quote that failed with no plans (no internet / timeout) is priced again;
     * - polling that stopped on errors after plans were shown picks up where it left off.
     * Server-side failures are not retried on their own; the agent taps Retry or pulls down.
     */
    private fun onConnectivityChanged(connected: Boolean) {
        val wasOnline = _uiState.value.isOnline
        if (wasOnline == connected) return
        _uiState.update { it.copy(isOnline = connected) }
        if (!connected) return

        val state = _uiState.value
        val refreshErrorKind = (state.quoteState as? QuoteFetchState.Error)?.kind
        when {
            state.isQuoteRefreshFailed &&
                (refreshErrorKind == ErrorKind.NO_INTERNET || refreshErrorKind == ErrorKind.TIMEOUT) ->
                retryQuoteRefresh()

            state.isQuotePollingStopped -> resumePremiumPolling()
        }
    }

    /** Offline: shows "connect to continue" and returns true so the caller stops. */
    private fun blockIfOffline(): Boolean {
        val online = connectivityObserver?.isCurrentlyConnected() ?: _uiState.value.isOnline
        if (online) return false
        _uiState.update { it.copy(isOnline = false) }
        sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.OFFLINE_ACTION_BLOCKED))
        return true
    }

    /**
     * Polling stopped on errors after plans were shown ([NewCarUiState.isQuotePollingStopped]):
     * poll premium_list_db again for the same search reference. Plans already on screen stay;
     * new answers merge into them. No new premium_initiate, so the CRN / search stay the same.
     */
    private fun resumePremiumPolling() {
        val state = _uiState.value
        if (!state.isQuotePollingStopped) return
        val initiate = state.premiumInitiate ?: return
        val searchReference = initiate.requestUniqueId.ifBlank { state.requestSearchReference }
        if (searchReference.isBlank()) return

        premiumPollJob?.cancel()
        _uiState.update { it.copy(premiumPollStatus = PremiumPollStatus.POLLING) }
        premiumPollJob = viewModelScope.launch {
            try {
                repository.pollPremiumQuotes(searchReference).collect { event ->
                    when (event) {
                        is PremiumQuotePollEvent.Update -> {
                            val merged = _uiState.value.premiumQuoteList?.mergedWith(event.quotes) ?: event.quotes
                            applyPremiumQuotes(initiate, merged, event.status, isFirst = false, openResults = false)
                        }
                        is PremiumQuotePollEvent.Failed -> stopResumedPolling(event.error)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                stopResumedPolling(ErrorMessages.forThrowable(e))
            }
        }
    }

    /** A resumed poll failed again: plans stay and the Retry card comes back. */
    private fun stopResumedPolling(error: AppError) {
        _uiState.update { it.copy(premiumPollStatus = PremiumPollStatus.STOPPED_ON_ERROR, premiumProgress = null) }
        // Offline is already shown by the banner and the card; a toast would repeat it
        if (_uiState.value.isOnline) sendFormEvent(NewCarUiEvent.ShowSnackbar(error.message))
    }

    /** Stops premium_list_db polling (new search, loader closed, results left). */
    private fun cancelPremiumPolling() {
        premiumPollJob?.cancel()
        premiumPollJob = null
        _uiState.update { state ->
            if (state.premiumPollStatus == PremiumPollStatus.POLLING) {
                state.copy(premiumPollStatus = null, premiumProgress = null)
            } else {
                state
            }
        }
    }

    private fun showQuoteError(error: AppError) {
        _uiState.update {
            it.copy(quoteState = QuoteFetchState.Error(error), premiumProgress = null, errorMessage = error.message)
        }
    }

    /**
     * The vahan vehicle with any car/RTO the user re-picked on the form; only numeric ids
     * (real master ids) replace the vahan values.
     */
    private fun loadRtoList() {
        if (rtoListJob?.isActive == true) return
        if (_uiState.value.rtoList.isNotEmpty()) return
        rtoListJob = viewModelScope.launch {
            applyRtoListResult(repository.getRtoList())
        }
    }

    private fun applyRtoListResult(result: Resource<List<RtoItem>>) {
        val items = (result as? Resource.Success)?.data ?: return
        if (items.isEmpty()) return
        _uiState.update { current ->
            val updated = current.copy(rtoList = items)
            val vehicle = vehicleInfo
            if (vehicle != null) {
                applyRtoResolutionIfReady(updated, vehicle, items)
            } else {
                updated
            }
        }
    }

    private fun applyRtoResolutionIfReady(
        state: NewCarUiState,
        vehicle: VehicleInfoDomain,
        rtoList: List<RtoItem>
    ): NewCarUiState {
        // The sheet lock follows the lookup's RTO code even after the user picks a city
        val lockedState = state.copy(lockedRtoCode = resolveLockedRtoCode(vehicle, rtoList))
        return resolveRtoSelection(lockedState, vehicle, rtoList)
    }

    private fun resolveRtoSelection(
        state: NewCarUiState,
        vehicle: VehicleInfoDomain,
        rtoList: List<RtoItem>
    ): NewCarUiState {
        if (hasUserEditedRto) return state
        if (rtoList.isEmpty()) {
            val interim = vehicle.toRtoOption()
            return state.copy(
                selectedRto = interim,
                rtoSearchQuery = interim?.label.orEmpty()
            )
        }
        return when (val match = resolveRtoAutoBind(vehicle, rtoList)) {
            is RtoAutoBindResult.Matched -> {
                val option = DropdownOption(
                    value = match.item.vehicleCityId.toString(),
                    label = match.item.displayText
                )
                state.copy(
                    selectedRtoItem = match.item,
                    selectedRto = option,
                    rtoSearchQuery = match.item.displayText,
                    rtoError = null
                )
            }
            is RtoAutoBindResult.PrefillCode -> {
                state.copy(
                    selectedRtoItem = null,
                    selectedRto = null,
                    rtoSearchQuery = match.rtoCode,
                    rtoError = null
                )
            }
            RtoAutoBindResult.None -> state.copy(
                selectedRtoItem = null,
                selectedRto = null,
                rtoSearchQuery = ""
            )
        }
    }

    private data class LookupResults(
        val infoResult: Resource<VehicleInfoDomain>,
        val catalogueResult: Pair<Resource<List<VehicleModel>>, Resource<List<VehicleModel>>>,
        val insurersResult: Resource<List<DropdownOption<String>>>,
        val rtoResult: Resource<List<RtoItem>>
    )

    /**
     * New car only: manufacturing year / month lists follow the registration date and an invalid
     * choice moves to the nearest valid one ([NewCarDateRules]). Other modes are returned as-is.
     */
    private fun NewCarUiState.withNewCarDateRules(): NewCarUiState {
        if (!isNewCarQuote) return this
        val registration = NewCarDateRules.parseFormDate(registrationDate) ?: return this
        val (month, year) = NewCarDateRules.clampManufacturing(manufacturingMonth, manufacturingYear, registration)
        return copy(
            manufacturingYears = NewCarDateRules.manufacturingYears(registration),
            manufacturingMonths = NewCarDateRules.manufacturingMonths(year, registration),
            manufacturingMonth = month,
            manufacturingYear = year,
            manufacturingDate = "01/$month/$year"
        )
    }

    /** Form without a usable variant or RTO id: show the error, never price a guess. */
    private fun failNewCarInput(openResults: Boolean) {
        isRefreshingQuotesInPlace = false
        failQuoteFetch(
            AppError(kind = ErrorKind.VALIDATION, message = MotorQuoteMessages.NEW_CAR_DETAILS_MISSING),
            openResults
        )
    }

    private fun VehicleInfoDomain.withFormSelections(state: NewCarUiState): VehicleInfoDomain {
        val formVariantId = state.variantId.takeIf { id -> id.isNotBlank() && id.all { it.isDigit() } }
        val formRtoId = state.selectedRtoItem?.vehicleCityId?.takeIf { it > 0 }?.toString()
            ?: state.selectedRto?.value?.takeIf { id -> id.isNotBlank() && id.all { it.isDigit() } }
        return copy(
            variantId = formVariantId ?: variantId,
            fuelType = state.fuel.ifBlank { fuelType },
            rtoCode = formRtoId ?: rtoCode,
            rtoName = state.selectedRtoItem?.rtoCity?.ifBlank { null } ?: rtoName
        )
    }

    private fun cancelQuoteLoading() {
        quoteJob?.cancel()
        quoteJob = null
        cancelPremiumPolling()
        cancelVehicleLookupJob()
        drainPendingQuoteLoadingEvents()

        initializedMode = null
        initializedCarNumber = null

        _uiState.update {
            it.copy(
                quoteState = QuoteFetchState.Idle,
                vehicleLookupState = VehicleLookupState.Idle,
                errorMessage = null
            )
        }
        sendQuoteLoadingEvent(QuoteLoadingUiEvent.CloseLoading)
    }

    private fun drainPendingQuoteLoadingEvents() {
        while (_quoteLoadingEvent.tryReceive().isSuccess) {
            // Discard stale events prior to a new request or cancellation
        }
    }

    private fun sendFormEvent(event: NewCarUiEvent) {
        viewModelScope.launch {
            _uiEvent.send(event)
        }
    }

    fun ensureQuotesLoaded() {
        val state = _uiState.value
        if (state.quotes.isNotEmpty() || state.premiumInitiate != null) return
        // Coming back from Filters / Policy Detail while an in-place re-quote is running (or just
        // failed): the list is empty on purpose. Treating that as "no quotes" injected dummy data
        // and reset the agent's CPA toggle (Insurer CPA -> Zextra Switch).
        if (isRefreshingQuotesInPlace ||
            state.quoteState is QuoteFetchState.Loading ||
            state.premiumPollStatus != null
        ) return

        // No real quotes in memory (e.g. restored after process death): never fabricate
        // premiums; send the user back to the form to fetch fresh quotes.
        sendFormEvent(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.QUOTES_EXPIRED))
        sendFormEvent(NewCarUiEvent.NavigateBackToForm)
    }

    /**
     * Generates and shares the comparison PDF for all currently checked Compare quotes
     * using the exact same [CompareQuotesMapper] + [CompareQuotePdfGenerator] pipeline
     * as the Compare screen.
     */
    fun generateAndShareComparePdf(context: Context) {
        val snapshotState = _uiState.value
        if (snapshotState.isSharingComparePdf || snapshotState.sharingQuoteId != null) return
        val selectedQuotes = snapshotState.quotes.filter { it.id in snapshotState.selectedQuotesForComparison }
        if (selectedQuotes.isEmpty()) {
            _uiState.update {
                it.copy(
                    validationAlert = QuoteValidationAlert(
                        title = "Compare Plans",
                        message = "Select atleast 1 Insurer"
                    )
                )
            }
            return
        }

        launchComparePdfShare(
            context = context,
            selectedQuotes = selectedQuotes,
            snapshotState = snapshotState,
            setLoading = { loading -> _uiState.update { it.copy(isSharingComparePdf = loading) } }
        )
    }

    /**
     * Generates and shares a 1-column comparison PDF for a single quote card
     * using the same [CompareQuotesMapper] + [CompareQuotePdfGenerator] pipeline.
     */
    fun generateAndShareSingleQuotePdf(
        context: Context,
        quote: com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
    ) {
        val snapshotState = _uiState.value
        if (snapshotState.isSharingComparePdf || snapshotState.sharingQuoteId != null) return

        launchComparePdfShare(
            context = context,
            selectedQuotes = listOf(quote),
            snapshotState = snapshotState,
            isPolicyDetailPdf = false,
            setLoading = { loading ->
                _uiState.update { it.copy(sharingQuoteId = if (loading) quote.id else null) }
            }
        )
    }

    /**
     * Generates and shares the Policy Detail PDF (`Quote Details_<CRN>.pdf`)
     * specifically from `MotorPolicyDetailScreen`.
     */
    fun generateAndSharePolicyDetailPdf(
        context: Context,
        quote: com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
    ) {
        val snapshotState = _uiState.value
        if (snapshotState.isSharingComparePdf || snapshotState.sharingQuoteId != null) return

        launchComparePdfShare(
            context = context,
            selectedQuotes = listOf(quote),
            snapshotState = snapshotState,
            isPolicyDetailPdf = true,
            setLoading = { loading ->
                _uiState.update { it.copy(sharingQuoteId = if (loading) quote.id else null) }
            }
        )
    }

    private fun launchComparePdfShare(
        context: Context,
        selectedQuotes: List<com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote>,
        snapshotState: NewCarUiState,
        isPolicyDetailPdf: Boolean = false,
        setLoading: (Boolean) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            setLoading(true)
            val result = runCatching {
                val pospInfo = if (appDataManager != null) {
                    runCatching {
                        ComparePdfPospInfo(
                            name = appDataManager.getUserName().trim(),
                            email = appDataManager.getUserEmail().trim(),
                            mobile = appDataManager.getUserMobile().trim()
                        )
                    }.getOrDefault(ComparePdfPospInfo())
                } else {
                    ComparePdfPospInfo()
                }
                val compareState = CompareQuotesMapper.map(
                    selectedQuotes = selectedQuotes,
                    uiState = snapshotState,
                    pospInfo = pospInfo
                ).copy(isPolicyDetailPdf = isPolicyDetailPdf)
                CompareQuotePdfGenerator.generateToCache(appContext, compareState)
            }
            setLoading(false)
            result.onSuccess { generated ->
                sendFormEvent(
                    NewCarUiEvent.ShareComparePdfReady(
                        uriString = generated.uri.toString(),
                        crnNumber = snapshotState.crnNumber
                    )
                )
            }.onFailure { err ->
                sendFormEvent(
                    NewCarUiEvent.ShowSnackbar(
                        err.message ?: "Unable to generate comparison PDF for sharing."
                    )
                )
            }
        }
    }

    private fun sendQuoteLoadingEvent(event: QuoteLoadingUiEvent) {
        viewModelScope.launch {
            _quoteLoadingEvent.send(event)
        }
    }

    // Last in the class body: the first connectivity value is handled at once, so every
    // property it touches must already be initialised.
    init {
        connectivityObserver?.let { observer ->
            _uiState.update { it.copy(isOnline = observer.isCurrentlyConnected()) }
            viewModelScope.launch {
                observer.isConnected.collect { connected -> onConnectivityChanged(connected) }
            }
        }
    }
}

/** Shortest time the results-screen loader stays up during an in-place re-quote. */
internal const val MIN_REFRESH_LOADER_MS = 700L

/** A CRN from the API as a number; null when blank, not a number, or not positive. */
internal fun String.toPositiveLongOrNull(): Long? = trim().toLongOrNull()?.takeIf { it > 0 }
