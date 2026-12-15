package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/**
 * Under the plans already on screen when insurers are still due but fetching stopped:
 * - offline: "Paused…", no button; it resumes by itself when the network returns;
 * - online (server not responding): "Some insurers didn't respond" with Retry.
 * The plans above it are real and stay usable either way.
 */
@Composable
fun QuotePollingStoppedCard(
    isOnline: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppColors.White,
        border = BorderStroke(1.dp, AppColors.Slate200)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Outlined.CloudOff else Icons.Outlined.PauseCircle,
                contentDescription = null,
                tint = if (isOnline) AppColors.BadgeWarningText else AppColors.Slate500,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = if (isOnline) {
                    MotorQuoteMessages.POLLING_STOPPED_SERVER
                } else {
                    MotorQuoteMessages.POLLING_PAUSED_OFFLINE
                },
                fontSize = 13.sp,
                color = AppColors.Slate800,
                modifier = Modifier.weight(1f)
            )
            if (isOnline) {
                OutlinedButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AppColors.PrimaryBlue)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = AppColors.PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Retry", color = AppColors.PrimaryBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Preview(name = "Polling paused offline", showBackground = true, widthDp = 360)
@Composable
private fun QuotePollingStoppedOfflinePreview() {
    PolicyBossTheme {
        QuotePollingStoppedCard(isOnline = false, onRetry = {}, modifier = Modifier.padding(16.dp))
    }
}

@Preview(name = "Polling stopped, server", showBackground = true, widthDp = 360)
@Composable
private fun QuotePollingStoppedServerPreview() {
    PolicyBossTheme {
        QuotePollingStoppedCard(isOnline = true, onRetry = {}, modifier = Modifier.padding(16.dp))
    }
}
