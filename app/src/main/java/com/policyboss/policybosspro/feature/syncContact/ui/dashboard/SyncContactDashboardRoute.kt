package com.policyboss.policybosspro.feature.syncContact.ui.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.common.CommonWebViewScreen
import com.policyboss.policybosspro.feature.syncContact.ui.components.PillCtaButton
import com.policyboss.policybosspro.feature.syncContact.viewmodel.SyncContactDashboardViewModel
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

const val SYNC_CONTACT_DASHBOARD_TITLE = "Sync Contact DashBoard"

@Composable
fun SyncContactDashboardRoute(
    onContinueToHome: () -> Unit,
    viewModel: SyncContactDashboardViewModel = hiltViewModel()
) {
    val dashboardUrl by viewModel.dashboardUrl.collectAsStateWithLifecycle()
    SyncContactDashboardScreen(
        dashboardUrl = dashboardUrl,
        onContinueToHome = onContinueToHome
    )
}

/**
 * Shows "Fetching details..." until [dashboardUrl] is known, then the dashboard WebView.
 * Back goes through the WebView history first, then to Home (sync screens are never shown again).
 */
@Composable
fun SyncContactDashboardScreen(
    dashboardUrl: String?,
    onContinueToHome: () -> Unit
) {
    if (dashboardUrl == null) {
        BackHandler(onBack = onContinueToHome)
        FetchingDetails()
        return
    }

    CommonWebViewScreen(
        url = dashboardUrl,
        title = SYNC_CONTACT_DASHBOARD_TITLE,
        onNavigateBack = onContinueToHome,
        bottomBar = { DiscoverPolicyBossBar(onDiscoverClick = onContinueToHome) }
    )
}

@Composable
private fun DiscoverPolicyBossBar(onDiscoverClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PillCtaButton(
                text = "Discover Policy Boss",
                onClick = onDiscoverClick,
                modifier = Modifier.testTag("DiscoverPolicyBossButton")
            )
        }
    }
}

@Composable
private fun FetchingDetails() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = AppColors.PrimaryBlue)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Fetching details...",
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextSecondary
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FetchingDetailsPreview() {
    PolicyBossTheme {
        SyncContactDashboardScreen(dashboardUrl = null, onContinueToHome = {})
    }
}
