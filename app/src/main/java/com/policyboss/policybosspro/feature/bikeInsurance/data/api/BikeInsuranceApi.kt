package com.policyboss.policybosspro.feature.bikeInsurance.data.api

import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumListResponseDto
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikeSaveUserDataRequest
import com.policyboss.policybosspro.feature.carInsurance.data.api.CarInsuranceApi
import com.policyboss.policybosspro.feature.carInsurance.data.model.FuelVariantResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PreferredMakeModelDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSearchRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSummaryResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackUpdateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.SaveUserDataResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API contract for Two-Wheeler / Bike Insurance (`product_id = 10`).
 * Strictly mirrors endpoints and payloads documented in `docs/bike_insurance_spec.md`.
 */
interface BikeInsuranceApi {

    @POST(VEHICLE_INFO_URL)
    suspend fun getVehicleInfo(
        @Body request: VehicleInfoRequest
    ): Response<VehicleInfoResponseDto>

    @GET(MODEL_LIST_URL)
    suspend fun getModelList(
        @Query("product_id") productId: Int = BIKE_PRODUCT_ID
    ): Response<JsonElement>

    @GET(PREFERRED_MAKE_MODEL_URL)
    suspend fun getPreferredMakeModels(
        @Query("ss_id") ssId: Int,
        @Query("product_id") productId: Int = BIKE_PRODUCT_ID
    ): Response<List<PreferredMakeModelDto>>

    @GET(FUEL_VARIANT_URL)
    suspend fun getFuelVariants(
        @Path("modelId") modelId: String,
        @Path("productId") productId: Int = BIKE_PRODUCT_ID,
        @Path("makeName") makeName: String
    ): Response<FuelVariantResponseDto>

    @GET(FUEL_VARIANT_CC_URL)
    suspend fun getFuelVariantsWithCcRange(
        @Path("modelId") modelId: String,
        @Path("productId") productId: Int = BIKE_PRODUCT_ID,
        @Path("makeName") makeName: String,
        @Path("ccMin") ccMin: Int,
        @Path("ccMax") ccMax: Int
    ): Response<FuelVariantResponseDto>

    @GET(PREV_INSURER_URL)
    suspend fun getPreviousInsurers(
        @Path("productId") productId: Int = BIKE_PRODUCT_ID
    ): Response<JsonElement>

    @GET(RTO_LIST_URL)
    suspend fun getRtoList(): Response<JsonElement>

    @POST(PREMIUM_INITIATE_URL)
    suspend fun premiumInitiate(
        @Body request: BikePremiumInitiateRequest
    ): Response<PremiumInitiateResponseDto>

    @POST(PREMIUM_INITIATE_ZEXTRA_PLUS_URL)
    suspend fun premiumInitiateZextraPlus(
        @Body request: BikePremiumInitiateRequest
    ): Response<PremiumInitiateResponseDto>

    @POST(PREMIUM_SUMMARY_URL)
    suspend fun premiumSummary(
        @Body request: PremiumSearchRequest
    ): Response<PremiumSummaryResponseDto>

    @POST(PREMIUM_LIST_URL)
    suspend fun premiumList(
        @Body request: PremiumSearchRequest
    ): Response<BikePremiumListResponseDto>

    @POST(SAVE_USER_DATA_URL)
    suspend fun saveUserData(
        @Body request: BikeSaveUserDataRequest
    ): Response<SaveUserDataResponseDto>

    @GET(BUNDLE_PAYMENT_DETAILS_URL)
    suspend fun getBundlePaymentDetails(
        @Query("crn") crn: Long
    ): Response<JsonElement>

    @GET(MOTOR_PB_RATES_URL)
    suspend fun getMotorPbRates(): Response<JsonElement>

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
        const val BIKE_PRODUCT_ID = 10
        const val VEHICLE_INFO_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/vehicle_info_user"
        const val MODEL_LIST_URL = "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/model_list"
        const val PREFERRED_MAKE_MODEL_URL = "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/get_preferred/make_model"
        const val FUEL_VARIANT_URL = "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/beta_GetFuelVariant/{modelId}/{productId}/{makeName}"
        const val FUEL_VARIANT_CC_URL = "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/beta_GetFuelVariant/{modelId}/{productId}/{makeName}/{ccMin}/{ccMax}"
        const val PREV_INSURER_URL = "${NetworkConstants.QUOTE_API_BASE_URL}insurers/getPrevInsurer/{productId}"
        const val RTO_LIST_URL = "${NetworkConstants.QUOTE_API_BASE_URL}vehicles/getrto/"
        const val PREMIUM_INITIATE_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_initiate"
        const val PREMIUM_INITIATE_ZEXTRA_PLUS_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_initiate_zextra_plus"
        const val PREMIUM_SUMMARY_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_summary"
        const val PREMIUM_LIST_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/premium_list_db"
        const val SAVE_USER_DATA_URL = "${NetworkConstants.QUOTE_API_BASE_URL}quote/save_user_data"
        const val BUNDLE_PAYMENT_DETAILS_URL = "${NetworkConstants.QUOTE_API_BASE_URL}postservicecall/get_bundle_payment_details"
        const val MOTOR_PB_RATES_URL = "https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json"
    }
}
