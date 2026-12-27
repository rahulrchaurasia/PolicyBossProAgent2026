package com.policyboss.policybosspro.feature.pospExam.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.login.component.verifyAccount.OTPFieldState
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospConfirmDialog
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.rememberPospDownloader
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAction
import com.policyboss.policybosspro.feature.pospExam.model.PospExamEvent
import com.policyboss.policybosspro.feature.pospExam.model.PospExamGate
import com.policyboss.policybosspro.feature.pospExam.model.PospExamPhase
import com.policyboss.policybosspro.feature.pospExam.model.PospExamQuestion
import com.policyboss.policybosspro.feature.pospExam.model.PospExamSection
import com.policyboss.policybosspro.feature.pospExam.model.PospExamState
import com.policyboss.policybosspro.feature.pospExam.viewmodel.PospExamViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.otpVerify.OTPVerifyAccountContent
import com.policyboss.policybosspro.ui.components.snackBar.LocalAppSnackbar
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import kotlinx.coroutines.launch

@Composable
fun PospExamRoute(viewModel: PospExamViewModel, onClose: () -> Unit, onOpenDocuments: () -> Unit, onOpenTraining: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    val download = rememberPospDownloader(snackbar, scope)
    BackHandler { viewModel.onAction(PospExamAction.OnBackClick) }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            PospExamEvent.Close -> onClose()
            PospExamEvent.OpenDocuments -> onOpenDocuments()
            PospExamEvent.OpenTraining -> onOpenTraining()
            is PospExamEvent.DownloadUrl -> download(event.url, event.fileName)
            is PospExamEvent.ShowMessage -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(event.text)
            }
        }
    }
    PospExamScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun PospExamScreen(state: PospExamState, onAction: (PospExamAction) -> Unit) {
    val onPrimary = { onAction(PospExamAction.OnPrimaryClick) }
    val onBack = { onAction(PospExamAction.OnBackClick) }
    when (state.phase) {
        PospExamPhase.CHECKING -> PospExamHero(
            image = R.drawable.ic_posp_exam_cap, title = "Checking your exam",
            message = "This takes a few seconds.",
            buttonText = "", onButtonClick = {}, onBackClick = onBack, isLoading = true, isButtonShown = false
        )
        PospExamPhase.NOT_READY -> NotReady(state, onPrimary, onBack)
        PospExamPhase.READY -> PospExamHero(
            image = R.drawable.ic_posp_exam_cap, title = "Congratulations! You're Ready for the Exam",
            message = "Answer a few questions to check your understanding.",
            buttonText = "Start exam", onButtonClick = onPrimary, onBackClick = onBack,
            isLoading = state.isLoading, extra = state.notice?.let { { PospNoticeBanner(it) } }
        )
        PospExamPhase.QUESTIONS -> PospExamQuestionScreen(state, onAction)
        PospExamPhase.OTP -> ExamOtp(state, onAction)
        PospExamPhase.SUBMITTING -> PospExamHero(
            image = R.drawable.ic_posp_exam_cap, title = "Submitting your exam",
            message = if (state.isLoading) "Please keep the app open." else "Your answers are safe and you don't need a new code.",
            buttonText = "Try again", onButtonClick = onPrimary, onBackClick = onBack,
            isLoading = state.isLoading, isButtonShown = !state.isLoading,
            extra = state.notice?.let { { PospNoticeBanner(it) } }
        )
        PospExamPhase.CLEARED -> PospExamHero(
            image = R.drawable.ic_posp_exam_cleared, title = "You have successfully cleared!",
            message = "Congratulations, here's your certificate of 'Training' completion",
            buttonText = "Start selling", onButtonClick = onPrimary, onBackClick = onBack,
            extra = { CertificateRow(state.isLoading) { onAction(PospExamAction.OnDownloadCertificateClick) } }
        )
        PospExamPhase.FAILED -> PospExamHero(
            image = R.drawable.ic_posp_exam_cross, title = "You didn't pass the exam this time.",
            message = "Unfortunately, you couldn't make it through. You can continue to re-attempt.",
            buttonText = "Try again", onButtonClick = onPrimary, onBackClick = onBack, isError = true,
            isLoading = state.isLoading, extra = state.notice?.let { { PospNoticeBanner(it) } }
        )
    }
    if (state.isLeaveDialogShown) {
        PospConfirmDialog(
            title = "Leave the exam?",
            message = "Your exam isn't submitted yet. You'll have to start again.",
            confirmText = "Leave",
            dismissText = "Stay",
            onConfirm = { onAction(PospExamAction.OnLeaveConfirm) },
            onDismiss = { onAction(PospExamAction.OnLeaveDismiss) }
        )
    }
}

