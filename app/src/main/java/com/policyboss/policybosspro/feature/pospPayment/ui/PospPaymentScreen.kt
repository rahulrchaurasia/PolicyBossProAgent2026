package com.policyboss.policybosspro.feature.pospPayment.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupConfig
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospConfirmDialog
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospSuccessContent
import com.policyboss.policybosspro.feature.pospPayment.model.PospPayment
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentAction
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentEvent
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentPhase
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentState
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import com.policyboss.policybosspro.feature.pospPayment.viewmodel.PospPaymentViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.button.AppBackButton
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.loading.AppCircularLottieLoader
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

@Composable
fun PospPaymentRoute(viewModel: PospPaymentViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    BackHandler { viewModel.onAction(PospPaymentAction.OnBackClick) }
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(PospPaymentAction.OnScreenShown)
        onPauseOrDispose { }
    }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            PospPaymentEvent.Close -> onClose()
            is PospPaymentEvent.OpenPaymentPage -> viewModel.onAction(
                if (openPaymentBrowser(context, event.url)) PospPaymentAction.OnPaymentPageOpened
                else PospPaymentAction.OnPageNotOpened
            )
            is PospPaymentEvent.OpenPlanPage ->
                if (!openPaymentBrowser(context, event.url)) viewModel.onAction(PospPaymentAction.OnPageNotOpened)
        }
    }
    PospPaymentScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun PospPaymentScreen(state: PospPaymentState, onAction: (PospPaymentAction) -> Unit) {
    val onPrimary = { onAction(PospPaymentAction.OnPrimaryClick) }
    if (state.phase == PospPaymentPhase.PAID) {
        PospSuccessContent(
            title = "Payment received",
            message = "Your onboarding payment is complete.",
            onDoneClick = onPrimary,
            extra = state.payment?.paymentId?.takeIf { it.isNotBlank() }?.let { id ->
                { DetailsCard { DetailRow("Payment ID", id) } }
            }
        )
        return
    }
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Surface).statusBarsPadding().navigationBarsPadding()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AppBackButton(onClick = { onAction(PospPaymentAction.OnBackClick) }, tint = AppColors.TextPrimary)
            Text(text = "Onboarding payment", style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
        }
        when (state.phase) {
            PospPaymentPhase.READY -> Ready(state, onPrimary)
            PospPaymentPhase.LOADING -> Waiting("Checking your payment", "This takes a few seconds.")
            PospPaymentPhase.CHECKING -> Waiting("Checking your payment", "This takes a few seconds. Please don't pay again.")
            PospPaymentPhase.NOT_CONFIRMED -> NotConfirmed(state, onAction)
            PospPaymentPhase.WAIVED -> Message(
                icon = Icons.Outlined.CheckCircle, tint = AppColors.SuccessGreen, background = AppColors.SuccessContainerLight,
                title = "Nothing to pay", message = "Your onboarding payment is waived.",
                buttonText = "Back to Home", onButtonClick = onPrimary
            )
            PospPaymentPhase.PLAN_NEEDED -> Message(
                icon = Icons.Outlined.Payments, tint = AppColors.PrimaryBlue, background = AppColors.BlueTintBackground,
                title = "Choose your plan first", message = "Select your payment plan on the PolicyBoss website, then come back here.",
                buttonText = "Open website", onButtonClick = onPrimary, notice = state.notice
            )
            PospPaymentPhase.LOAD_FAILED -> Message(
                icon = Icons.Outlined.ErrorOutline, tint = AppColors.WarningAmber, background = AppColors.WarningContainerLight,
                title = "We couldn't check your payment", message = state.notice?.message ?: "Please try again.",
                buttonText = "Try again", onButtonClick = onPrimary
            )
            PospPaymentPhase.PAID -> Unit
        }
    }
    if (state.isPayAgainDialogShown) {
        PospConfirmDialog(
            title = "Pay again?",
            message = "Check your bank or UPI app first. If ${PospSetupConfig.ONBOARDING_FEE_LABEL} has already left your account, don't pay again.",
            confirmText = "Pay again",
            onConfirm = { onAction(PospPaymentAction.OnPayAgainConfirm) },
            onDismiss = { onAction(PospPaymentAction.OnPayAgainDismiss) }
        )
    }
}

@Composable
private fun ColumnScope.Ready(state: PospPaymentState, onPayClick: () -> Unit) {
    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DetailsCard {
            Text(text = "One-time onboarding payment", style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary)
            Text(text = PospSetupConfig.ONBOARDING_FEE_LABEL, style = MaterialTheme.typography.headlineLarge, color = AppColors.TextPrimary)
            state.payment?.let {
                HorizontalDivider(color = AppColors.BorderLight)
                if (it.name.isNotBlank()) DetailRow("Name", it.name)
                DetailRow("SSID", it.ssId)
            }
        }
        Text(
            text = "You'll pay on PolicyBoss's Razorpay page in your browser. Close that page when you finish, and we'll check your payment here.",
            style = MaterialTheme.typography.bodyMediumNormal,
            color = AppColors.TextSecondaryDark,
            modifier = Modifier.fillMaxWidth().background(AppColors.BlueTintBackground, RoundedCornerShape(12.dp)).padding(12.dp)
        )
        PospNoticeBanner(state.notice)
    }
    PaymentButton(
        text = if (state.isOpening) "Please wait" else "Pay ${PospSetupConfig.ONBOARDING_FEE_LABEL}",
        enabled = !state.isOpening, onClick = onPayClick
    )
}

