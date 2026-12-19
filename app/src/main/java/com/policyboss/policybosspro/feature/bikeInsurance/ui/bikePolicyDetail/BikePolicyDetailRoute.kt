package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikePolicyDetail

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyBreakupDetails
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyDetailModelsCompat
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare.pdf.BikeCompareQuotePdfGenerator
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.MotorPolicyDetailScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BikePolicyDetailRoute(
    viewModel: BikeViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBuyNow: (BikeQuote) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedQuote = uiState.selectedPolicyDetailQuote ?: uiState.quotes.firstOrNull()
    var isSharingPdf by remember { mutableStateOf(false) }

    if (selectedQuote == null) {
        onNavigateBack()
        return
    }

    val bikeBreakup = remember(selectedQuote, uiState) {
        BikePolicyBreakupDetails.fromQuote(selectedQuote, uiState)
    }
    val screenBreakup = remember(bikeBreakup) {
        BikePolicyDetailModelsCompat.toCarBreakupDetails(bikeBreakup)
    }

    MotorPolicyDetailScreen(
        breakupDetails = screenBreakup,
        registrationNumber = if (uiState.isNewBike) "" else uiState.registrationNumber,
        isSharingPdf = isSharingPdf,
        isZextraTheme = uiState.isZextraActive,
        onBackClick = onNavigateBack,
        onBuyNowClick = { onNavigateToBuyNow(selectedQuote) },
        onShareClick = {
            if (isSharingPdf) return@MotorPolicyDetailScreen
            isSharingPdf = true
            scope.launch {
                try {
                    val compareState = viewModel.buildCompareUiState().let {
                        if (it.columns.isNotEmpty()) it else {
                            com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper.map(
                                listOf(selectedQuote),
                                uiState
                            )
                        }
                    }
                    val file = withContext(Dispatchers.IO) {
                        BikeCompareQuotePdfGenerator.generateToCacheFile(context, compareState)
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Bike Quote PDF"))
                } catch (e: Exception) {
                    Toast.makeText(context, "Unable to generate PDF: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    isSharingPdf = false
                }
            }
        }
    )
}
