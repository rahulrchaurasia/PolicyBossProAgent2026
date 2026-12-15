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
 * Placeholder shown in place of the quote list when a re-quote (filter Apply, CPA or variant
 * change) failed before any plan came back. No sample quotes are ever shown behind it.
 * - No internet: "You're offline"; quotes load on their own when the network returns (Retry too).
 * - Server down / timeout: the server's title and message, Retry, and a pull-down hint.
 * The filter values the agent applied stay as they are; Retry prices them again.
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
    code: Int? = null,
    /** The list can be pulled down to retry: shows a small hint under the button. */
    showPullToRetryHint: Boolean = true
) {
    val isOffline = kind == ErrorKind.NO_INTERNET
    val isServerSide = kind == ErrorKind.SERVER_UNAVAILABLE || kind == ErrorKind.TIMEOUT ||
        kind == ErrorKind.BAD_RESPONSE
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
            // Offline is the device; server trouble is ours, so it reads as a warning, not an error
            tint = if (isServerSide) AppColors.BadgeWarningText else AppColors.ErrorRed,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = if (isOffline) MotorQuoteMessages.TITLE_OFFLINE else title ?: MotorQuoteMessages.TITLE_UPDATE_QUOTES,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.Slate800,
            textAlign = TextAlign.Center
        )
        if (!isOffline) Text(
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
            text = if (isOffline) {
                MotorQuoteMessages.OFFLINE_AUTO_RETRY
            } else if (kind.isRetryable) {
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
        if (kind.isRetryable && showPullToRetryHint && !isOffline) {
            Text(
                text = MotorQuoteMessages.PULL_TO_RETRY_HINT,
                fontSize = 12.sp,
                color = AppColors.Slate400,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(name = "Offline", showBackground = true)
@Composable
private fun QuoteRefreshErrorCardOfflinePreview() {
    PolicyBossTheme {
        val error = ErrorMessages.of(ErrorKind.NO_INTERNET)
        QuoteRefreshErrorCard(
            message = error.message,
            title = error.title,
            kind = error.kind,
            onRetry = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Server down", showBackground = true)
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
