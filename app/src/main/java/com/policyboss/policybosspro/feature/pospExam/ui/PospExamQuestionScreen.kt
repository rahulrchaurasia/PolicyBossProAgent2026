package com.policyboss.policybosspro.feature.pospExam.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAction
import com.policyboss.policybosspro.feature.pospExam.model.PospExamQuestion
import com.policyboss.policybosspro.feature.pospExam.model.PospExamState
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelSmallSemiBold

private val CardShape = RoundedCornerShape(24.dp)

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
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 24.dp)) {
            // The next card peeking out from below
            Surface(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                shape = CardShape,
                color = AppColors.PospExamCard,
                border = BorderStroke(1.dp, AppColors.BorderSecondary),
                content = {}
            )
            Surface(
                modifier = Modifier.fillMaxSize().padding(bottom = 14.dp),
                shape = CardShape,
                color = AppColors.PospExamCard,
                border = BorderStroke(1.dp, AppColors.BorderSecondary),
                shadowElevation = 4.dp
            ) {
                QuestionCard(
                    counter = "${section.name} · ${state.questionIndex + 1}/${section.questions.size}",
                    question = question,
                    state = state,
                    onAction = onAction
                )
            }
        }
        PospExamButton(
            text = if (state.isLoading) "Please wait" else "Submit answer",
            onClick = { onAction(PospExamAction.OnPrimaryClick) },
            enabled = !state.isLoading,
            modifier = Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun QuestionCard(counter: String, question: PospExamQuestion, state: PospExamState, onAction: (PospExamAction) -> Unit) {
    val scroll = rememberScrollState()
    LaunchedEffect(question.id) { scroll.scrollTo(0) }
    Column(modifier = Modifier.verticalScroll(scroll).padding(24.dp)) {
        Text(text = counter, style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary)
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
                OptionRow(option, isSelected = option == state.selectedOption, onClick = { onAction(PospExamAction.OnOptionClick(option)) })
            }
        }
        if (state.isAnswerMissing) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Choose an answer to continue.", style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.ErrorRed)
        }
        state.notice?.let {
            Spacer(modifier = Modifier.height(16.dp))
            PospNoticeBanner(it)
        }
    }
}

@Composable
private fun OptionRow(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) AppColors.PospExamOptionSelected else AppColors.Surface,
        border = BorderStroke(1.dp, if (isSelected) AppColors.PospExamButton else AppColors.BorderPrimary)
    ) {
        Row(
            modifier = Modifier
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = AppColors.PospExamButton, unselectedColor = AppColors.Gray)
            )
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