@Composable
private fun NotReady(state: PospExamState, onPrimary: () -> Unit, onBack: () -> Unit) {
    val isClosed = state.gate != null
    PospExamHero(
        image = R.drawable.ic_posp_exam_cap,
        title = if (isClosed) "Your exam isn't open yet" else "We couldn't check your exam",
        message = when (state.gate) {
            PospExamGate.TRAINING_LEFT -> "Complete your 30 hours of training first."
            PospExamGate.DOCUMENTS_LEFT -> "Upload your photo, education, PAN and bank documents first."
            PospExamGate.DOCUMENT_REJECTED -> "One of your documents was rejected. Please upload it again."
            PospExamGate.KYC_LEFT -> "Complete your KYC first."
            PospExamGate.KYC_FAILED -> "Your KYC failed. Please try it again."
            PospExamGate.KYC_REJECTED -> "Your KYC was rejected. Please do it again."
            PospExamGate.KYC_IN_REVIEW -> "Your KYC is being reviewed. We'll open the exam after that."
            PospExamGate.APPROVAL_PENDING -> "Your PAN is waiting for approval. We'll open the exam after that."
            else -> state.notice?.message.orEmpty()
        },
        buttonText = when {
            !isClosed -> "Try again"
            state.gate == PospExamGate.TRAINING_LEFT -> "Go to training"
            state.gate.isFixedInDocuments -> "Go to documents"
            else -> "Back to Home"
        },
        onButtonClick = onPrimary,
        onBackClick = onBack
    )
}

@Composable
private fun ExamOtp(state: PospExamState, onAction: (PospExamAction) -> Unit) {
    OTPVerifyAccountContent(
        headerIcon = R.drawable.ic_email,
        title = "Enter OTP to submit results",
        subtitle = "We've sent the code to your phone number",
        targetValue = state.mobile,
        mobileNumber = state.mobile,
        otpText = state.otp,
        fieldState = if (state.otpError != null) OTPFieldState.ERROR else OTPFieldState.DEFAULT,
        errorMessage = state.otpError,
        resendMessage = state.resendMessage,
        resendSeconds = state.resendSeconds,
        isVerifyingOtp = state.isLoading,
        isResendingOtp = state.isResending,
        onOtpChange = { otp, _ -> onAction(PospExamAction.OnOtpChange(otp)) },
        onResendClick = { onAction(PospExamAction.OnResendOtpClick) },
        isEditIconShown = false,
        modifier = Modifier
    )
}

@Composable
private fun CertificateRow(isLoading: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = RoundedCornerShape(16.dp),
        color = AppColors.LightGraySurface
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painter = painterResource(id = R.drawable.ic_posp_exam_ribbon), contentDescription = null, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = if (isLoading) "Getting your certificate" else "Download Certificate",
                style = MaterialTheme.typography.titleSmall,
                color = AppColors.TextSecondaryDark,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Outlined.FileDownload,
                contentDescription = null,
                tint = AppColors.TextPrimary,
                modifier = Modifier.background(AppColors.Surface, RoundedCornerShape(8.dp)).padding(8.dp).size(20.dp)
            )
        }
    }
}

// ---- previews: sample questions only, never used when the app runs ------------------------------

private val previewState = PospExamState(
    phase = PospExamPhase.QUESTIONS,
    sections = listOf(
        PospExamSection(1, "General Insurance", List(15) {
            PospExamQuestion(it, 1, "What is the No Claim Bonus (NCB) in motor insurance?", listOf("Europe", "Discount for no claim", "Asia", "North America"))
        })
    ),
    questionIndex = 1,
    reachedIndex = 1,
)

@Composable
private fun PreviewOf(state: PospExamState) = PolicyBossTheme { PospExamScreen(state, {}) }

@Preview(name = "Start", widthDp = 375, heightDp = 812)
@Composable
private fun ReadyPreview() = PreviewOf(PospExamState(phase = PospExamPhase.READY))

@Preview(name = "Not open yet", widthDp = 375, heightDp = 812)
@Composable
private fun NotOpenPreview() = PreviewOf(PospExamState(phase = PospExamPhase.NOT_READY, gate = PospExamGate.APPROVAL_PENDING))

@Preview(name = "KYC rejected", widthDp = 375, heightDp = 812)
@Composable
private fun KycRejectedPreview() = PreviewOf(PospExamState(phase = PospExamPhase.NOT_READY, gate = PospExamGate.KYC_REJECTED))

@Preview(name = "Document rejected", widthDp = 375, heightDp = 812)
@Composable
private fun DocumentRejectedPreview() = PreviewOf(PospExamState(phase = PospExamPhase.NOT_READY, gate = PospExamGate.DOCUMENT_REJECTED))

@Preview(name = "Question", widthDp = 375, heightDp = 812)
@Composable
private fun QuestionPreview() = PreviewOf(previewState)

@Preview(name = "Question, selected", widthDp = 375, heightDp = 812)
@Composable
private fun SelectedPreview() = PreviewOf(previewState.copy(answers = mapOf(1 to "Discount for no claim")))

@Preview(name = "OTP", widthDp = 375, heightDp = 812)
@Composable
private fun OtpPreview() = PreviewOf(PospExamState(phase = PospExamPhase.OTP, mobile = "9000000000", resendSeconds = 42))

@Preview(name = "Cleared", widthDp = 375, heightDp = 812)
@Composable
private fun ClearedPreview() = PreviewOf(PospExamState(phase = PospExamPhase.CLEARED))

@Preview(name = "Failed", widthDp = 375, heightDp = 812)
@Composable
private fun FailedPreview() = PreviewOf(PospExamState(phase = PospExamPhase.FAILED))
