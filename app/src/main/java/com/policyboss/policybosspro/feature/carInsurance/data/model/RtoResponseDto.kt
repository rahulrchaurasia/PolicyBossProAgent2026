package com.policyboss.policybosspro.feature.carInsurance.data.model

import com.policyboss.policybosspro.core.serializer.LenientNullableStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One state group returned by `GET https://api.policyboss.com:5443/vehicles/getrto/`.
 */
@Serializable
data class RtoStateDto(
    @SerialName("_id")
    @Serializable(with = LenientNullableStringSerializer::class)
    val id: String? = null,
    @SerialName("VehicleCity_RTOCode")
    @Serializable(with = LenientNullableStringSerializer::class)
    val vehicleCityRtoCode: String? = null,
    @SerialName("State_Name")
    @Serializable(with = LenientNullableStringSerializer::class)
    val stateName: String? = null,
    @SerialName("Rtolist")
    val rtoList: List<RtoEntryDto> = emptyList()
)

@Serializable
data class RtoEntryDto(
    @SerialName("VehicleCity_Id")
    @Serializable(with = LenientNullableStringSerializer::class)
    val vehicleCityId: String? = null,
    @SerialName("VehicleCity_RTOCode")
    @Serializable(with = LenientNullableStringSerializer::class)
    val vehicleCityRtoCode: String? = null,
    @SerialName("RTO_City")
    @Serializable(with = LenientNullableStringSerializer::class)
    val rtoCity: String? = null,
    @SerialName("VehicleTariff_Zone")
    @Serializable(with = LenientNullableStringSerializer::class)
    val vehicleTariffZone: String? = null
)
