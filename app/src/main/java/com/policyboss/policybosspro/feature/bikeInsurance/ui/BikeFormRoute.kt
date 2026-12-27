package com.policyboss.policybosspro.feature.bikeInsurance.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeEntryMode
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiEvent
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.feature.carInsurance.ui.QuoteLoadingScreen
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun BikeFormRoute(
    entryMode: BikeEntryMode,
    onNavigateBack: () -> Unit,
    onNavigateToQuoteLoading: () -> Unit,
    modifier: Modifier = Modifier,
    bikeNumber: String? = null,
    isEditMode: Boolean = false,
    onCloseToHome: () -> Unit = onNavigateBack,
    onOpenWebView: (url: String, title: String) -> Unit,
    viewModel: BikeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(entryMode, bikeNumber, isEditMode) {
        if (!isEditMode) {
            viewModel.initForMode(entryMode = entryMode, bikeNumber = bikeNumber)
        }
    }

    if (isEditMode) {
        BackHandler {
            viewModel.onAction(BikeAction.OnCancelEditFromResults)
            onNavigateBack()
        }
    }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        when (event) {
            is BikeUiEvent.NavigateBack -> onNavigateBack()
            is BikeUiEvent.NavigateToQuoteLoading -> onNavigateToQuoteLoading()
            is BikeUiEvent.ShowSnackbar -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            is BikeUiEvent.OpenWebView -> onOpenWebView(event.url, event.title)
            is BikeUiEvent.OpenUrl -> {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.url)))
                } catch (_: Exception) {
                    Toast.makeText(context, "Cannot open URL", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (uiState.isVehicleLookupInProgress) {
        BackHandler {
            viewModel.onAction(BikeAction.OnCancelVehicleLookup)
            onCloseToHome()
        }
        val lookupState = uiState.vehicleLookupState
        QuoteLoadingScreen(
            customerFirstName = "",
            quoteState = if (lookupState is VehicleLookupState.Error) {
                QuoteFetchState.Error(lookupState.message, lookupState.title, lookupState.kind, lookupState.code)
            } else {
                QuoteFetchState.Loading
            },
            title = "Fetching bike details",
            errorTitle = "Unable to fetch bike details",
            secondaryActionLabel = "Continue without bike number",
            progressDescription = "Fetching your bike details from Vahan",
            onCloseClick = {
                viewModel.onAction(BikeAction.OnCancelVehicleLookup)
                onCloseToHome()
            },
            onRetryClick = { viewModel.onAction(BikeAction.OnRetryVehicleLookup) },
            onSecondaryClick = { viewModel.onAction(BikeAction.OnContinueWithoutVehicleInfo) },
            modifier = modifier
        )
        return
    }

    BikeFormScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}