@Composable
private fun ColumnScope.NotConfirmed(state: PospPaymentState, onAction: (PospPaymentAction) -> Unit) {
    Message(
        icon = Icons.Outlined.Schedule, tint = AppColors.WarningAmber, background = AppColors.WarningContainerLight,
        title = "Payment not confirmed yet",
        message = "If you cancelled, nothing was paid. If money left your account, wait a few minutes and check again.",
        buttonText = if (state.isOpening) "Please wait" else "Check again",
        onButtonClick = { onAction(PospPaymentAction.OnPrimaryClick) },
        isEnabled = !state.isOpening,
        notice = state.notice ?: PospNotice("Before you pay again", "Check your bank or UPI app first.", isError = false),
        secondaryText = "Pay again",
        onSecondaryClick = { onAction(PospPaymentAction.OnPayAgainClick) }
    )
}

@Composable
private fun ColumnScope.Waiting(title: String, message: String) {
    CenteredText(title, message) { AppCircularLottieLoader() }
}

@Composable
private fun ColumnScope.Message(
    icon: ImageVector,
    tint: Color,
    background: Color,
    title: String,
    message: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    isEnabled: Boolean = true,
    notice: PospNotice? = null,
    secondaryText: String? = null,
    onSecondaryClick: () -> Unit = {},
) {
    CenteredText(title, message, notice) {
        Box(modifier = Modifier.size(96.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(52.dp))
        }
    }
    PaymentButton(text = buttonText, enabled = isEnabled, onClick = onButtonClick)
    if (secondaryText != null) {
        TextButton(onClick = onSecondaryClick, enabled = isEnabled, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)) {
            Text(text = secondaryText, style = MaterialTheme.typography.labelMediumSemiBold, color = AppColors.PrimaryBlue)
        }
    }
}

@Composable
private fun ColumnScope.CenteredText(title: String, message: String, notice: PospNotice? = null, picture: @Composable () -> Unit) {
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        picture()
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = title, style = MaterialTheme.typography.headlineLarge, color = AppColors.TextPrimary, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = message, style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary, textAlign = TextAlign.Center)
        if (notice != null) {
            Spacer(modifier = Modifier.height(20.dp))
            PospNoticeBanner(notice)
        }
    }
}

@Composable
private fun DetailsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().border(1.dp, AppColors.BorderLight, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary)
        Text(
            text = value, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary,
            textAlign = TextAlign.End, modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PaymentButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    PrimaryCTAButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        textStyle = MaterialTheme.typography.labelMediumSemiBold,
        containerColor = AppColors.PrimaryBlue,
        contentColor = AppColors.White,
        arrowBackgroundColor = AppColors.White,
        arrowTint = AppColors.PrimaryBlue
    )
}

// ---- previews: sample data only, never used when the app runs -----------------------------------

@Composable
private fun PreviewOf(phase: PospPaymentPhase, isDialogShown: Boolean = false) = PolicyBossTheme {
    PospPaymentScreen(
        PospPaymentState(
            phase = phase,
            payment = PospPayment(PospPaymentStatus.DUE, name = "Asha Test", ssId = "000000", paymentId = "pay_SAMPLE"),
            isPayAgainDialogShown = isDialogShown
        ),
        {}
    )
}

@Preview(name = "Pay", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentReadyPreview() = PreviewOf(PospPaymentPhase.READY)

@Preview(name = "Pay, large text", widthDp = 375, heightDp = 812, fontScale = 1.8f)
@Composable
private fun PaymentLargeTextPreview() = PreviewOf(PospPaymentPhase.READY)

@Preview(name = "Checking", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentCheckingPreview() = PreviewOf(PospPaymentPhase.CHECKING)

@Preview(name = "Paid", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentPaidPreview() = PreviewOf(PospPaymentPhase.PAID)

@Preview(name = "Not confirmed", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentNotConfirmedPreview() = PreviewOf(PospPaymentPhase.NOT_CONFIRMED)

@Preview(name = "Pay again?", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentAgainPreview() = PreviewOf(PospPaymentPhase.NOT_CONFIRMED, isDialogShown = true)

@Preview(name = "Waived", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentWaivedPreview() = PreviewOf(PospPaymentPhase.WAIVED)

@Preview(name = "Plan needed", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentPlanPreview() = PreviewOf(PospPaymentPhase.PLAN_NEEDED)

@Preview(name = "Could not load", widthDp = 375, heightDp = 812)
@Composable
private fun PaymentFailedPreview() = PreviewOf(PospPaymentPhase.LOAD_FAILED)
