package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
enum class CvEntryMode {
    WITH_CV_NUMBER,
    WITHOUT_CV_NUMBER,
    NEW_CV
}
