package com.policyboss.policybosspro.core.network

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer

/**
 * Adds the common client identity to every call to the quote / vehicle API host
 * ([NetworkConstants.QUOTE_API_BASE_URL]): vehicle_info_user, premium_initiate, premium_summary,
 * premium_list_db, save_user_data, model / variant / insurer lists, and any API added later.
 *
 * - JSON object body (POST): `source` and `device_id` are added to the body.
 * - Anything else (GET, no body): they are added as query parameters.
 * - A value a request already sets is never overwritten.
 * - Other hosts (login, horizon, …) are left untouched, and so are the POSP onboarding calls on this
 *   host ([isPospOnboardingCall]): the website sends them without these fields.
 *
 * The device id is resolved once (it is cached by DeviceIdProvider anyway) and reused.
 */
class QuoteRequestIdentityInterceptor(
    private val resolveDeviceId: suspend () -> String,
    private val source: String = NetworkConstants.QUOTE_SOURCE,
    private val host: String = NetworkConstants.QUOTE_API_BASE_URL.toHttpUrl().host,
    private val json: Json = Json
) : Interceptor {

    @Volatile
    private var cachedDeviceId: String? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.host != host ||
            request.url.isPospOnboardingCall() ||
            request.url.encodedPath.contains("premium_initiate", ignoreCase = true)
        ) {
            return chain.proceed(request)
        }
        return chain.proceed(withIdentity(request, deviceId()))
    }

    /** Runs on OkHttp's background thread, so blocking once for the cached id is fine. */
    private fun deviceId(): String {
        cachedDeviceId?.let { return it }
        val id = if (NetworkConstants.USE_HARDCODED_DEVICE_ID) {
            NetworkConstants.HARDCODED_DEVICE_ID
        } else {
            runCatching { runBlocking { resolveDeviceId() } }.getOrDefault("")
        }
        // An empty id is not cached, so the next call tries again
        if (id.isNotBlank()) cachedDeviceId = id
        return id
    }

    private fun withIdentity(request: Request, deviceId: String): Request {
        val fields = linkedMapOf(KEY_SOURCE to source, KEY_DEVICE_ID to deviceId)
        val body = request.body
        val contentType = body?.contentType()

        if (body != null && contentType?.subtype?.contains("json", ignoreCase = true) == true) {
            val text = Buffer().also { body.writeTo(it) }.readUtf8()
            val obj = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            if (obj != null) {
                val missing = fields.filterKeys { it !in obj }
                if (missing.isEmpty()) return request
                val merged = JsonObject(obj + missing.mapValues { JsonPrimitive(it.value) })
                return request.newBuilder()
                    .method(request.method, merged.toString().toRequestBody(contentType))
                    .build()
            }
        }

        val url = request.url.newBuilder().apply {
            fields.forEach { (key, value) ->
                if (request.url.queryParameter(key) == null) addQueryParameter(key, value)
            }
        }.build()
        return request.newBuilder().url(url).build()
    }

    companion object {
        const val KEY_SOURCE = "source"
        const val KEY_DEVICE_ID = "device_id"
    }
}
