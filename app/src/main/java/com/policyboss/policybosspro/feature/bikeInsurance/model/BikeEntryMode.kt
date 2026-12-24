package com.policyboss.policybosspro.feature.bikeInsurance.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
enum class BikeEntryMode {
    WITH_BIKE_NUMBER,
    WITHOUT_BIKE_NUMBER,
    NEW_BIKE
}
