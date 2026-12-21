package com.policyboss.policybosspro.core.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

private val POSP_HOST = NetworkConstants.QUOTE_API_BASE_URL.toHttpUrl().host
private val POSP_PATHS = listOf("/onboarding/", "/generateOTP", "/resendOTP")

/** True for the POSP onboarding and OTP calls, which share a host with the quote APIs. */
fun HttpUrl.isPospOnboardingCall(): Boolean =
    host == POSP_HOST && POSP_PATHS.any { encodedPath.startsWith(it) }

/**
 * POSP calls carry PAN, bank details, OTPs and photos, in bodies and even in URLs, so they skip
 * [bodyLogger]. Every other call goes through it as before. [PospCallLogger] logs them safely.
 * File uploads and document checks also get more time than the app's usual 30 seconds.
 */
class PospOnboardingInterceptor(private val bodyLogger: Interceptor) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.url.isPospOnboardingCall()) return bodyLogger.intercept(chain)
        if (request.body?.contentType()?.type != "multipart") return chain.proceed(request)
        return chain
            .withWriteTimeout(UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .withReadTimeout(UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .proceed(request)
    }

    private companion object {
        const val UPLOAD_TIMEOUT_SECONDS = 90
    }
}
