package com.policyboss.policybosspro.feature.pospTraining.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** The course as the server sends it: two sections, their chapters, and every page. */
@Immutable
data class PospTrainingCourse(
    val trainingId: Int,
    /** The time to spend in total (30 hours). */
    val totalSeconds: Int,
    val sections: List<PospTrainingSection>,
) {
    /** The time is shared equally: 15 hours each. */
    val sectionSeconds: Int get() = if (sections.isEmpty()) 0 else totalSeconds / sections.size
}

@Immutable
data class PospTrainingSection(val id: Int, val name: String, val chapters: List<PospTrainingChapter>)

@Immutable
data class PospTrainingChapter(val number: Int, val title: String, val pages: List<PospTrainingPage>)

/** [html] is the server's own text; PospTrainingHtml turns it into blocks. */
@Immutable
data class PospTrainingPage(val number: Int, val heading: String, val html: String)

enum class PospTrainingStatus { NOT_STARTED, STARTED, COMPLETED }

/** Only the server decides when the training is [PospTrainingStatus.COMPLETED]. */
@Immutable
data class PospTrainingProgress(
    val status: PospTrainingStatus,
    val completedSeconds: Int,
    /** Section name to its time. A section the server doesn't report is left out, not shown as 0. */
    val sectionSeconds: Map<String, Int>,
    /** Where the user stopped reading. */
    val last: PospTrainingPlace?,
    val isExamPassed: Boolean = false,
    /** Null when the server hasn't told it. */
    val startedOn: LocalDate? = null,
)

/** Numbers as the server knows them, not list positions. */
@Immutable
data class PospTrainingPlace(val sectionId: Int, val chapter: Int, val page: Int)

/** Hours the server keeps as text, "hh:mm:ss". */
object PospTrainingTime {
    /** Null when it isn't a time. */
    fun parse(text: String): Int? {
        val parts = text.split(':').map { it.trim().toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null }
        return if (parts.size == 3) parts[0] * 3600 + parts[1] * 60 + parts[2] else null
    }

    fun format(seconds: Int): String =
        listOf(seconds / 3600, seconds / 60 % 60, seconds % 60).joinToString(":") { it.toString().padStart(2, '0') }

    /** "12h 5m", for reading. */
    fun label(seconds: Int): String {
        val hours = seconds / 3600
        val minutes = seconds / 60 % 60
        return if (hours == 0) "${minutes}m" else if (minutes == 0) "${hours}h" else "${hours}h ${minutes}m"
    }
}
