package com.policyboss.policybosspro.feature.pospPayment

import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospPayment.data.PospPaymentMapper
import com.policyboss.policybosspro.feature.pospPayment.data.PospPaymentRepositoryImpl
import com.policyboss.policybosspro.feature.pospPayment.model.PospPayment
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentPage
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus.DUE
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus.PAID
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus.PLAN_NEEDED
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus.UNKNOWN
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus.WAIVED
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** The website's payment rules, and the real API interface over a fake server. */
class PospPaymentRepositoryTest {

    private fun status(payment: String, type: String = "TPOS", source: String = "38", plan: String = ""): PospPaymentStatus =
        PospPaymentMapper.status(
            Json.parseToJsonElement("""{"Payment_Status":"$payment","POSP_Sources":"$type","Sources":"$source","Payment_Subscription_Mode":"$plan"}""")
        )

    @Test fun `only Success is paid`() {
        assertEquals(PAID, status("Success"))
        listOf("Pending", "Cancel", "Cancle", "Failed", "").forEach { assertEquals(it, DUE, status(it)) }
    }

    @Test fun `some users choose a plan first`() {
        listOf("40", "41", "44").forEach { assertEquals(it, PLAN_NEEDED, status("Pending", source = it)) }
        assertEquals(PLAN_NEEDED, status("Pending", type = "TESTUSER"))
        assertEquals(DUE, status("Pending", type = "TESTUSER", plan = "All-In-One"))
        assertEquals("paid wins", PAID, status("Success", type = "TESTUSER"))
    }

    @Test fun `waived users are never asked to pay`() {
        assertEquals(WAIVED, status("Pending", plan = "Pay-As-You-Sell"))
        assertEquals(WAIVED, status("Pending", type = "NPOS"))
        assertEquals(WAIVED, status("Pending", source = "31"))
    }

    @Test fun `no answer is not taken as due`() {
        assertEquals(UNKNOWN, PospPaymentMapper.status(null))
        assertEquals(UNKNOWN, PospPaymentMapper.status(Json.parseToJsonElement("""{"First_Name":"Asha"}""")))
    }

    private val sent = mutableListOf<String>()

    private fun repository(ssId: String = "101", code: Int = 200, answer: String): PospPaymentRepositoryImpl {
        val client = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            sent += "${chain.request().method} ${chain.request().url}"
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("m")
                .body(answer.toResponseBody("application/json".toMediaType())).build()
        }).build()
        val api = Retrofit.Builder().baseUrl("https://horizon.policyboss.com:5443/").client(client)
            .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
            .build().create(PospOnboardingApi::class.java)
        return PospPaymentRepositoryImpl(api) { PospUser(ssId, "9000000000") }
    }

    @Test fun `the payment is only read, with one call`() = runTest {
        val r = repository(answer = """{"Status":"Success","data":{"Payment_Status":"Success","PayId":"pay_1","First_Name":"Asha","Middle_Name":"","Last_Name":"Test"}}""")
        assertEquals(PospResult.Success(PospPayment(PAID, "Asha Test", "101", "pay_1")), r.getPayment())
        assertEquals(listOf("GET https://api.policyboss.com:5443/onboarding/get_posp_user_status?Ss_Id=101"), sent)
    }

    @Test fun `no record, a strange answer and a server error are not a payment`() = runTest {
        assertEquals(PospResult.Rejected(PospRejection.POSP_NOT_FOUND), repository(answer = """{"Status":"Fail","Msg":"User doesn't exist."}""").getPayment())
        assertTrue(repository(answer = """{"Status":"Success","data":{}}""").getPayment() is PospResult.Failed)
        assertTrue(repository(answer = """{"a":1}""").getPayment() is PospResult.Failed)
        assertTrue(repository(code = 502, answer = "").getPayment() is PospResult.Failed)
    }

    @Test fun `nothing is sent without a login`() = runTest {
        assertEquals(PospResult.Rejected(PospRejection.NOT_SIGNED_IN), repository(ssId = "0", answer = "{}").getPayment())
        assertTrue(sent.isEmpty())
    }

    @Test fun `the page is the website's own`() =
        assertEquals("https://www.policyboss.com/razorpay/?ss_id=101&source=POSP_ONBOARD", PospPaymentPage.url("101"))
}
