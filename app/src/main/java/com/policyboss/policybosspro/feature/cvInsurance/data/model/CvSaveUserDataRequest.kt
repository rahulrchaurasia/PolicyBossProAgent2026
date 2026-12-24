package com.policyboss.policybosspro.feature.cvInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for `POST quote/save_user_data` in Commercial Vehicle flow (`data_type = "addon"`).
 */
@Serializable
data class CvSaveUserDataRequest(
    @SerialName("data_type") val dataType: String = "addon",
    @SerialName("search_reference_number") val searchReferenceNumber: String,
    @SerialName("addon_standalone") val addonStandalone: Map<String, String> = emptyMap(),
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY
)
