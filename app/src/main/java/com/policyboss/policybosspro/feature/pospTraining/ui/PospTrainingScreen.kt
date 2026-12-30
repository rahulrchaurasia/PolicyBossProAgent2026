package com.policyboss.policybosspro.feature.pospTraining.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospConfirmDialog
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingAction
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingChapter
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingCourse
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingEvent
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPage
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPhase
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPosition
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingProgress
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingSection
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingState
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingStatus
import com.policyboss.policybosspro.feature.pospTraining.viewmodel.PospTrainingViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.snackBar.LocalAppSnackbar
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import kotlinx.coroutines.launch

@Composable
fun PospTrainingRoute(viewModel: PospTrainingViewModel, onClose: () -> Unit, onOpenExam: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val scope = rememberCoroutineScope()
    BackHandler { viewModel.onAction(PospTrainingAction.OnBackClick) }
    // Another app, a locked phone or leaving the screen stops the clock
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(PospTrainingAction.OnScreenShown)
        onPauseOrDispose { viewModel.onAction(PospTrainingAction.OnScreenHidden) }
    }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            PospTrainingEvent.Close -> onClose()
            PospTrainingEvent.OpenExam -> onOpenExam()
            is PospTrainingEvent.ShowMessage -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(event.text)
            }
        }
    }
    PospTrainingScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun PospTrainingScreen(state: PospTrainingState, onAction: (PospTrainingAction) -> Unit) {
    if (state.phase == PospTrainingPhase.READER) PospTrainingReaderScreen(state, onAction)
    else PospTrainingDashboardScreen(state, onAction)
    if (state.isLeaveDialogShown) {
        PospConfirmDialog(
            title = "Leave the chapter?",
            message = "Your last minutes aren't saved. Check your internet and try again, or leave without them.",
            confirmText = "Leave",
            dismissText = "Stay",
            onConfirm = { onAction(PospTrainingAction.OnLeaveConfirm) },
            onDismiss = { onAction(PospTrainingAction.OnLeaveDismiss) }
        )
    }
}

// ---- previews: sample text only, never used when the app runs -----------------------------------

private const val PREVIEW_PAGE = "<p><span class=\"chapter-heading\">How insurance works</span><br><br>Many people pay a small amount " +
    "into one fund. The fund pays the few who have a loss.</p><ul><li>It shares the loss</li><li>It gives peace of mind</li></ul>" +
    "<table><tr><th style='border: 1px'>Risk</th><th style='border: 1px'>Example</th></tr><tr><td>Physical</td><td>Old wiring</td></tr></table>"

private fun previewSection(id: Int, name: String) = PospTrainingSection(
    id, name,
    listOf("Introduction To Insurance", "Indian Insurance Market", "Miscellaneous").mapIndexed { index, title ->
        PospTrainingChapter(index + 1, title, List(18) { PospTrainingPage(it + 1, "", PREVIEW_PAGE) })
    }
)

private val previewState = PospTrainingState(
    phase = PospTrainingPhase.DASHBOARD,
    course = PospTrainingCourse(12, 30 * 3600, listOf(previewSection(3, "General Insurance"), previewSection(20, "Life Insurance"))),
    progress = PospTrainingProgress(
        PospTrainingStatus.STARTED, 17 * 3600 + 25 * 60, mapOf("General Insurance" to 15 * 3600, "Life Insurance" to 2 * 3600 + 25 * 60), null,
        startedOn = java.time.LocalDate.of(2026, 12, 28)
    ),
    openSectionId = 20,
    readerSeconds = 17 * 3600 + 25 * 60 + 9,
    isClockRunning = true,
)

@Composable
private fun PreviewOf(state: PospTrainingState) = PolicyBossTheme { PospTrainingScreen(state, {}) }

@Preview(name = "Dashboard", widthDp = 375, heightDp = 812)
@Composable
private fun DashboardPreview() = PreviewOf(previewState)

@Preview(name = "Not started", widthDp = 375, heightDp = 812)
@Composable
private fun NotStartedPreview() = PreviewOf(
    previewState.copy(progress = PospTrainingProgress(PospTrainingStatus.NOT_STARTED, 0, emptyMap(), null), openSectionId = 3)
)

@Preview(name = "Loading", widthDp = 375, heightDp = 812)
@Composable
private fun LoadingPreview() = PreviewOf(PospTrainingState())

@Preview(name = "Failed", widthDp = 375, heightDp = 812)
@Composable
private fun FailedPreview() = PreviewOf(
    PospTrainingState(phase = PospTrainingPhase.FAILED, notice = PospNotice("No internet connection", "Check your internet and try again."))
)

@Preview(name = "Reader", widthDp = 375, heightDp = 812)
@Composable
private fun ReaderPreview() = PreviewOf(previewState.copy(phase = PospTrainingPhase.READER, position = PospTrainingPosition(1, 0, 2)))

@Preview(name = "Time not saved", widthDp = 375, heightDp = 812)
@Composable
private fun TimeNotSavedPreview() = PreviewOf(
    previewState.copy(
        phase = PospTrainingPhase.READER, isClockRunning = false,
        notice = PospNotice("Your training time has stopped", "Check your internet and try again.")
    )
)
