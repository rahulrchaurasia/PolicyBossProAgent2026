package com.policyboss.policybosspro.feature.pospDocs.ui

import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.login.component.verifyAccount.OTPFieldState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalPhase
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalState
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocumentTopBar
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.otpVerify.OTPVerifyAccountContent
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/** The agreement comes from the bundled asset so the exact terms always ship with the app. */
private const val TERMS_URL = "file:///android_asset/posp_terms.html"

/**
 * The last step after KYC. Three phases in one screen:
 * read the bundled agreement, confirm with the mobile OTP, then a success message.
 */
@Composable
fun PospFinalSubmitScreen(state: PospFinalState, onAction: (PospDocsAction) -> Unit) {
    when (state.phase) {
        PospFinalPhase.TERMS -> TermsPhase(state, onAction)
        PospFinalPhase.OTP -> OtpPhase(state, onAction)
        PospFinalPhase.DONE -> DonePhase(onAction)
    }
}

@Composable
private fun TermsPhase(state: PospFinalState, onAction: (PospDocsAction) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Surface)) {
        PospDocumentTopBar(onBackClick = { onAction(PospDocsAction.OnBackClick) })
        Text(
            text = "POSP Agreement",
            style = MaterialTheme.typography.headlineSmall,
            color = AppColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = false
                    settings.builtInZoomControls = false
                    loadUrl(TERMS_URL)
                }
            }
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = AppColors.Surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.consent,
                        onCheckedChange = { onAction(PospDocsAction.OnConsentChange(it)) },
                        colors = CheckboxDefaults.colors(checkedColor = AppColors.PrimaryBlue)
                    )
                    Text(
                        text = "I have read and agree to the POSP Terms & Conditions.",
                        style = MaterialTheme.typography.bodyMediumNormal,
                        color = AppColors.TextPrimary
                    )
                }
                if (state.notice != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    PospNoticeBanner(state.notice)
                }
                Spacer(modifier = Modifier.height(12.dp))
                PrimaryCTAButton(
                    text = if (state.isLoading) "Please wait" else "Agree & continue",
                    onClick = { onAction(PospDocsAction.OnPrimaryClick) },
                    enabled = state.consent && !state.isLoading,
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

@Composable
private fun OtpPhase(state: PospFinalState, onAction: (PospDocsAction) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Surface)) {
        PospDocumentTopBar(onBackClick = { onAction(PospDocsAction.OnBackClick) })
        OTPVerifyAccountContent(
            headerIcon = R.drawable.ic_phone,
            title = "Verify your number",
            subtitle = "We've sent a 4-digit code to",
            targetValue = state.mobile,
            mobileNumber = state.mobile,
            otpText = state.otp,
            fieldState = if (state.otpError != null) OTPFieldState.ERROR else OTPFieldState.DEFAULT,
            errorMessage = state.otpError,
            resendMessage = state.resendMessage,
            resendSeconds = state.resendSeconds,
            isVerifyingOtp = state.isLoading,
            isResendingOtp = state.isResending,
            onOtpChange = { otp, _ -> onAction(PospDocsAction.OnOtpChange(otp)) },
            onResendClick = { onAction(PospDocsAction.OnResendOtpClick) },
            modifier = Modifier
        )
    }
}

@Composable
private fun DonePhase(onAction: (PospDocsAction) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(AppColors.Surface).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Box(
                    modifier = Modifier.size(96.dp).background(AppColors.BlueTintBackground, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = AppColors.PrimaryBlue,
                        modifier = Modifier.size(52.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "You're all set!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your POSP registration is submitted. The appointment letter has been emailed to you.",
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        PrimaryCTAButton(
            text = "Done",
            onClick = { onAction(PospDocsAction.OnPrimaryClick) },
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            textStyle = MaterialTheme.typography.labelMediumSemiBold,
            containerColor = AppColors.PrimaryBlue,
            contentColor = AppColors.White,
            arrowBackgroundColor = AppColors.White,
            arrowTint = AppColors.PrimaryBlue
        )
    }
}

@Preview(name = "Terms", widthDp = 375, heightDp = 812)
@Composable
private fun TermsPreview() = PolicyBossTheme { PospFinalSubmitScreen(PospFinalState(consent = true), {}) }

@Preview(name = "Done", widthDp = 375, heightDp = 812)
@Composable
private fun DonePreview() = PolicyBossTheme { PospFinalSubmitScreen(PospFinalState(phase = PospFinalPhase.DONE), {}) }
