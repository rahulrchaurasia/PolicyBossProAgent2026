package com.policyboss.policybosspro.feature.pospTraining.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingAction
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingHtml
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingState
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime
import com.policyboss.policybosspro.ui.components.button.AppBackButton
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.titleLargeBold
import com.policyboss.policybosspro.ui.theme.titleMediumBold

/** One page of a chapter, with the training clock on top. */
@Composable
internal fun PospTrainingReaderScreen(state: PospTrainingState, onAction: (PospTrainingAction) -> Unit) {
    val chapter = state.chapter ?: return
    val page = state.page ?: return
    Column(modifier = Modifier.fillMaxSize().background(AppColors.Surface)) {
        ReaderTopBar(state) { onAction(PospTrainingAction.OnBackClick) }
        LinearProgressIndicator(
            progress = { (state.position.page + 1f) / chapter.pages.size },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = AppColors.PrimaryBlue,
            trackColor = AppColors.BlueTintBackground,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
        if (state.notice != null) {
            Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 12.dp)) {
                PospNoticeBanner(state.notice)
                TextButton(onClick = { onAction(PospTrainingAction.OnRetryTimeClick) }, enabled = !state.isLoading) {
                    Text(text = "Try again", style = MaterialTheme.typography.labelMediumSemiBold, color = AppColors.PrimaryBlue)
                }
            }
        }
        // A new page starts at its top
        key(state.position) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "Chapter ${chapter.number} · Page ${state.position.page + 1} of ${chapter.pages.size}",
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (state.isFirstPage) chapter.title else page.heading.ifBlank { chapter.title },
                    style = if (state.isFirstPage) MaterialTheme.typography.titleLargeBold else MaterialTheme.typography.titleMediumBold,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(16.dp))
                PospTrainingContent(blocks = remember(page) { PospTrainingHtml.parse(page.html) })
            }
        }
        ReaderButtons(state, onAction)
    }
}

@Composable
private fun ReaderTopBar(state: PospTrainingState, onBackClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.PrimaryBlue)
            .padding(top = statusBarTopPadding())
            .padding(start = 12.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppBackButton(onClick = onBackClick, tint = AppColors.White)
        Text(
            text = state.section?.name.orEmpty(),
            style = MaterialTheme.typography.titleMediumBold,
            color = AppColors.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!state.isRevision) {
            Icon(
                imageVector = if (state.isClockRunning) Icons.Outlined.Timer else Icons.Outlined.Pause,
                contentDescription = if (state.isClockRunning) "Time is counting" else "Time is stopped",
                tint = AppColors.White,
                modifier = Modifier.padding(end = 6.dp).size(18.dp)
            )
            Text(
                text = "${PospTrainingTime.format(state.readerSeconds)} / ${PospTrainingTime.label(state.course?.totalSeconds ?: 0)}",
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = AppColors.White
            )
        }
    }
}

@Composable
private fun ReaderButtons(state: PospTrainingState, onAction: (PospTrainingAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.hasPrevious) {
            OutlinedButton(
                onClick = { onAction(PospTrainingAction.OnPreviousClick) },
                enabled = !state.isLoading,
                modifier = Modifier.weight(1f).height(56.dp),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, AppColors.BorderSecondary),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.Surface, contentColor = AppColors.TextPrimary)
            ) {
                Text(
                    text = if (state.isFirstPage) "Previous chapter" else "Previous",
                    style = MaterialTheme.typography.labelMediumSemiBold,
                    maxLines = 1
                )
            }
        }
        if (state.hasNext) {
            PrimaryCTAButton(
                text = when {
                    state.isLoading -> "Please wait"
                    state.isLastPage -> "Next chapter"
                    else -> "Next"
                },
                onClick = { onAction(PospTrainingAction.OnNextClick) },
                enabled = !state.isLoading,
                showArrow = !state.hasPrevious,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.labelMediumSemiBold,
                containerColor = AppColors.PrimaryBlue,
                contentColor = AppColors.White,
                arrowBackgroundColor = AppColors.White,
                arrowTint = AppColors.PrimaryBlue
            )
        }
    }
}
