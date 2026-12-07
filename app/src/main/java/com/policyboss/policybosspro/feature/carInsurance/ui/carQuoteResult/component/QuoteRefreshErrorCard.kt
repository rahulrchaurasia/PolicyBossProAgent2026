package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.ui.icon
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold

/**
 * Shown in the quote list when an in-place re-quote (filter Apply, CPA or variant change) failed
 * before any plan came back. The filter values the agent applied stay as they are; Retry prices
 * them again.
 */
@Composable
fun QuoteRefreshErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    /** The error's own title (e.g. "Server not responding"); null shows "Quotes couldn't be updated". */
    title: String? = null,
    kind: ErrorKind = ErrorKind.UNKNOWN,
    /** HTTP status, shown as a small "Error code" line. */
    code: Int? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.White)
            .border(1.dp, AppColors.Slate200, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = kind.icon(),
            contentDescription = null,
            tint = AppColors.ErrorRed,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = title ?: MotorQuoteMessages.TITLE_UPDATE_QUOTES,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.Slate800,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMediumSemiBold,
            color = AppColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        if (code != null) {
            Text(
                text = ErrorMessages.errorCodeLine(code),
                fontSize = 12.sp,
                color = AppColors.Slate400,
                textAlign = TextAlign.Center
            )
        }
        Text(
            text = if (kind.isRetryable) {
                MotorQuoteMessages.SELECTIONS_SAVED_RETRY
            } else {
                MotorQuoteMessages.CHANGE_SELECTIONS
            },
            fontSize = 13.sp,
            color = AppColors.Slate500,
            textAlign = TextAlign.Center
        )
        // A rejected request fails the same way again: no Retry, the agent changes the selections
        if (kind.isRetryable) Button(
            onClick = onRetry,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.PrimaryBlue)
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Retry", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun QuoteRefreshErrorCardPreview() {
    PolicyBossTheme {
        val error = ErrorMessages.forHttpCode(503)
        QuoteRefreshErrorCard(
            message = error.message,
            title = error.title,
            kind = error.kind,
            code = error.code,
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
