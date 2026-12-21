package com.policyboss.policybosspro.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Debug log of the POSP calls: which call, which fields, and the server's status and message.
 * Field values, files, and any PAN, number or email in the answer are never written.
 */
class PospCallLogger(private val log: (String) -> Unit) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val call = "${request.method} ${safeUrl(request.url)}"
        log("--> POSP $call${sentFields(request)}")
        val start = System.nanoTime()
        val response = try {
            chain.proceed(request)
        } catch (e: IOException) {
            log("<-- POSP FAILED $call (${e.javaClass.simpleName})")
            throw e
        }
        val millis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        log("<-- POSP ${response.code} $call (${millis}ms) ${answer(response)}")
        return response
    }

    private fun safeUrl(url: HttpUrl): String {
        val segments = url.pathSegments
        // After these names the path holds the mobile, email or code
        val secretFrom = segments.indexOfFirst { it in OTP_CALLS }
        val path = segments.mapIndexed { i, part -> if (secretFrom in 0 until i) HIDDEN else part }
        val query = url.queryParameterNames.joinToString("&") { "$it=$HIDDEN" }
        return "${url.scheme}://${url.host}:${url.port}/${path.joinToString("/")}" +
            if (query.isEmpty()) "" else "?$query"
    }

    private fun sentFields(request: Request): String {
        val fields = when (val body = request.body) {
            is FormBody -> (0 until body.size).map { body.name(it) + emptyMark(body.value(it).isEmpty()) }
            is MultipartBody -> body.parts.map { part ->
                val header = part.headers?.get("Content-Disposition").orEmpty()
                val name = FIELD_NAME.find(header)?.groupValues?.get(1).orEmpty()
                if ("filename=" in header) "$name=[file ${part.body.contentType()}, ${part.body.contentLength()} bytes]"
                else name + emptyMark(part.body.contentLength() == 0L)
            }
            else -> return ""
        }
        return " fields: ${fields.joinToString()}"
    }

    private fun emptyMark(isEmpty: Boolean) = if (isEmpty) "(empty)" else ""

    private fun answer(response: Response): String = try {
        describe(Json.parseToJsonElement(response.peekBody(MAX_ANSWER_BYTES).string()))
    } catch (_: Exception) {
        "answer is not readable JSON (${response.body.contentType()})"
    }

    private fun describe(body: JsonElement): String = when (body) {
        is JsonObject -> body.entries.joinToString(prefix = "{", postfix = "}") { (key, value) ->
            "$key=" + when {
                value is JsonPrimitive && key.lowercase() in SHOWN_KEYS -> mask(value.content)
                value is JsonObject -> "[object: ${value.keys.joinToString()}]"
                value is JsonArray -> "[list of ${value.size}]"
                else -> HIDDEN
            }
        }
        is JsonArray -> "[list of ${body.size}]"
        else -> HIDDEN
    }

    private fun mask(text: String): String = text
        .replace(EMAIL, HIDDEN)
        .replace(PAN, HIDDEN)
        .replace(LONG_NUMBER, HIDDEN)
        .take(MAX_MESSAGE_LENGTH)

    private companion object {
        const val HIDDEN = "***"
        const val MAX_ANSWER_BYTES = 256L * 1024
        const val MAX_MESSAGE_LENGTH = 300
        val OTP_CALLS = setOf("generateOTP", "resendOTP", "verifyOTP")
        val SHOWN_KEYS = setOf("status", "msg", "message", "error")
        val FIELD_NAME = Regex("""[; ]name="([^"]*)"""")
        val EMAIL = Regex("""\S+@\S+""")
        val PAN = Regex("""[A-Za-z]{5}\d{4}[A-Za-z]""")
        val LONG_NUMBER = Regex("""\d{4,}""")
    }
}
