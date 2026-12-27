package com.policyboss.policybosspro.feature.pospExam

import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospExam.data.PospExamRepositoryImpl
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAnswer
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.net.URLDecoder
import kotlin.random.Random

/** The real API interface over a fake server: nothing reaches the network. */
class PospExamRepositoryTest {

    private val sent = mutableListOf<String>()

    private fun repository(ssId: String = "101", answer: (String) -> String): PospExamRepositoryImpl {
        val client = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            val request = chain.request()
            val body = request.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }.orEmpty()
            val url = request.url.toString().removePrefix("https://api.policyboss.com:5443/")
            sent += listOf(request.method, url, URLDecoder.decode(body, "UTF-8")).filter { it.isNotEmpty() }.joinToString(" ")
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("m")
                .body(answer(url).toResponseBody("application/json".toMediaType())).build()
        }).build()
        val api = Retrofit.Builder().baseUrl("https://horizon.policyboss.com:5443/").client(client)
            .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
            .build().create(PospOnboardingApi::class.java)
        return PospExamRepositoryImpl(api, Random(1)) { PospUser(ssId, "9000000000") }
    }

    private val ok = """{"Status":"Success","Msg":"Success"}"""
    private val no = """{"Status":"Fail"}"""
    private fun question(id: Int, movable: Int) =
        """{"Question_Id":$id,"Question_Name":"Q$id","OptionA":"a","OptionB":"b","OptionC":"c","OptionD":"All of these","Shuffle_All":$movable,"Correct_Answer":"SECRET"}"""

    @Test fun `the paper is read section by section, options move only where allowed`() = runTest {
        val r = repository { url ->
            when {
                "get_training_details" in url -> """{"Status":"Success","data":[{"Training_Id":12}]}"""
                "get_training_section" in url -> """{"Status":"Success","data":[{"Section_Id":3,"Section_Name":"General Insurance"},{"Section_Id":20,"Section_Name":"Life Insurance"}]}"""
                else -> """{"Status":"Success","data":[${(1..15).joinToString { question(it, 3) }}]}"""
            }
        }
        val paper = (r.getPaper() as PospResult.Success).data
        assertEquals(12, paper.trainingId)
        assertEquals(listOf("General Insurance", "Life Insurance"), paper.sections.map { it.name })
        assertEquals(listOf(15, 15), paper.sections.map { it.questions.size })
        assertEquals((1..15).toSet(), paper.sections[0].questions.map { it.id }.toSet())
        paper.sections.flatMap { it.questions }.forEach {
            assertEquals(setOf("a", "b", "c"), it.options.take(3).toSet())
            assertEquals("All of these", it.options.last())
        }
        assertFalse("the correct answer never leaves the mapper", "SECRET" in paper.toString())
        assertEquals(
            listOf(
                "GET onboarding/get_training_details?Training_Type=POSP",
                "GET onboarding/get_training_section/12",
                "POST onboarding/fetch_questions Section_Id=3&Training_Id=12",
                "POST onboarding/fetch_questions Section_Id=20&Training_Id=12",
            ), sent
        )
    }

    @Test fun `no sections or questions is not an exam`() = runTest {
        assertEquals(PospResult.Rejected(PospRejection.EXAM_NOT_AVAILABLE), repository { no }.getPaper())
    }

    @Test fun `answers, status, otp and result use the website's calls`() = runTest {
        val r = repository { if ("save_result" in it) """{"Status":"Success","MarksObtained":"18","PassingMarks":18}""" else ok }
        r.saveAnswers(listOf(PospExamAnswer(3, 7, "a \"b\""), PospExamAnswer(20, 8, "")))
        r.markInProgress(); r.markAnswered(); r.markPassed()
        r.sendOtp("a@b.com"); r.verifyOtp("1234", "a@b.com")
        assertEquals(PospResult.Success(true), r.getResult(12))
        val status = "POST onboarding/training-schedule Mobile_Number=9000000000&User_Id=101&"
        assertEquals(
            listOf(
                """POST onboarding/save_user_response data=[{"User_Id":101,"Section_Id":3,"Question_Id":7,"Selected_Ans":"a \"b\""},{"User_Id":101,"Section_Id":20,"Question_Id":8,"Selected_Ans":""}]""",
                "${status}Exam_Status=Inprogress&Onboarding_Status=Exam_Started",
                "${status}Exam_Status=Started&Onboarding_Status=Exam_Started",
                "${status}Exam_Status=Completed&Onboarding_Status=Exam_Completed",
                "GET generateOTP_New/9000000000/POSP-TRAINING/0/101/a@b.com",
                "GET verifyOTP_New/1234/9000000000/0/a@b.com/POSP-TRAINING",
                "GET onboarding/save_result/12/101",
            ), sent
        )
        sent.clear(); r.markStarted()
        assertTrue(sent.single().startsWith("${status}Exam_Status=Started&Onboarding_Status=Exam_Started&Exam_Start_Date=20"))
    }

    @Test fun `a result without marks is an error, never a guess`() = runTest {
        assertTrue(repository { ok }.getResult(12) is PospResult.Failed)
        assertTrue(repository { no }.getResult(12) is PospResult.Failed)
        assertEquals(PospResult.Success(false), repository { """{"Status":"Success","MarksObtained":17,"PassingMarks":18}""" }.getResult(12))
    }

    @Test fun `past result`() = runTest {
        assertEquals(PospResult.Success(null), repository { """{"Status":"Fail","Msg":"Result doesn't exist","data":{}}""" }.getPastResult())
        assertEquals(PospResult.Success(true), repository { """{"Status":"Success","data":{"Result":"PASS"}}""" }.getPastResult())
        assertEquals(PospResult.Success(false), repository { """{"Status":"Success","data":{"Result":"FAIL"}}""" }.getPastResult())
    }

    @Test fun `certificate tries the second address only after a no`() = runTest {
        val pdf = """{"Status":"Success","pdf_url":"https://x.example/c.pdf"}"""
        assertEquals(PospResult.Success("https://x.example/c.pdf"), repository { if ("_New" in it) pdf else no }.getCertificateUrl())
        assertEquals(listOf("GET onboarding/generateCertificate/101", "GET onboarding/generateCertificate_New/101"), sent)
        assertEquals(PospResult.Rejected(PospRejection.CERTIFICATE_NOT_READY), repository { ok }.getCertificateUrl())
    }

    @Test fun `nothing is sent without a login`() = runTest {
        assertEquals(PospResult.Rejected(PospRejection.NOT_SIGNED_IN), repository(ssId = "0") { ok }.markStarted())
        assertTrue(sent.isEmpty())
    }
}
