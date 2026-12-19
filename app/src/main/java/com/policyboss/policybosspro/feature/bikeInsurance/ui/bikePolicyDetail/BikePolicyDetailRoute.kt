package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikePolicyDetail

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeBreakupSection
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyBreakupDetails
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuote
import com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare.pdf.BikeCompareQuotePdfGenerator
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.component.PolicyDetailHeader
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.component.PolicyVehicleInfoCard
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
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
    var isInfoExpanded by remember { mutableStateOf(false) }

    if (selectedQuote == null) {
        onNavigateBack()
        return
    }

    val bikeBreakup = remember(selectedQuote, uiState) {
        BikePolicyBreakupDetails.fromQuote(selectedQuote, uiState)
    }

    BackHandler { onNavigateBack() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppColors.ProfileCardBackground,
        topBar = {
            PolicyDetailHeader(
                crnNumber = bikeBreakup.vehicleInfo.crn,
                insurerName = bikeBreakup.insurerName,
                planName = bikeBreakup.vehicleInfo.planName,
                insurerLogoUrl = bikeBreakup.insurerLogoUrl,
                insurerLogoBackupUrl = bikeBreakup.insurerLogoBackupUrl,
                isSharingPdf = isSharingPdf,
                isZextraTheme = uiState.isZextraActive,
                onShareClick = {
                    if (isSharingPdf) return@PolicyDetailHeader
                    isSharingPdf = true
                    scope.launch {
                        try {
                            val compareState = viewModel.buildCompareUiState().let {
                                if (it.columns.isNotEmpty()) it else {
                                    BikeCompareQuotesMapper.map(listOf(selectedQuote), uiState)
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
                },
                onCloseClick = onNavigateBack
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    PrimaryCTAButton(
                        text = "Buy Now",
                        onClick = { onNavigateToBuyNow(selectedQuote) },
                        containerColor = AppColors.PrimaryBlue,
                        contentColor = AppColors.White,
                        arrowBackgroundColor = AppColors.White,
                        arrowTint = AppColors.PrimaryBlue,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            item(key = "vehicle_info_card") {
                PolicyVehicleInfoCard(
                    vehicleInfo = bikeBreakup.vehicleInfo,
                    bannerTitle = bikeBreakup.vehicleInfo.carModel,
                    registrationNumber = if (uiState.isNewBike) "" else uiState.registrationNumber,
                    isZextraTheme = uiState.isZextraActive,
                    isExpanded = isInfoExpanded,
                    onToggleExpand = { isInfoExpanded = !isInfoExpanded }
                )
            }

            item(key = "bike_premium_breakup_section") {
                BikePremiumBreakupSection(breakupDetails = bikeBreakup)
            }
        }
    }
}

@Composable
private fun BikePremiumBreakupSection(
    breakupDetails: BikePolicyBreakupDetails,
    modifier: Modifier = Modifier
) {
    val expandedStates = remember(breakupDetails.insurerName, breakupDetails.finalPremium) {
        mutableStateMapOf(
            breakupDetails.sectionI.id to breakupDetails.sectionI.defaultExpanded,
            breakupDetails.sectionII.id to breakupDetails.sectionII.defaultExpanded,
            breakupDetails.sectionIII.id to breakupDetails.sectionIII.defaultExpanded,
            (breakupDetails.sectionIV?.id ?: "section_iv") to (breakupDetails.sectionIV?.defaultExpanded ?: false),
            "bundle" to (breakupDetails.bundleSection?.defaultExpanded ?: true),
            breakupDetails.taxesSection.id to breakupDetails.taxesSection.defaultExpanded
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Header: Title + Subtitle
        Text(
            text = "Premium Breakup",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = breakupDetails.subtitle,
            fontSize = 12.sp,
            color = AppColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Section I — Liability to Third Parties
        BikeBreakupAccordionGroup(
            section = breakupDetails.sectionI,
            isExpanded = expandedStates[breakupDetails.sectionI.id] == true,
            onToggleExpand = {
                expandedStates[breakupDetails.sectionI.id] = !(expandedStates[breakupDetails.sectionI.id] ?: false)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Section II — Legal Liability to Occupants / Pillion Rider
        BikeBreakupAccordionGroup(
            section = breakupDetails.sectionII,
            isExpanded = expandedStates[breakupDetails.sectionII.id] == true,
            onToggleExpand = {
                expandedStates[breakupDetails.sectionII.id] = !(expandedStates[breakupDetails.sectionII.id] ?: false)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Section III — Personal Accident Cover
        BikeBreakupAccordionGroup(
            section = breakupDetails.sectionIII,
            isExpanded = expandedStates[breakupDetails.sectionIII.id] == true,
            onToggleExpand = {
                expandedStates[breakupDetails.sectionIII.id] = !(expandedStates[breakupDetails.sectionIII.id] ?: false)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Section IV — Loss of or Damage to the Vehicle Insured (+ Add-on rows)
        breakupDetails.sectionIV?.let { sectionIV ->
            BikeBreakupAccordionGroup(
                section = sectionIV,
                isExpanded = expandedStates[sectionIV.id] == true,
                onToggleExpand = {
                    expandedStates[sectionIV.id] = !(expandedStates[sectionIV.id] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Optional Bundle Details (Zextra Switch)
        breakupDetails.bundleSection?.let { bundle ->
            BikeBreakupAccordionGroup(
                section = bundle,
                isExpanded = expandedStates[bundle.id] == true,
                onToggleExpand = {
                    expandedStates[bundle.id] = !(expandedStates[bundle.id] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Net Insurance Premium (Excl. GST)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, AppColors.Slate200),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net Insurance Premium (Excl. GST)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                Text(
                    text = breakupDetails.formattedNetPremium,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Taxes — Applicable GST (illustrative 18%) expandable -> Motor Insurance GST
        BikeBreakupAccordionGroup(
            section = breakupDetails.taxesSection,
            isExpanded = expandedStates[breakupDetails.taxesSection.id] == true,
            onToggleExpand = {
                expandedStates[breakupDetails.taxesSection.id] = !(expandedStates[breakupDetails.taxesSection.id] ?: false)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Final Premium Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, AppColors.PrimaryBlue.copy(alpha = 0.35f)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BlueTintBackground.copy(alpha = 0.5f))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Final Premium",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = breakupDetails.formattedFinalPremium,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryBlue
                )
            }
        }

        if (breakupDetails.showNoPaDisclaimer) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "*By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license.",
                fontSize = 12.sp,
                color = Color(0xFFFF2B2B),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun BikeBreakupAccordionGroup(
    section: BikeBreakupSection,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canExpand = section.isExpandable && section.rows.isNotEmpty()
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "bikeBreakupChevron"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.Slate200),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header matching existing PremiumBreakupSection styling
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Slate50)
                    .clickable(enabled = canExpand) { onToggleExpand() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = section.caption,
                    fontSize = 11.5.sp,
                    color = AppColors.TextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = section.title,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.TextPrimary
                        )
                        section.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = sub,
                                fontSize = 11.5.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }

                    Text(
                        text = section.formattedTotalAmount,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(end = if (canExpand) 10.dp else 0.dp)
                    )

                    if (canExpand) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, AppColors.Slate200, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Collapse ${section.title}" else "Expand ${section.title}",
                                tint = AppColors.Slate600,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded && section.rows.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 150))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = AppColors.Slate200, thickness = 0.8.dp)
                    section.rows.forEachIndexed { index, row ->
                        if (index > 0) {
                            HorizontalDivider(color = AppColors.Slate100, thickness = 0.8.dp)
                        }
                        val isNa = row.formattedAmount.equals("N/A", ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = row.label,
                                    fontSize = 13.5.sp,
                                    color = AppColors.TextSecondary
                                )
                                row.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = sub,
                                        fontSize = 11.sp,
                                        color = AppColors.Slate400
                                    )
                                }
                            }
                            Text(
                                text = row.formattedAmount,
                                fontSize = 13.5.sp,
                                fontWeight = if (isNa) FontWeight.Normal else FontWeight.SemiBold,
                                color = if (isNa) AppColors.Slate400 else AppColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
