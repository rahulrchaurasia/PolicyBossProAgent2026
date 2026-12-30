package com.policyboss.policybosspro.feature.pospTraining.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocumentHeader
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocumentTopBar
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.overlapPrevious
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingAction
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingChapter
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPhase
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingSection
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingState
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingStatus
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.titleMediumBold
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CardOverlap = 100.dp
private val StartDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/** Total time, the two sections with their chapters, and one button for the next thing to do. */
@Composable
internal fun PospTrainingDashboardScreen(state: PospTrainingState, onAction: (PospTrainingAction) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.LightGraySurface)) {
        PospDocumentTopBar(onBackClick = { onAction(PospTrainingAction.OnBackClick) })
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PospDocumentHeader(title = "POSP training", subtitle = subtitle(state), overlap = CardOverlap)
            Column(
                modifier = Modifier.overlapPrevious(CardOverlap).padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (state.phase) {
                    PospTrainingPhase.LOADING -> LoadingCard()
                    PospTrainingPhase.FAILED -> PospNoticeBanner(state.notice)
                    else -> {
                        TotalCard(state)
                        PospNoticeBanner(state.notice)
                        state.course?.sections.orEmpty().forEach { SectionCard(state, it, onAction) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        if (state.phase != PospTrainingPhase.LOADING) {
            PrimaryCTAButton(
                text = when {
                    state.isLoading -> "Please wait"
                    state.phase == PospTrainingPhase.FAILED -> "Try again"
                    state.status == PospTrainingStatus.NOT_STARTED -> "Start training"
                    state.status == PospTrainingStatus.COMPLETED ->
                        if (state.progress?.isExamPassed == true) "Get certificate" else "Go to exam"
                    state.progress?.completedSeconds == 0 -> "Start training"
                    else -> "Resume training"
                },
                onClick = { onAction(PospTrainingAction.OnPrimaryClick) },
                enabled = !state.isLoading,
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
                textStyle = MaterialTheme.typography.labelMediumSemiBold,
                containerColor = AppColors.PrimaryBlue,
                contentColor = AppColors.White,
                arrowBackgroundColor = AppColors.White,
                arrowTint = AppColors.PrimaryBlue
            )
        }
    }
}

private fun subtitle(state: PospTrainingState): String = when {
    state.phase != PospTrainingPhase.DASHBOARD -> "Your course and hours"
    state.isRevision -> "You've completed your training. You can still read the chapters."
    else -> "Time counts only while a chapter is open on your screen."
}

@Composable
private fun LoadingCard() = TrainingCard {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = AppColors.PrimaryBlue)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Loading your training", style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary)
    }
}

@Composable
private fun TotalCard(state: PospTrainingState) = TrainingCard {
    val total = state.course?.totalSeconds ?: 0
    val done = state.progress?.completedSeconds ?: 0
    Text(text = "Time completed", style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary)
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = PospTrainingTime.label(done),
            style = MaterialTheme.typography.headlineLarge,
            color = AppColors.TextPrimary,
            modifier = Modifier.alignByBaseline()
        )
        Text(
            text = "of ${PospTrainingTime.label(total)}",
            style = MaterialTheme.typography.bodyMediumNormal,
            color = AppColors.TextSecondary,
            modifier = Modifier.alignByBaseline()
        )
    }
    Spacer(modifier = Modifier.height(12.dp))
    TimeBar(done, total)
    if (state.status == PospTrainingStatus.STARTED) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "${PospTrainingTime.label((total - done).coerceAtLeast(0))} left",
            style = MaterialTheme.typography.bodyMediumNormal,
            color = AppColors.TextPrimary
        )
    }
    state.progress?.startedOn?.let {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Started on ${it.format(StartDate)}",
            style = MaterialTheme.typography.bodyMediumNormal,
            color = AppColors.TextSecondary
        )
    }
}

@Composable
private fun SectionCard(state: PospTrainingState, section: PospTrainingSection, onAction: (PospTrainingAction) -> Unit) {
    val isOpen = state.openSectionId == section.id
    val canRead = state.canRead(section)
    val total = state.course?.sectionSeconds ?: 0
    val done = state.secondsOf(section)
    TrainingCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = if (isOpen) "Hide chapters" else "Show chapters") {
                    onAction(PospTrainingAction.OnSectionClick(section.id))
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = section.name, style = MaterialTheme.typography.titleMediumBold, color = AppColors.TextPrimary)
                Text(
                    text = when {
                        state.isFinished(section) -> "Completed"
                        done == null -> "${PospTrainingTime.label(total)} to complete"
                        else -> "${PospTrainingTime.label(done)} of ${PospTrainingTime.label(total)}"
                    },
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = if (state.isFinished(section)) AppColors.SuccessGreenDark else AppColors.TextSecondary
                )
            }
            Icon(
                imageVector = if (isOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = AppColors.TextSecondary
            )
        }
        if (done != null) {
            Spacer(modifier = Modifier.height(12.dp))
            TimeBar(done, total)
        }
        AnimatedVisibility(visible = isOpen) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                section.chapters.forEachIndexed { index, chapter ->
                    if (index > 0) HorizontalDivider(color = AppColors.BorderSecondary)
                    ChapterRow(chapter, isLocked = !canRead) {
                        onAction(PospTrainingAction.OnChapterClick(section.id, chapter.number))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterRow(chapter: PospTrainingChapter, isLocked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLocked, role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(32.dp).background(AppColors.BlueTintBackground, CircleShape), contentAlignment = Alignment.Center) {
            Text(
                text = chapter.number.toString(),
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = AppColors.PrimaryBlue,
                textAlign = TextAlign.Center
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chapter.title,
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = if (isLocked) AppColors.TextSecondary else AppColors.TextPrimary
            )
            Text(
                text = if (chapter.pages.size == 1) "1 page" else "${chapter.pages.size} pages",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextSecondary
            )
        }
        if (isLocked) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Locked",
                tint = AppColors.TextPlaceholder,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TimeBar(done: Int, total: Int) {
    LinearProgressIndicator(
        progress = { if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(6.dp),
        color = if (total in 1..done) AppColors.SuccessGreen else AppColors.PrimaryBlue,
        trackColor = AppColors.BlueTintBackground,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

@Composable
private fun TrainingCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = AppColors.Surface) {
        Column(modifier = Modifier.padding(20.dp), content = content)
    }
}
