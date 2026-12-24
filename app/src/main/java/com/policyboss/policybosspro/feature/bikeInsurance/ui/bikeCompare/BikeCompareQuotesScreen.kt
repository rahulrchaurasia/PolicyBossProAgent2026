package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuoteColumn
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesUiState
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare.pdf.BikeCompareQuotePdfGenerator
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareAccordionSection
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareBottomBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareHeaderBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfAction
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumBold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BikeCompareQuotesRoute(
    viewModel: BikeViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBuyNow: (BikeQuote) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val compareState = remember(uiState.selectedCompareQuotes, uiState) {
        viewModel.buildCompareUiState()
    }
    var expandedIds by remember {
        mutableStateOf(
            setOf(
                BikeCompareQuotesUiState.SECTION_OD,
                BikeCompareQuotesUiState.SECTION_TP,
                BikeCompareQuotesUiState.SECTION_BUNDLE,
                BikeCompareQuotesUiState.SECTION_ADDONS
            )
        )
    }
    var activePdfAction by remember { mutableStateOf<ComparePdfAction?>(null) }

    val navigateBackAndReset: () -> Unit = {
        viewModel.onAction(BikeAction.OnClearCompareSelection)
        onNavigateBack()
    }

    BikeCompareQuotesScreen(
        compareState = compareState,
        expandedSectionIds = expandedIds,
        activePdfAction = activePdfAction,
        onBackClick = navigateBackAndReset,
        onToggleSection = { id ->
            expandedIds = if (id in expandedIds) expandedIds - id else expandedIds + id
        },
        onBuyNowClick = onNavigateToBuyNow,
        onDownloadClick = {
            if (activePdfAction != null) return@BikeCompareQuotesScreen
            activePdfAction = ComparePdfAction.DOWNLOAD
            scope.launch {
                try {
                    val (_, fileName) = withContext(Dispatchers.IO) {
                        BikeCompareQuotePdfGenerator.saveToDownloads(context, compareState)
                    }
                    Toast.makeText(context, "Saved $fileName to Downloads", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to save PDF: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    activePdfAction = null
                }
            }
        },
        onShareClick = {
            if (activePdfAction != null) return@BikeCompareQuotesScreen
            activePdfAction = ComparePdfAction.SHARE
            scope.launch {
                try {
                    val file = withContext(Dispatchers.IO) {
                        BikeCompareQuotePdfGenerator.generateToCacheFile(context, compareState)
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val whatsAppIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setPackage("com.whatsapp")
                    }
                    try {
                        context.startActivity(whatsAppIntent)
                    } catch (_: Exception) {
                        context.startActivity(Intent.createChooser(Intent(whatsAppIntent).setPackage(null), "Share Compare PDF"))
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to share PDF: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    activePdfAction = null
                }
            }
        }
    )
}

@Composable
fun BikeCompareQuotesScreen(
    compareState: BikeCompareQuotesUiState,
    expandedSectionIds: Set<String>,
    activePdfAction: ComparePdfAction?,
    onBackClick: () -> Unit,
    onToggleSection: (String) -> Unit,
    onBuyNowClick: (BikeQuote) -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.ProfileCardBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CompareHeaderBar(crnNumber = compareState.crnNumber, onBackClick = onBackClick)
        },
        bottomBar = {
            CompareBottomBar(
                activePdfAction = activePdfAction,
                onDownloadClick = onDownloadClick,
                onShareClick = onShareClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AppColors.ProfileCardBackground),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "insurer_header") {
                BikeCompareInsurerHeader(
                    columns = compareState.columns,
                    onBuyNowClick = onBuyNowClick
                )
                HorizontalDivider(color = AppColors.Slate200, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (compareState.odSection.rows.isNotEmpty()) {
                item(key = "od_section") {
                    CompareAccordionSection(
                        section = compareState.odSection,
                        isExpanded = expandedSectionIds.contains(compareState.odSection.id),
                        onToggleExpand = { onToggleSection(compareState.odSection.id) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            item(key = "tp_section") {
                CompareAccordionSection(
                    section = compareState.tpSection,
                    isExpanded = expandedSectionIds.contains(compareState.tpSection.id),
                    onToggleExpand = { onToggleSection(compareState.tpSection.id) }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            compareState.bundleSection?.let { bundleSection ->
                item(key = "bundle_section") {
                    CompareAccordionSection(
                        section = bundleSection,
                        isExpanded = expandedSectionIds.contains(bundleSection.id),
                        onToggleExpand = { onToggleSection(bundleSection.id) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            compareState.addonSection?.let { addonSection ->
                item(key = "addon_section") {
                    CompareAccordionSection(
                        section = addonSection,
                        isExpanded = expandedSectionIds.contains(addonSection.id),
                        onToggleExpand = { onToggleSection(addonSection.id) }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            item(key = "gst_row") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AppColors.Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            text = compareState.gstRow.label,
                            style = MaterialTheme.typography.bodyMediumBold,
                            color = AppColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            compareState.gstRow.values.forEach { value ->
                                Text(
                                    text = value,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.PrimaryBlue,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BikeCompareInsurerHeader(
    columns: List<BikeCompareQuoteColumn>,
    onBuyNowClick: (BikeQuote) -> Unit
) {
    val context = LocalContext.current
    Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            columns.forEachIndexed { idx, col ->
                if (idx > 0) {
                    VerticalDivider(color = AppColors.Slate200, thickness = 1.dp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (col.isZextraPlusQuote && !col.plusInsurerName.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = buildTrimmedLogoRequest(
                                    context = context,
                                    url = col.insurerLogoUrl ?: col.insurerLogoBackupUrl.orEmpty()
                                ),
                                contentDescription = col.insurerName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(width = 44.dp, height = 24.dp)
                            )
                            AsyncImage(
                                model = buildTrimmedLogoRequest(
                                    context = context,
                                    url = col.plusInsurerLogoUrl ?: col.plusInsurerLogoBackupUrl.orEmpty()
                                ),
                                contentDescription = col.plusInsurerName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(width = 44.dp, height = 24.dp)
                            )
                        }
                    } else {
                        AsyncImage(
                            model = buildTrimmedLogoRequest(
                                context = context,
                                url = col.insurerLogoUrl ?: col.insurerLogoBackupUrl.orEmpty()
                            ),
                            contentDescription = col.insurerName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(width = 64.dp, height = 28.dp)
                        )
                    }
                    Text(
                        text = col.insurerName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = { onBuyNowClick(col.quote) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.PrimaryBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = col.formattedFinalPremium,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "IDV: ${col.formattedIdv}",
                        fontSize = 11.sp,
                        color = AppColors.TextSecondary
                    )
                }
            }
        }
    }
}
