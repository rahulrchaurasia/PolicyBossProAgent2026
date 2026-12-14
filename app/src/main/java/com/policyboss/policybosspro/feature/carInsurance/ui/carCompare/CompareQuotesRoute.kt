package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesMapper
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesUiEvent
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.viewmodel.CompareQuotesViewModel
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun CompareQuotesRoute(
    newCarViewModel: NewCarViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBuyNow: (MotorQuote) -> Unit,
    modifier: Modifier = Modifier,
    compareViewModel: CompareQuotesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val newCarUiState by newCarViewModel.uiState.collectAsStateWithLifecycle()
    val compareUiState by compareViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val selectedQuotes = remember(
        newCarUiState.selectedQuotesForComparison,
        newCarUiState.quotes,
        newCarUiState.selectedSortOption,
        newCarUiState.isZextraBundleEnabled
    ) {
        CompareQuotesMapper.resolveSelectedQuotes(newCarUiState)
    }

    LaunchedEffect(selectedQuotes, newCarUiState) {
        compareViewModel.bindComparison(
            selectedQuotes = selectedQuotes,
            sourceUiState = newCarUiState
        )
    }

    val handleNavigateBack: () -> Unit = {
        newCarViewModel.onAction(NewCarAction.ClearCompareSelection)
        onNavigateBack()
    }

    ObserveAsEvents(flow = compareViewModel.uiEvent) { event ->
        when (event) {
            is CompareQuotesUiEvent.NavigateBack -> handleNavigateBack()

            is CompareQuotesUiEvent.OpenBuyNow -> {
                newCarViewModel.onAction(NewCarAction.OnBuyNowClick(event.quote))
                onNavigateToBuyNow(event.quote)
            }

            is CompareQuotesUiEvent.PdfDownloaded -> {
                Toast.makeText(context, "Saved ${event.fileName} to Downloads", Toast.LENGTH_SHORT).show()
                coroutineScope.launch {
                    val actionResult = snackbarHostState.showSnackbar(
                        message = "Downloaded ${event.fileName}",
                        actionLabel = "Open",
                        duration = SnackbarDuration.Long
                    )
                    if (actionResult == SnackbarResult.ActionPerformed) {
                        openPdfUri(context, Uri.parse(event.uriString))
                    }
                }
            }

            is CompareQuotesUiEvent.SharePdfReady -> {
                shareComparePdfToWhatsAppOrChooser(
                    context = context,
                    uri = Uri.parse(event.uriString),
                    crnNumber = compareUiState.crnNumber
                )
            }

            is CompareQuotesUiEvent.ShowMessage -> {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    CompareQuotesScreen(
        uiState = compareUiState,
        onBackClick = handleNavigateBack,
        onBuyNowClick = compareViewModel::onPremiumBuyNowClick,
        onToggleSection = compareViewModel::toggleSection,
        onDownloadClick = { compareViewModel.downloadPdf(context) },
        onShareClick = { compareViewModel.sharePdf(context) },
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )
}

private fun openPdfUri(context: Context, uri: Uri) {
    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(viewIntent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No PDF viewer installed on this device.", Toast.LENGTH_SHORT).show()
    }
}

internal fun shareComparePdfToWhatsAppOrChooser(
    context: Context,
    uri: Uri,
    crnNumber: String,
    preferWhatsApp: Boolean = true
) {
    val subject = if (crnNumber.isNotBlank()) {
        "Car Insurance Comparison - CRN $crnNumber"
    } else {
        "Car Insurance Comparison"
    }
    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, subject)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    if (preferWhatsApp) {
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val targeted = Intent(baseIntent).setPackage(pkg)
            try {
                context.startActivity(targeted)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next WhatsApp package or fall back to system chooser
            }
        }
    }

    context.startActivity(Intent.createChooser(baseIntent, "Share Quote PDF"))
}
