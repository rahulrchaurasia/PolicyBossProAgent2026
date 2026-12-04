package com.policyboss.policybosspro.core.network

import com.policyboss.policybosspro.BuildConfig
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okio.Buffer
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Debug-only OkHttp interceptor that delegates armed `premium_initiate` and 4th-hit
 * `premium_list_db` logging to [ApiCallFileLogger].
 */
class PremiumInitiateFileLoggerInterceptor(
    private val apiCallFileLogger: ApiCallFileLogger,
    private val isDebug: Boolean = BuildConfig.DEBUG
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val endpoint = matchEndpoint(request)
        if (!isDebug || endpoint == null || !apiCallFileLogger.isArmed()) {
            return chain.proceed(request)
        }

        if (endpoint == LoggedEndpoint.PREMIUM_INITIATE) {
            apiCallFileLogger.resetListHitCounter()
        }

        val startedNs = System.nanoTime()
        val response = chain.proceed(request)
        val durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNs)

        if (endpoint == LoggedEndpoint.PREMIUM_LIST_DB) {
            val hit = apiCallFileLogger.incrementAndGetListHit()
            if (hit != TARGET_LIST_HIT) {
                return response
            }
        }

        val requestPayload = readRequestBody(request)
        val responsePayload = runCatching {
            response.peekBody(Long.MAX_VALUE).string()
        }.getOrDefault("")

        when (endpoint) {
            LoggedEndpoint.PREMIUM_INITIATE -> {
                apiCallFileLogger.logPremiumInitiate(
                    method = request.method,
                    url = request.url.toString(),
                    statusCode = response.code,
                    durationMs = durationMs,
                    rawRequest = requestPayload,
                    rawResponse = responsePayload
                )
            }
            LoggedEndpoint.PREMIUM_LIST_DB -> {
                apiCallFileLogger.logPremiumListDbFourthHit(
                    method = request.method,
                    url = request.url.toString(),
                    statusCode = response.code,
                    durationMs = durationMs,
                    rawRequest = requestPayload,
                    rawResponse = responsePayload
                )
            }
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

    companion object {
        private const val TARGET_LIST_HIT = 1
    }
}
