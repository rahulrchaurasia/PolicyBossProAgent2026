package com.policyboss.policybosspro.feature.bikeInsurance.data.repository

import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.network.NetworkError
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.bikeInsurance.data.api.BikeInsuranceApi
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.buildBikeRenewPremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.buildNewBikePremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.toBikeProgress
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.toBikeQuoteList
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePbCpaRates
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumListResponseDto
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikeSaveUserDataRequest
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteList
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuotePollEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeRenewPremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikePremiumInput
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.InitiateValidationError
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.isVehicleFound
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.otherProductName
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackUpdateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.repository.quoteFeedbackCall
import com.policyboss.policybosspro.feature.carInsurance.data.repository.toSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toCatalog
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toDomain
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toInitiateValidationError
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toRtoItems
import com.policyboss.policybosspro.feature.carInsurance.data.model.PreferredMakeModelDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSearchRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PrevInsurerDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.RtoStateDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.SaveUserDataRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleModelItemDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleModel
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import com.policyboss.policybosspro.utils.AppVersionProvider
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response

/**
 * Repository for Two-Wheeler / Bike Insurance (`product_id = 10`).
 * Completely independent from CarInsuranceRepository so Car Insurance remains untouched.
 */
@Singleton
open class BikeInsuranceRepository @Inject constructor(
    private val bikeInsuranceApi: BikeInsuranceApi,
    private val appDataManager: AppDataManager,
    private val json: Json,
    private val vehicleInfoSessionProvider: VehicleInfoSessionProvider
) {

    @Volatile
    private var cachedModels: List<VehicleModel>? = null
    private val modelListMutex = Mutex()

    private val cachedPreferred = ConcurrentHashMap<String, List<VehicleModel>>()
    private val preferredMutex = Mutex()

    private val cachedFuelVariants = ConcurrentHashMap<String, FuelVariantCatalog>()
    private val fuelVariantMutex = Mutex()

    @Volatile
    private var cachedInsurers: List<DropdownOption<String>>? = null
    private val insurerMutex = Mutex()

    @Volatile
    private var cachedRtoList: List<RtoItem>? = null
    private val rtoMutex = Mutex()

    @Volatile
    private var cachedBikeCpaRates: Map<Int, Int>? = null
    private val cpaRatesMutex = Mutex()

    protected open val appVersion: String
        get() = AppVersionProvider.format(BuildConfig.VERSION_NAME)

    open suspend fun getVehicleInfo(registrationNumber: String): Resource<VehicleInfoDomain> {
        val compactNumber = registrationNumber.filter { it.isLetterOrDigit() }.uppercase()
        if (compactNumber.isBlank()) {
            return Resource.Error("Please enter a valid registration number.")
        }
        return withContext(Dispatchers.IO) {
            try {
                val request = VehicleInfoRequest(
                    registrationNumber = compactNumber,
                    productId = BikeInsuranceApi.BIKE_PRODUCT_ID,
                    ssId = appDataManager.getSsId().trim().toIntOrNull() ?: 0,
                    sessionId = vehicleInfoSessionProvider.getSessionId()
                )
                val response = bikeInsuranceApi.getVehicleInfo(request)
                val body = response.body()
                when {
                    !response.isSuccessful || body == null ->
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    body.otherProductName(BikeInsuranceApi.BIKE_PRODUCT_ID) != null ->
                        // Validation: trying the same number again cannot help
                        Resource.Error(
                            message = MotorQuoteMessages.vehicleBelongsToProduct(
                                body.otherProductName(BikeInsuranceApi.BIKE_PRODUCT_ID).orEmpty()
                            ),
                            isValidation = true
                        )
                    !body.isVehicleFound() ->
                        Resource.Error(MotorQuoteMessages.vehicleNotFound(compactNumber))
                    else ->
                        Resource.Success(body.toDomain(compactNumber))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ErrorMessages.forThrowable(e).toResourceError()
            }
        }
    }

    /** Saves the agent's rating of the quotes; returns the feedback id [updateQuoteFeedback] needs. */
    open suspend fun saveQuoteFeedback(feedback: QuoteFeedback): Resource<String> = quoteFeedbackCall {
        bikeInsuranceApi.saveQuoteFeedback(
            feedback.toSaveRequest(
                ssId = appDataManager.getSsId(),
                agentName = appDataManager.getUserName(),
                agentUid = appDataManager.getErpId()
            )
        )
    }

    /** Adds the agent's comment to a saved feedback. */
    open suspend fun updateQuoteFeedback(feedbackId: String, remarks: String): Resource<String> = quoteFeedbackCall {
        bikeInsuranceApi.updateQuoteFeedback(QuoteFeedbackUpdateRequest(feedbackId = feedbackId, remarks = remarks))
    }

    open suspend fun getModelList(forceRefresh: Boolean = false): Resource<List<VehicleModel>> {
        if (!forceRefresh) cachedModels?.let { return Resource.Success(it) }
        return modelListMutex.withLock {
            if (!forceRefresh) cachedModels?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = bikeInsuranceApi.getModelList(BikeInsuranceApi.BIKE_PRODUCT_ID)
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val models = parseModelList(body)
                        if (models.isNotEmpty()) cachedModels = models
                        Resource.Success(models)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ErrorMessages.forThrowable(e).toResourceError()
                }
            }
        }
    }

    open suspend fun getPreferredMakeModels(): Resource<List<VehicleModel>> {
        val ssId = appDataManager.getSsId().trim().toIntOrNull() ?: 0
        val cacheKey = ssId.toString()
        cachedPreferred[cacheKey]?.let { return Resource.Success(it) }
        return preferredMutex.withLock {
            cachedPreferred[cacheKey]?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = bikeInsuranceApi.getPreferredMakeModels(ssId, BikeInsuranceApi.BIKE_PRODUCT_ID)
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val models = parsePreferredModels(body)
                        if (models.isNotEmpty()) cachedPreferred[cacheKey] = models
                        Resource.Success(models)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ErrorMessages.forThrowable(e).toResourceError()
                }
            }
        }
    }

    open suspend fun getFuelVariants(
        modelId: String,
        makeName: String,
        ccMin: Int? = null,
        ccMax: Int? = null
    ): Resource<FuelVariantCatalog> {
        val cleanModelId = modelId.trim()
        val cleanMakeName = makeName.trim()
        if (cleanModelId.isBlank() || cleanMakeName.isBlank()) {
            return ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
        }
        val cacheKey = "${cleanModelId.uppercase()}|${cleanMakeName.uppercase()}|${ccMin ?: ""}|${ccMax ?: ""}"
        cachedFuelVariants[cacheKey]?.let { return Resource.Success(it) }
        return fuelVariantMutex.withLock {
            cachedFuelVariants[cacheKey]?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = if (ccMin != null && ccMax != null && ccMax > 0) {
                        bikeInsuranceApi.getFuelVariantsWithCcRange(
                            modelId = cleanModelId,
                            productId = BikeInsuranceApi.BIKE_PRODUCT_ID,
                            makeName = cleanMakeName,
                            ccMin = ccMin,
                            ccMax = ccMax
                        )
                    } else {
                        bikeInsuranceApi.getFuelVariants(
                            modelId = cleanModelId,
                            productId = BikeInsuranceApi.BIKE_PRODUCT_ID,
                            makeName = cleanMakeName
                        )
                    }
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val catalog = body.toCatalog(cleanModelId)
                        // If CC-bounded lookup returns empty, fall back to full variant list
                        if (catalog.variants.isEmpty() && ccMin != null && ccMax != null) {
                            val fallbackResp = bikeInsuranceApi.getFuelVariants(
                                modelId = cleanModelId,
                                productId = BikeInsuranceApi.BIKE_PRODUCT_ID,
                                makeName = cleanMakeName
                            )
                            val fallbackBody = fallbackResp.body()
                            if (fallbackResp.isSuccessful && fallbackBody != null) {
                                val fullCatalog = fallbackBody.toCatalog(cleanModelId)
                                if (fullCatalog.variants.isNotEmpty()) cachedFuelVariants[cacheKey] = fullCatalog
                                return@withContext Resource.Success(fullCatalog)
                            }
                        }
                        if (catalog.variants.isNotEmpty()) cachedFuelVariants[cacheKey] = catalog
                        Resource.Success(catalog)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ErrorMessages.forThrowable(e).toResourceError()
                }
            }
        }
    }

    open suspend fun getPreviousInsurers(): Resource<List<DropdownOption<String>>> {
        cachedInsurers?.let { return Resource.Success(it) }
        return insurerMutex.withLock {
            cachedInsurers?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = bikeInsuranceApi.getPreviousInsurers(BikeInsuranceApi.BIKE_PRODUCT_ID)
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val list = parsePreviousInsurers(body)
                        if (list.isNotEmpty()) cachedInsurers = list
                        Resource.Success(list)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ErrorMessages.forThrowable(e).toResourceError()
                }
            }
        }
    }

    open suspend fun getRtoList(forceRefresh: Boolean = false): Resource<List<RtoItem>> {
        if (!forceRefresh) cachedRtoList?.let { return Resource.Success(it) }
        return rtoMutex.withLock {
            if (!forceRefresh) cachedRtoList?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = bikeInsuranceApi.getRtoList()
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val rtos = parseRtoList(body)
                        if (rtos.isNotEmpty()) cachedRtoList = rtos
                        Resource.Success(rtos)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ErrorMessages.forThrowable(e).toResourceError()
                }
            }
        }
    }

    open suspend fun premiumInitiateRenew(input: BikeRenewPremiumInput): Resource<PremiumInitiateResult> =
        withContext(Dispatchers.IO) {
            executePremiumInitiate {
                val request = buildBikeRenewPremiumInitiateRequest(
                    input = input,
                    ssId = appDataManager.getSsId(),
                    appVersion = appVersion,
                    today = LocalDate.now()
                )
                bikeInsuranceApi.premiumInitiate(request)
            }
        }

    open suspend fun premiumInitiateNewBike(input: NewBikePremiumInput): Resource<PremiumInitiateResult> =
        withContext(Dispatchers.IO) {
            executePremiumInitiate {
                val request = buildNewBikePremiumInitiateRequest(
                    input = input,
                    ssId = appDataManager.getSsId(),
                    appVersion = appVersion
                )
                if (input.isZextraPlus) {
                    bikeInsuranceApi.premiumInitiateZextraPlus(request)
                } else {
                    bikeInsuranceApi.premiumInitiate(request)
                }
            }
        }

    private suspend fun executePremiumInitiate(
        call: suspend () -> Response<PremiumInitiateResponseDto>
    ): Resource<PremiumInitiateResult> {
        return try {
            val response = call()
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                val errorBody = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
                val validation = parseInitiateValidation(errorBody)
                if (validation != null) {
                    return Resource.Error(
                        message = validation.message,
                        title = validation.title,
                        referenceToken = validation.referenceToken,
                        isValidation = true
                    )
                }
                return ErrorMessages.forHttpCode(response.code()).toResourceError()
            }
            val validation = body.toInitiateValidationError()
            if (validation != null) {
                return Resource.Error(
                    message = validation.message,
                    title = validation.title,
                    referenceToken = validation.referenceToken,
                    isValidation = true
                )
            }
            val result = body.toPremiumInitiateResult()
            if (result == null) {
                ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
            } else {
                Resource.Success(result)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
    }

    open suspend fun premiumSummary(searchReferenceNumber: String): Resource<PremiumProgress> =
        quoteSearchCall(searchReferenceNumber, { bikeInsuranceApi.premiumSummary(it) }) { body ->
            body.summary.toBikeProgress().let { p ->
                p.copy(status = p.status.ifBlank { body.status.orEmpty() })
            }
        }

    open suspend fun getMotorPbBikeCpaRates(): Map<Int, Int> {
        cachedBikeCpaRates?.let { return it }
        return cpaRatesMutex.withLock {
            cachedBikeCpaRates?.let { return@withLock it }
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val response = bikeInsuranceApi.getMotorPbRates()
                    val body = response.body() ?: return@runCatching emptyMap()
                    val bikeObj = (body as? JsonObject)?.get("10")?.jsonObject ?: return@runCatching emptyMap()
                    buildMap {
                        bikeObj.forEach { (insurerKey, valueEl) ->
                            val insurerId = insurerKey.toIntOrNull() ?: return@forEach
                            val cpa = runCatching {
                                valueEl.jsonObject["cpa"]?.jsonPrimitive?.intOrNull
                            }.getOrNull()
                            if (cpa != null && cpa > 0) {
                                put(insurerId, cpa)
                            }
                        }
                    }
                }.getOrDefault(emptyMap())
            }
            val merged = BikePbCpaRates.defaultCpaByInsurerId + loaded
            cachedBikeCpaRates = merged
            merged
        }
    }

    open suspend fun premiumList(searchReferenceNumber: String): Resource<BikeQuoteList> {
        val cpaRates = getMotorPbBikeCpaRates()
        return quoteSearchCall(searchReferenceNumber, { bikeInsuranceApi.premiumList(it) }) { body: BikePremiumListResponseDto ->
            body.toBikeQuoteList(searchReferenceNumber, cpaRates)
        }
    }

    open suspend fun saveAddonFilter(
        searchReferenceNumber: String,
        selectedAddOnIds: Set<String>
    ): Resource<Long> = withContext(Dispatchers.IO) {
        if (searchReferenceNumber.isBlank()) {
            return@withContext ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
        }
        try {
            val request = BikeSaveUserDataRequest(
                dataType = "addon",
                searchReferenceNumber = searchReferenceNumber,
                addonStandalone = selectedAddOnIds.associateWith { "yes" }
            )
            val response = bikeInsuranceApi.saveUserData(request)
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                ErrorMessages.forHttpCode(response.code()).toResourceError()
            } else {
                Resource.Success(body.id ?: 0L)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
    }

    open suspend fun saveBundleCpaOption(
        searchReferenceNumber: String,
        isBundleCpaRsa: Boolean,
        isOptedStandaloneCpa: Boolean,
        paOwnerDriverSi: Int,
        selectedAddOnIds: Set<String>
    ): Resource<Long> = withContext(Dispatchers.IO) {
        if (searchReferenceNumber.isBlank()) {
            return@withContext ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
        }
        try {
            val request = BikeSaveUserDataRequest(
                dataType = "addon_bundle",
                searchReferenceNumber = searchReferenceNumber,
                isBundleCpaRsa = if (isBundleCpaRsa) "yes" else "no",
                isOptedStandaloneCpa = if (isOptedStandaloneCpa) "yes" else "no",
                paOwnerDriverSi = paOwnerDriverSi,
                addonStandalone = selectedAddOnIds.associateWith { "yes" }
            )
            val response = bikeInsuranceApi.saveUserData(request)
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                ErrorMessages.forHttpCode(response.code()).toResourceError()
            } else {
                Resource.Success(body.id ?: 0L)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
    }

    open suspend fun checkBundlePaymentDone(crn: Long): Boolean {
        if (crn <= 0L) return false
        return withContext(Dispatchers.IO) {
            runCatching {
                val response = bikeInsuranceApi.getBundlePaymentDetails(crn)
                val body = response.body() as? JsonObject ?: return@runCatching false
                val status = body["status"]?.jsonPrimitive?.content.orEmpty()
                val zextraPaymentDone = body["ZextraPaymentDone"]?.jsonPrimitive?.content.orEmpty()
                val bundlePaymentDetails = (body["bundlePaymentDetails"] as? JsonArray)?.size ?: 0
                status.equals("SUCCESS", ignoreCase = true) &&
                    (zextraPaymentDone.equals("yes", ignoreCase = true) || bundlePaymentDetails > 0)
            }.getOrDefault(false)
        }
    }

    open fun pollPremiumQuotes(
        searchReferenceNumber: String,
        maxDuration: Duration = 75.seconds,
        maxConsecutiveFailures: Int = 3
    ): Flow<BikeQuotePollEvent> = flow {
        val startedAtMs = System.currentTimeMillis()
        var merged: BikeQuoteList? = null
        var consecutiveFailures = 0
        var hit = 0

        while (true) {
            when (val answer = premiumList(searchReferenceNumber)) {
                is Resource.Success -> {
                    consecutiveFailures = 0
                    val snapshot = merged?.mergedWith(answer.data) ?: answer.data
                    merged = snapshot
                    if (snapshot.progress.isComplete) {
                        emit(BikeQuotePollEvent.Update(snapshot, PremiumPollStatus.COMPLETE))
                        return@flow
                    }
                    val elapsedMs = System.currentTimeMillis() - startedAtMs
                    if (elapsedMs >= maxDuration.inWholeMilliseconds) {
                        emit(BikeQuotePollEvent.Update(snapshot, PremiumPollStatus.TIMED_OUT))
                        return@flow
                    }
                    emit(BikeQuotePollEvent.Update(snapshot, PremiumPollStatus.POLLING))
                }

                is Resource.Error -> {
                    val previous = merged
                    if (previous == null) {
                        emit(BikeQuotePollEvent.Failed(answer.appError))
                        return@flow
                    }
                    consecutiveFailures++
                    if (consecutiveFailures >= maxConsecutiveFailures) {
                        emit(BikeQuotePollEvent.Update(previous, PremiumPollStatus.STOPPED_ON_ERROR))
                        return@flow
                    }
                }
            }

            hit++
            val waitMs = if (hit <= 1) 1_000L else if (hit <= 4) 3_000L else 10_000L
            delay(waitMs)
        }
    }

    private suspend fun <T, R> quoteSearchCall(
        searchReferenceNumber: String,
        call: suspend (PremiumSearchRequest) -> Response<T>,
        map: (T) -> R
    ): Resource<R> = withContext(Dispatchers.IO) {
        if (searchReferenceNumber.isBlank()) {
            return@withContext ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
        }
        try {
            val response = call(PremiumSearchRequest(searchReferenceNumber = searchReferenceNumber))
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                ErrorMessages.forHttpCode(response.code()).toResourceError()
            } else {
                Resource.Success(map(body))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
    }

    private fun parseInitiateValidation(errorBody: String): InitiateValidationError? {
        if (errorBody.isBlank()) return null
        return runCatching { json.decodeFromString(PremiumInitiateResponseDto.serializer(), errorBody) }
            .getOrNull()
            ?.toInitiateValidationError()
    }

    private fun parseModelList(element: JsonElement): List<VehicleModel> {
        val array: JsonArray = when (element) {
            is JsonArray -> element
            is JsonObject -> element.values.firstOrNull { it is JsonArray } as? JsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return array.mapNotNull { item ->
            runCatching { json.decodeFromJsonElement(VehicleModelItemDto.serializer(), item) }
                .getOrNull()
                ?.toDomain()
        }.distinctBy { it.modelId }
    }

    private fun parsePreferredModels(dtos: List<PreferredMakeModelDto>): List<VehicleModel> =
        dtos.mapNotNull { dto -> dto.toDomain() }.distinctBy { it.modelId }

    private fun parsePreviousInsurers(element: JsonElement): List<DropdownOption<String>> {
        val entries: List<JsonElement> = when (element) {
            is JsonObject -> element.entries
                .sortedBy { it.key.toIntOrNull() ?: Int.MAX_VALUE }
                .map { it.value }
            is JsonArray -> element.toList()
            else -> emptyList()
        }
        return entries.mapNotNull { entry ->
            runCatching { json.decodeFromJsonElement(PrevInsurerDto.serializer(), entry) }
                .getOrNull()
                ?.let { dto ->
                    val id = dto.insurerId?.trim().orEmpty()
                    val name = dto.insurerName?.trim().orEmpty()
                    if (id.isBlank() || name.isBlank()) null else DropdownOption(id, name)
                }
        }
    }

    internal fun parseRtoList(element: JsonElement): List<RtoItem> {
        val stateArray: JsonArray = when (element) {
            is JsonArray -> element
            is JsonObject -> element.values.firstOrNull { it is JsonArray } as? JsonArray ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return stateArray.flatMap { stateElement ->
            runCatching { json.decodeFromJsonElement(RtoStateDto.serializer(), stateElement) }
                .getOrNull()
                ?.toRtoItems()
                .orEmpty()
        }.distinctBy { it.vehicleCityId }
    }
}
