package com.policyboss.policybosspro.feature.common

import android.Manifest
import android.webkit.PermissionRequest
import java.net.URI

/** Which websites may use the camera and microphone inside the app's web view. */
object WebCameraPolicy {

    /**
     * A site and its subdomains, e.g. "policyboss.com" also allows "www.policyboss.com".
     * The KYC provider's screens run inside our own page, so its domain is not needed.
     */
    private val TRUSTED_DOMAINS = listOf("policyboss.com")

    /**
     * The Android permissions for what a page asked to use. Empty means refuse: the page asked for
     * nothing the app allows, or also for something it doesn't.
     */
    fun permissionsFor(resources: Array<String>): List<String> {
        val permissions = resources.map { PERMISSIONS[it] }
        return if (null in permissions) emptyList() else permissions.filterNotNull().distinct()
    }

    private val PERMISSIONS = mapOf(
        PermissionRequest.RESOURCE_VIDEO_CAPTURE to Manifest.permission.CAMERA,
        PermissionRequest.RESOURCE_AUDIO_CAPTURE to Manifest.permission.RECORD_AUDIO,
    )

    fun isTrusted(origin: String): Boolean {
        val uri = runCatching { URI(origin) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            TRUSTED_DOMAINS.any { host == it || host.endsWith(".$it") }
    }
}
