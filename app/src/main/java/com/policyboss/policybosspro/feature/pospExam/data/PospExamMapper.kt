package com.policyboss.policybosspro.feature.pospExam.data

import com.policyboss.policybosspro.feature.pospExam.model.PospExamAnswer
import com.policyboss.policybosspro.feature.pospExam.model.PospExamQuestion
import com.policyboss.policybosspro.feature.pospExam.model.PospExamSection
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlin.random.Random

/** Reads the exam API with the field names of the website's own script (posp_document_testing.js). */
internal object PospExamMapper {

    fun trainingId(body: JsonElement): Int? = body.list("data").firstOrNull()?.text("Training_Id")?.toIntOrNull()

    /** Sections without their questions. */
    fun sections(body: JsonElement): List<PospExamSection> = body.list("data").mapNotNull { item ->
        val id = item.text("Section_Id").toIntOrNull() ?: return@mapNotNull null
        PospExamSection(id, item.text("Section_Name"), emptyList())
    }

    /** Questions in a random order, as on the website. One without text or options is left out. */
    fun questions(body: JsonElement, sectionId: Int, random: Random): List<PospExamQuestion> =
        body.list("data").mapNotNull { item ->
            val id = item.text("Question_Id").toIntOrNull() ?: return@mapNotNull null
            val text = item.text("Question_Name")
            // Shuffle_All = how many options, from the first, may move ("All of these" stays last)
            val movable = item.text("Shuffle_All").toIntOrNull()?.takeIf { it == 3 || it == 4 } ?: 2
            val all = OPTIONS.map { item.text(it) }
            val options = (all.take(movable).shuffled(random) + all.drop(movable)).filter { it.isNotBlank() }
            if (text.isBlank() || options.size < 2) null else PospExamQuestion(id, sectionId, text, options)
        }.shuffled(random)

    /** The body of save_user_response: a JSON list inside one form field. */
    fun answersJson(ssId: String, answers: List<PospExamAnswer>): String = buildJsonArray {
        // A number, as on the website
        val userId = ssId.toLongOrNull()?.let(::JsonPrimitive) ?: JsonPrimitive(ssId)
        answers.forEach { answer ->
            addJsonObject {
                put("User_Id", userId)
                put("Section_Id", answer.sectionId)
                put("Question_Id", answer.questionId)
                put("Selected_Ans", answer.selected)
            }
        }
    }.toString()

    /** From save_result. Null when the marks are missing: never guess a result. */
    fun isPassed(body: JsonElement): Boolean? {
        val marks = body.text("MarksObtained").toDoubleOrNull() ?: return null
        val passing = body.text("PassingMarks").toDoubleOrNull() ?: return null
        return marks >= passing
    }

    /** From get_result: "PASS", or anything else for a fail. */
    fun wasPassed(body: JsonElement): Boolean = ((body as? JsonObject)?.get("data")).text("Result") == "PASS"

    fun certificateUrl(body: JsonElement): String? = body.text("pdf_url").takeIf { it.startsWith("https://") || it.startsWith("http://") }

    private val OPTIONS = listOf("OptionA", "OptionB", "OptionC", "OptionD")

    private fun JsonElement.list(key: String): List<JsonElement> = ((this as? JsonObject)?.get(key) as? JsonArray).orEmpty()

    private fun JsonElement?.text(key: String): String =
        ((this as? JsonObject)?.get(key) as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
}
