package com.policyboss.policybosspro.feature.carInsurance.model

sealed interface NewCarUiEvent {
    data object NavigateBack : NewCarUiEvent
    data object NavigateBackToForm : NewCarUiEvent
    data object NavigateToEditForm : NewCarUiEvent
    data object NavigateToQuoteLoading : NewCarUiEvent
    data object NavigateToPolicyDetail : NewCarUiEvent
    data object NavigateToCompareQuotes : NewCarUiEvent
    data class ShowSnackbar(val message: String) : NewCarUiEvent
    data class OpenUrl(val url: String) : NewCarUiEvent

    /** Opens [url] inside the app in the common WebView screen. */
    data class OpenWebView(val url: String, val title: String) : NewCarUiEvent
    data class ShareText(val text: String) : NewCarUiEvent
    data object RequestShareComparePdf : NewCarUiEvent
    data class RequestShareSingleQuotePdf(val quote: MotorQuote) : NewCarUiEvent
    data class RequestSharePolicyDetailPdf(val quote: MotorQuote) : NewCarUiEvent
    data class ShareComparePdfReady(val uriString: String, val crnNumber: String) : NewCarUiEvent
}

sealed interface QuoteLoadingUiEvent {
    data class NavigateToQuotes(val quoteId: String, val quoteUrl: String?) : QuoteLoadingUiEvent
    data object NavigateBackToFormForValidation : QuoteLoadingUiEvent
    data object CloseLoading : QuoteLoadingUiEvent
    data class ShowSnackbar(val message: String) : QuoteLoadingUiEvent
}
