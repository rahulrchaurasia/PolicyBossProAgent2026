package com.policyboss.policybosspro.feature.pospDocs.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.login.component.verifyAccount.OTPFieldState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospEmailState
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospStepScaffold
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.ui.components.otpVerify.OTPVerifyAccountContent
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/**
 * Only for a user with no saved email (registration normally saves one), so it has no step number.
 * One code goes with both the mobile and the email; the server checks it against the mobile.
 */
@Composable
fun PospEmailScreen(
    state: PospEmailState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isOtpSent) {
        OTPVerifyAccountContent(
            headerIcon = R.drawable.ic_email,
            title = "Enter the code",
            subtitle = "We've sent a 4-digit code for",
            targetValue = state.email,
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
            modifier = modifier
        )
        return
    }
    PospStepScaffold(
        title = "Your email",
        subtitle = "We need an email before you upload documents",
        primaryText = if (state.isVerified) "Save email" else "Send code",
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        modifier = modifier,
        isLoading = state.isLoading,
        belowCard = state.notice?.let { { PospNoticeBanner(it) } }
    ) {
        PospTextField(
            label = "Email",
            value = state.email,
            onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.EMAIL, it.trim())) },
            placeholder = "name@example.com",
            keyboardType = KeyboardType.Email,
            error = state.errors[PospField.EMAIL]
        )
    }
}

// Sample values below are for previews only.

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospEmailEmptyPreview() {
    PolicyBossTheme { PospEmailScreen(PospEmailState(), {}) }
}

@Preview(name = "Error", widthDp = 375, heightDp = 812)
@Composable
private fun PospEmailErrorPreview() {
    PolicyBossTheme {
        PospEmailScreen(
            PospEmailState("name@", errors = mapOf(PospField.EMAIL to "Please enter a valid email address")), {}
        )
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 812)
@Composable
private fun PospEmailLoadingPreview() {
    PolicyBossTheme { PospEmailScreen(PospEmailState("name@example.com", isLoading = true), {}) }
}

@Preview(name = "Code sent", widthDp = 375, heightDp = 812)
@Composable
private fun PospEmailOtpPreview() {
    PolicyBossTheme {
        PospEmailScreen(
            PospEmailState("name@example.com", mobile = "90000 00000", isOtpSent = true, otp = "12", resendSeconds = 45), {}
        )
    }
}
