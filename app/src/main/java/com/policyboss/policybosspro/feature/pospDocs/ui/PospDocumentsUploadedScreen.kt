package com.policyboss.policybosspro.feature.pospDocs.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocumentTopBar
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/** End of the documents flow. KYC itself is a later phase. */
@Composable
fun PospDocumentsUploadedScreen(
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.PrimaryBlue)
    ) {
        PospDocumentTopBar(onBackClick = { onAction(PospDocsAction.OnBackClick) })
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                listOf(95, 135, 175, 215).forEach { radius ->
                    drawCircle(
                        color = AppColors.White.copy(alpha = 0.35f),
                        radius = radius.dp.toPx(),
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .background(AppColors.BlueTintBackground, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = AppColors.PrimaryBlue,
                    modifier = Modifier.size(52.dp)
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = AppColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 32.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Documents uploaded!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "KYC verification is pending. Kindly complete your KYC to get certified as POSP",
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryCTAButton(
                    text = "Proceed to KYC",
                    onClick = { onAction(PospDocsAction.OnProceedToKycClick) },
                    textStyle = MaterialTheme.typography.labelMediumSemiBold,
                    containerColor = AppColors.PrimaryBlue,
                    contentColor = AppColors.White,
                    arrowBackgroundColor = AppColors.White,
                    arrowTint = AppColors.PrimaryBlue
                )
            }
        }
    }
}

@Preview(name = "Documents uploaded", widthDp = 375, heightDp = 812)
@Composable
private fun PospDocumentsUploadedPreview() {
    PolicyBossTheme { PospDocumentsUploadedScreen({}) }
}
