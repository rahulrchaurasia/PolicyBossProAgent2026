package com.policyboss.policybosspro.feature.syncContact.data.dashboard

import com.policyboss.policybosspro.core.constant.SyncContactUrls
import java.net.URLEncoder

/**
 * Builds the Sync Contact dashboard URL opened after contact sync.
 *
 * Pure Kotlin (no Android types) so it is unit-tested on the JVM. Every runtime value
 * (ss_id, fba_id, app version, device id) is passed in by the caller.
 */
object SyncDashboardUrlBuilder {

    private const val KEY_IP_ADDRESS = "ip_address"
    private const val KEY_MAC_ADDRESS = "mac_address"
    private const val KEY_APP_VERSION = "app_version"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_LOGIN_SSID = "login_ssid"

    /** How a managed key is treated when the server URL already has it. */
    private enum class Policy {
        /** Our value always wins (e.g. app_version: the server sends a stale build). */
        REPLACE,

        /** Keep the server's value; fill ours only when it is empty. */
        FILL_IF_EMPTY
    }

    private data class Managed(val key: String, val value: String, val policy: Policy)

    /**
     * Takes the server's `LeadDashUrl` as is and applies the old app's
     * `&ip_address=&mac_address=&app_version=..&device_id=..&login_ssid=` suffix,
     * without ever sending one of those keys twice:
     * - `app_version` is set to [appVersion] in place (server value is replaced).
     * - `login_ssid`, `device_id`, `ip_address`, `mac_address` keep a non-empty server value;
     *   an empty one is filled, a missing one is appended.
     * Keys the app does not manage are left untouched, in their order.
     */
    fun fromLeadDashUrl(
        leadDashUrl: String,
        appVersion: String,
        deviceId: String,
        ssId: String
    ): String {
        // Same order as the old app's append_lead.
        val managed = listOf(
            Managed(KEY_IP_ADDRESS, "", Policy.FILL_IF_EMPTY),
            Managed(KEY_MAC_ADDRESS, "", Policy.FILL_IF_EMPTY),
            Managed(KEY_APP_VERSION, appVersion, Policy.REPLACE),
            Managed(KEY_DEVICE_ID, deviceId, Policy.FILL_IF_EMPTY),
            Managed(KEY_LOGIN_SSID, ssId, Policy.FILL_IF_EMPTY)
        ).associateBy { it.key }

        val trimmed = leadDashUrl.trim()
        val fragmentIndex = trimmed.indexOf('#')
        val withoutFragment = if (fragmentIndex >= 0) trimmed.substring(0, fragmentIndex) else trimmed
        val fragment = if (fragmentIndex >= 0) trimmed.substring(fragmentIndex) else ""

        val queryIndex = withoutFragment.indexOf('?')
        val base = if (queryIndex >= 0) withoutFragment.substring(0, queryIndex) else withoutFragment
        val query = if (queryIndex >= 0) withoutFragment.substring(queryIndex + 1) else ""

        val seen = mutableSetOf<String>()
        val params = mutableListOf<String>()
        query.split('&').filter { it.isNotEmpty() }.forEach { raw ->
            val key = raw.substringBefore('=')
            val rule = managed[key]
            if (rule == null) {
                params += raw
                return@forEach
            }
            if (!seen.add(key)) return@forEach // drop a duplicate the server already sent
            val serverValue = raw.substringAfter('=', missingDelimiterValue = "")
            val value = when {
                rule.policy == Policy.REPLACE -> encode(rule.value)
                serverValue.isEmpty() -> encode(rule.value)
                else -> serverValue
            }
            params += "$key=$value"
        }
        managed.values.filter { it.key !in seen }.forEach { params += "${it.key}=${encode(it.value)}" }

        return "$base?${params.joinToString("&")}$fragment"
    }

    /** URL used when no `LeadDashUrl` is available (not saved and user-constant failed). */
    fun fallback(
        ssId: String,
        fbaId: String,
        appVersion: String,
        deviceId: String
    ): String {
        val params = listOf(
            "ss_id" to ssId,
            "fba_id" to fbaId,
            "sub_fba_id" to SyncContactUrls.DASHBOARD_SUB_FBA_ID,
            "is_paid" to SyncContactUrls.DASHBOARD_IS_PAID,
            "v" to SyncContactUrls.DASHBOARD_VERSION,
            KEY_APP_VERSION to appVersion,
            "product_id" to SyncContactUrls.DASHBOARD_PRODUCT_ID,
            KEY_LOGIN_SSID to ssId,
            KEY_IP_ADDRESS to "",
            KEY_MAC_ADDRESS to "",
            KEY_DEVICE_ID to deviceId
        )
        return SyncContactUrls.SYNC_CONTACTS_DASHBOARD + "?" +
            params.joinToString("&") { (key, value) -> "$key=${encode(value)}" }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())
}
