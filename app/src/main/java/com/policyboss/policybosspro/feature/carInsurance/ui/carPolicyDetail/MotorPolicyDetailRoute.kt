package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail

import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.shareComparePdfToWhatsAppOrChooser
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents

@Composable
fun MotorPolicyDetailRoute(
    viewModel: NewCarViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBuyNow: (MotorQuote) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedQuote = uiState.selectedPolicyDetailQuote
        ?: uiState.recommendedQuote
        ?: uiState.quotes.firstOrNull()

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        when (event) {
            is NewCarUiEvent.RequestSharePolicyDetailPdf -> {
                viewModel.generateAndSharePolicyDetailPdf(context, event.quote)
            }

            is NewCarUiEvent.ShareComparePdfReady -> {
                shareComparePdfToWhatsAppOrChooser(
                    context = context,
                    uri = Uri.parse(event.uriString),
                    crnNumber = event.crnNumber,
                    preferWhatsApp = false
                )
            }

            is NewCarUiEvent.ShowSnackbar -> {
                Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }

            else -> Unit
        }
    }

    val breakupDetails = PolicyBreakupDetails.fromQuote(
        quote = selectedQuote,
        uiState = uiState
    )
    val makePart = uiState.make.trim()
    val modelPart = uiState.model.trim().ifBlank { uiState.selectedModel?.label?.trim().orEmpty() }
    val fuelPart = uiState.fuel.trim().ifBlank { uiState.selectedFuel?.label?.trim().orEmpty() }
    val makeModelFuel = listOfNotNull(
        makePart.takeIf { it.isNotBlank() },
        modelPart.takeIf { it.isNotBlank() && !it.equals(makePart, ignoreCase = true) },
        fuelPart.takeIf { it.isNotBlank() }
    )
    val bannerTitle = if (makeModelFuel.isNotEmpty()) {
        makeModelFuel.joinToString(", ")
    } else {
        breakupDetails.vehicleInfo.carModel
            .split(",")
            .take(3)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { breakupDetails.vehicleInfo.carModel }
    }

    MotorPolicyDetailScreen(
        breakupDetails = breakupDetails,
        bannerTitle = bannerTitle,
        registrationNumber = uiState.registrationNumber,
        isSharingPdf = selectedQuote != null && uiState.sharingQuoteId == selectedQuote.id,
        isZextraTheme = uiState.isZextraBundleEnabled,
        onShareClick = {
            selectedQuote?.let { quote ->
                viewModel.onAction(NewCarAction.OnSharePolicyDetailClick(quote))
            }
        },
        onBackClick = onNavigateBack,
        onBuyNowClick = {
            selectedQuote?.let { quote ->
                viewModel.onAction(NewCarAction.OnBuyNowClick(quote))
                onNavigateToBuyNow(quote)
            }
        },
        modifier = modifier
    )
}
