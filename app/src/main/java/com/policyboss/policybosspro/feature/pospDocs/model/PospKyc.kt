package com.policyboss.policybosspro.feature.pospDocs.model

import androidx.compose.runtime.Immutable
import java.net.URI

enum class PospKycStatus { NOT_DONE, FAILED, REJECTED, IN_REVIEW, DONE }

@Immutable
data class PospKycState(
    /** Null until the server has answered. */
    val status: PospKycStatus? = null,
    val isLoading: Boolean = false,
    val notice: PospNotice? = null,
)

/**
 * The website's KYC page (HyperVerge). On a phone it starts with the ID card choice, without the QR code.
 * When KYC ends, passed or not, the page opens the application form.
 */
object PospKycPage {

    fun url(ssId: String) = "https://www.policyboss.com/hyperverge_kyc?ss_id=$ssId"

    /** Says only that KYC ended; the server knows the result. */
    fun isFinished(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return (host == "policyboss.com" || host.endsWith(".policyboss.com")) &&
            uri.path.orEmpty().trimEnd('/') in FORM_PATHS
    }

    private val FORM_PATHS = setOf("/posp-form", "/posp-form-test")
}
