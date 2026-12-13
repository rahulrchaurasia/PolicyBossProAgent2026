package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareGridRowModel
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyCompactMedium

@Composable
fun CompareGridRow(
    row: CompareGridRowModel,
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = true
) {
    if (row.values.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        if (showTopDivider) {
            HorizontalDivider(color = AppColors.Slate100, thickness = 0.8.dp)
        }
        val labelText = buildAnnotatedString {
            append(row.label)
            row.inlineLabel?.takeIf { it.isNotBlank() }?.let { note ->
                append("  ")
                withStyle(
                    SpanStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = AppColors.Slate400
                    )
                ) {
                    append(note)
                }
            }
        }
        if (row.values.size == 1) {
            val value = row.values.first()
            val isNa = value.equals("N/A", ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.bodyCompactMedium.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = AppColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )

                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyCompactMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = if (isNa) FontWeight.Normal else FontWeight.SemiBold
                    ),
                    color = if (isNa) AppColors.Slate400 else AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            return@Column
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            row.values.forEachIndexed { index, value ->
                if (index > 0) {
                    VerticalDivider(
                        color = AppColors.Slate100,
                        thickness = 0.8.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                }
                val isNa = value.equals("N/A", ignoreCase = true)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.bodyCompactMedium.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = AppColors.TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyCompactMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (isNa) FontWeight.Normal else FontWeight.SemiBold
                        ),
                        color = if (isNa) AppColors.Slate400 else AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CompareGridRowPreview() {
    PolicyBossTheme {
        CompareGridRow(
            row = CompareGridRowModel(
                id = "zd",
                label = "Zero Depreciation",
                inlineLabel = "As per policy wording",
                values = listOf("₹8,064", "₹3,118", "₹4,510")
            )
        )
    }
}
