package com.policyboss.policybosspro.core.network

import com.policyboss.policybosspro.BuildConfig
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Debug-only OkHttp interceptor: hands every `premium_initiate` and `premium_list_db` call to
 * [ApiCallFileLogger], which keeps the latest of each in `apicallLog.txt`.
 */
class PremiumInitiateFileLoggerInterceptor(
    private val apiCallFileLogger: ApiCallFileLogger,
    private val isDebug: Boolean = BuildConfig.DEBUG
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val endpoint = matchEndpoint(request)
        if (!isDebug || endpoint == null) {
            return chain.proceed(request)
        }

        val startedNs = System.nanoTime()
        val response = chain.proceed(request)
        val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNs)

        val requestPayload = readRequestBody(request)
        val responsePayload = runCatching {
            response.peekBody(Long.MAX_VALUE).string()
        }.getOrDefault("")

        when (endpoint) {
            LoggedEndpoint.PREMIUM_INITIATE -> apiCallFileLogger.logPremiumInitiate(
                method = request.method,
                url = request.url.toString(),
                statusCode = response.code,
                durationMs = durationMs,
                rawRequest = requestPayload,
                rawResponse = responsePayload
            )
            LoggedEndpoint.PREMIUM_LIST_DB -> apiCallFileLogger.logPremiumListDb(
                method = request.method,
                url = request.url.toString(),
                statusCode = response.code,
                durationMs = durationMs,
                rawRequest = requestPayload,
                rawResponse = responsePayload
            )
        }

        return response
    }

    private enum class LoggedEndpoint {
        PREMIUM_INITIATE,
        PREMIUM_LIST_DB
    }

    private fun matchEndpoint(request: Request): LoggedEndpoint? {
        val url = request.url.toString()
        return when {
            url.contains("premium_initiate", ignoreCase = true) -> LoggedEndpoint.PREMIUM_INITIATE
            url.contains("premium_list_db", ignoreCase = true) -> LoggedEndpoint.PREMIUM_LIST_DB
            else -> null
        }
    }

    private fun readRequestBody(request: Request): String {
        val body = request.body ?: return ""
        return runCatching {
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readString(StandardCharsets.UTF_8)
        }.getOrDefault("")
    }
}
