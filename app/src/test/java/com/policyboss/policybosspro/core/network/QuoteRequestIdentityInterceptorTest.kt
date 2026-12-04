package com.policyboss.policybosspro.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuoteRequestIdentityInterceptorTest {

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val expectedDeviceId =
        if (NetworkConstants.USE_HARDCODED_DEVICE_ID) NetworkConstants.HARDCODED_DEVICE_ID else "real-device-123"

    /** Runs [request] through the interceptor and returns what would go on the wire (no network). */
    private fun send(request: Request, deviceIdCalls: IntArray = IntArray(1)): Request {
        var captured: Request? = null
        val client = OkHttpClient.Builder()
            .addInterceptor(QuoteRequestIdentityInterceptor(resolveDeviceId = {
                deviceIdCalls[0]++
                "real-device-123"
            }))
            .addInterceptor(Interceptor { chain ->
                captured = chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody(jsonType))
                    .build()
            })
            .build()
        client.newCall(request).execute().close()
        return captured!!
    }

    private fun Request.jsonBody(): JsonObject =
        Json.parseToJsonElement(Buffer().also { body!!.writeTo(it) }.readUtf8()).jsonObject

    private fun post(path: String, body: String) = Request.Builder()
        .url(NetworkConstants.QUOTE_API_BASE_URL + path)
        .post(body.toRequestBody(jsonType))
        .build()

    @Test
    fun `every quote POST except premium_initiate gets source and device_id in its JSON body`() {
        listOf(
            "quote/vehicle_info_user",
            "quote/premium_summary",
            "quote/premium_list_db",
            "quote/save_user_data"
        ).forEach { path ->
            val sent = send(post(path, """{"search_reference_number":"SRN1","secret_key":"k"}"""))
            val body = sent.jsonBody()
            assertEquals(path, NetworkConstants.QUOTE_SOURCE, body["source"]?.jsonPrimitive?.content)
            assertEquals(path, expectedDeviceId, body["device_id"]?.jsonPrimitive?.content)
            // Original fields are kept
            assertEquals(path, "SRN1", body["search_reference_number"]?.jsonPrimitive?.content)
            assertEquals(path, "k", body["secret_key"]?.jsonPrimitive?.content)
        }

        val initiateSent = send(post("quote/premium_initiate", """{"ss_id":150253,"fba_id":0}"""))
        val initiateBody = initiateSent.jsonBody()
        assertNull(initiateBody["source"])
        assertNull(initiateBody["device_id"])
    }

    @Test
    fun `quote GET gets source and device_id as query parameters`() {
        val sent = send(
            Request.Builder().url(NetworkConstants.QUOTE_API_BASE_URL + "quote/model_list?product_id=1").build()
        )
        assertEquals("1", sent.url.queryParameter("product_id"))
        assertEquals(NetworkConstants.QUOTE_SOURCE, sent.url.queryParameter("source"))
        assertEquals(expectedDeviceId, sent.url.queryParameter("device_id"))
    }

    @Test
    fun `values a request already sets are not overwritten`() {
        val body = send(post("quote/vehicle_info_user", """{"source":"OTHER","device_id":"mine"}""")).jsonBody()
        assertEquals("OTHER", body["source"]?.jsonPrimitive?.content)
        assertEquals("mine", body["device_id"]?.jsonPrimitive?.content)
    }

    @Test
    fun `other hosts are left untouched`() {
        val sent = send(
            Request.Builder()
                .url(NetworkConstants.BASE_URL + "login?x=1")
                .post("""{"a":1}""".toRequestBody(jsonType))
                .build()
        )
        assertNull(sent.url.queryParameter("source"))
        assertEquals(setOf("a"), sent.jsonBody().keys)
    }

    @Test
    fun `device id is looked up once and reused`() {
        val calls = IntArray(1)
        val client = QuoteRequestIdentityInterceptor(resolveDeviceId = { calls[0]++; "real-device-123" })
        repeat(3) {
            OkHttpClient.Builder()
                .addInterceptor(client)
                .addInterceptor(Interceptor { chain ->
                    Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                        .code(200).message("OK").body("{}".toResponseBody(jsonType)).build()
                })
                .build()
                .newCall(post("quote/premium_list_db", "{}"))
                .execute()
                .close()
        }
        assertEquals(if (NetworkConstants.USE_HARDCODED_DEVICE_ID) 0 else 1, calls[0])
    }
}
