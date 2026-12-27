package com.policyboss.policybosspro.feature.cvInsurance.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.feature.carInsurance.ui.QuoteLoadingScreen
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvEntryMode
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiEvent
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun CvFormRoute(
    viewModel: CvViewModel,
    entryMode: CvEntryMode,
    cvNumber: String?,
    isEditingFromResults: Boolean = false,
    onBack: () -> Unit,
    onNavigateToLoading: () -> Unit,
    onOpenWebView: (url: String, title: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(entryMode, cvNumber, isEditingFromResults) {
        if (isEditingFromResults) {
            viewModel.onAction(CvAction.OnOpenEditFromResults)
        } else {
            viewModel.initForMode(entryMode = entryMode, cvNumber = cvNumber)
        }
    }

    if (isEditingFromResults) {
        BackHandler {
            viewModel.onAction(CvAction.OnCancelEditFromResults)
            onBack()
        }
    }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        when (event) {
            CvUiEvent.NavigateBack -> onBack()
            CvUiEvent.NavigateToQuoteLoading -> onNavigateToLoading()
            is CvUiEvent.OpenWebView -> onOpenWebView(event.url, event.title)
            is CvUiEvent.ShowSnackbar -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            else -> Unit
        }
    }

    if (uiState.isVehicleLookupInProgress) {
        BackHandler {
            viewModel.onAction(CvAction.CancelVehicleLookup)
        }
        val lookupState = uiState.vehicleLookupState
        QuoteLoadingScreen(
            customerFirstName = "",
            quoteState = if (lookupState is VehicleLookupState.Error) {
                QuoteFetchState.Error(lookupState.message, lookupState.title, lookupState.kind, lookupState.code)
            } else {
                QuoteFetchState.Loading
            },
            title = "Fetching CV details",
            errorTitle = "Unable to fetch CV details",
            secondaryActionLabel = "Continue without vehicle number",
            progressDescription = "Fetching your commercial vehicle details from Vahan",
            onCloseClick = { viewModel.onAction(CvAction.CancelVehicleLookup) },
            onRetryClick = { viewModel.onAction(CvAction.RetryVehicleLookup) },
            onSecondaryClick = { viewModel.onAction(CvAction.ContinueWithoutVehicleInfo) },
            modifier = modifier
        )
        return
    }

    CvFormScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}
