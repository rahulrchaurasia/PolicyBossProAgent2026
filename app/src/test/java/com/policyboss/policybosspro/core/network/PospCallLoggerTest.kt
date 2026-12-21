package com.policyboss.policybosspro.core.network

import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PospCallLoggerTest {

    private val host = "https://api.policyboss.com:5443"

    private fun logOf(request: Request, answer: String): String {
        val lines = mutableListOf<String>()
        val server = Interceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(answer.toResponseBody("application/json".toMediaType())).build()
        }
        val client = OkHttpClient.Builder().addInterceptor(PospCallLogger { lines += it }).addInterceptor(server).build()
        // The app must still be able to read the answer
        client.newCall(request).execute().use { assertEquals(answer, it.body.string()) }
        return lines.joinToString("\n")
    }

    @Test
    fun `shows the server's reason and the field names but no values`() {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("Mobile_Number", "9876543210")
            .addFormDataPart("Email_Id", "")
            .addFormDataPart("Profile_Photo", "me.jpg", ByteArray(7).toRequestBody("image/jpeg".toMediaType()))
            .build()
        val log = logOf(
            Request.Builder().url("$host/onboarding/upload_onboarding_documents").post(body).build(),
            """{"Status":"Fail","Msg":"No user ABCDE1234F 9876543210 a@b.com","Name":"Asha"}""",
        )

        assertTrue(log, "$host/onboarding/upload_onboarding_documents" in log)
        assertTrue(log, "Status=Fail, Msg=No user *** *** ***, Name=***" in log)
        assertTrue(log, "Mobile_Number, Email_Id(empty), Profile_Photo=[file image/jpeg, 7 bytes]" in log)
        listOf("9876543210", "ABCDE1234F", "a@b.com", "Asha", "me.jpg").forEach { assertFalse(it, it in log) }
    }

    @Test
    fun `hides what is in the address and in form values`() {
        val log = logOf(Request.Builder().url("$host/onboarding/verifyOTP/9876543210/4321").build(), """{"Status":"Success"}""") +
            logOf(Request.Builder().url("$host/onboarding/check_pan_status?pan=ABCDE1234F&ss_id=777").build(), "[]") +
            logOf(
                Request.Builder().url("$host/onboarding/bank_details_verification")
                    .post(FormBody.Builder().add("Account_Number", "5550001112").build()).build(),
                "<html>oops 5550001112</html>",
            )

        assertTrue(log, "/onboarding/verifyOTP/***/***" in log)
        assertTrue(log, "check_pan_status?pan=***&ss_id=***" in log)
        assertTrue(log, "Account_Number" in log)
        listOf("9876543210", "4321", "ABCDE1234F", "777", "5550001112").forEach { assertFalse(it, it in log) }
    }
}
