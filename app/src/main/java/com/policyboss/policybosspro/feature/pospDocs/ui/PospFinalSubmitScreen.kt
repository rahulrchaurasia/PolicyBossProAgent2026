package com.policyboss.policybosspro.feature.pospDocs.ui

import android.webkit.WebView
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.login.component.verifyAccount.OTPFieldState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalPhase
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalState
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocumentTopBar
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.ui.components.animation.AppLottieAnimation
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.otpVerify.OTPVerifyAccountContent
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/** The agreement comes from the bundled asset so the exact terms always ship with the app. */
private const val TERMS_URL = "file:///android_asset/posp_terms.html"

/**
 * The last steps after KYC, in one screen: start the training if it hasn't started,
 * read the bundled agreement, confirm with the mobile OTP, then a success message.
 */
@Composable
fun PospFinalSubmitScreen(state: PospFinalState, onAction: (PospDocsAction) -> Unit) {
    when (state.phase) {
        PospFinalPhase.CHECKING, PospFinalPhase.TRAINING -> TrainingPhase(state, onAction)
        PospFinalPhase.TERMS -> TermsPhase(state, onAction)
        PospFinalPhase.OTP -> OtpPhase(state, onAction)
        PospFinalPhase.DONE -> DonePhase(onAction)
    }
}

/** CHECKING looks the same without the start button, so nothing jumps when the answer arrives. */
@Composable
private fun TrainingPhase(state: PospFinalState, onAction: (PospDocsAction) -> Unit) {
    val canStart = state.phase == PospFinalPhase.TRAINING
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Surface).navigationBarsPadding()) {
        PospDocumentTopBar(onBackClick = { onAction(PospDocsAction.OnBackClick) })
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PhaseIcon(Icons.Outlined.School)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = if (canStart) "Start your training" else "Your POSP training",
                style = MaterialTheme.typography.headlineLarge,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (canStart) "Start your 30-hour POSP training before you sign the agreement. You can finish it later from Home."
                else "We need to check your training before you sign the agreement.",
                style = MaterialTheme.typography.bodyMediumNormal,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (state.notice != null) {
                Spacer(modifier = Modifier.height(16.dp))
                PospNoticeBanner(state.notice)
            }
        }
        PrimaryCTAButton(
            text = when {
                state.isLoading -> "Please wait"
                canStart -> "Start training"
                else -> "Try again"
            },
            onClick = { onAction(PospDocsAction.OnPrimaryClick) },
            enabled = !state.isLoading,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            textStyle = MaterialTheme.typography.labelMediumSemiBold,
            containerColor = AppColors.PrimaryBlue,
            contentColor = AppColors.White,
            arrowBackgroundColor = AppColors.White,
            arrowTint = AppColors.PrimaryBlue
        )
    }
}

@Composable
private fun PhaseIcon(icon: ImageVector) {
    Box(
        modifier = Modifier.size(96.dp).background(AppColors.BlueTintBackground, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = AppColors.PrimaryBlue, modifier = Modifier.size(52.dp))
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
    // The confetti file ends with a few pieces still on screen, so it fades out when it finishes
    var isConfettiDone by rememberSaveable { mutableStateOf(false) }
    val confettiAlpha by animateFloatAsState(if (isConfettiDone) 0f else 1f, label = "confettiAlpha")
    Column(
        modifier = Modifier.fillMaxSize().background(AppColors.Surface).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            // Played once, the same confetti as after a contact sync. The text below says it all, so no description.
            AppLottieAnimation(
                rawResId = R.raw.success,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().graphicsLayer { alpha = confettiAlpha },
                onAnimationEnd = { isConfettiDone = true }
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                // The tick of the Register success screen
                Box(
                    modifier = Modifier.size(130.dp).background(AppColors.SuccessContainerLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AppLottieAnimation(rawResId = R.raw.registration_success, modifier = Modifier.size(110.dp))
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
                    text = "Your POSP registration is submitted. We'll email your appointment letter to you. Your documents are now being verified.",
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

@Preview(name = "Start training", widthDp = 375, heightDp = 812)
@Composable
private fun TrainingPreview() = PolicyBossTheme { PospFinalSubmitScreen(PospFinalState(phase = PospFinalPhase.TRAINING), {}) }

@Preview(name = "Training check failed", widthDp = 375, heightDp = 812)
@Composable
private fun CheckingPreview() = PolicyBossTheme {
    PospFinalSubmitScreen(PospFinalState(notice = PospNotice("No internet connection", "Check your connection and try again.")), {})
}

@Preview(name = "Terms", widthDp = 375, heightDp = 812)
@Composable
private fun TermsPreview() = PolicyBossTheme { PospFinalSubmitScreen(PospFinalState(phase = PospFinalPhase.TERMS, consent = true), {}) }

@Preview(name = "Done", widthDp = 375, heightDp = 812)
@Composable
private fun DonePreview() = PolicyBossTheme { PospFinalSubmitScreen(PospFinalState(phase = PospFinalPhase.DONE), {}) }
