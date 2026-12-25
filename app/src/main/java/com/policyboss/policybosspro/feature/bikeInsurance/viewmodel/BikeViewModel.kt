package com.policyboss.policybosspro.feature.bikeInsurance.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.formatBikeRtoCode
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.resolveBikeCcRange
import com.policyboss.policybosspro.feature.bikeInsurance.data.repository.BikeInsuranceRepository
import com.policyboss.policybosspro.feature.bikeInsurance.data.repository.BikeQuoteBundle
import com.policyboss.policybosspro.feature.bikeInsurance.data.repository.BikeQuoteBundleEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesUiState
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeEntryMode
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeFilterCategory
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeFormRules
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeInsuranceData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeLoadingUiEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyType
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterState
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteList
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuotePopup
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeRenewPremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikePremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikeVehicle
import com.policyboss.policybosspro.feature.bikeInsurance.model.priceQuotes
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.RtoAutoBindResult
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.VehicleDateFormatter
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.resolveRtoAutoBind
import com.policyboss.policybosspro.feature.carInsurance.data.repository.QuoteFeedbackSubmitter
import com.policyboss.policybosspro.feature.carInsurance.model.CarBrandModelItem
import com.policyboss.policybosspro.feature.carInsurance.model.CarDetailsStep
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.ModelListState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.NavigationDirection
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteControlInfo
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteValidationAlert
import com.policyboss.policybosspro.feature.carInsurance.model.QuotesUpdatedNotice
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfPospInfo
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BikeViewModel @Inject constructor(
    private val repository: BikeInsuranceRepository,
    private val appDataManager: AppDataManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(BikeUiState())
    val uiState: StateFlow<BikeUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<BikeUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private val _loadingEvent = Channel<BikeLoadingUiEvent>(Channel.BUFFERED)
    val loadingEvent = _loadingEvent.receiveAsFlow()

    private val quoteBundle = BikeQuoteBundle(repository)
    private val feedbackSubmitter = QuoteFeedbackSubmitter(
        save = { repository.saveQuoteFeedback(it) },
        update = { id, remarks -> repository.updateQuoteFeedback(id, remarks) }
    )

    private var initializedMode: BikeEntryMode? = null
    private var initializedBikeNumber: String? = null
    private var vehicleInfo: VehicleInfoDomain? = null
    private var hasUserEditedRto = false
    private var preEditUiStateSnapshot: BikeUiState? = null
    private var pendingCpaRollback: BikeCpaRollbackSnapshot? = null
    private var cachedPospInfo: ComparePdfPospInfo = ComparePdfPospInfo()
    private var cachedSsId: Int = 0

    private var vehicleLookupJob: Job? = null
    private var modelListJob: Job? = null
    private var fuelVariantJob: Job? = null
    private var insurerJob: Job? = null
    private var rtoJob: Job? = null
    private var quoteJob: Job? = null
    private var premiumPollJob: Job? = null

    init {
        viewModelScope.launch {
            appDataManager.userSession.collect { session ->
                cachedPospInfo = ComparePdfPospInfo(
                    name = session.name,
                    email = session.email,
                    mobile = session.mobile
                )
                cachedSsId = appDataManager.getSsId().trim().toIntOrNull() ?: 0
                _uiState.update { it.copy(ssId = cachedSsId) }
            }
        }
    }

    fun initForMode(entryMode: BikeEntryMode, bikeNumber: String? = null) {
        if (initializedMode == entryMode && initializedBikeNumber == bikeNumber) return
        initializedMode = entryMode
        initializedBikeNumber = bikeNumber

        if (entryMode == BikeEntryMode.WITH_BIKE_NUMBER && !bikeNumber.isNullOrBlank()) {
            applyEntryMode(BikeEntryMode.WITH_BIKE_NUMBER, bikeNumber)
            startVehicleLookup(bikeNumber)
        } else {
            val mode = if (entryMode == BikeEntryMode.WITH_BIKE_NUMBER) BikeEntryMode.WITHOUT_BIKE_NUMBER else entryMode
            applyEntryMode(mode, null)
            loadModelList()
            loadInsurers()
            loadRtoList()
        }
    }

    private fun applyEntryMode(mode: BikeEntryMode, bikeNumber: String?) {
        cancelVehicleLookupJob()
        vehicleInfo = null
        hasUserEditedRto = false
        preEditUiStateSnapshot = null
        pendingCpaRollback = null

        val today = LocalDate.now()
        val displayToday = today.format(DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))
        // Only a new bike starts with today's date; a renewal must not get a made-up one
        val currentMonth = if (mode == BikeEntryMode.NEW_BIKE) BikeInsuranceData.months[today.monthValue - 1] else ""
        val currentYear = if (mode == BikeEntryMode.NEW_BIKE) today.year.toString() else ""

        val defaultPolicy = if (mode == BikeEntryMode.NEW_BIKE) {
            BikePolicyType.NEW_COMPREHENSIVE_1_5
        } else {
            BikePolicyType.COMPREHENSIVE
        }

        _uiState.update {
            BikeUiState(
                entryMode = mode,
                headerTitle = when (mode) {
                    BikeEntryMode.WITH_BIKE_NUMBER -> "Renew Bike"
                    BikeEntryMode.WITHOUT_BIKE_NUMBER -> "Continue without bike number"
                    BikeEntryMode.NEW_BIKE -> "New Bike"
                },
                registrationNumber = bikeNumber.orEmpty(),
                policyType = defaultPolicy,
                selectedPolicyType = defaultPolicy.displayName,
                policyTypeOptions = if (mode == BikeEntryMode.NEW_BIKE) {
                    BikeInsuranceData.newBikePolicyTypes
                } else {
                    BikeInsuranceData.renewBikePolicyTypes
                },
                hasExistingPolicy = mode != BikeEntryMode.NEW_BIKE,
                registrationDate = if (mode == BikeEntryMode.NEW_BIKE) displayToday else "",
                manufacturingMonth = currentMonth,
                manufacturingYear = currentYear,
                manufacturingYears = if (mode == BikeEntryMode.NEW_BIKE) {
                    BikeInsuranceData.newBikeYears(today)
                } else {
                    BikeInsuranceData.renewBikeYears(today)
                },
                ssId = cachedSsId,
                cpaOption = BikeCpaOption.ZEXTRA_SWITCH
            )
        }
    }

    private fun startVehicleLookup(bikeNumber: String) {
        cancelVehicleLookupJob()
        _uiState.update {
            it.copy(
                vehicleLookupState = VehicleLookupState.Loading,
                modelListState = if (it.modelListState is ModelListState.Success) it.modelListState else ModelListState.Loading
            )
        }

        vehicleLookupJob = viewModelScope.launch {
            val (infoRes, preferredRes, modelsRes, insurersRes, rtoRes) = coroutineScope {
                val info = async { repository.getVehicleInfo(bikeNumber) }
                val pref = async { repository.getPreferredMakeModels() }
                val models = async { repository.getModelList() }
                val insurers = async { repository.getPreviousInsurers() }
                val rtos = async { repository.getRtoList() }
                LookupResults(info.await(), pref.await(), models.await(), insurers.await(), rtos.await())
            }

            applyInsurersResult(insurersRes)
            applyRtoListResult(rtoRes)
            val vahanMake = (infoRes as? Resource.Success)?.data?.makeName
            applyModelCatalogue(preferredRes, modelsRes, priorityMake = vahanMake)

            when (infoRes) {
                is Resource.Success -> {
                    val v = infoRes.data
                    vehicleInfo = v
                    _uiState.update { cur ->
                        val mapped = applyVehicleInfoToState(cur, v)
                        applyRtoResolution(mapped, v, cur.rtoList)
                    }
                    val ccRange = resolveBikeCcRange(v.cubicCapacity.ifBlank { v.premiumData.vahanCubicCapacity })
                    loadFuelVariants(
                        modelId = v.modelId,
                        makeName = v.makeName,
                        ccMin = ccRange?.first,
                        ccMax = ccRange?.second
                    )
                }

                is Resource.Error -> {
                    _uiState.update { it.copy(vehicleLookupState = VehicleLookupState.Error(infoRes.appError)) }
                }
            }
        }
    }

    private fun applyVehicleInfoToState(base: BikeUiState, v: VehicleInfoDomain): BikeUiState {
        val insurerOpt = if (!v.hasExistingPolicy) {
            null
        } else {
            DropdownOption(
                value = v.previousInsurerId.ifBlank { v.previousInsurerName },
                label = v.previousInsurerName
            )
        }
        val interimRto = if (v.rtoCode.isBlank() && v.rtoName.isBlank()) null else {
            val label = listOf(v.registrationNumber, v.rtoName).filter { it.isNotBlank() }.joinToString("-")
            DropdownOption(v.rtoCode.ifBlank { v.rtoName }, label)
        }
        val defaultPolicy = BikeFormRules.defaultRenewPolicy(
            registrationDate = NewCarDateRules.parseFormDate(v.registrationDate),
            today = LocalDate.now()
        )
        return base.copy(
            policyType = defaultPolicy,
            selectedPolicyType = defaultPolicy.displayName,
            areDatesLocked = v.registrationDate.isNotBlank() &&
                v.manufacturingMonth.isNotBlank() && v.manufacturingYear.isNotBlank(),
            vehicleLookupState = VehicleLookupState.Idle,
            registrationNumber = v.registrationNumber,
            vahanData = v.vahanSummary,
            showVahanBanner = v.vahanSummary.isNotBlank(),
            customerName = v.ownerName,
            customerNameError = null,
            make = v.makeName,
            makeId = v.makeName,
            model = v.modelName,
            modelId = v.modelId.ifBlank { v.modelName },
            fuel = v.fuelType,
            fuelId = v.fuelId.ifBlank { "1" },
            variant = v.variantName,
            variantId = v.variantId.ifBlank { v.variantName },
            cubicCapacity = v.cubicCapacity,
            registrationDate = v.registrationDate,
            manufacturingMonth = v.manufacturingMonth,
            manufacturingYear = v.manufacturingYear,
            hasExistingPolicy = v.policyExpiryDate.isNotBlank() || v.previousInsurerName.isNotBlank(),
            policyExpiryDate = v.policyExpiryDate,
            selectedInsurer = insurerOpt,
            selectedRto = interimRto
        )
    }

    fun onAction(action: BikeAction) {
        when (action) {
            is BikeAction.OnRetryVehicleLookup -> {
                val reg = _uiState.value.registrationNumber.ifBlank { initializedBikeNumber.orEmpty() }
                if (reg.isNotBlank()) startVehicleLookup(reg) else continueWithoutVehicleInfo()
            }
            is BikeAction.OnCancelVehicleLookup -> {
                cancelVehicleLookupJob()
                _uiState.update { it.copy(vehicleLookupState = VehicleLookupState.Idle) }
                sendFormEvent(BikeUiEvent.NavigateBack)
            }
            is BikeAction.OnContinueWithoutVehicleInfo -> continueWithoutVehicleInfo()
            is BikeAction.OnRetryModelList -> loadModelList(forceRefresh = true)
            is BikeAction.OnRetryFuelVariants -> {
                val s = _uiState.value
                loadFuelVariants(s.sheetModelId, s.draftBrandModel?.makeName ?: s.make)
            }
            is BikeAction.OnRetryQuoteVariants -> {
                val s = _uiState.value
                loadFuelVariants(s.modelId, s.make)
            }
            is BikeAction.OnInsurerSheetOpened -> {
                if (_uiState.value.insurerOptions.isEmpty()) loadInsurers()
            }

            is BikeAction.OnCustomerNameChange -> {
                if (_uiState.value.isContinueWithBikeNumber && _uiState.value.customerName.isNotBlank() &&
                    vehicleInfo?.ownerName?.isNotBlank() == true
                ) return
                _uiState.update {
                    it.copy(
                        customerName = action.name,
                        customerNameError = if (action.name.isBlank()) "Customer name is required" else null
                    )
                }
            }

            is BikeAction.OnPincodeChange -> {
                val digits = action.pincode.filter { it.isDigit() }.take(6)
                _uiState.update {
                    it.copy(
                        pincode = digits,
                        pincodeError = null
                    )
                }
            }

            is BikeAction.OnRtoSelected -> {
                hasUserEditedRto = true
                _uiState.update {
                    it.copy(
                        selectedRto = action.option,
                        rtoSearchQuery = action.option.label,
                        rtoError = null
                    )
                }
            }

            is BikeAction.OnRtoItemSelected -> {
                hasUserEditedRto = true
                val option = DropdownOption(action.item.vehicleCityId.toString(), action.item.displayText)
                _uiState.update {
                    it.copy(
                        selectedRtoItem = action.item,
                        selectedRto = option,
                        rtoSearchQuery = action.item.displayText,
                        rtoError = null
                    )
                }
            }

            is BikeAction.OnRtoSheetOpened -> {
                if (_uiState.value.rtoList.isEmpty()) loadRtoList()
            }

            is BikeAction.OnOwnershipSelected -> {
                val defaultCpa = if (action.type == OwnershipType.COMPANY) {
                    BikeCpaOption.NO_CPA
                } else {
                    BikeCpaOption.ZEXTRA_SWITCH
                }
                _uiState.update { current ->
                    val syncedCovers = if (defaultCpa == BikeCpaOption.INSURER_CPA) {
                        current.draftQuoteFilter.selectedLiabilityCoverIds + BikeQuoteFilterData.COVER_OWNER_DRIVER_PA
                    } else {
                        current.draftQuoteFilter.selectedLiabilityCoverIds - BikeQuoteFilterData.COVER_OWNER_DRIVER_PA
                    }
                    val draft = current.draftQuoteFilter.copy(selectedLiabilityCoverIds = syncedCovers)
                        .sanitizeForOwnership(action.type == OwnershipType.COMPANY)
                    current.copy(
                        ownershipType = action.type,
                        cpaOption = defaultCpa,
                        draftQuoteFilter = draft,
                        appliedQuoteFilter = draft
                    )
                }
            }

            is BikeAction.OnPolicyTypeSelected -> handlePolicyTypeSelected(action.displayName)

            is BikeAction.OnExistingPolicyToggle -> {
                _uiState.update {
                    it.copy(
                        hasExistingPolicy = action.hasExisting,
                        hasClaim = if (!action.hasExisting) false else it.hasClaim,
                        selectedNcb = if (!action.hasExisting) DropdownOption("0", "0%") else it.selectedNcb
                    )
                }
            }

            is BikeAction.OnInsurerSelected -> _uiState.update { it.copy(selectedInsurer = action.option) }
            is BikeAction.OnTpInsurerSelected -> _uiState.update { it.copy(selectedTpInsurer = action.option) }

            is BikeAction.OpenBikeDetailsSheet -> {
                if (_uiState.value.isEditingFromResults) return
                val s = _uiState.value
                if (s.brandModels.isEmpty() || s.modelListState is ModelListState.Error) loadModelList()
                _uiState.update {
                    it.copy(
                        isBikeDetailsSheetOpen = true,
                        sheetStep = CarDetailsStep.MAKE_MODEL,
                        sheetNavigationDirection = NavigationDirection.FORWARD,
                        draftBrandModel = null,
                        draftFuel = null,
                        draftVariant = null,
                        sheetSearchQuery = ""
                    )
                }
            }

            is BikeAction.DismissBikeDetailsSheet -> _uiState.update { it.copy(isBikeDetailsSheetOpen = false) }
            is BikeAction.OnSheetStepClick -> _uiState.update {
                val direction = if (action.step.stepNumber >= it.sheetStep.stepNumber) {
                    NavigationDirection.FORWARD
                } else {
                    NavigationDirection.BACKWARD
                }
                it.copy(sheetStep = action.step, sheetNavigationDirection = direction, sheetSearchQuery = "")
            }

            is BikeAction.OnSheetBackClick -> {
                _uiState.update {
                    when (it.sheetStep) {
                        CarDetailsStep.VARIANT -> it.copy(
                            sheetStep = CarDetailsStep.FUEL,
                            sheetNavigationDirection = NavigationDirection.BACKWARD,
                            sheetSearchQuery = ""
                        )
                        CarDetailsStep.FUEL -> it.copy(
                            sheetStep = CarDetailsStep.MAKE_MODEL,
                            sheetNavigationDirection = NavigationDirection.BACKWARD,
                            sheetSearchQuery = ""
                        )
                        CarDetailsStep.MAKE_MODEL -> it.copy(isBikeDetailsSheetOpen = false)
                    }
                }
            }

            is BikeAction.OnDraftBrandModelSelected -> {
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

            is BikeAction.OnDraftFuelSelected -> _uiState.update {
                it.copy(
                    draftFuel = action.fuel,
                    draftVariant = null,
                    sheetStep = CarDetailsStep.VARIANT,
                    sheetNavigationDirection = NavigationDirection.FORWARD,
                    sheetSearchQuery = ""
                )
            }

            is BikeAction.OnDraftVariantSelected -> {
                if (BikeFormRules.isVariantBlocked(vehicleInfo, action.item.cubicCapacity)) {
                    showVahanCcAlert()
                    return
                }
                val s = _uiState.value
                val bm = s.draftBrandModel ?: s.brandModels.firstOrNull {
                    it.modelId.equals(s.modelId, ignoreCase = true)
                }
                val newMake = bm?.makeName ?: s.make
                val newModel = bm?.modelName ?: s.model
                val newModelId = bm?.modelId ?: s.modelId
                val newFuel = s.draftFuel ?: action.item.fuelType.ifBlank { s.fuel }
                val summary = "$newMake, $newModel, $newFuel, ${action.item.displayLabel}"

                _uiState.update {
                    it.copy(
                        make = newMake,
                        makeId = newMake,
                        model = newModel,
                        modelId = newModelId,
                        fuel = newFuel,
                        fuelId = action.item.fuelId.ifBlank { "1" },
                        variant = action.item.variantName,
                        variantId = action.item.variantId,
                        cubicCapacity = action.item.cubicCapacity,
                        seatingCapacity = action.item.seatingCapacity.ifBlank { "2" },
                        exShowroomPrice = action.item.exShowroomPrice,
                        bikeDetailsSummary = summary,
                        isBikeDetailsSheetOpen = false
                    )
                }
            }

            is BikeAction.OnSheetSearchQueryChange -> _uiState.update { it.copy(sheetSearchQuery = action.query) }

            is BikeAction.OnOpenDatePicker -> {
                if (action.type == DatePickerType.REGISTRATION && _uiState.value.areDatesLocked) return
                _uiState.update { it.copy(activeDatePicker = action.type) }
            }

            is BikeAction.OnDateSelected -> _uiState.update {
                when (it.activeDatePicker) {
                    DatePickerType.REGISTRATION -> {
                        val date = NewCarDateRules.parseFormDate(action.dateString)
                        it.copy(
                            registrationDate = action.dateString,
                            manufacturingMonth = date?.let { d -> BikeInsuranceData.months[d.monthValue - 1] }
                                ?: it.manufacturingMonth,
                            manufacturingYear = date?.year?.toString() ?: it.manufacturingYear,
                            activeDatePicker = null
                        )
                    }
                    DatePickerType.POLICY_EXPIRY -> it.copy(policyExpiryDate = action.dateString, activeDatePicker = null)
                    else -> it.copy(activeDatePicker = null)
                }
            }

            is BikeAction.OnDismissDatePicker -> _uiState.update { it.copy(activeDatePicker = null) }
            is BikeAction.UpdateManufacturingMonth -> {
                if (_uiState.value.areDatesLocked) return
                _uiState.update { it.copy(manufacturingMonth = action.month) }
            }
            is BikeAction.UpdateManufacturingYear -> {
                if (_uiState.value.areDatesLocked) return
                _uiState.update { s ->
                    val registration = NewCarDateRules.parseFormDate(s.registrationDate)
                    val (month, year) = if (registration != null && s.manufacturingMonth.isNotBlank()) {
                        NewCarDateRules.clampManufacturing(s.manufacturingMonth, action.year, registration)
                    } else {
                        s.manufacturingMonth to action.year
                    }
                    s.copy(manufacturingMonth = month, manufacturingYear = year)
                }
            }

            is BikeAction.OnClaimToggle -> _uiState.update {
                it.copy(
                    hasClaim = action.hasClaim,
                    selectedNcb = if (action.hasClaim) DropdownOption("0", "0%") else it.selectedNcb
                )
            }

            is BikeAction.OnNcbSelected -> _uiState.update { it.copy(selectedNcb = action.option) }
            is BikeAction.OnConsentChange -> _uiState.update { it.copy(consentGiven = action.given) }
            is BikeAction.OnNoticeForConsentClick -> sendFormEvent(
                BikeUiEvent.OpenWebView("https://www.policyboss.com/consent_aspd", "Notice for Consent")
            )

            is BikeAction.OnGetQuotesClick -> handleGetQuotes(isRetry = false)
            is BikeAction.OnRetryQuoteFetch -> handleGetQuotes(isRetry = true)
            is BikeAction.OnCancelQuoteLoading -> cancelQuoteLoading()
            is BikeAction.OnQuoteNavigationHandled -> _uiState.update { it.copy(quoteState = QuoteFetchState.Idle) }
            is BikeAction.OnDismissValidationAlert -> _uiState.update { it.copy(validationAlert = null) }
            is BikeAction.OnLeaveQuoteResults -> cancelInPlaceQuoteWork()
            is BikeAction.OnEditFromResultsClick -> {
                cancelInPlaceQuoteWork()
                preEditUiStateSnapshot = _uiState.value
                _uiState.update { it.copy(isEditingFromResults = true) }
            }
            is BikeAction.OnCancelEditFromResults -> {
                val snap = preEditUiStateSnapshot
                preEditUiStateSnapshot = null
                _uiState.update { cur ->
                    (snap ?: cur).copy(isEditingFromResults = false, validationAlert = null)
                }
            }

            is BikeAction.OnSelectCpaOption -> handleCpaOptionSelected(action.option)
            is BikeAction.OnOpenRemoveZextraSheet -> _uiState.update { it.copy(showRemoveZextraSheet = true) }
            is BikeAction.OnDismissRemoveZextraSheet -> _uiState.update { it.copy(showRemoveZextraSheet = false) }
            is BikeAction.OnConfirmZextraOptOut -> {
                _uiState.update { it.copy(showRemoveZextraSheet = false) }
                applyCpaOption(BikeCpaOption.NO_CPA)
            }
            is BikeAction.OnConfirmRemoveZextraBundle -> {
                val current = _uiState.value.cpaOption
                _uiState.update { it.copy(showRemoveZextraSheet = false) }
                if (action.option != current) {
                    applyCpaOption(action.option)
                }
            }
            is BikeAction.OnConfirmQuotePopup -> {
                val popup = _uiState.value.activeQuotePopup ?: return
                _uiState.update { it.copy(activeQuotePopup = null) }
                when (popup) {
                    is BikeQuotePopup.ZextraBundleConsent -> applyCpaOption(popup.target)
                    is BikeQuotePopup.NoCpaConsent -> applyCpaOption(popup.target)
                }
            }
            is BikeAction.OnDismissQuotePopup -> _uiState.update { it.copy(activeQuotePopup = null) }
            is BikeAction.OnSelectSortOrder -> _uiState.update {
                it.copy(
                    sortOrder = action.sortOrder,
                    showSortSheet = false,
                    scrollToTopTrigger = it.scrollToTopTrigger + 1,
                    scrollToTopImmediate = false
                )
            }
            is BikeAction.OnShowSortSheet -> _uiState.update { it.copy(showSortSheet = action.show) }
            is BikeAction.OnRequestBuyNow -> _uiState.update { it.copy(buyNowConfirmQuote = action.quote) }
            is BikeAction.OnDismissBuyNow -> _uiState.update { it.copy(buyNowConfirmQuote = null) }
            is BikeAction.OnShowFeedbackDialog -> _uiState.update { it.copy(showFeedbackDialog = action.show) }
            is BikeAction.OnFeedbackRatingChange -> _uiState.update { it.copy(feedbackRating = action.rating) }
            is BikeAction.OnFeedbackTextChange -> _uiState.update { it.copy(feedbackText = action.text) }
            is BikeAction.OnSubmitFeedback -> submitFeedback()
            is BikeAction.OnConsumeQuotesUpdatedNotice -> _uiState.update { it.copy(quotesUpdatedNotice = null) }
            is BikeAction.OnToggleCompareQuote -> {
                val current = _uiState.value.selectedCompareQuoteIds
                if (action.quoteId in current) {
                    _uiState.update { it.copy(selectedCompareQuoteIds = current - action.quoteId) }
                } else if (current.size >= 3) {
                    sendFormEvent(BikeUiEvent.ShowSnackbar("You can compare up to 3 quotes at a time."))
                } else {
                    _uiState.update { it.copy(selectedCompareQuoteIds = current + action.quoteId) }
                }
            }
            is BikeAction.OnClearCompareSelection -> _uiState.update { it.copy(selectedCompareQuoteIds = emptySet()) }
            is BikeAction.OnOpenPolicyDetail -> _uiState.update { it.copy(selectedPolicyDetailQuoteId = action.quoteId) }
            is BikeAction.OnRetryQuoteRefresh -> {
                if (_uiState.value.isQuoteRefreshFailed) runQuoteBundle(openResults = false)
            }
            is BikeAction.OnControlHeaderClick -> _uiState.update {
                it.copy(activeControlInfo = QuoteControlInfo(action.title, ""))
            }
            is BikeAction.OnDismissControlInfo -> _uiState.update { it.copy(activeControlInfo = null) }

            is BikeAction.OnPickQuoteVariant -> {
                if (action.item.variantId.equals(_uiState.value.variantId, ignoreCase = true)) return
                if (BikeFormRules.isVariantBlocked(vehicleInfo, action.item.cubicCapacity)) {
                    showVahanCcAlert()
                    return
                }
                _uiState.update { it.copy(pendingQuoteVariant = action.item, showVariantConfirmDialog = true) }
            }
            is BikeAction.OnDismissQuoteVariantConfirm -> _uiState.update {
                it.copy(pendingQuoteVariant = null, showVariantConfirmDialog = false)
            }
            is BikeAction.OnConfirmQuoteVariantChange -> {
                val v = _uiState.value.pendingQuoteVariant ?: return
                _uiState.update { s ->
                    val summary = "${s.make}, ${s.model}, ${v.fuelType.ifBlank { s.fuel }}, ${v.displayLabel}"
                    s.copy(
                        variant = v.variantName,
                        variantId = v.variantId,
                        fuel = v.fuelType.ifBlank { s.fuel },
                        fuelId = v.fuelId.ifBlank { s.fuelId },
                        cubicCapacity = v.cubicCapacity,
                        exShowroomPrice = v.exShowroomPrice,
                        bikeDetailsSummary = summary,
                        pendingQuoteVariant = null,
                        showVariantConfirmDialog = false,
                        isVariantRestart = true,
                        requestCrn = 0,
                        requestSearchReference = ""
                    )
                }
                runQuoteBundle(openResults = false)
            }

            is BikeAction.OpenFilterScreen -> {
                _uiState.update {
                    it.copy(
                        selectedFilterCategory = it.coerceFilterCategory(action.category),
                        draftQuoteFilter = it.appliedQuoteFilter
                    )
                }
            }
            is BikeAction.OnSelectFilterCategory -> _uiState.update {
                it.copy(selectedFilterCategory = it.coerceFilterCategory(action.category))
            }
            is BikeAction.OnUpdateDraftIdv -> _uiState.update {
                val clamped = action.idv.coerceIn(it.draftQuoteFilter.minIdv, it.draftQuoteFilter.maxIdv)
                it.copy(
                    draftQuoteFilter = it.draftQuoteFilter.copy(
                        selectedIdv = clamped,
                        isIdvExplicitlyChanged = true
                    )
                )
            }
            is BikeAction.OnToggleDraftAddOn -> _uiState.update {
                val set = it.draftQuoteFilter.selectedAddOnIds
                val updated = if (action.addOnId in set) set - action.addOnId else set + action.addOnId
                it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(selectedAddOnIds = updated))
            }
            is BikeAction.OnToggleSelectAllAddOns -> _uiState.update {
                val updated = if (action.selectAll) {
                    BikeQuoteFilterData.addOnItems.map { item -> item.id }.toSet()
                } else {
                    emptySet()
                }
                it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(selectedAddOnIds = updated))
            }
            is BikeAction.OnToggleDraftLiabilityCover -> _uiState.update {
                if (it.isCompany && action.coverId == BikeQuoteFilterData.COVER_OWNER_DRIVER_PA) return@update it
                val cur = it.draftQuoteFilter.selectedLiabilityCoverIds
                val next = if (action.coverId in cur) cur - action.coverId else cur + action.coverId
                it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(selectedLiabilityCoverIds = next))
            }
            is BikeAction.OnSelectDraftOccupantPaCover -> _uiState.update {
                it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(selectedOccupantPaCover = action.option))
            }
            is BikeAction.OnUpdateDraftElectricalAccessories -> {
                val digits = action.amount.filter { it.isDigit() }.take(6)
                _uiState.update {
                    it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(electricalAccessoriesAmount = digits.ifBlank { "0" }))
                }
            }
            is BikeAction.OnUpdateDraftNonElectricalAccessories -> {
                val digits = action.amount.filter { it.isDigit() }.take(6)
                _uiState.update {
                    it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(nonElectricalAccessoriesAmount = digits.ifBlank { "0" }))
                }
            }
            is BikeAction.OnUpdateDraftAntiTheft -> _uiState.update {
                it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(antiTheftDevice = action.enabled))
            }
            is BikeAction.OnSelectDraftVoluntaryExcess -> _uiState.update {
                it.copy(draftQuoteFilter = it.draftQuoteFilter.copy(voluntaryExcess = action.option))
            }
            is BikeAction.DiscardDraftFilter -> _uiState.update { it.copy(draftQuoteFilter = it.appliedQuoteFilter) }
            is BikeAction.ResetCurrentFilterCategory -> resetCurrentFilterCategory()
            is BikeAction.ApplyFilter -> handleApplyFilter()
        }
    }

    private fun showVahanCcAlert() {
        _uiState.update {
            it.copy(
                validationAlert = QuoteValidationAlert(
                    title = MotorQuoteMessages.TITLE_VAHAN_CC_ALERT,
                    message = MotorQuoteMessages.VAHAN_CC_ALERT,
                    confirmLabel = "Close"
                )
            )
        }
    }

    private fun submitFeedback() {
        val s = _uiState.value
        if (s.isSubmittingFeedback) return
        if (s.requestSearchReference.isBlank()) {
            sendFormEvent(BikeUiEvent.ShowSnackbar(MotorQuoteMessages.FEEDBACK_FAILED))
            return
        }
        _uiState.update { it.copy(showFeedbackDialog = false, isSubmittingFeedback = true) }
        viewModelScope.launch {
            val isSaved = feedbackSubmitter.submit(
                feedback = QuoteFeedback(
                    customerName = s.customerName.trim(),
                    crn = s.requestCrn,
                    searchReferenceNumber = s.requestSearchReference,
                    isPositive = QuoteFeedback.isPositiveRating(s.feedbackRating)
                ),
                remarks = s.feedbackText
            )
            if (isSaved) {
                _uiState.update { it.copy(isSubmittingFeedback = false, feedbackRating = 0, feedbackText = "") }
                sendFormEvent(BikeUiEvent.ShowSnackbar(MotorQuoteMessages.FEEDBACK_THANKS))
            } else {
                // The dialog comes back with the agent's rating and comment still in it
                _uiState.update { it.copy(isSubmittingFeedback = false, showFeedbackDialog = true) }
                sendFormEvent(BikeUiEvent.ShowSnackbar(MotorQuoteMessages.FEEDBACK_FAILED))
            }
        }
    }

    private fun handlePolicyTypeSelected(displayName: String) {
        val current = _uiState.value
        val nextPolicyType = BikePolicyType.fromDisplayName(displayName, isNewBike = current.isNewBike)
        val nextCpa = when {
            current.isCompany -> BikeCpaOption.NO_CPA
            nextPolicyType.isTpOnly -> BikeCpaOption.ZEXTRA_SWITCH
            current.cpaOption == BikeCpaOption.ZEXTRA_PLUS && nextPolicyType != BikePolicyType.NEW_COMPREHENSIVE_1_5 -> BikeCpaOption.ZEXTRA_SWITCH
            else -> current.cpaOption
        }

        val shouldClearPincode = nextPolicyType != BikePolicyType.NEW_COMPREHENSIVE_1_5

        _uiState.update { s ->
            val sanitizedDraft = if (nextPolicyType.isTpOnly) {
                s.draftQuoteFilter.resetForTpOnly().copy(selectedAddOnIds = emptySet())
            } else {
                s.draftQuoteFilter
            }
            s.copy(
                policyType = nextPolicyType,
                selectedPolicyType = nextPolicyType.displayName,
                pincode = if (shouldClearPincode) "" else s.pincode,
                pincodeError = if (shouldClearPincode) null else s.pincodeError,
                cpaOption = nextCpa,
                draftQuoteFilter = sanitizedDraft,
                appliedQuoteFilter = sanitizedDraft
            )
        }
    }

    private fun resetCurrentFilterCategory() {
        _uiState.update { state ->
            val cat = state.coerceFilterCategory(state.selectedFilterCategory)
            val d = state.draftQuoteFilter
            val reset = when (cat) {
                BikeFilterCategory.SET_IDV -> d.copy(selectedIdv = d.defaultIdv, isIdvExplicitlyChanged = false)
                BikeFilterCategory.ADD_ONS -> d.copy(selectedAddOnIds = emptySet())
                BikeFilterCategory.ADDITIONAL_COVER -> d.copy(
                    selectedLiabilityCoverIds = if (state.cpaOption == BikeCpaOption.INSURER_CPA && !state.isCompany) {
                        setOf(BikeQuoteFilterData.COVER_OWNER_DRIVER_PA)
                    } else {
                        emptySet()
                    },
                    selectedOccupantPaCover = "No",
                    electricalAccessoriesAmount = "0",
                    nonElectricalAccessoriesAmount = "0"
                )
                BikeFilterCategory.DISCOUNTS -> d.copy(antiTheftDevice = false, voluntaryExcess = "No")
            }
            state.copy(draftQuoteFilter = reset)
        }
    }

    private fun handleApplyFilter() {
        val state = _uiState.value
        if (!state.draftQuoteFilter.isAccessoriesValid) {
            sendFormEvent(BikeUiEvent.ShowSnackbar("Accessories value must be between ₹5,000 and ₹50,000 (or 0)."))
            return
        }
        val addonsChanged = state.draftQuoteFilter.selectedAddOnIds != state.appliedQuoteFilter.selectedAddOnIds
        val resolvedCpa = if (!state.isCompany && !state.isOdOnlyFilter) {
            if (state.draftQuoteFilter.isOwnerDriverPaSelected) {
                BikeCpaOption.INSURER_CPA
            } else if (state.cpaOption == BikeCpaOption.INSURER_CPA) {
                BikeCpaOption.NO_CPA
            } else {
                state.cpaOption
            }
        } else {
            state.cpaOption
        }

        _uiState.update { s ->
            val nextDraft = s.draftQuoteFilter
            val updatedState = s.copy(appliedQuoteFilter = nextDraft, cpaOption = resolvedCpa)
            val updatedQuotes = updatedState.priceQuotes(s.quoteList?.quotes ?: s.quotes)
            updatedState.copy(
                quotes = updatedQuotes,
                scrollToTopTrigger = s.scrollToTopTrigger + 1,
                scrollToTopImmediate = true
            )
        }

        if (addonsChanged && state.requestSearchReference.isNotBlank()) {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshingQuotesInPlace = true, quoteRefreshError = null) }
                val saveRes = repository.saveAddonFilter(
                    searchReferenceNumber = state.requestSearchReference,
                    selectedAddOnIds = state.draftQuoteFilter.selectedAddOnIds
                )
                if (saveRes is Resource.Error) {
                    _uiState.update { it.copy(isRefreshingQuotesInPlace = false) }
                    sendFormEvent(BikeUiEvent.ShowSnackbar(saveRes.message))
                } else {
                    runQuoteBundle(openResults = false)
                }
            }
        } else {
            runQuoteBundle(openResults = false)
        }
    }

    private fun handleCpaOptionSelected(option: BikeCpaOption) {
        val current = _uiState.value
        if (current.isCompany || current.cpaOption == option) return
        when (option) {
            BikeCpaOption.ZEXTRA_SWITCH -> _uiState.update {
                it.copy(activeQuotePopup = BikeQuotePopup.ZextraBundleConsent(option))
            }
            BikeCpaOption.NO_CPA -> _uiState.update {
                it.copy(activeQuotePopup = BikeQuotePopup.NoCpaConsent(option))
            }
            BikeCpaOption.ZEXTRA_PLUS, BikeCpaOption.INSURER_CPA -> applyCpaOption(option)
        }
    }

    private fun applyCpaOption(option: BikeCpaOption) {
        val before = _uiState.value
        if (before.isCompany || before.cpaOption == option) return
        pendingCpaRollback = BikeCpaRollbackSnapshot(
            cpaOption = before.cpaOption,
            draftLiabilityIds = before.draftQuoteFilter.selectedLiabilityCoverIds,
            appliedLiabilityIds = before.appliedQuoteFilter.selectedLiabilityCoverIds,
            draftAddOnIds = before.draftQuoteFilter.selectedAddOnIds,
            appliedAddOnIds = before.appliedQuoteFilter.selectedAddOnIds,
            requestCrn = before.requestCrn,
            requestSearchReference = before.requestSearchReference
        )

        val switchingZextraPlusBoundary =
            option == BikeCpaOption.ZEXTRA_PLUS || before.cpaOption == BikeCpaOption.ZEXTRA_PLUS
        val dropRsa = option == BikeCpaOption.ZEXTRA_SWITCH

        _uiState.update { s ->
            val nextCovers = if (option == BikeCpaOption.INSURER_CPA && !s.isCompany) {
                s.appliedQuoteFilter.selectedLiabilityCoverIds + BikeQuoteFilterData.COVER_OWNER_DRIVER_PA
            } else {
                s.appliedQuoteFilter.selectedLiabilityCoverIds - BikeQuoteFilterData.COVER_OWNER_DRIVER_PA
            }
            val nextDraft = s.draftQuoteFilter.copy(
                selectedLiabilityCoverIds = nextCovers,
                selectedAddOnIds = if (dropRsa) {
                    s.draftQuoteFilter.selectedAddOnIds - BikeQuoteFilterData.ROAD_ASSIST_ADDON_ID
                } else {
                    s.draftQuoteFilter.selectedAddOnIds
                }
            )
            val nextApplied = s.appliedQuoteFilter.copy(
                selectedLiabilityCoverIds = nextCovers,
                selectedAddOnIds = if (dropRsa) {
                    s.appliedQuoteFilter.selectedAddOnIds - BikeQuoteFilterData.ROAD_ASSIST_ADDON_ID
                } else {
                    s.appliedQuoteFilter.selectedAddOnIds
                }
            )
            s.copy(
                cpaOption = option,
                draftQuoteFilter = nextDraft,
                appliedQuoteFilter = nextApplied,
                requestCrn = if (switchingZextraPlusBoundary) 0L else s.requestCrn,
                scrollToTopTrigger = s.scrollToTopTrigger + 1,
                scrollToTopImmediate = false
            )
        }

        val after = _uiState.value
        val leavingZextraPlus = before.cpaOption == BikeCpaOption.ZEXTRA_PLUS && option != BikeCpaOption.ZEXTRA_PLUS
        val quoteFlags = BikeQuoteModeFlags(
            quoteZextraSwitch = leavingZextraPlus && option == BikeCpaOption.ZEXTRA_SWITCH,
            quoteInsurerCpa = leavingZextraPlus && option == BikeCpaOption.INSURER_CPA,
            quoteNoCpa = leavingZextraPlus && option == BikeCpaOption.NO_CPA
        )

        if (!switchingZextraPlusBoundary && after.requestSearchReference.isNotBlank()) {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshingQuotesInPlace = true, quoteRefreshError = null) }
                val saveRes = repository.saveBundleCpaOption(
                    searchReferenceNumber = after.requestSearchReference,
                    isBundleCpaRsa = option == BikeCpaOption.ZEXTRA_SWITCH,
                    isOptedStandaloneCpa = option == BikeCpaOption.INSURER_CPA,
                    paOwnerDriverSi = if (option == BikeCpaOption.INSURER_CPA || option == BikeCpaOption.ZEXTRA_SWITCH) 1_500_000 else 0,
                    selectedAddOnIds = after.appliedQuoteFilter.selectedAddOnIds
                )
                if (saveRes is Resource.Error) {
                    rollbackCpaIfPending()
                    _uiState.update { it.copy(isRefreshingQuotesInPlace = false) }
                    sendFormEvent(BikeUiEvent.ShowSnackbar(saveRes.message))
                } else {
                    runQuoteBundle(openResults = false, modeFlags = quoteFlags)
                }
            }
        } else {
            runQuoteBundle(openResults = false, modeFlags = quoteFlags)
        }
    }

    private fun handleGetQuotes(isRetry: Boolean) {
        val state = _uiState.value
        if (quoteJob?.isActive == true || state.quoteState is QuoteFetchState.Loading) return

        if (!state.isFormValid) {
            _uiState.update { cur ->
                cur.copy(
                    customerNameError = if (cur.customerName.isBlank()) "Customer name is required" else cur.customerNameError,
                    pincodeError = if (cur.shouldShowPincode) {
                        when {
                            cur.pincode.isBlank() -> "Please enter pincode"
                            !BikeUiState.PINCODE_REGEX.matches(cur.pincode.trim()) -> "Please enter valid pincode"
                            else -> null
                        }
                    } else {
                        null
                    },
                    rtoError = if (!cur.hasValidRtoSelection) "Please select a valid RTO from the dropdown" else cur.rtoError
                )
            }
            sendFormEvent(BikeUiEvent.ShowSnackbar(MotorQuoteMessages.FILL_MANDATORY_FIELDS))
            return
        }

        val dateError = NewCarDateRules.parseFormDate(state.registrationDate)
            ?.takeUnless { state.areDatesLocked }
            ?.let { NewCarDateRules.manufacturingError(state.manufacturingMonth, state.manufacturingYear, it) }
        if (dateError != null) {
            _uiState.update {
                it.copy(
                    validationAlert = QuoteValidationAlert(
                        title = MotorQuoteMessages.TITLE_VALIDATION,
                        message = dateError
                    )
                )
            }
            return
        }

        preEditUiStateSnapshot = null
        pendingCpaRollback = null
        _uiState.update { s ->
            val defaultCpa = if (s.isCompany) BikeCpaOption.NO_CPA else BikeCpaOption.ZEXTRA_SWITCH
            val cleanedCovers = s.draftQuoteFilter.selectedLiabilityCoverIds - BikeQuoteFilterData.COVER_OWNER_DRIVER_PA
            val cleanedDraft = s.draftQuoteFilter.copy(selectedLiabilityCoverIds = cleanedCovers)
            val cleanedApplied = s.appliedQuoteFilter.copy(selectedLiabilityCoverIds = cleanedCovers)
            s.copy(
                quoteState = QuoteFetchState.Loading,
                isEditingFromResults = false,
                errorMessage = null,
                validationAlert = null,
                quotes = emptyList(),
                declinedInsurers = emptyList(),
                selectedCompareQuoteIds = emptySet(),
                cpaOption = defaultCpa,
                hasBundlePaymentDone = false,
                draftQuoteFilter = cleanedDraft,
                appliedQuoteFilter = cleanedApplied,
                requestCrn = if (s.isEditingFromResults || isRetry) s.requestCrn else 0,
                requestSearchReference = if (s.isEditingFromResults || isRetry) s.requestSearchReference else ""
            )
        }

        if (!isRetry) sendFormEvent(BikeUiEvent.NavigateToQuoteLoading)
        runQuoteBundle(openResults = true)
    }

    private fun runQuoteBundle(
        openResults: Boolean,
        modeFlags: BikeQuoteModeFlags = BikeQuoteModeFlags()
    ) {
        val state = _uiState.value
        quoteJob?.cancel()
        cancelPremiumPolling()
        val variantId = state.variantId.toIntOrNull() ?: vehicleInfo?.variantId?.toIntOrNull() ?: 0
        val rtoId = state.selectedRtoItem?.vehicleCityId
            ?: state.selectedRto?.value?.toIntOrNull()
            ?: vehicleInfo?.rtoCode?.toIntOrNull()
            ?: 0
        if (variantId <= 0 || rtoId <= 0) {
            rollbackCpaIfPending()
            val message = MotorQuoteMessages.VEHICLE_DETAILS_MISSING
            _uiState.update { s ->
                s.copy(
                    quoteState = if (openResults) QuoteFetchState.Error(message) else s.quoteState,
                    isRefreshingQuotesInPlace = false,
                    quoteRefreshError = if (openResults) null else message,
                    errorMessage = message
                )
            }
            return
        }
        isRefreshingState(openResults, true)

        val flow = if (state.isNewBike) {
            val rtoCode = state.selectedRtoItem?.vehicleCityRtoCode
                ?: state.selectedRto?.label?.substringBefore(" ").orEmpty()
            val input = NewBikePremiumInput(
                vehicle = NewBikeVehicle(
                    variantId = variantId,
                    rtoId = rtoId,
                    rtoCode = rtoCode,
                    registrationDate = state.registrationDate,
                    manufacturingMonth = state.manufacturingMonth,
                    manufacturingYear = state.manufacturingYear,
                    fuelType = state.fuel
                ),
                customerName = state.customerName,
                permanentPincode = if (state.shouldShowPincode) state.pincode.trim() else "",
                ownershipType = state.ownershipType,
                policyType = state.policyType,
                tpInsurerId = state.selectedTpInsurer?.value.orEmpty(),
                crn = state.requestCrn,
                prevCrn = if (state.requestCrn > 0) state.requestCrn else null,
                searchReferenceNumber = state.requestSearchReference,
                isPaOd = !state.isCompany && state.cpaOption == BikeCpaOption.INSURER_CPA,
                isOptedStandaloneCpa = !state.isCompany && state.cpaOption == BikeCpaOption.INSURER_CPA,
                isBundleCpaRsa = !state.isCompany && state.cpaOption == BikeCpaOption.ZEXTRA_SWITCH,
                isZextraPlus = !state.isCompany && state.cpaOption == BikeCpaOption.ZEXTRA_PLUS,
                isZextraPaymentDone = state.hasBundlePaymentDone,
                quoteZextraSwitch = modeFlags.quoteZextraSwitch,
                quoteInsurerCpa = modeFlags.quoteInsurerCpa,
                quoteNoCpa = modeFlags.quoteNoCpa,
                isLlOccupants = state.appliedQuoteFilter.isOccupantsLlSelected,
                isPaOccupants = state.appliedQuoteFilter.selectedOccupantPaCover != "No",
                paUnnamedPassengerSi = BikeQuoteFilterData.occupantPaToApiAmount(state.appliedQuoteFilter.selectedOccupantPaCover),
                electricalAccessory = state.appliedQuoteFilter.electricalAmountInt,
                nonElectricalAccessory = state.appliedQuoteFilter.nonElectricalAmountInt,
                vehicleExpectedIdv = state.appliedQuoteFilter.selectedIdv.toInt(),
                isIdvExplicitlyChanged = state.appliedQuoteFilter.isIdvExplicitlyChanged,
                addonApplied = state.appliedQuoteFilter.selectedAddOnIds.isNotEmpty(),
                isAntitheftFit = state.appliedQuoteFilter.antiTheftDevice,
                voluntaryDeductible = BikeQuoteFilterData.voluntaryExcessToApiAmount(state.appliedQuoteFilter.voluntaryExcess)
            )
            quoteBundle.runNewBike(input)
        } else {
            val baseVehicle = vehicleInfo ?: buildManualVehicleDomain(state)
            val resolvedVehicle = baseVehicle.copy(
                variantId = variantId.toString(),
                fuelType = state.fuel.ifBlank { baseVehicle.fuelType },
                rtoCode = rtoId.toString(),
                rtoName = state.selectedRtoItem?.rtoCity ?: baseVehicle.rtoName,
                registrationDate = state.registrationDate,
                manufacturingMonth = state.manufacturingMonth,
                manufacturingYear = state.manufacturingYear
            )
            val input = BikeRenewPremiumInput(
                vehicle = resolvedVehicle,
                customerName = state.customerName,
                ownershipType = state.ownershipType,
                policyType = state.policyType,
                ncbPercent = state.selectedNcb?.value ?: "0",
                policyExpiryDate = if (state.shouldShowExpiryDate) state.policyExpiryDate else "",
                previousInsurerId = if (state.shouldShowPreviousInsurer) state.selectedInsurer?.value.orEmpty() else "",
                tpInsurerId = state.selectedTpInsurer?.value.orEmpty(),
                hasExistingPolicy = state.hasExistingPolicy,
                hasClaim = state.hasClaim,
                crn = state.requestCrn,
                prevCrn = if (state.requestCrn > 0) state.requestCrn else null,
                searchReferenceNumber = state.requestSearchReference,
                isPaOd = !state.isCompany && state.cpaOption == BikeCpaOption.INSURER_CPA,
                isOptedStandaloneCpa = !state.isCompany && state.cpaOption == BikeCpaOption.INSURER_CPA,
                isBundleCpaRsa = !state.isCompany && state.cpaOption == BikeCpaOption.ZEXTRA_SWITCH,
                isZextraPaymentDone = state.hasBundlePaymentDone,
                isLlOccupants = state.appliedQuoteFilter.isOccupantsLlSelected,
                isPaOccupants = state.appliedQuoteFilter.selectedOccupantPaCover != "No",
                paUnnamedPassengerSi = BikeQuoteFilterData.occupantPaToApiAmount(state.appliedQuoteFilter.selectedOccupantPaCover),
                electricalAccessory = state.appliedQuoteFilter.electricalAmountInt,
                nonElectricalAccessory = state.appliedQuoteFilter.nonElectricalAmountInt,
                vehicleExpectedIdv = state.appliedQuoteFilter.selectedIdv.toInt(),
                isIdvExplicitlyChanged = state.appliedQuoteFilter.isIdvExplicitlyChanged,
                addonApplied = state.appliedQuoteFilter.selectedAddOnIds.isNotEmpty(),
                isAntitheftFit = state.appliedQuoteFilter.antiTheftDevice,
                voluntaryDeductible = BikeQuoteFilterData.voluntaryExcessToApiAmount(state.appliedQuoteFilter.voluntaryExcess)
            )
            quoteBundle.runRenew(input)
        }

        val firstAnswer = CompletableDeferred<Unit>()
        val pollJob = viewModelScope.launch {
            try {
                var initiatedSrn = ""
                var isFirst = true
                flow.collect { event ->
                    when (event) {
                        is BikeQuoteBundleEvent.Initiated -> {
                            initiatedSrn = event.result.requestUniqueId
                            val crnNum = event.result.crn.toLongOrNull() ?: _uiState.value.requestCrn
                            _uiState.update { s ->
                                s.copy(
                                    crnNumber = event.result.crn.ifBlank { s.crnNumber },
                                    requestCrn = crnNum,
                                    requestSearchReference = event.result.requestUniqueId,
                                    isVariantRestart = false
                                )
                            }
                        }

                        is BikeQuoteBundleEvent.Summary -> {
                            _uiState.update { it.copy(premiumProgress = event.progress) }
                        }

                        is BikeQuoteBundleEvent.Quotes -> {
                            pendingCpaRollback = null
                            applyQuotesSnapshot(event.list, event.status, initiatedSrn, isFirst, openResults)
                            isFirst = false
                            firstAnswer.complete(Unit)
                        }

                        is BikeQuoteBundleEvent.ValidationFailed -> {
                            rollbackCpaIfPending()
                            _uiState.update { s ->
                                s.copy(
                                    quoteState = QuoteFetchState.Idle,
                                    isRefreshingQuotesInPlace = false,
                                    validationAlert = QuoteValidationAlert(
                                        title = event.title,
                                        message = event.message,
                                        referenceToken = event.referenceToken
                                    )
                                )
                            }
                            if (openResults) sendLoadingEvent(BikeLoadingUiEvent.CloseLoading)
                            firstAnswer.complete(Unit)
                        }

                        is BikeQuoteBundleEvent.Failed -> {
                            rollbackCpaIfPending()
                            _uiState.update { s ->
                                s.copy(
                                    quoteState = if (openResults) QuoteFetchState.Error(event.error) else s.quoteState,
                                    isRefreshingQuotesInPlace = false,
                                    quoteRefreshError = if (!openResults) event.error.message else null,
                                    errorMessage = event.error.message
                                )
                            }
                            firstAnswer.complete(Unit)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                rollbackCpaIfPending()
                val err = ErrorMessages.forThrowable(e)
                _uiState.update { s ->
                    s.copy(
                        quoteState = if (openResults) QuoteFetchState.Error(err) else s.quoteState,
                        isRefreshingQuotesInPlace = false,
                        quoteRefreshError = if (!openResults) err.message else null
                    )
                }
                firstAnswer.complete(Unit)
            }
        }
        premiumPollJob = pollJob
        quoteJob = viewModelScope.launch {
            firstAnswer.await()
            if (openResults && _uiState.value.quoteState !is QuoteFetchState.Error &&
                _uiState.value.validationAlert == null
            ) {
                val srn = _uiState.value.requestSearchReference
                sendLoadingEvent(BikeLoadingUiEvent.NavigateToQuotes(srn, null))
            }
        }
    }

    private fun applyQuotesSnapshot(
        list: BikeQuoteList,
        status: PremiumPollStatus,
        srn: String,
        isFirst: Boolean,
        openResults: Boolean
    ) {
        val validUpto = LocalDateTime.now().plusDays(1)
            .withHour(23).withMinute(59).withSecond(59)
            .format(DateTimeFormatter.ofPattern("dd MMM, yyyy HH:mm:ss", Locale.ENGLISH))

        _uiState.update { s ->
            val priced = s.priceQuotes(list.quotes)
            val minIdv = list.minIdv.takeIf { it > 0 }?.toFloat() ?: s.draftQuoteFilter.minIdv
            val maxIdv = list.maxIdv.takeIf { it > 0 }?.toFloat() ?: s.draftQuoteFilter.maxIdv
            val defaultIdv = priced.firstOrNull()?.idvValue?.takeIf { it > 0 }?.toFloat()
                ?: minIdv
            val nextDraftFilter = if (!s.appliedQuoteFilter.isIdvExplicitlyChanged) {
                s.draftQuoteFilter.copy(minIdv = minIdv, maxIdv = maxIdv, defaultIdv = defaultIdv, selectedIdv = defaultIdv)
            } else {
                s.draftQuoteFilter.copy(minIdv = minIdv, maxIdv = maxIdv)
            }
            val nextAppliedFilter = if (!s.appliedQuoteFilter.isIdvExplicitlyChanged) {
                s.appliedQuoteFilter.copy(minIdv = minIdv, maxIdv = maxIdv, defaultIdv = defaultIdv, selectedIdv = defaultIdv)
            } else {
                s.appliedQuoteFilter.copy(minIdv = minIdv, maxIdv = maxIdv)
            }
            s.copy(
                quoteState = if (openResults) QuoteFetchState.Success(srn, null, priced.size) else s.quoteState,
                crnNumber = list.crn.ifBlank { s.crnNumber },
                quoteValidUpto = validUpto,
                apiNewNcbPercent = list.newNcbPercent ?: s.apiNewNcbPercent,
                quotes = priced,
                declinedInsurers = list.declinedInsurers,
                premiumProgress = list.progress,
                premiumPollStatus = status,
                quoteList = list,
                isRefreshingQuotesInPlace = false,
                quoteRefreshError = null,
                draftQuoteFilter = nextDraftFilter,
                appliedQuoteFilter = nextAppliedFilter,
                quotesUpdatedNotice = if (!openResults && isFirst) {
                    QuotesUpdatedNotice(MotorQuoteMessages.QUOTES_UPDATED, System.currentTimeMillis())
                } else {
                    s.quotesUpdatedNotice
                }
            )
        }
    }

    private fun buildManualVehicleDomain(state: BikeUiState): VehicleInfoDomain {
        val rtoId = state.selectedRtoItem?.vehicleCityId?.toString() ?: state.selectedRto?.value.orEmpty()
        val rtoCode = state.selectedRtoItem?.vehicleCityRtoCode
            ?: state.selectedRto?.label?.substringBefore(" ").orEmpty()
        val regNo = state.registrationNumber.ifBlank {
            formatBikeRtoCode(rtoCode).takeIf { it.isNotBlank() }?.let { "$it-AA-1234" }.orEmpty()
        }
        return VehicleInfoDomain(
            registrationNumber = regNo,
            vahanSummary = "",
            ownerName = state.customerName,
            makeName = state.make,
            modelName = state.model,
            variantName = state.variant,
            fuelType = state.fuel,
            modelId = state.modelId,
            variantId = state.variantId,
            fuelId = state.fuelId,
            cubicCapacity = state.cubicCapacity,
            rtoCode = rtoId,
            rtoName = state.selectedRtoItem?.rtoCity.orEmpty(),
            registrationDate = state.registrationDate,
            manufacturingMonth = state.manufacturingMonth,
            manufacturingYear = state.manufacturingYear,
            previousInsurerId = state.selectedInsurer?.value.orEmpty(),
            previousInsurerName = state.selectedInsurer?.label.orEmpty(),
            policyExpiryDate = state.policyExpiryDate,
            vehicleDetailId = ""
        )
    }

    private fun continueWithoutVehicleInfo() {
        applyEntryMode(BikeEntryMode.WITHOUT_BIKE_NUMBER, null)
        loadModelList()
        loadInsurers()
        loadRtoList()
    }

    private fun loadModelList(forceRefresh: Boolean = false) {
        if (modelListJob?.isActive == true) return
        _uiState.update { it.copy(modelListState = ModelListState.Loading) }
        modelListJob = viewModelScope.launch {
            val (prefRes, modelsRes) = coroutineScope {
                val p = async { repository.getPreferredMakeModels() }
                val m = async { repository.getModelList(forceRefresh) }
                p.await() to m.await()
            }
            applyModelCatalogue(prefRes, modelsRes, priorityMake = _uiState.value.make)
        }
    }

    private fun applyModelCatalogue(
        preferredRes: Resource<List<VehicleModel>>,
        modelsRes: Resource<List<VehicleModel>>,
        priorityMake: String?
    ) {
        val preferred = (preferredRes as? Resource.Success)?.data.orEmpty()
        val all = (modelsRes as? Resource.Success)?.data.orEmpty()
        if (preferred.isEmpty() && all.isEmpty()) {
            _uiState.update {
                it.copy(
                    brandModels = emptyList(),
                    modelListState = if (modelsRes is Resource.Error) ModelListState.Error(modelsRes.message) else ModelListState.Success
                )
            }
            return
        }
        val popularIds = preferred.map { it.modelId }.toSet()
        val prefItems = preferred.map {
            CarBrandModelItem(
                makeId = it.makeName,
                makeName = it.makeName,
                modelId = it.modelId,
                modelName = it.modelName,
                isPopular = true,
                vehicleName = it.vehicleName
            )
        }
        val restItems = all.filter { it.modelId !in popularIds }.map {
            CarBrandModelItem(
                makeId = it.makeName,
                makeName = it.makeName,
                modelId = it.modelId,
                modelName = it.modelName,
                isPopular = false,
                vehicleName = it.vehicleName
            )
        }.sortedWith(
            compareByDescending<CarBrandModelItem> {
                !priorityMake.isNullOrBlank() && it.makeName.equals(priorityMake, ignoreCase = true)
            }.thenBy { it.makeName }.thenBy { it.modelName }
        )
        _uiState.update {
            it.copy(brandModels = prefItems + restItems, modelListState = ModelListState.Success)
        }
    }

    private fun loadFuelVariants(
        modelId: String,
        makeName: String,
        ccMin: Int? = null,
        ccMax: Int? = null
    ) {
        if (modelId.isBlank() || makeName.isBlank()) return
        fuelVariantJob?.cancel()
        _uiState.update { it.copy(fuelVariantState = FuelVariantState.Loading) }
        fuelVariantJob = viewModelScope.launch {
            when (val res = repository.getFuelVariants(modelId, makeName, ccMin, ccMax)) {
                is Resource.Success -> {
                    val catalog = res.data
                    val bikeFuels = catalog.fuels
                    val autoFuel = if (bikeFuels.size == 1) bikeFuels.first() else null
                    _uiState.update { s ->
                        s.copy(
                            fuelVariantState = FuelVariantState.Success,
                            fuelVariantCatalog = catalog,
                            draftFuel = if (s.isBikeDetailsSheetOpen && s.sheetStep == CarDetailsStep.FUEL && autoFuel != null) autoFuel else s.draftFuel,
                            sheetStep = if (s.isBikeDetailsSheetOpen && s.sheetStep == CarDetailsStep.FUEL && autoFuel != null) CarDetailsStep.VARIANT else s.sheetStep
                        )
                    }
                }
                is Resource.Error -> _uiState.update {
                    it.copy(fuelVariantState = FuelVariantState.Error(res.message))
                }
            }
        }
    }

    private fun loadInsurers() {
        if (insurerJob?.isActive == true) return
        insurerJob = viewModelScope.launch {
            applyInsurersResult(repository.getPreviousInsurers())
        }
    }

    private fun applyInsurersResult(res: Resource<List<DropdownOption<String>>>) {
        val list = (res as? Resource.Success)?.data ?: return
        if (list.isEmpty()) return
        _uiState.update { it.copy(insurerOptions = list, tpInsurerOptions = list) }
    }

    private fun loadRtoList() {
        if (rtoJob?.isActive == true) return
        rtoJob = viewModelScope.launch {
            applyRtoListResult(repository.getRtoList())
        }
    }

    private fun applyRtoListResult(res: Resource<List<RtoItem>>) {
        val items = (res as? Resource.Success)?.data ?: return
        if (items.isEmpty()) return
        _uiState.update { cur ->
            val updated = cur.copy(rtoList = items)
            val v = vehicleInfo
            if (v != null) applyRtoResolution(updated, v, items) else updated
        }
    }

    private fun applyRtoResolution(state: BikeUiState, v: VehicleInfoDomain, rtoList: List<RtoItem>): BikeUiState {
        if (hasUserEditedRto || rtoList.isEmpty()) return state
        return when (val match = resolveRtoAutoBind(v, rtoList)) {
            is RtoAutoBindResult.Matched -> state.copy(
                selectedRtoItem = match.item,
                selectedRto = DropdownOption(match.item.vehicleCityId.toString(), match.item.displayText),
                rtoSearchQuery = match.item.displayText,
                rtoError = null
            )
            is RtoAutoBindResult.PrefillCode -> state.copy(
                selectedRtoItem = null,
                selectedRto = null,
                rtoSearchQuery = match.rtoCode,
                rtoError = null
            )
            RtoAutoBindResult.None -> state
        }
    }

    fun buildCompareUiState(): BikeCompareQuotesUiState =
        BikeCompareQuotesMapper.map(_uiState.value.selectedCompareQuotes, _uiState.value, cachedPospInfo)

    private fun isRefreshingState(openResults: Boolean, active: Boolean) {
        _uiState.update {
            it.copy(
                isRefreshingQuotesInPlace = !openResults && active,
                quoteRefreshError = if (active) null else it.quoteRefreshError
            )
        }
    }

    private fun rollbackCpaIfPending() {
        val rollback = pendingCpaRollback ?: return
        pendingCpaRollback = null
        _uiState.update { s ->
            val draft = s.draftQuoteFilter.copy(
                selectedLiabilityCoverIds = rollback.draftLiabilityIds,
                selectedAddOnIds = rollback.draftAddOnIds
            )
            val applied = s.appliedQuoteFilter.copy(
                selectedLiabilityCoverIds = rollback.appliedLiabilityIds,
                selectedAddOnIds = rollback.appliedAddOnIds
            )
            s.copy(
                cpaOption = rollback.cpaOption,
                draftQuoteFilter = draft,
                appliedQuoteFilter = applied,
                requestCrn = rollback.requestCrn,
                requestSearchReference = rollback.requestSearchReference
            )
        }
    }

    private data class BikeCpaRollbackSnapshot(
        val cpaOption: BikeCpaOption,
        val draftLiabilityIds: Set<String>,
        val appliedLiabilityIds: Set<String>,
        val draftAddOnIds: Set<String>,
        val appliedAddOnIds: Set<String>,
        val requestCrn: Long,
        val requestSearchReference: String
    )

    private data class BikeQuoteModeFlags(
        val quoteZextraSwitch: Boolean = false,
        val quoteInsurerCpa: Boolean = false,
        val quoteNoCpa: Boolean = false
    )

    private fun cancelVehicleLookupJob() {
        vehicleLookupJob?.cancel()
        vehicleLookupJob = null
    }

    private fun cancelPremiumPolling() {
        premiumPollJob?.cancel()
        premiumPollJob = null
    }

    private fun cancelInPlaceQuoteWork() {
        quoteJob?.cancel()
        quoteJob = null
        cancelPremiumPolling()
        _uiState.update { it.copy(isRefreshingQuotesInPlace = false) }
    }

    private fun cancelQuoteLoading() {
        quoteJob?.cancel()
        quoteJob = null
        cancelPremiumPolling()
        _uiState.update { it.copy(quoteState = QuoteFetchState.Idle) }
        sendLoadingEvent(BikeLoadingUiEvent.CloseLoading)
    }

    private fun sendFormEvent(event: BikeUiEvent) {
        viewModelScope.launch { _uiEvent.send(event) }
    }

    private fun sendLoadingEvent(event: BikeLoadingUiEvent) {
        viewModelScope.launch { _loadingEvent.send(event) }
    }

    private data class LookupResults(
        val info: Resource<VehicleInfoDomain>,
        val preferred: Resource<List<VehicleModel>>,
        val models: Resource<List<VehicleModel>>,
        val insurers: Resource<List<DropdownOption<String>>>,
        val rtos: Resource<List<RtoItem>>
    )
}
