package com.policyboss.policybosspro.feature.cvInsurance.model

sealed interface CvUiEvent {
    data object NavigateBack : CvUiEvent
    data object NavigateToQuoteLoading : CvUiEvent
    data object NavigateToQuoteResults : CvUiEvent
    data object NavigateBackFromFilter : CvUiEvent
    data class OpenWebView(val url: String, val title: String) : CvUiEvent
    data class ShowSnackbar(val message: String) : CvUiEvent
}

sealed interface CvLoadingUiEvent {
    data object CloseLoading : CvLoadingUiEvent
    data class NavigateToQuotes(val srn: String) : CvLoadingUiEvent
}
