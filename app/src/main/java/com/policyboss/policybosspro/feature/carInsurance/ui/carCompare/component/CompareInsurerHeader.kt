package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuoteColumn
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyCompactSemiBold
import com.policyboss.policybosspro.ui.theme.bodyMediumBold

@Composable
fun CompareInsurerHeader(
    columns: List<CompareQuoteColumn>,
    onBuyNowClick: (MotorQuote) -> Unit,
    modifier: Modifier = Modifier
) {
    if (columns.isEmpty()) return

    if (columns.size == 1) {
        SingleInsurerCompareHeader(
            column = columns.first(),
            onBuyNowClick = onBuyNowClick,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        Row(modifier = Modifier.matchParentSize()) {
            columns.forEachIndexed { index, _ ->
                if (index > 0) VerticalDivider(color = AppColors.Slate200, thickness = 1.dp)
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        // One row per line of content, so columns stay aligned when a name wraps
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColumnsRow(columns) { column ->
                CompareInsurerLogo(
                    logoUrl = column.insurerLogoUrl,
                    logoBackupUrl = column.insurerLogoBackupUrl,
                    insurerName = column.insurerName
                )
            }
            ColumnsRow(columns) { column ->
                Text(
                    text = column.insurerName,
                    style = MaterialTheme.typography.bodyCompactSemiBold.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    color = AppColors.Slate800,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ColumnsRow(columns) { column ->
                Button(
                    onClick = { onBuyNowClick(column.quote) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.PrimaryBlue,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    Text(
                        text = column.formattedFinalPremium,
                        style = MaterialTheme.typography.bodyMediumBold.copy(fontSize = 13.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ColumnsRow(columns) { column ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "IDV",
                        style = MaterialTheme.typography.bodyCompactSemiBold.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = AppColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = column.formattedIdv,
                        style = MaterialTheme.typography.bodyMediumBold.copy(fontSize = 13.5.sp),
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** Balanced horizontal header for a single insurer: logo + name on the left, Buy pill + IDV on the right. */
@Composable
private fun SingleInsurerCompareHeader(
    column: CompareQuoteColumn,
    onBuyNowClick: (MotorQuote) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompareInsurerLogo(
            logoUrl = column.insurerLogoUrl,
            logoBackupUrl = column.insurerLogoBackupUrl,
            insurerName = column.insurerName
        )

        Text(
            text = column.insurerName,
            style = MaterialTheme.typography.bodyMediumBold.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp
            ),
            color = AppColors.Slate800,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Column(horizontalAlignment = Alignment.End) {
            Button(
                onClick = { onBuyNowClick(column.quote) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.PrimaryBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = column.formattedFinalPremium,
                    style = MaterialTheme.typography.bodyMediumBold.copy(fontSize = 14.sp),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "IDV: ${column.formattedIdv}",
                style = MaterialTheme.typography.bodyCompactSemiBold.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = AppColors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

/** One equal-width cell per insurer. */
@Composable
private fun ColumnsRow(
    columns: List<CompareQuoteColumn>,
    cell: @Composable (CompareQuoteColumn) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEach { column ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                cell(column)
            }
        }
    }
}

/** Shows a plain light-blue box when the logo is missing or fails to load; the name is below it. */
@Composable
private fun CompareInsurerLogo(
    logoUrl: String?,
    logoBackupUrl: String?,
    insurerName: String,
    modifier: Modifier = Modifier
) {
    val cleanUrl = logoUrl?.trim()?.replace(" ", "%20")?.takeIf { it.isNotEmpty() }
    val context = LocalContext.current
    var failed by remember(cleanUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(40.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        if (cleanUrl == null || failed || LocalInspectionMode.current) {
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.lightBlue)
            )
        } else {
            val request = remember(cleanUrl, logoBackupUrl, context) {
                buildTrimmedLogoRequest(context, cleanUrl, logoBackupUrl)
            }
            AsyncImage(
                model = request,
                contentDescription = "$insurerName Logo",
                contentScale = ContentScale.Fit,
                onError = { failed = true },
                modifier = Modifier
                    .height(36.dp)
                    .fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CompareInsurerHeaderPreview() {
    PolicyBossTheme {
        CompareInsurerHeader(
            columns = listOf(
                CompareQuoteColumn(
                    quote = MotorQuote(id = "1", insurerName = "National", finalPremium = 71264, idvValue = 1440038),
                    insurerName = "National",
                    insurerLogoUrl = null,
                    finalPremium = 71264,
                    formattedFinalPremium = "₹71,264",
                    idv = 1440038,
                    formattedIdv = "₹14,40,038"
                ),
                CompareQuoteColumn(
                    quote = MotorQuote(id = "2", insurerName = "SBI General", finalPremium = 20558, idvValue = 1355621),
                    insurerName = "SBI General",
                    insurerLogoUrl = null,
                    finalPremium = 20558,
                    formattedFinalPremium = "₹20,558",
                    idv = 1355621,
                    formattedIdv = "₹13,55,621"
                ),
                CompareQuoteColumn(
                    quote = MotorQuote(id = "3", insurerName = "Raheja QBE", finalPremium = 25528, idvValue = 1503380),
                    insurerName = "Raheja QBE",
                    insurerLogoUrl = null,
                    finalPremium = 25528,
                    formattedFinalPremium = "₹25,528",
                    idv = 1503380,
                    formattedIdv = "₹15,03,380"
                )
            ),
            onBuyNowClick = {}
        )
    }
}
