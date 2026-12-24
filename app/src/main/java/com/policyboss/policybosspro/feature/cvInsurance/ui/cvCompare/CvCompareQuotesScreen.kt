package com.policyboss.policybosspro.feature.cvInsurance.ui.cvCompare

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareAccordionSection
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareBottomBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareHeaderBar
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCompareQuoteColumn
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCompareQuotesUiState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumBold

/**
 * 1:1 visual mirror of `BikeCompareQuotesScreen.kt` reusing `CompareHeaderBar`,
 * `CompareAccordionSection`, and `CompareBottomBar`.
 */
@Composable
fun CvCompareQuotesRoute(
    viewModel: CvViewModel,
    onBack: () -> Unit,
    onNavigateToBuyNow: (CvQuote) -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val compareState = remember(uiState.selectedCompareQuotes, uiState) {
        viewModel.buildCompareUiState()
    }
    var expandedIds by remember {
        mutableStateOf(
            setOf(
                CvCompareQuotesUiState.SECTION_OD,
                CvCompareQuotesUiState.SECTION_TP,
                CvCompareQuotesUiState.SECTION_ADDONS
            )
        )
    }

    val navigateBackAndReset: () -> Unit = {
        viewModel.onAction(CvAction.ClearCompareSelection)
        onBack()
    }

    val shareComparison: () -> Unit = {
        val text = buildString {
            append("CV Quote Comparison (CRN: ${compareState.crnNumber})\n")
            compareState.columns.forEach { col ->
                append("• ${col.insurerName}: ${col.formattedFinalPremium} | IDV: ${col.formattedIdv}\n")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share CV Comparison")) }
            .onFailure { Toast.makeText(context, "Unable to share comparison", Toast.LENGTH_SHORT).show() }
    }

    BackHandler { navigateBackAndReset() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppColors.ProfileCardBackground,
        topBar = {
            CompareHeaderBar(crnNumber = compareState.crnNumber, onBackClick = navigateBackAndReset)
        },
        bottomBar = {
            CompareBottomBar(
                activePdfAction = null,
                onDownloadClick = shareComparison,
                onShareClick = shareComparison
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
            item(key = "cv_compare_insurer_header") {
                CvCompareInsurerHeader(
                    columns = compareState.columns,
                    onBuyNowClick = onNavigateToBuyNow
                )
                HorizontalDivider(color = AppColors.Slate200, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (compareState.odSection.rows.isNotEmpty()) {
                item(key = "cv_compare_od") {
                    CompareAccordionSection(
                        section = compareState.odSection,
                        isExpanded = expandedIds.contains(compareState.odSection.id),
                        onToggleExpand = {
                            expandedIds = if (compareState.odSection.id in expandedIds) expandedIds - compareState.odSection.id
                            else expandedIds + compareState.odSection.id
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            item(key = "cv_compare_tp") {
                CompareAccordionSection(
                    section = compareState.tpSection,
                    isExpanded = expandedIds.contains(compareState.tpSection.id),
                    onToggleExpand = {
                        expandedIds = if (compareState.tpSection.id in expandedIds) expandedIds - compareState.tpSection.id
                        else expandedIds + compareState.tpSection.id
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            compareState.addonSection?.let { addonSection ->
                item(key = "cv_compare_addons") {
                    CompareAccordionSection(
                        section = addonSection,
                        isExpanded = expandedIds.contains(addonSection.id),
                        onToggleExpand = {
                            expandedIds = if (addonSection.id in expandedIds) expandedIds - addonSection.id
                            else expandedIds + addonSection.id
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            item(key = "cv_compare_gst") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AppColors.Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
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
private fun CvCompareInsurerHeader(
    columns: List<CvCompareQuoteColumn>,
    onBuyNowClick: (CvQuote) -> Unit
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
                    AsyncImage(
                        model = buildTrimmedLogoRequest(
                            context = context,
                            url = col.insurerLogoUrl ?: col.insurerLogoBackupUrl.orEmpty()
                        ),
                        contentDescription = col.insurerName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(width = 64.dp, height = 28.dp)
                    )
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
