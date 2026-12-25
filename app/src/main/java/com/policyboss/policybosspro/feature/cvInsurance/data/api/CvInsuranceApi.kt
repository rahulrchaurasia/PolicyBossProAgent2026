package com.policyboss.policybosspro.feature.cvInsurance.data.api

import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.feature.carInsurance.data.api.CarInsuranceApi
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackUpdateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSearchRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSummaryResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.SaveUserDataResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumInitiateRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumListResponseDto
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvSaveUserDataRequest
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API contract for Commercial Vehicle (CV) Insurance (`product_id = 12`).
 * Strictly mirrors endpoints and payloads documented in `docs/cv_insurance_spec.md`.
 */
interface CvInsuranceApi {

    @POST(VEHICLE_INFO_URL)
    suspend fun getVehicleInfo(
        @Body request: VehicleInfoRequest
    ): Response<JsonElement>

    @GET(VEHICLE_DATA_URL)
    suspend fun getVehicleData(
        @Path("vehicleId") vehicleId: String
    ): Response<JsonElement>

    @GET(MAPPING_INITIATE_URL)
    suspend fun mappingInitiate(
        @Path("vehicleId") vehicleId: String
    ): Response<JsonElement>

    /** Returns an object keyed by the 11 CV Vehicle Class names -> `[{ Make, Model }]`. */
    @GET(MAKE_MODEL_CLASS_LIST_URL)
    suspend fun getMakeModelClassList(): Response<JsonElement>

    /** New CV form fuel & variant lookup (takes `modelName`, NOT numeric `modelId`). */
    @GET(FUEL_VARIANT_ADV_URL)
    suspend fun getFuelVariantsAdv(
        @Path("modelName") modelName: String,
        @Path("productId") productId: Int = CV_PRODUCT_ID,
        @Path("makeName") makeName: String
    ): Response<JsonElement>

    /** Quotes screen fuel & variant lookup (includes `classCode` and `subClass`). */
    @GET(FUEL_VARIANT_QUOTES_URL)
    suspend fun getFuelVariantsQuotes(
        @Path("modelId") modelId: String,
        @Path("productId") productId: Int = CV_PRODUCT_ID,
        @Path("classCode") classCode: Int,
        @Path("subClass") subClass: String,
        @Path("makeName") makeName: String
    ): Response<JsonElement>

    @GET(PREV_INSURER_URL)
    suspend fun getPreviousInsurers(
        @Path("productId") productId: Int = CV_PRODUCT_ID
    ): Response<JsonElement>

    @GET(RTO_LIST_URL)
    suspend fun getRtoList(): Response<JsonElement>

    @POST(PREMIUM_INITIATE_URL)
    suspend fun premiumInitiate(
        @Body request: CvPremiumInitiateRequest
    ): Response<PremiumInitiateResponseDto>

    @POST(PREMIUM_SUMMARY_URL)
    suspend fun premiumSummary(
        @Body request: PremiumSearchRequest
    ): Response<PremiumSummaryResponseDto>

    @POST(PREMIUM_LIST_URL)
    suspend fun premiumList(
        @Body request: PremiumSearchRequest
    ): Response<CvPremiumListResponseDto>

    @POST(SAVE_USER_DATA_URL)
    suspend fun saveUserData(
        @Body request: CvSaveUserDataRequest
    ): Response<SaveUserDataResponseDto>

    /** POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/save */
    @POST(CarInsuranceApi.FEEDBACK_SAVE_URL)
    suspend fun saveQuoteFeedback(
        @Body request: QuoteFeedbackSaveRequest
    ): Response<QuoteFeedbackResponseDto>

    /** POST https://api.policyboss.com:5443/postservicecall/pb_feedbacks/update */
    @POST(CarInsuranceApi.FEEDBACK_UPDATE_URL)
    suspend fun updateQuoteFeedback(
        @Body request: QuoteFeedbackUpdateRequest
    ): Response<QuoteFeedbackResponseDto>

    companion object {
        const val CV_PRODUCT_ID = 12
        const val VEHICLE_INFO_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/vehicle_info_user"
        const val VEHICLE_DATA_URL = "${NetworkConstants.QUOTE_API_BASE_URL}postservicecall/get_vehicle_data/{vehicleId}"
        const val MAPPING_INITIATE_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/vehicle/mapping_initiate/{vehicleId}"
        const val MAKE_MODEL_CLASS_LIST_URL =
            "${NetworkConstants.QUOTE_API_BASE_URL}vehicles_insurers_mappings/make_model_class/list_make_model_class"
        const val FUEL_VARIANT_ADV_URL =
            "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/cv_beta_GetFuelVariant_adv/{modelName}/{productId}/{makeName}"
        const val FUEL_VARIANT_QUOTES_URL =
            "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/cv_beta_GetFuelVariant/{modelId}/{productId}/{classCode}/{subClass}/{makeName}"
        const val PREV_INSURER_URL =
            "${NetworkConstants.QUOTE_API_BASE_URL}insurers/getPrevInsurer/{productId}"
        const val RTO_LIST_URL = "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/getrto/"
        const val PREMIUM_INITIATE_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_initiate"
        const val PREMIUM_SUMMARY_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_summary"
        const val PREMIUM_LIST_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_list_db"
        const val SAVE_USER_DATA_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/save_user_data"
    }
}
