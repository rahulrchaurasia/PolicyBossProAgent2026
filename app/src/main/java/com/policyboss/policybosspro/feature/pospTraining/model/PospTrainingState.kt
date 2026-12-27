package com.policyboss.policybosspro.feature.pospTraining.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice

enum class PospTrainingPhase { LOADING, FAILED, DASHBOARD, READER }

/** List positions of the page on screen. */
@Immutable
data class PospTrainingPosition(val section: Int = 0, val chapter: Int = 0, val page: Int = 0)

@Immutable
data class PospTrainingState(
    val phase: PospTrainingPhase = PospTrainingPhase.LOADING,
    val course: PospTrainingCourse? = null,
    val progress: PospTrainingProgress? = null,
    /** The section whose chapters are listed on the dashboard. */
    val openSectionId: Int? = null,
    val isLoading: Boolean = false,
    val notice: PospNotice? = null,
    val position: PospTrainingPosition = PospTrainingPosition(),
    /** The clock in the reader; it has the time saved before in it. */
    val readerSeconds: Int = 0,
    val isClockRunning: Boolean = false,
    /** Leaving now would lose the last minutes. */
    val isLeaveDialogShown: Boolean = false,
) {
    val status: PospTrainingStatus get() = progress?.status ?: PospTrainingStatus.NOT_STARTED

    /** After the training, the chapters stay open for revision and no time is counted. */
    val isRevision: Boolean get() = status == PospTrainingStatus.COMPLETED

    val section: PospTrainingSection? get() = course?.sections?.getOrNull(position.section)
    val chapter: PospTrainingChapter? get() = section?.chapters?.getOrNull(position.chapter)
    val page: PospTrainingPage? get() = chapter?.pages?.getOrNull(position.page)

    val hasPrevious: Boolean get() = position.page > 0 || position.chapter > 0
    val hasNext: Boolean get() = isInChapter(position.page + 1) || position.chapter < (section?.chapters?.lastIndex ?: 0)

    /** The next or previous button leaves this chapter. */
    val isLastPage: Boolean get() = !isInChapter(position.page + 1)
    val isFirstPage: Boolean get() = position.page == 0

    private fun isInChapter(page: Int) = page <= (chapter?.pages?.lastIndex ?: 0)

    /** Null when the server hasn't reported this section. */
    fun secondsOf(section: PospTrainingSection): Int? = when {
        isRevision -> course?.sectionSeconds
        // The server leaves section times out until there is some time
        progress?.completedSeconds == 0 -> 0
        else -> progress?.sectionSeconds?.get(section.name)
    }

    fun isFinished(section: PospTrainingSection): Boolean =
        secondsOf(section)?.let { it >= (course?.sectionSeconds ?: Int.MAX_VALUE) } == true

    /** As on the website, a finished section closes while the other one still needs time. */
    fun canRead(section: PospTrainingSection): Boolean = when (status) {
        PospTrainingStatus.NOT_STARTED -> false
        PospTrainingStatus.COMPLETED -> true
        PospTrainingStatus.STARTED -> !isFinished(section) || course?.sections.orEmpty().all { isFinished(it) }
    }

    /** Where "Start" or "Resume" opens: the last page, or the start of a section that still needs time. */
    fun resumePosition(): PospTrainingPosition? {
        val sections = course?.sections.orEmpty()
        val last = progress?.last
        val lastSection = sections.indexOfFirst { it.id == last?.sectionId }
        if (last != null && lastSection >= 0 && canRead(sections[lastSection])) {
            val chapter = sections[lastSection].chapters.indexOfFirst { it.number == last.chapter }
            if (chapter < 0) return PospTrainingPosition(lastSection)
            val page = sections[lastSection].chapters[chapter].pages.indexOfFirst { it.number == last.page }
            return PospTrainingPosition(lastSection, chapter, page.coerceAtLeast(0))
        }
        return sections.indexOfFirst { canRead(it) }.takeIf { it >= 0 }?.let { PospTrainingPosition(it) }
    }
}

sealed interface PospTrainingAction {
    data object OnBackClick : PospTrainingAction
    data object OnPrimaryClick : PospTrainingAction
    data class OnSectionClick(val sectionId: Int) : PospTrainingAction
    data class OnChapterClick(val sectionId: Int, val chapterNumber: Int) : PospTrainingAction
    data object OnNextClick : PospTrainingAction
    data object OnPreviousClick : PospTrainingAction

    /** Save the time again after a failure. */
    data object OnRetryTimeClick : PospTrainingAction
    data object OnLeaveConfirm : PospTrainingAction
    data object OnLeaveDismiss : PospTrainingAction

    /** The screen is in front of the user, or no longer is: time counts only in between. */
    data object OnScreenShown : PospTrainingAction
    data object OnScreenHidden : PospTrainingAction
}

sealed interface PospTrainingEvent {
    data object Close : PospTrainingEvent

    /** In place of the training. */
    data object OpenExam : PospTrainingEvent
    data class ShowMessage(val text: String) : PospTrainingEvent
}
