package com.policyboss.policybosspro.feature.pospTraining

import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospTraining.data.PospReadTime
import com.policyboss.policybosspro.feature.pospTraining.data.PospTrainingRepositoryImpl
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPlace
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingStatus
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import java.time.LocalDate
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.net.URLDecoder

/** The real API interface over a fake server: nothing reaches the network. */
class PospTrainingRepositoryTest {

    private val sent = mutableListOf<String>()
    private val ok = """{"Status":"Success"}"""
    private val no = """{"Status":"Fail"}"""

    private fun repository(ssId: String = "101", answer: (String) -> String): PospTrainingRepositoryImpl {
        val client = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            val request = chain.request()
            val body = request.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }.orEmpty()
            val url = URLDecoder.decode(request.url.toString().removePrefix("https://api.policyboss.com:5443/"), "UTF-8")
            sent += listOf(request.method, url, URLDecoder.decode(body, "UTF-8")).filter { it.isNotEmpty() }.joinToString(" ")
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("m")
                .body(answer(url).toResponseBody("application/json".toMediaType())).build()
        }).build()
        val api = Retrofit.Builder().baseUrl("https://horizon.policyboss.com:5443/").client(client)
            .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
            .build().create(PospOnboardingApi::class.java)
        return PospTrainingRepositoryImpl(api) { PospUser(ssId, "9000000000") }
    }

    private fun page(module: Int, chapter: Int, page: Int, heading: String = "") =
        """{"Module_Id":$module,"Chapter_No":$chapter,"Page_No":$page,"Content_Heading":"$heading","Module_Content":"<p>$module-$chapter-$page</p>"}"""

    private fun course(url: String): String = when {
        "get_training_details" in url -> """{"Status":"Success","data":[{"Training_Id":12,"Training_Timing":"30:00:00"}]}"""
        "get_module_details" in url -> """{"Status":"Success","data":[{"Training_Module_Id":3,"Module_Name":"General Insurance"},{"Training_Module_Id":20,"Module_Name":"Life Insurance"}]}"""
        "get_module_content_details" in url -> """{"Status":"Success","data":[${
            listOf(page(3, 2, 1, "Chapter  2 : Indian  Market"), page(3, 1, 2), page(3, 1, 1, "Chapter 1 :  Intro"), page(20, 1, 1), page(20, 1, 3, "a"), page(20, 1, 3, "b")).joinToString()
        }]}"""
        else -> ok
    }

    @Test fun `the course is read once, in order, and keeps two pages with one number`() = runTest {
        val r = repository(answer = ::course)
        val course = (r.getCourse() as PospResult.Success).data
        r.getCourse()
        assertEquals(listOf(12, 108000, 54000), listOf(course.trainingId, course.totalSeconds, course.sectionSeconds))
        val (general, life) = course.sections
        assertEquals(listOf("Intro", "Indian Market"), general.chapters.map { it.title })
        assertEquals(listOf(1, 2), general.chapters[0].pages.map { it.number })
        assertEquals("Chapter 1", life.chapters[0].title)
        assertEquals(listOf("", "a", "b"), life.chapters[0].pages.map { it.heading })
        assertEquals(
            listOf(
                "GET onboarding/get_training_details?Training_Type=POSP",
                "GET onboarding/get_module_details?Training_Id=12",
                "GET onboarding/get_module_content_details?Module_Ids=3,20",
            ), sent
        )
    }

    @Test fun `no chapters is not a course`() = runTest {
        assertEquals(PospResult.Rejected(PospRejection.TRAINING_NOT_AVAILABLE), repository { no }.getCourse())
        assertEquals(
            PospResult.Rejected(PospRejection.TRAINING_NOT_AVAILABLE),
            repository { if ("content" in it) """{"Status":"Success","data":[]}""" else course(it) }.getCourse()
        )
    }

    private fun user(status: String, start: String, hours: String) =
        """{"Status":"Success","data":{"Training_Status":"$status","Training_Start_Date":"$start","Completed_Hours":"$hours","Last_Module_Id":3,"Last_Chapter":2,"Last_Page":7}}"""

    @Test fun `progress comes from the server`() = runTest {
        val timer = """{"Status":"Success","data":{"General_Insurance":"02:00:01","Life_Insurance":"00:30:00"}}"""
        val p = (repository { if ("timer" in it) timer else user("Started", "2026-12-18T16:02:50.000Z", "02:30:01") }.getProgress() as PospResult.Success).data
        assertEquals(PospTrainingStatus.STARTED, p.status); assertEquals(9001, p.completedSeconds)
        assertEquals(LocalDate.of(2026, 12, 18), p.startedOn)
        assertEquals(mapOf("General Insurance" to 7201, "Life Insurance" to 1800), p.sectionSeconds)
        assertEquals(PospTrainingPlace(3, 2, 7), p.last)
        assertEquals(listOf("GET onboarding/get_posp_user_status?Ss_Id=101", "GET onboarding/get_section_timer/?User_Id=101"), sent)

        val none = (repository { if ("timer" in it) no else user("Started", "2026-12-18", "00:00:00") }.getProgress() as PospResult.Success).data
        assertTrue("a missing section time is left out, not 0", none.sectionSeconds.isEmpty())
        assertNull((repository { if ("timer" in it) no else user("Started", "odd", "00:00:00") }.getProgress() as PospResult.Success).data.startedOn)
        assertEquals(PospTrainingStatus.NOT_STARTED, (repository { user("", "", "") }.getProgress() as PospResult.Success).data.status)
        assertTrue(repository { no }.getProgress() is PospResult.Failed)
    }

    @Test fun `time and place use the website's calls`() = runTest {
        val r = repository(answer = ::course)
        val course = (r.getCourse() as PospResult.Success).data
        val life = course.sections[1]
        sent.clear()
        r.startReading(course, life); r.endReading(course, life, 3661)
        assertEquals(PospResult.Success(PospReadTime.Running(3661)), r.saveReadTime(course, 3661))
        r.savePlace(life, PospTrainingPlace(20, 1, 3))
        val end = "&Training_Id=12&Section_Id=20&Section_Name=Life Insurance&Training_Timing=30:00:00&Session_Id="
        assertEquals(
            listOf(
                "POST onboarding/save_training_history Training_Slot=Start&Mobile_Number=9000000000&User_Id=101&timer=$end",
                "POST onboarding/save_training_history Training_Slot=End&Mobile_Number=9000000000&User_Id=101&timer=01:01:01$end",
                "POST onboarding/training-schedule Mobile_Number=9000000000&User_Id=101&remaining_hours=28:58:59&completed_hours=01:01:01&training_timing=30:00:00&Training_Id=12&Section_Id=3&Section_Name=General Insurance",
                "GET onboarding/update_content_status?mobileno=9000000000&User_Id=101&Module_Id=20&Content_Id=1&Module_Name=Life Insurance&Page_Id=3",
            ), sent
        )
        sent.clear(); r.saveReadTime(course, 200_000)
        assertTrue("never more than the training's own hours", "remaining_hours=00:00:00&completed_hours=30:00:00" in sent.single())
    }

    @Test fun `the saved total is never guessed`() = runTest {
        suspend fun read(answer: String) = repository { if ("schedule" in it) answer else course(it) }.let { r ->
            r.getReadTime((r.getCourse() as PospResult.Success).data)
        }
        assertEquals(PospResult.Success(PospReadTime.Running(5400)), read("""{"Status":"Success","Msg":{"Completed_Hours":"01:30:00"}}"""))
        assertEquals("POST onboarding/training-schedule User_Id=101&Training_Id=12&Section_Id=3&Section_Name=General Insurance", sent.last())
        assertEquals(PospResult.Success(PospReadTime.Running(0)), read("""{"Status":"Success","Msg":{}}"""))
        assertEquals(PospResult.Success(PospReadTime.Completed), read("""{"Status":"Fail","Msg":"Training_Completed"}"""))
        listOf("""{"Status":"Success","Msg":{"Completed_Hours":"soon"}}""", """{"Status":"Success","Msg":{"x":1}}""", ok, no)
            .forEach { assertTrue(it, read(it) is PospResult.Failed) }
    }

    @Test fun `nothing is sent without a login`() = runTest {
        assertEquals(PospResult.Rejected(PospRejection.NOT_SIGNED_IN), repository(ssId = "0") { ok }.getProgress())
        assertTrue(sent.isEmpty())
    }

    @Test fun `hours as text`() {
        assertEquals(108000, PospTrainingTime.parse("30:00:00")); assertEquals("30:00:00", PospTrainingTime.format(108000))
        listOf("", "1:2", "a:b:c", "-1:00:00").forEach { assertNull(it, PospTrainingTime.parse(it)) }
        assertEquals(listOf("0m", "45m", "2h", "2h 5m"), listOf(0, 2700, 7200, 7500).map(PospTrainingTime::label))
    }
}
