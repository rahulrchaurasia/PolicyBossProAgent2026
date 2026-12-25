package com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.component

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupGroup
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PremiumBreakupItem
import com.policyboss.policybosspro.ui.theme.AppColors

@Composable
fun PremiumBreakupSection(
    breakupDetails: PolicyBreakupDetails,
    modifier: Modifier = Modifier
) {
    // Track expanded state for accordions (Section I, II, III, IV order)
    val expandedStates = remember(breakupDetails.baseCoverGroup?.totalAmountDisplayOverride) {
        mutableStateMapOf(
            "third_party" to true,
            "section_ii" to true,
            "section_iii" to false,
            "base_cover" to (breakupDetails.baseCoverGroup?.totalAmountDisplayOverride == null),
            "bundle" to true,
            "addons" to false,
            "taxes" to false
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Heading
        Text(
            text = "Premium Breakup",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(2.dp))

        val noticeSubtitle = buildString {
            append("Illustrative premium breakup · Not an insurer quotation")
            breakupDetails.pricingNoticeSuffix?.takeIf { it.isNotBlank() }?.let {
                append(" · ")
                append(it)
            }
        }
        Text(
            text = noticeSubtitle,
            fontSize = 12.sp,
            color = AppColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Section I: Liability to Third Parties
        BreakupAccordionGroup(
            group = breakupDetails.thirdPartyGroup,
            isExpanded = expandedStates["third_party"] == true,
            onToggleExpand = {
                expandedStates["third_party"] = !(expandedStates["third_party"] ?: false)
            }
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Section II: Legal Liability to Occupants / Pillion Rider
        breakupDetails.sectionIIGroup?.let { sectionII ->
            BreakupAccordionGroup(
                group = sectionII,
                isExpanded = expandedStates["section_ii"] == true,
                onToggleExpand = {
                    expandedStates["section_ii"] = !(expandedStates["section_ii"] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Section III: Personal Accident Cover
        breakupDetails.sectionIIIGroup?.let { sectionIII ->
            BreakupAccordionGroup(
                group = sectionIII,
                isExpanded = expandedStates["section_iii"] == true,
                onToggleExpand = {
                    expandedStates["section_iii"] = !(expandedStates["section_iii"] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Section IV: Loss of or Damage to the Vehicle Insured (OD + Add-ons)
        breakupDetails.baseCoverGroup?.let { baseCover ->
            BreakupAccordionGroup(
                group = baseCover,
                isExpanded = expandedStates["base_cover"] == true,
                onToggleExpand = {
                    expandedStates["base_cover"] = !(expandedStates["base_cover"] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Separate Addons Group (legacy/sample fallback if non-null)
        breakupDetails.addonGroup?.let { addons ->
            BreakupAccordionGroup(
                group = addons,
                isExpanded = expandedStates["addons"] == true,
                onToggleExpand = {
                    expandedStates["addons"] = !(expandedStates["addons"] ?: false)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Net Insurance Premium (Excl. GST)
        breakupDetails.netInsurancePremium?.let { netPremium ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = AppColors.Slate50,
                border = BorderStroke(1.dp, AppColors.Slate200),
                shadowElevation = 1.dp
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
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = "₹${MotorQuote.formatIndianCurrency(netPremium)}",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Taxes Group Card
        if (breakupDetails.taxesGroup.isExpandable && breakupDetails.taxesGroup.items.isNotEmpty()) {
            BreakupAccordionGroup(
                group = breakupDetails.taxesGroup,
                isExpanded = expandedStates["taxes"] == true,
                onToggleExpand = {
                    expandedStates["taxes"] = !(expandedStates["taxes"] ?: false)
                }
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AppColors.Slate200),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = breakupDetails.taxesGroup.categoryCaption,
                        fontSize = 12.sp,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = breakupDetails.taxesGroup.title,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = breakupDetails.taxesGroup.formattedTotalAmount,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ==========================================
        // 7. Final Premium Summary Card
        // ==========================================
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

        // Bundle Details (if present): below Final Premium because it is not part of it
        breakupDetails.bundleGroup?.let { bundle ->
            Spacer(modifier = Modifier.height(12.dp))
            BreakupAccordionGroup(
                group = bundle,
                isExpanded = expandedStates["bundle"] == true,
                onToggleExpand = {
                    expandedStates["bundle"] = !(expandedStates["bundle"] ?: false)
                }
            )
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
private fun BreakupAccordionGroup(
    group: PremiumBreakupGroup,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canExpand = group.isExpandable && group.items.isNotEmpty()
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "breakupAccordionChevron"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.Slate200),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header (Soft Slate50 tint)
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
                        modifier = Modifier.weight(1f)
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

            // Expanded Children
            AnimatedVisibility(
                visible = isExpanded && group.items.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 150))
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
                            val displayLabel = buildAnnotatedString {
                                append(item.label)
                                item.inlineLabel?.takeIf { it.isNotBlank() }?.let { note ->
                                    append("  ")
                                    withStyle(
                                        SpanStyle(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = AppColors.Slate400
                                        )
                                    ) {
                                        append(note)
                                    }
                                }
                            }
                            Text(
                                text = displayLabel,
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

            // Standalone Item (e.g. No Claim Bonus under Base Cover)
            group.standaloneItem?.let { standalone ->
                HorizontalDivider(color = AppColors.Slate100, thickness = 0.8.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = standalone.label,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = standalone.formattedAmount,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PremiumBreakupSectionPreview() {
    PremiumBreakupSection(
        breakupDetails = PolicyBreakupDetails.createSample()
    )
}

@Preview(showBackground = true)
@Composable
private fun PremiumBreakupSectionWithoutBundleOrAddonsPreview() {
    PremiumBreakupSection(
        breakupDetails = PolicyBreakupDetails.createSample().copy(
            bundleGroup = null,
            addonGroup = null
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun PremiumBreakupSectionTpPreview() {
    PremiumBreakupSection(
        breakupDetails = PolicyBreakupDetails.createSample(
            uiState = com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState(
                policyType = com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.TP_ONLY,
                selectedPolicyType = com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.TP_ONLY.displayName
            )
        )
    )
}
