package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteDefaults
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.insurerPlanSubtitle
import com.policyboss.policybosspro.ui.theme.insurerTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyNowConfirmationBottomSheet(
    quote: MotorQuote,
    uiState: NewCarUiState,
    onConfirmBuyNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val breakupDetails = remember(quote, uiState) {
        PolicyBreakupDetails.fromQuote(quote = quote, uiState = uiState)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.45f)
    ) {
        BuyNowConfirmationContent(
            quote = quote,
            policyTypeLabel = uiState.selectedPolicyType,
            breakupDetails = breakupDetails,
            onConfirmBuyNow = onConfirmBuyNow,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuyNowConfirmationContent(
    quote: MotorQuote,
    policyTypeLabel: String,
    breakupDetails: PolicyBreakupDetails,
    onConfirmBuyNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val cleanPlanName = breakupDetails.vehicleInfo.planName.trim().takeIf {
        it.isNotEmpty() && !it.equals(breakupDetails.insurerName.trim(), ignoreCase = true)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // White rounded sheet offset 22.dp from top so the 44.dp Close button straddles the top-right edge
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = AppColors.White,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Drag Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppColors.Slate300)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Insurer Header (Logo + Name + Plan Name)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 34.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetInsurerLogo(
                        logoUrl = breakupDetails.insurerLogoUrl ?: quote.insurerLogoUrl,
                        logoBackupUrl = breakupDetails.insurerLogoBackupUrl ?: quote.insurerLogoBackupUrl,
                        insurerName = breakupDetails.insurerName
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = breakupDetails.insurerName,
                            style = MaterialTheme.typography.insurerTitle,
                            color = AppColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (cleanPlanName != null) {
                            Text(
                                text = cleanPlanName,
                                style = MaterialTheme.typography.insurerPlanSubtitle,
                                color = AppColors.Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Context Pills (Policy Type, IDV, New NCB)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (policyTypeLabel.isNotBlank()) {
                        SummaryInfoPill(text = policyTypeLabel)
                    }
                    breakupDetails.vehicleInfo.idv?.takeIf { it > 0 }?.let { idv ->
                        SummaryInfoPill(text = "IDV: ₹${MotorQuote.formatIndianCurrency(idv)}")
                    }
                    breakupDetails.vehicleInfo.newNcb?.takeIf { it.isNotBlank() }?.let { ncb ->
                        SummaryInfoPill(text = "NCB: $ncb")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Compact Premium Summary Card (Only section totals from PolicyBreakupDetails)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = AppColors.White,
                    border = BorderStroke(1.dp, AppColors.Slate200)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.Slate50)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Premium Summary",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                        }

                        HorizontalDivider(color = AppColors.Slate200, thickness = 0.8.dp)

                        val summaryRows = buildList {
                            breakupDetails.baseCoverGroup?.let {
                                add(it.title to it.formattedTotalAmount)
                            }
                            add(breakupDetails.thirdPartyGroup.title to breakupDetails.thirdPartyGroup.formattedTotalAmount)
                            breakupDetails.addonGroup?.let {
                                add(it.title to it.formattedTotalAmount)
                            }
                            breakupDetails.bundleGroup?.let {
                                add(it.title to it.formattedTotalAmount)
                            }
                            add(breakupDetails.taxesGroup.title to breakupDetails.taxesGroup.formattedTotalAmount)
                        }

                        summaryRows.forEachIndexed { index, (label, amount) ->
                            if (index > 0) {
                                HorizontalDivider(color = AppColors.Slate100, thickness = 0.8.dp)
                            }
                            val isNa = amount.equals("N/A", ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.5.sp,
                                    color = AppColors.TextSecondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                )
                                Text(
                                    text = amount,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isNa) FontWeight.Normal else FontWeight.SemiBold,
                                    color = if (isNa) AppColors.Slate400 else AppColors.TextPrimary
                                )
                            }
                        }

                        HorizontalDivider(color = AppColors.Slate200, thickness = 0.8.dp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AppColors.BlueTintBackground.copy(alpha = 0.55f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Final Premium",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = breakupDetails.formattedFinalPremium,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryBlue
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Action Row: Cancel + Confirm & Proceed
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, AppColors.Slate300),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Slate700
                        )
                    }

                    PrimaryCTAButton(
                        text = "Confirm",
                        onClick = onConfirmBuyNow,
                        containerColor = AppColors.PrimaryBlue,
                        contentColor = AppColors.White,
                        arrowBackgroundColor = AppColors.White,
                        arrowTint = AppColors.PrimaryBlue,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1.45f)
                            .height(46.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Floating circular Close (X) button straddling the top-right edge
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 18.dp)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDismiss),
            shape = CircleShape,
            color = AppColors.White,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, AppColors.Slate200)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = AppColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryInfoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = AppColors.Slate100,
        border = BorderStroke(1.dp, AppColors.Slate200)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.Slate700,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SheetInsurerLogo(
    logoUrl: String?,
    logoBackupUrl: String?,
    insurerName: String
) {
    val url = logoUrl?.trim()?.replace(" ", "%20")?.takeIf { it.isNotEmpty() }
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    var urlFailed by remember(url) { mutableStateOf(false) }
    var isLoading by remember(url) { mutableStateOf(url != null && !isPreview) }
    val showFallback = url == null || urlFailed || isLoading || isPreview

    Box(
        modifier = Modifier
            .height(42.dp)
            .then(
                if (showFallback) {
                    Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.Slate50)
                        .border(1.dp, AppColors.Slate200, RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            ),
        contentAlignment = if (showFallback) Alignment.Center else Alignment.CenterStart
    ) {
        if (showFallback) {
            val initials = insurerName.split(' ', '-', '_')
                .filter { it.isNotBlank() && it.first().isLetter() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "?" }
            Text(
                text = initials,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.PrimaryBlue
            )
        }

        if (url != null && !urlFailed && !isPreview) {
            val imageRequest = remember(url, logoBackupUrl, context) {
                buildTrimmedLogoRequest(context, url, logoBackupUrl)
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = insurerName,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                onSuccess = { isLoading = false },
                onError = {
                    isLoading = false
                    urlFailed = true
                },
                modifier = Modifier
                    .height(42.dp)
                    .widthIn(min = 52.dp, max = 96.dp)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF666666)
@Composable
private fun BuyNowConfirmationContentPreview() {
    PolicyBossTheme {
        val sampleQuote = MotorQuoteDefaults.generateDefaultQuotes().first()
        val sampleUiState = NewCarUiState()
        BuyNowConfirmationContent(
            quote = sampleQuote,
            policyTypeLabel = "Comprehensive",
            breakupDetails = PolicyBreakupDetails.fromQuote(sampleQuote, sampleUiState),
            onConfirmBuyNow = {},
            onDismiss = {}
        )
    }
}
