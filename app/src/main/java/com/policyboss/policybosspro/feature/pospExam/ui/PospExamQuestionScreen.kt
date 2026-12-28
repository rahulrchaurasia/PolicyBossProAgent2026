package com.policyboss.policybosspro.feature.pospExam.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAction
import com.policyboss.policybosspro.feature.pospExam.model.PospExamQuestion
import com.policyboss.policybosspro.feature.pospExam.model.PospExamState
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelSmallSemiBold

private val CardShape = RoundedCornerShape(24.dp)
private const val OPTION_ANIMATION_MS = 180
private const val SLIDE_MS = 300

@Composable
internal fun PospExamQuestionScreen(state: PospExamState, onAction: (PospExamAction) -> Unit) {
    val section = state.section ?: return
    val question = state.question ?: return
    Column(modifier = Modifier.fillMaxSize().background(AppColors.PospExamPage)) {
        ProgressHeader(
            count = section.questions.size,
            current = state.questionIndex,
            reached = state.reachedIndex,
            onClick = { onAction(PospExamAction.OnQuestionNumberClick(it)) }
        )
        PreviousRow(
            counter = "${state.questionIndex + 1} of ${section.questions.size}",
            isPreviousShown = state.hasPreviousQuestion,
            isEnabled = !state.isLoading,
            onPreviousClick = { onAction(PospExamAction.OnQuestionNumberClick(state.questionIndex - 1)) }
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // The next card peeking out from below
            Surface(
                modifier = Modifier.fillMaxSize().padding(start = 36.dp, end = 36.dp, top = 12.dp, bottom = 24.dp),
                shape = CardShape,
                color = AppColors.PospExamCard,
                border = BorderStroke(1.dp, AppColors.BorderSecondary),
                content = {}
            )
            SlidingCard(QuestionPage(state.sectionIndex, state.questionIndex, section.name, question), state, onAction)
        }
        PospExamButton(
            text = if (state.isLoading) "Please wait" else "Submit answer",
            onClick = { onAction(PospExamAction.OnPrimaryClick) },
            enabled = !state.isLoading,
            modifier = Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        )
    }
}

/** What one card shows. The card sliding out keeps its own question. */
private data class QuestionPage(val section: Int, val index: Int, val sectionName: String, val question: PospExamQuestion)

/** The next question comes in from the right, an earlier one from the left. */
@Composable
private fun SlidingCard(page: QuestionPage, state: PospExamState, onAction: (PospExamAction) -> Unit) {
    AnimatedContent(
        targetState = page,
        modifier = Modifier.fillMaxSize(),
        contentKey = { it.section to it.index },
        transitionSpec = {
            val isNext = compareValuesBy(targetState, initialState, { it.section }, { it.index }) > 0
            val towards = if (isNext) SlideDirection.Start else SlideDirection.End
            slideIntoContainer(towards, tween(SLIDE_MS)) togetherWith slideOutOfContainer(towards, tween(SLIDE_MS))
        },
        label = "question"
    ) { shown ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 38.dp),
            shape = CardShape,
            color = AppColors.PospExamCard,
            border = BorderStroke(1.dp, AppColors.BorderSecondary),
            shadowElevation = 4.dp
        ) {
            QuestionCard(shown.sectionName, shown.question, isCurrent = shown.question.id == page.question.id, state, onAction)
        }
    }
}

/** Below the numbers. The row keeps its height without Previous, so the card doesn't jump after question 1. */
@Composable
private fun PreviousRow(counter: String, isPreviousShown: Boolean, isEnabled: Boolean, onPreviousClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPreviousShown) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = isEnabled, role = Role.Button, onClickLabel = "Open the question before", onClick = onPreviousClick)
                    .heightIn(min = 48.dp)
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(AppColors.Surface, CircleShape).border(1.dp, AppColors.BorderPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = AppColors.PospExamButton,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = "Previous", style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary, maxLines = 1)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(text = counter, style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary, maxLines = 1, softWrap = false)
    }
}

/** [isCurrent] is false while the card slides out: it can't be answered any more. */
@Composable
private fun QuestionCard(
    sectionName: String,
    question: PospExamQuestion,
    isCurrent: Boolean,
    state: PospExamState,
    onAction: (PospExamAction) -> Unit
) {
    val scroll = rememberScrollState()
    // With nothing to scroll, a finger that moves a little must still count as a tap
    Column(modifier = Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0).padding(24.dp)) {
        Text(text = sectionName, style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = question.text,
            style = MaterialTheme.typography.headlineMedium,
            color = AppColors.TextPrimary,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(28.dp))
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            question.options.forEach { option ->
                OptionRow(
                    text = option,
                    isSelected = option == state.answers[question.id],
                    onClick = { if (isCurrent) onAction(PospExamAction.OnOptionClick(option)) }
                )
            }
        }
        if (isCurrent && state.isAnswerMissing) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Choose an answer to continue.", style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.ErrorRed)
        }
        state.notice?.takeIf { isCurrent }?.let {
            Spacer(modifier = Modifier.height(16.dp))
            PospNoticeBanner(it)
        }
    }
}

/** The whole card is one tap target. */
@Composable
private fun OptionRow(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        targetValue = if (isSelected) AppColors.PospExamOptionSelected else AppColors.Surface,
        animationSpec = tween(OPTION_ANIMATION_MS),
        label = "optionBackground"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) AppColors.PospExamButton else AppColors.BorderPrimary,
        animationSpec = tween(OPTION_ANIMATION_MS),
        label = "optionBorder"
    )
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
        shape = RoundedCornerShape(12.dp),
        color = background,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppRadioButton(selected = isSelected, onClick = null, size = 22.dp)
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = text, style = MaterialTheme.typography.titleSmall, color = AppColors.TextPrimary)
        }
    }
}

/** 1—2—3…: white up to the furthest question reached; those can be opened again. */
@Composable
private fun ProgressHeader(count: Int, current: Int, reached: Int, onClick: (Int) -> Unit) {
    val list = rememberLazyListState()
    LaunchedEffect(current) { list.animateScrollToItem((current - 3).coerceAtLeast(0)) }
    val shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    LazyRow(
        state = list,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(AppColors.PospExamHeroTop, AppColors.PospExamHeroBottom)))
            .padding(top = statusBarTopPadding() + 12.dp, bottom = 12.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(count) { index ->
            val isReached = index <= reached
            if (index > 0) {
                Box(modifier = Modifier.width(8.dp).height(3.dp).background(AppColors.White.copy(alpha = if (isReached) 0.8f else 0.2f)))
            }
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(AppColors.White.copy(alpha = if (isReached) 1f else 0.2f))
                    .clickable(enabled = isReached && index != current) { onClick(index) }
                    .semantics { contentDescription = "Question ${index + 1} of $count" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmallSemiBold,
                    color = when {
                        index == current -> AppColors.PospExamButton
                        isReached -> AppColors.TextPrimary
                        else -> AppColors.White
                    }
                )
            }
        }
    }
}
