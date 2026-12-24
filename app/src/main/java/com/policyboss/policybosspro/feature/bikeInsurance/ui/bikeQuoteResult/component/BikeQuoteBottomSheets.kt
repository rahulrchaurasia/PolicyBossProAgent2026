package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteResult.component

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyBreakupDetails
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteSortOrder
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.insurerPlanSubtitle
import com.policyboss.policybosspro.ui.theme.insurerTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BikeSortBottomSheet(
    selectedOrder: BikeQuoteSortOrder,
    onOrderSelected: (BikeQuoteSortOrder) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = AppColors.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Sort Quotes",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.Slate900
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = AppColors.Slate200)

            BikeQuoteSortOrder.entries.forEach { order ->
                val isSelected = selectedOrder == order
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = {
                                onOrderSelected(order)
                                onDismissRequest()
                            }
                        )
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Premium: ${order.label}",
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) AppColors.PrimaryBlue else AppColors.Slate800
                    )

                    AppRadioButton(
                        selected = isSelected,
                        onClick = null,
                        selectedColor = AppColors.PrimaryBlue,
                        selectedBorderColor = AppColors.PrimaryDark
                    )
                }
                HorizontalDivider(color = AppColors.Slate100)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BikeBuyNowConfirmationBottomSheet(
    quote: BikeQuote,
    uiState: BikeUiState,
    onConfirmBuyNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val breakupDetails = remember(quote, uiState) {
        BikePolicyBreakupDetails.fromQuote(quote = quote, uiState = uiState)
    }
    val cleanPlanName = breakupDetails.vehicleInfo.planName.trim().takeIf {
        it.isNotEmpty() && !it.equals(breakupDetails.insurerName.trim(), ignoreCase = true)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.45f)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(AppColors.Slate300)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 34.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 74.dp, height = 38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, AppColors.Slate200, RoundedCornerShape(8.dp))
                                .background(AppColors.White)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = buildTrimmedLogoRequest(
                                    context = context,
                                    url = breakupDetails.insurerLogoUrl ?: quote.insurerLogoUrl.orEmpty(),
                                    backupUrl = breakupDetails.insurerLogoBackupUrl ?: quote.insurerLogoBackupUrl
                                ),
                                contentDescription = breakupDetails.insurerName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (quote.isZextraPlusQuote && !quote.plusInsurerLogoUrl.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = 74.dp, height = 38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, AppColors.Slate200, RoundedCornerShape(8.dp))
                                    .background(AppColors.White)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = buildTrimmedLogoRequest(
                                        context = context,
                                        url = quote.plusInsurerLogoUrl,
                                        backupUrl = quote.plusInsurerLogoBackupUrl
                                    ),
                                    contentDescription = quote.plusInsurerName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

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

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.selectedPolicyType.isNotBlank()) {
                            SummaryPillChip(text = uiState.selectedPolicyType)
                        }
                        breakupDetails.vehicleInfo.idv?.takeIf { it > 0 }?.let { idv ->
                            SummaryPillChip(text = "IDV: ₹${MotorQuote.formatIndianCurrency(idv)}")
                        }
                        breakupDetails.vehicleInfo.newNcb?.takeIf { it.isNotBlank() }?.let { ncb ->
                            SummaryPillChip(text = "NCB: $ncb")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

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
                                breakupDetails.baseCoverGroup?.let { add(it.title to it.formattedTotalAmount) }
                                add(breakupDetails.thirdPartyGroup.title to breakupDetails.thirdPartyGroup.formattedTotalAmount)
                                breakupDetails.addonGroup?.let { add(it.title to it.formattedTotalAmount) }
                                breakupDetails.bundleGroup?.let { add(it.title to it.formattedTotalAmount) }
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
                                    text = "₹${MotorQuote.formatIndianCurrency(breakupDetails.finalPremium)}",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.PrimaryBlue
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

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
                            modifier = Modifier.weight(1.35f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Surface(
                onClick = onDismiss,
                shape = CircleShape,
                color = AppColors.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, AppColors.Slate200),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp)
                    .size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = AppColors.Slate700,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPillChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = AppColors.Slate50,
        border = BorderStroke(1.dp, AppColors.Slate200)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.Slate700,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
