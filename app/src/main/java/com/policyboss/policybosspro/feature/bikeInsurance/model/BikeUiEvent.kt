package com.policyboss.policybosspro.feature.bikeInsurance.model

sealed interface BikeUiEvent {
    data object NavigateBack : BikeUiEvent
    data object NavigateToQuoteLoading : BikeUiEvent
    data class ShowSnackbar(val message: String) : BikeUiEvent
    data class OpenWebView(val url: String, val title: String) : BikeUiEvent
    data class OpenUrl(val url: String) : BikeUiEvent
}

sealed interface BikeLoadingUiEvent {
    data object CloseLoading : BikeLoadingUiEvent
    data class NavigateToQuotes(val quoteId: String, val quoteUrl: String?) : BikeLoadingUiEvent
}
