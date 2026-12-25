package com.policyboss.policybosspro.feature.cvInsurance.data.repository

import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.InitiateValidationError
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.isVehicleFound
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.otherProductName
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toDomain
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toInitiateValidationError
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toRtoItems
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSearchRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PrevInsurerDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackUpdateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.RtoStateDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.data.repository.quoteFeedbackCall
import com.policyboss.policybosspro.feature.carInsurance.data.repository.toSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.cvInsurance.data.api.CvInsuranceApi
import com.policyboss.policybosspro.feature.cvInsurance.data.mapper.buildCvRenewPremiumInitiateRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.mapper.buildNewCvPremiumInitiateRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.mapper.toCvProgress
import com.policyboss.policybosspro.feature.cvInsurance.data.mapper.toCvQuoteList
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumListResponseDto
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvSaveUserDataRequest
import com.policyboss.policybosspro.feature.cvInsurance.model.CvMakeModelItem
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteList
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuotePollEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvRenewPremiumInput
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVariant
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVariantCatalog
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVehicleInfoLookupResult
import com.policyboss.policybosspro.feature.cvInsurance.model.NewCvPremiumInput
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import retrofit2.Response

/**
 * Repository for Commercial Vehicle (CV) Insurance (`product_id = 12`).
 * Completely isolated from CarInsuranceRepository and BikeInsuranceRepository.
 */
