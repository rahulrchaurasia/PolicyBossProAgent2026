package com.policyboss.policybosspro.feature.common

import java.net.URI

/** Which websites may use the camera inside the app's web view. */
object WebCameraPolicy {

    /**
     * A site and its subdomains, e.g. "policyboss.com" also allows "www.policyboss.com".
     * TODO: add the KYC provider's domain once the backend team confirms it.
     */
    private val TRUSTED_DOMAINS = listOf("policyboss.com")

    fun isTrusted(origin: String): Boolean {
        val uri = runCatching { URI(origin) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            TRUSTED_DOMAINS.any { host == it || host.endsWith(".$it") }
    }
}
