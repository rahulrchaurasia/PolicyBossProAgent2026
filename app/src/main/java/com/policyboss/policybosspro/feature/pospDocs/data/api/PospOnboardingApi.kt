package com.policyboss.policybosspro.feature.pospDocs.data.api

import com.policyboss.policybosspro.core.network.NetworkConstants
import kotlinx.serialization.json.JsonElement
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The website's POSP onboarding APIs, up to "Proceed to KYC".
 * Responses are raw JSON because the API mixes types; PospOnboardingMapper reads them.
 */
interface PospOnboardingApi {

    /** GET https://api.policyboss.com:5443/onboarding/get_posp_doc_log_details?User_Id={ssid} */
    @GET("${ONBOARDING}get_posp_doc_log_details")
    suspend fun getDocumentStatuses(@Query("User_Id") ssId: String): Response<JsonElement>

    /**
     * What the user saved earlier, in `POSP_USER`. GET https://horizon.policyboss.com:5443/posps/dsas/view/{ssid}
     * The website's get_user_status needs its login session, and get_posp_doc_details doesn't have these fields.
     */
    @GET("${NetworkConstants.BASE_URL}posps/dsas/view/{ssid}")
    suspend fun getSavedDetails(@Path("ssid") ssId: String): Response<JsonElement>

    /** Removes one uploaded document. GET https://api.policyboss.com:5443/onboarding/remove_documents?User_Id={ssid}&Doc_Type={type} */
    @GET("${ONBOARDING}remove_documents")
    suspend fun removeDocument(
        @Query("User_Id") ssId: String,
        @Query("Doc_Type") docType: String,
    ): Response<JsonElement>

    /** GET https://api.policyboss.com:5443/generateOTP/{mobile}/{email}/EduApp/515/EduApp */
    @GET("${HOST}generateOTP/{mobile}/{email}/EduApp/515/EduApp")
    suspend fun generateOtp(@Path("mobile") mobile: String, @Path("email") email: String): Response<JsonElement>

    /** GET https://api.policyboss.com:5443/resendOTP/{mobile}/{email}/EduApp/515/EduApp */
    @GET("${HOST}resendOTP/{mobile}/{email}/EduApp/515/EduApp")
    suspend fun resendOtp(@Path("mobile") mobile: String, @Path("email") email: String): Response<JsonElement>

    /** GET https://api.policyboss.com:5443/onboarding/verifyOTP/{mobile}/{otp} */
    @GET("${ONBOARDING}verifyOTP/{mobile}/{otp}")
    suspend fun verifyOtp(@Path("mobile") mobile: String, @Path("otp") otp: String): Response<JsonElement>

    /**
     * Reads the photo, PAN card or cheque.
     * POST https://api.policyboss.com:5443/onboarding/api_verification (multipart)
     */
    @Multipart
    @POST("${ONBOARDING}api_verification")
    suspend fun readDocument(@Part parts: List<MultipartBody.Part>): Response<JsonElement>

    /** GET https://api.policyboss.com:5443/onboarding/check_pan_status?pan={pan}&ss_id={ssid} */
    @GET("${ONBOARDING}check_pan_status")
    suspend fun checkPanStatus(@Query("pan") pan: String, @Query("ss_id") ssId: String): Response<JsonElement>

    /** POST https://api.policyboss.com:5443/onboarding/zoop_pan_verification (User_Id, Pan_Number, Doc_Type) */
    @FormUrlEncoded
    @POST("${ONBOARDING}zoop_pan_verification")
    suspend fun verifyPan(@FieldMap fields: Map<String, String>): Response<JsonElement>

    /** POST https://api.policyboss.com:5443/onboarding/bank_ifsc_verification (User_Id, Ifsc, doc_type) */
    @FormUrlEncoded
    @POST("${ONBOARDING}bank_ifsc_verification")
    suspend fun findBank(@FieldMap fields: Map<String, String>): Response<JsonElement>

    /** POST https://api.policyboss.com:5443/onboarding/bank_details_verification (User_Id, Account_Number, Ifsc_Code, docType) */
    @FormUrlEncoded
    @POST("${ONBOARDING}bank_details_verification")
    suspend fun verifyBankAccount(@FieldMap fields: Map<String, String>): Response<JsonElement>

    /** GET https://api.policyboss.com:5443/onboarding/get_pincode_details?Pincode={pincode} */
    @GET("${ONBOARDING}get_pincode_details")
    suspend fun getPincodeDetails(@Query("Pincode") pincode: String): Response<JsonElement>

    /**
     * POST https://api.policyboss.com:5443/onboarding/update_doc_log
     * (Mobile_Number, User_Id, Verified_By_API, Uploaded_By_Ss_Id, Doc_Type, Remark)
     */
    @FormUrlEncoded
    @POST("${ONBOARDING}update_doc_log")
    suspend fun updateDocLog(@FieldMap fields: Map<String, String>): Response<JsonElement>

    /** POST https://api.policyboss.com:5443/onboarding/upload_onboarding_documents (multipart) */
    @Multipart
    @POST("${ONBOARDING}upload_onboarding_documents")
    suspend fun uploadDocuments(@Part parts: List<MultipartBody.Part>): Response<JsonElement>

    /**
     * POST https://api.policyboss.com:5443/onboarding/update_posp_user_test
     * TODO(before release): backend to confirm this "_test" address is the live one (the website uses it).
     */
    @FormUrlEncoded
    @POST("${ONBOARDING}update_posp_user_test")
    suspend fun updateProfile(@FieldMap fields: Map<String, String>): Response<JsonElement>

    /** KYC result and training. GET https://api.policyboss.com:5443/onboarding/get_posp_user_status?Ss_Id={ssid} */
    @GET("${ONBOARDING}get_posp_user_status")
    suspend fun getUserStatus(@Query("Ss_Id") ssId: String): Response<JsonElement>

    /** Starts the 30-hour training. GET https://api.policyboss.com:5443/onboarding/start_training_call?ss_id={ssid} */
    @GET("${ONBOARDING}start_training_call")
    suspend fun startTraining(@Query("ss_id") ssId: String): Response<JsonElement>

    /** Final submit OTP. GET https://api.policyboss.com:5443/generateOTP_New/{mobile}/DOCUMENT-UPLOAD/0/0/{email} */
    @GET("${HOST}generateOTP_New/{mobile}/DOCUMENT-UPLOAD/0/0/{email}")
    suspend fun generateFinalOtp(@Path("mobile") mobile: String, @Path("email") email: String): Response<JsonElement>

    /** Final submit OTP check. GET https://api.policyboss.com:5443/verifyOTP_New/{otp}/{mobile}/0/{email}/DOCUMENT-UPLOAD */
    @GET("${HOST}verifyOTP_New/{otp}/{mobile}/0/{email}/DOCUMENT-UPLOAD")
    suspend fun verifyFinalOtp(@Path("otp") otp: String, @Path("mobile") mobile: String, @Path("email") email: String): Response<JsonElement>

    /** Submit + email the appointment letter. GET https://api.policyboss.com:5443/onboarding/send_appointment_letter_mail?ss_id={ssid}&otp={otp} */
    @GET("${ONBOARDING}send_appointment_letter_mail")
    suspend fun sendAppointmentLetter(@Query("ss_id") ssId: String, @Query("otp") otp: String): Response<JsonElement>

    private companion object {
        const val HOST = NetworkConstants.QUOTE_API_BASE_URL
        const val ONBOARDING = "${HOST}onboarding/"
    }
}
