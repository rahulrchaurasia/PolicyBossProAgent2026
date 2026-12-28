package com.policyboss.policybosspro.core.network

import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import retrofit2.Invocation
import java.util.concurrent.TimeUnit

private val POSP_HOST = NetworkConstants.QUOTE_API_BASE_URL.toHttpUrl().host
private val POSP_PATHS = listOf("/onboarding/", "/generateOTP", "/resendOTP", "/verifyOTP")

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
        if (!request.url.isPospOnboardingCall() && !request.isFromPospApi()) return bodyLogger.intercept(chain)
        if (request.body?.contentType()?.type != "multipart") return chain.proceed(request)
        return chain
            .withWriteTimeout(UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .withReadTimeout(UPLOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .proceed(request)
    }

    /** The saved details come from another host, but carry the same private data. */
    private fun Request.isFromPospApi() =
        tag(Invocation::class.java)?.method()?.declaringClass == PospOnboardingApi::class.java

    private companion object {
        const val UPLOAD_TIMEOUT_SECONDS = 90
    }
}
