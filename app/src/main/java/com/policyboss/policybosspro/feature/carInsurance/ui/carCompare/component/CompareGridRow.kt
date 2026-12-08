package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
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
    modifier: Modifier = Modifier
) {
    if (row.values.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(0.8.dp, AppColors.Slate200)
            .height(IntrinsicSize.Min)
    ) {
        row.values.forEachIndexed { index, value ->
            if (index > 0) {
                VerticalDivider(
                    color = AppColors.Slate200,
                    thickness = 0.8.dp,
                    modifier = Modifier.fillMaxHeight()
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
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
                        fontWeight = FontWeight.Medium
                    ),
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
