package com.policyboss.policybosspro.feature.pospPayment.ui

import android.content.Context
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * Opens [url] in the user's own browser, over the app: UPI apps and bank pages work there, and the real
 * address is shown. The only place to change when the app gets Razorpay's own SDK. False = no browser.
 */
internal fun openPaymentBrowser(context: Context, url: String): Boolean = runCatching {
    CustomTabsIntent.Builder()
        .setShowTitle(true)
        .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
        .setDefaultColorSchemeParams(
            CustomTabColorSchemeParams.Builder().setToolbarColor(AppColors.Surface.toArgb()).build()
        )
        .build()
        .launchUrl(context, url.toUri())
}.isSuccess
