package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteDefaults
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareAccordionSection
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareBottomBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareHeaderBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component.CompareInsurerHeader
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareGridRowModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesMapper
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumBold

@Composable
fun CompareQuotesScreen(
    uiState: CompareQuotesUiState,
    onBackClick: () -> Unit,
    onBuyNowClick: (MotorQuote) -> Unit,
    onToggleSection: (String) -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackClick()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CompareHeaderBar(
                crnNumber = uiState.crnNumber,
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            CompareBottomBar(
                isPdfGenerating = uiState.isPdfGenerating,
                onDownloadClick = onDownloadClick,
                onShareClick = onShareClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.White),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "insurer_header") {
                CompareInsurerHeader(
                    columns = uiState.columns,
                    onBuyNowClick = onBuyNowClick
                )
            }

            item(key = "od_section") {
                CompareAccordionSection(
                    section = uiState.odSection,
                    isExpanded = uiState.expandedSectionIds.contains(uiState.odSection.id),
                    onToggleExpand = { onToggleSection(uiState.odSection.id) }
                )
                HorizontalDivider(color = Color.White, thickness = 2.dp)
            }

            item(key = "tp_section") {
                CompareAccordionSection(
                    section = uiState.tpSection,
                    isExpanded = uiState.expandedSectionIds.contains(uiState.tpSection.id),
                    onToggleExpand = { onToggleSection(uiState.tpSection.id) }
                )
                HorizontalDivider(color = Color.White, thickness = 2.dp)
            }

            uiState.addonSection?.let { addonSection ->
                item(key = "addon_section") {
                    CompareAccordionSection(
                        section = addonSection,
                        isExpanded = uiState.expandedSectionIds.contains(addonSection.id),
                        onToggleExpand = { onToggleSection(addonSection.id) }
                    )
                    HorizontalDivider(color = Color.White, thickness = 2.dp)
                }
            }

            item(key = "gst_summary") {
                CompareGstSummaryRow(row = uiState.gstRow)
            }
        }
    }
}

@Composable
private fun CompareGstSummaryRow(
    row: CompareGridRowModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(
            text = row.label,
            style = MaterialTheme.typography.bodyMediumBold.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = AppColors.TextPrimary
        )

        if (row.values.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.values.forEach { value ->
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMediumBold.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Compare 3 Quotes (Collapsed)")
@Composable
private fun CompareQuotesScreen3ColPreview() {
    PolicyBossTheme {
        val sampleQuotes = MotorQuoteDefaults.generateDefaultQuotes().take(3)
        val mapped = CompareQuotesMapper.map(
            selectedQuotes = sampleQuotes,
            uiState = NewCarUiState(
                crnNumber = "12760012",
                appliedQuoteFilter = QuoteFilterState(
                    selectedAddOnIds = setOf("addon_zero_dep_cover", "addon_consumable_cover")
                )
            )
        )
        CompareQuotesScreen(
            uiState = mapped,
            onBackClick = {},
            onBuyNowClick = {},
            onToggleSection = {},
            onDownloadClick = {},
            onShareClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Compare 2 Quotes (Expanded)")
@Composable
private fun CompareQuotesScreen2ColExpandedPreview() {
    PolicyBossTheme {
        val sampleQuotes = MotorQuoteDefaults.generateDefaultQuotes().take(2)
        val mapped = CompareQuotesMapper.map(
            selectedQuotes = sampleQuotes,
            uiState = NewCarUiState(crnNumber = "12760012")
        ).copy(
            expandedSectionIds = setOf(
                CompareQuotesUiState.SECTION_OD,
                CompareQuotesUiState.SECTION_TP,
                CompareQuotesUiState.SECTION_ADDONS
            )
        )
        CompareQuotesScreen(
            uiState = mapped,
            onBackClick = {},
            onBuyNowClick = {},
            onToggleSection = {},
            onDownloadClick = {},
            onShareClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Compare 1 Quote")
@Composable
private fun CompareQuotesScreen1ColPreview() {
    PolicyBossTheme {
        val sampleQuotes = MotorQuoteDefaults.generateDefaultQuotes().take(1)
        val mapped = CompareQuotesMapper.map(
            selectedQuotes = sampleQuotes,
            uiState = NewCarUiState(crnNumber = "12760012")
        ).copy(
            expandedSectionIds = setOf(CompareQuotesUiState.SECTION_OD)
        )
        CompareQuotesScreen(
            uiState = mapped,
            onBackClick = {},
            onBuyNowClick = {},
            onToggleSection = {},
            onDownloadClick = {},
            onShareClick = {}
        )
    }
}
