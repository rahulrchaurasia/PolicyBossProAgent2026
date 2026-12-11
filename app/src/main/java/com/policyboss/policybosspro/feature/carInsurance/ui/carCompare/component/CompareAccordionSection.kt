package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.Slate100)
                .clickable(enabled = section.rows.isNotEmpty(), onClick = onToggleExpand)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.bodyMediumSemiBold.copy(fontSize = 14.5.sp),
                    color = AppColors.Slate700,
                    modifier = Modifier.weight(1f)
                )

                if (section.rows.isNotEmpty()) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse ${section.title}" else "Expand ${section.title}",
                        tint = AppColors.Slate600,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (section.totals.isNotEmpty()) {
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
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded && section.rows.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                section.rows.forEach { row ->
                    CompareGridRow(row = row)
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
