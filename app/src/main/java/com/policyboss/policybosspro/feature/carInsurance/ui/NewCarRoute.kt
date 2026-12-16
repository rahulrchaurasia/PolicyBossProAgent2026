package com.policyboss.policybosspro.feature.carInsurance.ui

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
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleLookupState
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun NewCarRoute(
    entryMode: CarEntryMode,
    onNavigateBack: () -> Unit,
    onNavigateToQuoteLoading: () -> Unit,
    modifier: Modifier = Modifier,
    carNumber: String? = null,
    isEditMode: Boolean = false,
    onCloseToHome: () -> Unit = onNavigateBack,
    onOpenWebView: (url: String, title: String) -> Unit,
    viewModel: NewCarViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(entryMode, carNumber, isEditMode) {
        if (!isEditMode) {
            viewModel.initForMode(entryMode = entryMode, carNumber = carNumber)
        }
    }

    if (isEditMode) {
        BackHandler {
            onNavigateBack()
        }
    }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        when (event) {
            is NewCarUiEvent.NavigateBack -> {
                onNavigateBack()
            }

            is NewCarUiEvent.NavigateToQuoteLoading -> {
                onNavigateToQuoteLoading()
            }

            is NewCarUiEvent.ShowSnackbar -> {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }

            is NewCarUiEvent.OpenWebView -> {
                onOpenWebView(event.url, event.title)
            }

            is NewCarUiEvent.OpenUrl -> {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(event.url))
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(context, "Cannot open URL", Toast.LENGTH_SHORT).show()
                }
            }

            else -> Unit
        }
    }

    // Registration lookup (vehicle_info_user + model_list) reuses the quote loader UI
    if (uiState.isVehicleLookupInProgress) {
        BackHandler {
            viewModel.onAction(NewCarAction.OnCancelVehicleLookup)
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
            title = "We are fetching your\ncar details!",
            errorTitle = MotorQuoteMessages.TITLE_FETCH_CAR_DETAILS,
            secondaryActionLabel = null, // error offers only "Try again" and the close (X) button
            progressDescription = "Fetching car details",
            onCloseClick = {
                viewModel.onAction(NewCarAction.OnCancelVehicleLookup)
                onCloseToHome()
            },
            onRetryClick = { viewModel.onAction(NewCarAction.OnRetryVehicleLookup) },
            modifier = modifier
        )
        return
    }

    NewCarScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier
    )
}