@Singleton
open class CvInsuranceRepository @Inject constructor(
    private val cvInsuranceApi: CvInsuranceApi,
    private val appDataManager: AppDataManager,
    private val json: Json,
    private val vehicleInfoSessionProvider: VehicleInfoSessionProvider
) {

    @Volatile
    private var cachedMakeModelByClass: Map<String, List<CvMakeModelItem>>? = null
    private val makeModelMutex = Mutex()

    private val cachedVariants = ConcurrentHashMap<String, CvVariantCatalog>()
    private val variantsMutex = Mutex()

    @Volatile
    private var cachedInsurers: List<DropdownOption<String>>? = null
    private val insurerMutex = Mutex()

    @Volatile
    private var cachedRtoList: List<RtoItem>? = null
    private val rtoMutex = Mutex()

    protected open val appVersion: String
        get() = AppVersionProvider.format(BuildConfig.VERSION_NAME)

    open suspend fun getVehicleInfo(registrationNumber: String): Resource<CvVehicleInfoLookupResult> {
        val compactNumber = registrationNumber.filter { it.isLetterOrDigit() }.uppercase()
        if (compactNumber.isBlank()) {
            return Resource.Error("Please enter a valid registration number.")
        }
        return withContext(Dispatchers.IO) {
            try {
                val request = VehicleInfoRequest(
                    registrationNumber = compactNumber,
                    productId = CvInsuranceApi.CV_PRODUCT_ID,
                    ssId = appDataManager.getSsId().trim().toIntOrNull() ?: 0,
                    sessionId = vehicleInfoSessionProvider.getSessionId()
                )
                val response = cvInsuranceApi.getVehicleInfo(request)
                val body = response.body()
                val dto = body?.let {
                    runCatching { json.decodeFromJsonElement(VehicleInfoResponseDto.serializer(), it) }.getOrNull()
                }
                when {
                    !response.isSuccessful || dto == null ->
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    dto.otherProductName(CvInsuranceApi.CV_PRODUCT_ID) != null ->
                        // Validation: trying the same number again cannot help
                        Resource.Error(
                            message = MotorQuoteMessages.vehicleBelongsToProduct(
                                dto.otherProductName(CvInsuranceApi.CV_PRODUCT_ID).orEmpty()
                            ),
                            isValidation = true
                        )
                    !dto.isVehicleFound() ->
                        Resource.Error(MotorQuoteMessages.vehicleNotFound(compactNumber))
                    else -> {
                        val domain = dto.toDomain(compactNumber)
                        if (domain.variantId.isNotBlank() && domain.variantId != "0") {
                            runCatching { cvInsuranceApi.mappingInitiate(domain.variantId) }
                        }
                        Resource.Success(extractCvLookupExtras(body, domain))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ErrorMessages.forThrowable(e).toResourceError()
            }
        }
    }

    open suspend fun getMakeModelClassMap(
        forceRefresh: Boolean = false
    ): Resource<Map<String, List<CvMakeModelItem>>> {
        if (!forceRefresh) cachedMakeModelByClass?.let { return Resource.Success(it) }
        return makeModelMutex.withLock {
            if (!forceRefresh) cachedMakeModelByClass?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = cvInsuranceApi.getMakeModelClassList()
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val map = parseMakeModelClassMap(body)
                        if (map.isNotEmpty()) cachedMakeModelByClass = map
                        Resource.Success(map)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ErrorMessages.forThrowable(e).toResourceError()
                }
            }
        }
    }

    open suspend fun getFuelVariantsAdv(
        modelName: String,
        makeName: String
    ): Resource<CvVariantCatalog> {
        val cleanModel = modelName.trim()
        val cleanMake = makeName.trim()
        if (cleanModel.isBlank() || cleanMake.isBlank()) {
            return ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
        }
        val key = "ADV|${cleanModel.uppercase()}|${cleanMake.uppercase()}"
        cachedVariants[key]?.let { return Resource.Success(it) }
        return variantsMutex.withLock {
            cachedVariants[key]?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = cvInsuranceApi.getFuelVariantsAdv(
                        modelName = cleanModel,
                        productId = CvInsuranceApi.CV_PRODUCT_ID,
                        makeName = cleanMake
                    )
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val catalog = parseCvVariantCatalog(body)
                        if (catalog.variants.isNotEmpty()) cachedVariants[key] = catalog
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

    open suspend fun getFuelVariantsQuotes(
        modelId: String,
        classCode: Int,
        subClass: String,
        makeName: String
    ): Resource<CvVariantCatalog> {
        val key = "Q|$modelId|$classCode|$subClass|${makeName.uppercase()}"
        cachedVariants[key]?.let { return Resource.Success(it) }
        return variantsMutex.withLock {
            cachedVariants[key]?.let { return@withLock Resource.Success(it) }
            withContext(Dispatchers.IO) {
                try {
                    val response = cvInsuranceApi.getFuelVariantsQuotes(
                        modelId = modelId,
                        productId = CvInsuranceApi.CV_PRODUCT_ID,
                        classCode = classCode,
                        subClass = subClass,
                        makeName = makeName
                    )
                    val body = response.body()
                    if (!response.isSuccessful || body == null) {
                        ErrorMessages.forHttpCode(response.code()).toResourceError()
                    } else {
                        val catalog = parseCvVariantCatalog(body)
                        if (catalog.variants.isNotEmpty()) cachedVariants[key] = catalog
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
                    val response = cvInsuranceApi.getPreviousInsurers(CvInsuranceApi.CV_PRODUCT_ID)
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
                    val response = cvInsuranceApi.getRtoList()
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

    open suspend fun premiumInitiateRenew(input: CvRenewPremiumInput): Resource<PremiumInitiateResult> =
        withContext(Dispatchers.IO) {
            executePremiumInitiate {
                val request = buildCvRenewPremiumInitiateRequest(
                    input = input,
                    ssId = appDataManager.getSsId(),
                    fbaId = appDataManager.getFbaId(),
                    appVersion = appVersion,
                    today = LocalDate.now()
                )
                cvInsuranceApi.premiumInitiate(request)
            }
        }

    open suspend fun premiumInitiateNewCv(input: NewCvPremiumInput): Resource<PremiumInitiateResult> =
        withContext(Dispatchers.IO) {
            executePremiumInitiate {
                val request = buildNewCvPremiumInitiateRequest(
                    input = input,
                    ssId = appDataManager.getSsId(),
                    fbaId = appDataManager.getFbaId(),
                    appVersion = appVersion
                )
                cvInsuranceApi.premiumInitiate(request)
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
        quoteSearchCall(searchReferenceNumber, { cvInsuranceApi.premiumSummary(it) }) { body ->
            body.summary.toCvProgress().let { p ->
                p.copy(status = p.status.ifBlank { body.status.orEmpty() })
            }
        }

    open suspend fun premiumList(searchReferenceNumber: String): Resource<CvQuoteList> =
        quoteSearchCall(searchReferenceNumber, { cvInsuranceApi.premiumList(it) }) { body: CvPremiumListResponseDto ->
            body.toCvQuoteList(searchReferenceNumber)
        }

    open suspend fun saveAddonFilter(
        searchReferenceNumber: String,
        selectedAddOnIds: Set<String>
    ): Resource<Long> = withContext(Dispatchers.IO) {
        if (searchReferenceNumber.isBlank()) {
            return@withContext ErrorMessages.of(ErrorKind.BAD_RESPONSE).toResourceError()
        }
        try {
            val request = CvSaveUserDataRequest(
                dataType = "addon",
                searchReferenceNumber = searchReferenceNumber,
                addonStandalone = selectedAddOnIds.associateWith { "yes" }
            )
            val response = cvInsuranceApi.saveUserData(request)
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

    /** Saves the agent's rating of the quotes; returns the feedback id [updateQuoteFeedback] needs. */
    open suspend fun saveQuoteFeedback(feedback: QuoteFeedback): Resource<String> = quoteFeedbackCall {
        cvInsuranceApi.saveQuoteFeedback(
            feedback.toSaveRequest(
                ssId = appDataManager.getSsId(),
                agentName = appDataManager.getUserName(),
                agentUid = appDataManager.getErpId()
            )
        )
    }

    /** Adds the agent's comment to a saved feedback. */
    open suspend fun updateQuoteFeedback(feedbackId: String, remarks: String): Resource<String> = quoteFeedbackCall {
        cvInsuranceApi.updateQuoteFeedback(QuoteFeedbackUpdateRequest(feedbackId = feedbackId, remarks = remarks))
    }

    open fun pollPremiumQuotes(
        searchReferenceNumber: String,
        maxDuration: Duration = 75.seconds,
        maxConsecutiveFailures: Int = 3
    ): Flow<CvQuotePollEvent> = flow {
        val startedAtMs = System.currentTimeMillis()
        var merged: CvQuoteList? = null
        var consecutiveFailures = 0
        var hit = 0

        while (true) {
            when (val answer = premiumList(searchReferenceNumber)) {
                is Resource.Success -> {
                    consecutiveFailures = 0
                    val snapshot = merged?.mergedWith(answer.data) ?: answer.data
                    merged = snapshot
                    if (snapshot.progress.isComplete) {
                        emit(CvQuotePollEvent.Update(snapshot, PremiumPollStatus.COMPLETE))
                        return@flow
                    }
                    val elapsedMs = System.currentTimeMillis() - startedAtMs
                    if (elapsedMs >= maxDuration.inWholeMilliseconds) {
                        emit(CvQuotePollEvent.Update(snapshot, PremiumPollStatus.TIMED_OUT))
                        return@flow
                    }
                    emit(CvQuotePollEvent.Update(snapshot, PremiumPollStatus.POLLING))
                }

                is Resource.Error -> {
                    val previous = merged
                    if (previous == null) {
                        emit(CvQuotePollEvent.Failed(answer.appError))
                        return@flow
                    }
                    consecutiveFailures++
                    if (consecutiveFailures >= maxConsecutiveFailures) {
                        emit(CvQuotePollEvent.Update(previous, PremiumPollStatus.STOPPED_ON_ERROR))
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

    private fun parseMakeModelClassMap(element: JsonElement): Map<String, List<CvMakeModelItem>> {
        val obj = element as? JsonObject ?: return emptyMap()
        return buildMap {
            obj.entries.forEach { (className, listElement) ->
                val arr = listElement as? JsonArray ?: return@forEach
                val items = arr.mapNotNull { entry ->
                    val entryObj = entry as? JsonObject ?: return@mapNotNull null
                    val make = (entryObj["Make"] as? JsonPrimitive)?.content?.trim().orEmpty()
                    val model = (entryObj["Model"] as? JsonPrimitive)?.content?.trim().orEmpty()
                    if (make.isBlank() || model.isBlank()) null else CvMakeModelItem(className, make, model)
                }
                if (items.isNotEmpty()) put(className, items)
            }
        }
    }

    private fun parseCvVariantCatalog(element: JsonElement): CvVariantCatalog {
        val obj = element as? JsonObject ?: return CvVariantCatalog()
        val fuels = (obj["FuelList"] as? JsonArray).orEmpty()
            .mapNotNull { (it as? JsonPrimitive)?.content?.trim()?.takeIf(String::isNotBlank) }
            .distinct()
        val variants = (obj["VariantList"] as? JsonArray).orEmpty().mapNotNull { entry ->
            (entry as? JsonObject)?.toCvVariant()
        }
        return CvVariantCatalog(fuels = fuels, variants = variants)
    }

    private fun JsonObject.toCvVariant(): CvVariant? {
        val vehicleId = this["Vehicle_ID"].toIntOrZeroSafe().takeIf { it > 0 } ?: return null
        return CvVariant(
            vehicleId = vehicleId,
            modelId = this["Model_ID"].toCleanString(),
            makeName = this["Make_Name"].toCleanString(),
            modelName = this["Model_Name"].toCleanString(),
            variantName = this["Variant_Name"].toCleanString(),
            fuelName = this["Fuel_Name"].toCleanString(),
            cubicCapacity = this["Cubic_Capacity"].toIntOrZeroSafe(),
            grossVehicleWeight = this["Gross_Vehicle_Weight"].toIntOrZeroSafe(),
            seatingCapacity = this["Seating_Capacity"].toIntOrZeroSafe(),
            exShowroomPrice = this["ExShoroomPrice"].toIntOrZeroSafe(),
            productType = this["Product_Type"].toCleanString(),
            subCategoryCode = this["Product_Sub_Category_Code"].toIntOrZeroSafe(),
            subCategoryClassCode = this["Product_Sub_Category_Class_CODE"].toIntOrZeroSafe(),
            subCategoryClassName = this["Product_Sub_Category_Class_Name"].toCleanString(),
            bodyType = this["BODY_TYPE"].toCleanString(),
            numberOfWheels = this["Number_of_wheels"].toIntOrZeroSafe()
        )
    }

    private fun extractCvLookupExtras(
        rawBody: JsonElement,
        domain: VehicleInfoDomain
    ): CvVehicleInfoLookupResult {
        val root = rawBody as? JsonObject ?: return CvVehicleInfoLookupResult(domain = domain)
        val fastlane = root["FastlaneResponse_Obj"] as? JsonObject
        val matches = (root["Vehicle_Matches"] as? JsonArray).orEmpty()
            .mapNotNull { (it as? JsonObject)?.toCvVariant() }
        val targetId = domain.variantId.toIntOrNull()
        val matchedVariant = (targetId?.let { id -> matches.firstOrNull { it.vehicleId == id } })
            ?: matches.firstOrNull()

        val vahanGvw = listOf(
            fastlane?.get("vehicle_gross_weight"),
            fastlane?.get("gross_vehicle_weight"),
            fastlane?.get("rc_gross_weight"),
            fastlane?.get("gvw"),
            fastlane?.get("laden_weight"),
            root["Vahan_Gross_Vehicle_Weight"],
            root["Gross_Vehicle_Weight"]
        ).firstNotNullOfOrNull { it.toIntOrZeroSafe().takeIf { w -> w > 0 } } ?: 0

        val subProduct = root["Sub_Product"].toCleanString().lowercase(java.util.Locale.ENGLISH)
        val puccNumber = listOf(
            fastlane?.get("pucc_number"),
            fastlane?.get("pucc_no"),
            fastlane?.get("puc_number"),
            root["pucc_number"],
            root["PUCC_Number"],
            root["Pucc_Number"],
            root["puc_no"]
        ).firstNotNullOfOrNull { it.toCleanString().takeIf(String::isNotBlank) }.orEmpty()
        val puccEndDate = listOf(
            fastlane?.get("pucc_upto"),
            fastlane?.get("pucc_end_date"),
            fastlane?.get("puc_upto"),
            root["pucc_end_date"],
            root["PUCC_End_Date"],
            root["pucc_upto"]
        ).firstNotNullOfOrNull { it.toCleanString().takeIf(String::isNotBlank) }.orEmpty()

        return CvVehicleInfoLookupResult(
            domain = domain,
            matchedVariant = matchedVariant,
            vahanGvw = vahanGvw,
            subProduct = subProduct,
            puccNumber = puccNumber,
            puccEndDate = puccEndDate
        )
    }

    private fun JsonElement?.toCleanString(): String {
        val prim = this as? JsonPrimitive ?: return ""
        return prim.content.trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty()
    }

    private fun JsonElement?.toIntOrZeroSafe(): Int {
        val prim = this as? JsonPrimitive ?: return 0
        return prim.intOrNull ?: prim.content.trim().toDoubleOrNull()?.toInt() ?: 0
    }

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

    private fun parseRtoList(element: JsonElement): List<RtoItem> {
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
