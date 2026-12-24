package com.policyboss.policybosspro.feature.cvInsurance.ui.cvPolicyDetail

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.component.PolicyDetailHeader
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import com.policyboss.policybosspro.feature.cvInsurance.model.CvPolicyBreakupDetails
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * 1:1 visual mirror of `BikePolicyDetailRoute.kt`, displaying exact live CV **Premium Breakup**
 * content captured from Chrome DevTools:
 * - `Commercial Vehicle Model`, `IDV`, `CRN`, `Reg Date`, `New NCB`, `Plan Name`
 * - **Base Cover** -> `Own Damage Premium (A)` (`Basic OD`, `O.D. Discount`, `IMT 23`, ...)
 * - **Third Party Cover** -> `Third Party Premium (B)` (expandable)
 * - **Addons** -> `Addon Details` (expandable)
 * - **Taxes** -> `GST` (exact server `service_tax` — blended slab for GCV!)
 * - **Final Premium** + red existing-cover note.
 */
@Composable
fun CvPolicyDetailRoute(
    viewModel: CvViewModel,
    onBack: () -> Unit,
    onNavigateToBuyNow: (CvQuote) -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedQuote = uiState.selectedQuoteForDetail ?: uiState.quotes.firstOrNull()
    var isInfoExpanded by remember { mutableStateOf(true) }

    if (selectedQuote == null) {
        onBack()
        return
    }

    val breakup = remember(selectedQuote, uiState) {
        CvPolicyBreakupDetails.fromQuote(selectedQuote, uiState)
    }

    BackHandler { onBack() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppColors.ProfileCardBackground,
        topBar = {
            PolicyDetailHeader(
                crnNumber = breakup.vehicleInfo.crn,
                insurerName = breakup.insurerName,
                planName = breakup.vehicleInfo.planName,
                insurerLogoUrl = breakup.insurerLogoUrl,
                insurerLogoBackupUrl = breakup.insurerLogoBackupUrl,
                isSharingPdf = false,
                isZextraTheme = false,
                onShareClick = {
                    val shareBody = buildString {
                        append("Commercial Vehicle Quote — ${breakup.insurerName}\n")
                        append("Commercial Vehicle Model: ${breakup.vehicleInfo.carModel}\n")
                        append("CRN: ${breakup.vehicleInfo.crn}\n")
                        breakup.vehicleInfo.idv?.let { append("IDV: ₹${com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote.formatIndianCurrency(it)}\n") }
                        breakup.baseCoverGroup?.let { append("${it.title}: ${it.formattedTotalAmount}\n") }
                        append("${breakup.thirdPartyGroup.title}: ${breakup.thirdPartyGroup.formattedTotalAmount}\n")
                        breakup.addonGroup?.let { append("${it.title}: ${it.formattedTotalAmount}\n") }
                        append("${breakup.taxesGroup.title}: ${breakup.taxesGroup.formattedTotalAmount}\n")
                        append("Final Premium: ${breakup.formattedFinalPremium}")
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Share CV Policy Details")) }
                        .onFailure { Toast.makeText(context, "Unable to share details", Toast.LENGTH_SHORT).show() }
                },
                onCloseClick = onBack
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
            item(key = "cv_vehicle_info_card") {
                CvPolicyVehicleInfoCard(
                    vehicleInfo = breakup.vehicleInfo,
                    bannerTitle = listOf(uiState.displayMake, uiState.displayModel)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { breakup.vehicleInfo.carModel },
                    registrationNumber = if (uiState.isNewCv) "" else uiState.cvNumber,
                    isExpanded = isInfoExpanded,
                    onToggleExpand = { isInfoExpanded = !isInfoExpanded }
                )
            }

            item(key = "cv_premium_breakup_section") {
                CvPremiumBreakupSection(breakup = breakup)
            }
        }
    }
}

@Composable
private fun CvPremiumBreakupSection(
    breakup: CvPolicyBreakupDetails,
    modifier: Modifier = Modifier
) {
    val expandedStates = remember(breakup.insurerName, breakup.finalPremium) {
        mutableStateMapOf(
            "base_cover" to true,
            "third_party" to true,
            "addons" to true,
            "taxes" to false
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Premium Breakup",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Base Cover -> Own Damage Premium (A)
        breakup.baseCoverGroup?.let { group ->
            CvBreakupAccordionGroup(
                group = group,
                isExpanded = expandedStates[group.id] == true,
                onToggleExpand = {
                    expandedStates[group.id] = !(expandedStates[group.id] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Third Party Cover -> Third Party Premium (B)
        CvBreakupAccordionGroup(
            group = breakup.thirdPartyGroup,
            isExpanded = expandedStates[breakup.thirdPartyGroup.id] == true,
            onToggleExpand = {
                expandedStates[breakup.thirdPartyGroup.id] = !(expandedStates[breakup.thirdPartyGroup.id] ?: false)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Addons -> Addon Details
        breakup.addonGroup?.let { group ->
            CvBreakupAccordionGroup(
                group = group,
                isExpanded = expandedStates[group.id] == true,
                onToggleExpand = {
                    expandedStates[group.id] = !(expandedStates[group.id] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Taxes -> GST
        CvBreakupAccordionGroup(
            group = breakup.taxesGroup,
            isExpanded = false,
            onToggleExpand = {}
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Final Premium Card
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
                    text = breakup.formattedFinalPremium,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryBlue
                )
            }
        }

        // Live CV web existing-cover add-on note
        breakup.existingCoverNote?.let { note ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = note,
                fontSize = 12.sp,
                color = Color(0xFFFF2B2B),
                lineHeight = 16.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (breakup.showNoPaDisclaimer) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "*By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license.",
                fontSize = 12.sp,
                color = Color(0xFFFF2B2B),
                lineHeight = 16.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CvBreakupAccordionGroup(
    group: PremiumBreakupGroup,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val canExpand = group.isExpandable && group.items.isNotEmpty()
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "cvBreakupChevron"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.Slate200),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Slate50)
                    .clickable(enabled = canExpand) { onToggleExpand() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = group.categoryCaption,
                    fontSize = 11.5.sp,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Text(
                        text = group.formattedTotalAmount,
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
                                contentDescription = if (isExpanded) "Collapse ${group.title}" else "Expand ${group.title}",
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
                visible = isExpanded && canExpand,
                enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = AppColors.Slate200, thickness = 0.8.dp)
                    group.items.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(color = AppColors.Slate100, thickness = 0.8.dp)
                        }
                        val isNa = item.formattedAmount.equals("N/A", ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                fontSize = 13.5.sp,
                                color = AppColors.TextSecondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            )
                            Text(
                                text = item.formattedAmount,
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
