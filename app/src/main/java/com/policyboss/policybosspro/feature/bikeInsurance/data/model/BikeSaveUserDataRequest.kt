package com.policyboss.policybosspro.feature.bikeInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for `POST quote/save_user_data` in Two-Wheeler flow (`addon` & `addon_bundle`).
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BikeSaveUserDataRequest(
    @SerialName("data_type") val dataType: String = "addon",
    @SerialName("search_reference_number") val searchReferenceNumber: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_bundle_cpa_rsa") val isBundleCpaRsa: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_opted_standalone_cpa") val isOptedStandaloneCpa: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("pa_owner_driver_si") val paOwnerDriverSi: Int? = null,
    @SerialName("addon_standalone") val addonStandalone: Map<String, String> = emptyMap(),
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY
)
