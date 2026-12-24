package com.policyboss.policybosspro.feature.cvInsurance.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.carInsurance.ui.QuoteLoadingScreen
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvLoadingUiEvent
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun CvQuoteLoadingRoute(
    viewModel: CvViewModel,
    onBack: () -> Unit,
    onQuotesReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.onAction(CvAction.OnCancelQuoteLoading)
    }

    ObserveAsEvents(flow = viewModel.loadingEvent) { event ->
        when (event) {
            CvLoadingUiEvent.CloseLoading -> onBack()
            is CvLoadingUiEvent.NavigateToQuotes -> {
                viewModel.onAction(CvAction.OnQuoteNavigationHandled)
                onQuotesReady()
            }
        }
    }

    val firstName = uiState.customerName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    QuoteLoadingScreen(
        customerFirstName = firstName,
        quoteState = uiState.quoteFetchState,
        errorTitle = "Unable to fetch CV quotes",
        progressDescription = "Curating commercial vehicle insurance quotes",
        secondaryActionLabel = "Back to form",
        onCloseClick = {
            viewModel.onAction(CvAction.OnCancelQuoteLoading)
            onBack()
        },
        onRetryClick = { viewModel.onAction(CvAction.RetryQuoteInitiation) },
        modifier = modifier
    )
}
