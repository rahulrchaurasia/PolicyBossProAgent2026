package com.policyboss.policybosspro.feature.carInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.core.serializer.LenientNullableStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for `POST quote/save_user_data`.
 * Saves selected standalone add-ons before re-running `premium_initiate`.
 */
@Serializable
data class SaveUserDataRequest(
    @SerialName("data_type") val dataType: String = "addon",
    @SerialName("search_reference_number") val searchReferenceNumber: String,
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY,
    @SerialName("addon_standalone") val addonStandalone: Map<String, String> = emptyMap()
)

@Serializable
data class SaveUserDataResponseDto(
    @SerialName("Msg")
    @Serializable(with = LenientNullableStringSerializer::class)
    val msg: String? = null,
    @SerialName("Id") val id: Long? = null
)
