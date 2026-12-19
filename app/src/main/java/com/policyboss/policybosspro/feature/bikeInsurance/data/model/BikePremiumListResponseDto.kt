package com.policyboss.policybosspro.feature.bikeInsurance.data.model

import com.policyboss.policybosspro.core.serializer.LenientNullableStringSerializer
import com.policyboss.policybosspro.feature.carInsurance.data.model.CompletionSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.InsurerInfoDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.InsurerPlanDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumBreakupDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListSummaryDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumRateDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Bike-specific `POST quote/premium_list_db` response DTO extending Car's insurer schema with
 * Zextra Plus `Plus_Insurer` (TP coverage insurer) and `Zextra_Response`.
 */
@Serializable
data class BikePremiumListResponseDto(
    @SerialName("Error") val error: JsonElement? = null,
    @SerialName("Summary") val summary: PremiumListSummaryDto? = null,
    @SerialName("Response") val response: List<BikeInsurerPremiumDto> = emptyList(),
    @SerialName("Zextra_Response") val zextraResponse: JsonObject? = null,
    @SerialName("Addon_Request") val addonRequest: JsonElement? = null,
    @SerialName("Error_Master") val errorMaster: Map<String, String> = emptyMap()
)

@Serializable
data class BikeInsurerPremiumDto(
    @SerialName("Service_Log_Id") val serviceLogId: Long? = null,
    @SerialName("Service_Log_Unique_Id_Core")
    @Serializable(with = LenientNullableStringSerializer::class)
    val serviceLogUniqueIdCore: String? = null,
    @SerialName("Service_Log_Unique_Id")
    @Serializable(with = LenientNullableStringSerializer::class)
    val serviceLogUniqueId: String? = null,
    @SerialName("Insurer_Id") val insurerId: Int? = null,
    @SerialName("Insurer") val insurer: InsurerInfoDto? = null,
    /** Zextra Plus TP coverage partner insurer (`Plus_Insurer`). */
    @SerialName("Plus_Insurer") val plusInsurer: InsurerInfoDto? = null,
    @SerialName("Premium_Breakup") val premiumBreakup: PremiumBreakupDto? = null,
    @SerialName("Premium_Rate") val premiumRate: PremiumRateDto? = null,
    @SerialName("Addon_List") val addonList: JsonElement? = null,
    @SerialName("Addon_Mode")
    @Serializable(with = LenientNullableStringSerializer::class)
    val addonMode: String? = null,
    @SerialName("Plan_List") val planList: List<InsurerPlanDto> = emptyList(),
    @SerialName("LM_Custom_Request") val customRequest: Map<String, JsonElement>? = null,
    @SerialName("Completion_Summary") val completionSummary: CompletionSummaryDto? = null,
    @SerialName("Error_Code")
    @Serializable(with = LenientNullableStringSerializer::class)
    val errorCode: String? = null,
    @SerialName("Error_Msg")
    @Serializable(with = LenientNullableStringSerializer::class)
    val errorMessage: String? = null,
    @SerialName("Error_Specific")
    @Serializable(with = LenientNullableStringSerializer::class)
    val errorSpecific: String? = null,
    @SerialName("Is_Special_Price") val isSpecialPrice: Boolean? = null
)
