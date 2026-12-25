package com.policyboss.policybosspro.feature.carInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.core.serializer.LenientNullableStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Request body for `POST postservicecall/pb_feedbacks/save`. */
@Serializable
data class QuoteFeedbackSaveRequest(
    @SerialName("customer_name") val customerName: String,
    @SerialName("crn") val crn: Long,
    /** Second part of the search reference (`SRN-..._<udid>`). */
    @SerialName("udid") val udid: String,
    @SerialName("ss_id") val ssId: Int,
    @SerialName("agent_name") val agentName: String,
    @SerialName("agent_uid") val agentUid: String,
    /** The website sends its page address; the app has no page, so it is blank. */
    @SerialName("quote_url") val quoteUrl: String = "",
    /** `Positive` or `Negative`. */
    @SerialName("feedback") val feedback: String,
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY
)

/** Request body for `POST postservicecall/pb_feedbacks/update`. */
@Serializable
data class QuoteFeedbackUpdateRequest(
    @SerialName("PB_Feedback_Id") val feedbackId: String,
    @SerialName("Feedback_Positive") val positiveTags: List<String> = emptyList(),
    @SerialName("Feedback_Negative") val negativeTags: List<String> = emptyList(),
    @SerialName("Remarks") val remarks: String,
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY
)

/** Answer of both feedback calls; `Data` of the save call is the feedback id. */
@Serializable
data class QuoteFeedbackResponseDto(
    @SerialName("Status")
    @Serializable(with = LenientNullableStringSerializer::class)
    val status: String? = null,
    @SerialName("Data")
    @Serializable(with = LenientNullableStringSerializer::class)
    val data: String? = null
)
