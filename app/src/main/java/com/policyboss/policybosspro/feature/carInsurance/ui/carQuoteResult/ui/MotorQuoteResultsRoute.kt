package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.shareComparePdfToWhatsAppOrChooser
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.FilterCategory
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun MotorQuoteResultsRoute(
    viewModel: NewCarViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToForm: () -> Unit,
    onNavigateToUrl: (url: String, title: String) -> Unit,
    onNavigateToEditForm: () -> Unit = onNavigateToForm,
    onNavigateToFilters: (FilterCategory) -> Unit = {},
    onNavigateToPolicyDetail: () -> Unit = {},
    onNavigateToCompareQuotes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.ensureQuotesLoaded()
    }

    // Dismiss any lingering offline/retry snackbar as soon as connectivity returns
    LaunchedEffect(uiState.isOnline) {
        if (uiState.isOnline) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    BackHandler {
        onNavigateBack()
    }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        when (event) {
            is NewCarUiEvent.NavigateBack -> {
                onNavigateBack()
            }

            is NewCarUiEvent.NavigateBackToForm -> {
                onNavigateToForm()
            }

            is NewCarUiEvent.NavigateToEditForm -> {
                onNavigateToEditForm()
            }

            is NewCarUiEvent.NavigateToPolicyDetail -> {
                onNavigateToPolicyDetail()
            }

            is NewCarUiEvent.NavigateToCompareQuotes -> {
                onNavigateToCompareQuotes()
            }

            is NewCarUiEvent.OpenUrl -> {
                onNavigateToUrl(event.url, "Motor Insurance Quotes")
            }

            is NewCarUiEvent.ShareText -> {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, event.text)
                    type = "text/plain"
                }
                val shareIntent = Intent.createChooser(sendIntent, "Share Motor Quotes")
                context.startActivity(shareIntent)
            }

            is NewCarUiEvent.RequestShareComparePdf -> {
                viewModel.generateAndShareComparePdf(context)
            }

            is NewCarUiEvent.RequestShareSingleQuotePdf -> {
                viewModel.generateAndShareSingleQuotePdf(context, event.quote)
            }

            is NewCarUiEvent.ShareComparePdfReady -> {
                shareComparePdfToWhatsAppOrChooser(
                    context = context,
                    uri = Uri.parse(event.uriString),
                    crnNumber = event.crnNumber
                )
            }

            is NewCarUiEvent.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "OK",
                        duration = SnackbarDuration.Short
                    )
                }
            }

            else -> Unit
        }
    }

    MotorQuoteResultsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onBackClick = onNavigateBack,
        onNavigateToFilters = onNavigateToFilters,
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

