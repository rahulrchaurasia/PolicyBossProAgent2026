package com.policyboss.policybosspro.feature.bikeInsurance.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeLoadingUiEvent
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.ui.QuoteLoadingScreen
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun BikeQuoteLoadingRoute(
    viewModel: BikeViewModel,
    onCloseLoading: () -> Unit,
    onBackToForm: () -> Unit,
    onNavigateToQuotes: (quoteId: String, quoteUrl: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.onAction(BikeAction.OnCancelQuoteLoading)
    }

    ObserveAsEvents(flow = viewModel.loadingEvent) { event ->
        when (event) {
            is BikeLoadingUiEvent.CloseLoading -> onCloseLoading()
            is BikeLoadingUiEvent.NavigateToQuotes -> {
                viewModel.onAction(BikeAction.OnQuoteNavigationHandled)
                onNavigateToQuotes(event.quoteId, event.quoteUrl)
            }
        }
    }

    val firstName = uiState.customerName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    QuoteLoadingScreen(
        customerFirstName = firstName,
        quoteState = uiState.quoteState,
        errorTitle = "Unable to fetch bike quotes",
        progressDescription = "Curating bike insurance quotes",
        secondaryActionLabel = "Back to form",
        onCloseClick = {
            viewModel.onAction(BikeAction.OnCancelQuoteLoading)
            onBackToForm()
        },
        onRetryClick = { viewModel.onAction(BikeAction.OnRetryQuoteFetch) },
        modifier = modifier
    )
}
