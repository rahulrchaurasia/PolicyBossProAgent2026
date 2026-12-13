package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareAccordionSectionModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareGridRowModel
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumBold
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold

@Composable
fun CompareAccordionSection(
    section: CompareAccordionSectionModel,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    isSingleColumn: Boolean = section.totals.size == 1
) {
    val hasRows = section.rows.isNotEmpty()
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "compareAccordionChevron"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.White,
        border = BorderStroke(1.dp, AppColors.Slate200),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Slate50)
                    .clickable(enabled = hasRows, onClick = onToggleExpand)
                    .padding(vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.bodyMediumSemiBold.copy(fontSize = 14.5.sp),
                        color = AppColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    if (isSingleColumn && section.totals.isNotEmpty()) {
                        Text(
                            text = section.totals.first(),
                            style = MaterialTheme.typography.bodyMediumBold.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = AppColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = if (hasRows) 10.dp else 0.dp)
                        )
                    }

                    if (hasRows) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(AppColors.White)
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

                if (!isSingleColumn && section.totals.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        section.totals.forEach { total ->
                            Text(
                                text = total,
                                style = MaterialTheme.typography.bodyMediumBold.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = AppColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    // Lines up with the CompareGridRow cells below
                                    .padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded && hasRows,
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
                        CompareGridRow(
                            row = row,
                            showTopDivider = index > 0
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CompareAccordionSectionPreview() {
    PolicyBossTheme {
        CompareAccordionSection(
            section = CompareAccordionSectionModel(
                id = "od",
                title = "Own Damage Premium (A)",
                totals = listOf("₹39,630", "₹1,813", "₹4,138"),
                rows = listOf(
                    CompareGridRowModel("od_basic", "Basic OD", values = listOf("₹49,537", "₹2,266", "₹5,172")),
                    CompareGridRowModel("od_ncb", "No Claim Bonus", values = listOf("₹9,907", "₹453", "₹1,034"))
                )
            ),
            isExpanded = true,
            onToggleExpand = {}
        )
    }
}
