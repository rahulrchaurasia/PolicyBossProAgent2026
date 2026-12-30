package com.policyboss.policybosspro.feature.pospTraining.data

import com.policyboss.policybosspro.core.repository.posp.at
import com.policyboss.policybosspro.core.repository.posp.list
import com.policyboss.policybosspro.core.repository.posp.text
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingChapter
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPage
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPlace
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingProgress
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingSection
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingStatus
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.time.LocalDate

/** Reads the training API with the field names of the website's training pages. */
internal object PospTrainingMapper {

    data class Details(val trainingId: Int, val totalSeconds: Int)

    fun details(body: JsonElement): Details? {
        val item = body.list("data").firstOrNull()
        val id = item.text("Training_Id").toIntOrNull() ?: return null
        val total = PospTrainingTime.parse(item.text("Training_Timing"))?.takeIf { it > 0 } ?: return null
        return Details(id, total)
    }

    /** Sections without their chapters. */
    fun sections(body: JsonElement): List<PospTrainingSection> = body.list("data").mapNotNull { item ->
        val id = item.text("Training_Module_Id").toIntOrNull() ?: return@mapNotNull null
        PospTrainingSection(id, item.text("Module_Name"), emptyList())
    }

    /** One row is one page. Two rows with the same number are both kept, in the server's order. */
    fun withChapters(section: PospTrainingSection, body: JsonElement): PospTrainingSection {
        val rows = body.list("data").filter { it.text("Module_Id").toIntOrNull() == section.id }
        val chapters = rows.groupBy { it.text("Chapter_No").toIntOrNull() }.mapNotNull { (number, items) ->
            if (number == null) return@mapNotNull null
            val pages = items.mapNotNull { item ->
                val page = item.text("Page_No").toIntOrNull() ?: return@mapNotNull null
                PospTrainingPage(page, item.text("Content_Heading").tidy(), item.text("Module_Content"))
            }.sortedBy { it.number }
            PospTrainingChapter(number, chapterTitle(number, pages.firstOrNull()?.heading.orEmpty()), pages)
        }
        return section.copy(chapters = chapters.filter { it.pages.isNotEmpty() }.sortedBy { it.number })
    }

    /** "Chapter  3 : Principles" -> "Principles": the number is shown on its own. */
    private fun chapterTitle(number: Int, heading: String): String =
        heading.replace(Regex("^chapter\\s*\\d+\\s*[:.-]\\s*", RegexOption.IGNORE_CASE), "").ifBlank { "Chapter $number" }

    /** [userStatus] is get_posp_user_status; [sectionTimer] is null when the server has no section times. */
    fun progress(userStatus: JsonElement, sectionTimer: JsonElement?): PospTrainingProgress {
        val user = userStatus.at("data")
        val sections = (sectionTimer.at("data") as? JsonObject).orEmpty().keys.mapNotNull { key ->
            PospTrainingTime.parse(sectionTimer.at("data").text(key))?.let { key.replace('_', ' ') to it }
        }.toMap()
        val place = listOf("Last_Module_Id", "Last_Chapter", "Last_Page").map { user.text(it).toIntOrNull() }
        return PospTrainingProgress(
            status = when {
                user.text("Training_Status") == "Completed" -> PospTrainingStatus.COMPLETED
                user.text("Training_Status") == "Started" || user.text("Training_Start_Date").isNotEmpty() -> PospTrainingStatus.STARTED
                else -> PospTrainingStatus.NOT_STARTED
            },
            completedSeconds = PospTrainingTime.parse(user.text("Completed_Hours")) ?: 0,
            sectionSeconds = sections,
            last = if (place.any { it == null || it <= 0 }) null else PospTrainingPlace(place[0]!!, place[1]!!, place[2]!!),
            isExamPassed = user.text("Exam_Status") == "Completed",
            // Indian time, although the server marks it "Z": so the date is taken as written
            startedOn = runCatching { LocalDate.parse(user.text("Training_Start_Date").take(10)) }.getOrNull(),
        )
    }

    fun isTrainingCompleted(body: JsonElement): Boolean = body.text("Msg") == "Training_Completed"

    /** The total in a training-schedule answer. An empty `Msg` is a user with no time yet; null = unreadable. */
    fun completedSeconds(body: JsonElement): Int? {
        val saved = body.at("Msg") as? JsonObject ?: return null
        return if (saved.isEmpty()) 0 else PospTrainingTime.parse(saved.text("Completed_Hours"))
    }

    private fun String.tidy() = replace(Regex("\\s+"), " ").trim()
}
