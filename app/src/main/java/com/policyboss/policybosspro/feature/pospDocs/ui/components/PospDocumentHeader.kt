package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.ui.components.button.AppBackButton
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal

/** Blue bar with the back button. It stays in place while the header and card scroll under it. */
@Composable
fun PospDocumentTopBar(onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.PrimaryBlue)
            .padding(top = statusBarTopPadding())
            .padding(start = 12.dp, end = 12.dp, top = 4.dp)
    ) {
        AppBackButton(onClick = onBackClick, tint = AppColors.White)
    }
}

/**
 * Blue header with faint circles and a curved bottom edge, used on every POSP document step.
 *
 * @param overlap extra blue space at the bottom for the white card that sits on top of it.
 */
@Composable
fun PospDocumentHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    stepLabel: String? = null,
    overlap: Dp = 0.dp,
) {
    val curve = 18.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .drawBehind {
                val blue = Path().apply {
                    lineTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    quadraticTo(size.width / 2f, size.height - 2 * curve.toPx(), 0f, size.height)
                    close()
                }
                drawPath(blue, AppColors.PrimaryBlue)
                listOf(100, 150, 200, 250).forEach { radius ->
                    drawCircle(
                        color = AppColors.White.copy(alpha = 0.10f),
                        radius = radius.dp.toPx(),
                        center = Offset(size.width / 2f, size.height),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .padding(horizontal = 28.dp)
            .padding(bottom = 20.dp + overlap)
    ) {
        if (!stepLabel.isNullOrBlank()) {
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.headlineSmall,
                color = AppColors.White
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = AppColors.White,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMediumNormal,
            color = AppColors.White
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PospDocumentHeaderPreview() {
    PolicyBossTheme {
        Column {
            PospDocumentTopBar(onBackClick = {})
            PospDocumentHeader(
                stepLabel = "1/7",
                title = "Self Photo*",
                subtitle = "Take a self portrait for verification",
                overlap = 60.dp
            )
        }
    }
}
