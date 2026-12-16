package com.policyboss.policybosspro.feature.syncContact

import com.policyboss.policybosspro.feature.syncContact.data.dashboard.SyncDashboardUrlBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncDashboardUrlBuilderTest {

    private val appVersion = "policyboss-1.5.6.1"
    private val deviceId = "52a5e5767dd7bfee"
    private val ssId = "150252"

    private fun countKey(url: String, key: String): Int =
        url.substringAfter('?').split('&').count { it.substringBefore('=') == key }

    @Test
    fun `server LeadDashUrl gets missing keys once and app_version replaced`() {
        val lead = "https://www.policyboss.com/sync-contacts-dashboard?ss_id=150252&fba_id=121742" +
            "&sub_fba_id=0&is_paid=yes&v=0307&app_version=policyboss-0.1.7&product_id=43&login_ssid=150252"

        val url = SyncDashboardUrlBuilder.fromLeadDashUrl(lead, appVersion, deviceId, ssId)

        assertEquals(
            "https://www.policyboss.com/sync-contacts-dashboard?ss_id=150252&fba_id=121742" +
                "&sub_fba_id=0&is_paid=yes&v=0307&app_version=policyboss-1.5.6.1&product_id=43" +
                "&login_ssid=150252&ip_address=&mac_address=&device_id=52a5e5767dd7bfee",
            url
        )
    }

    @Test
    fun `old app output with duplicates is cleaned to one of each key`() {
        val lead = "https://www.policyboss.com/sync-contacts-dashboard?ss_id=150252&fba_id=121742" +
            "&sub_fba_id=0&is_paid=yes&v=0307&app_version=policyboss-0.1.7&product_id=43&login_ssid=150252" +
            "&ip_address=&mac_address=&app_version=policyboss-1.5.6.1&device_id=803eee620b358424&login_ssid="

        val url = SyncDashboardUrlBuilder.fromLeadDashUrl(lead, appVersion, deviceId, ssId)

        listOf("app_version", "login_ssid", "device_id", "ip_address", "mac_address").forEach {
            assertEquals("key $it", 1, countKey(url, it))
        }
        assert(url.contains("app_version=policyboss-1.5.6.1"))
        assert(url.contains("login_ssid=150252"))
        // a non-empty device_id from the server is kept as is
        assert(url.contains("device_id=803eee620b358424"))
    }

    @Test
    fun `empty login_ssid and device_id are filled in place`() {
        val lead = "https://example.com/dash?ss_id=1&login_ssid=&device_id=&v=0307"

        val url = SyncDashboardUrlBuilder.fromLeadDashUrl(lead, appVersion, deviceId, ssId)

        assertEquals(
            "https://example.com/dash?ss_id=1&login_ssid=150252&device_id=52a5e5767dd7bfee&v=0307" +
                "&ip_address=&mac_address=&app_version=policyboss-1.5.6.1",
            url
        )
    }

    @Test
    fun `url without query gets a question mark`() {
        val url = SyncDashboardUrlBuilder.fromLeadDashUrl("https://example.com/dash", appVersion, deviceId, ssId)

        assertEquals(
            "https://example.com/dash?ip_address=&mac_address=&app_version=policyboss-1.5.6.1" +
                "&device_id=52a5e5767dd7bfee&login_ssid=150252",
            url
        )
    }

    @Test
    fun `keys the app does not manage are kept even when repeated`() {
        val lead = "https://example.com/dash?v=20200717&v=0307&app_version=x"

        val url = SyncDashboardUrlBuilder.fromLeadDashUrl(lead, appVersion, deviceId, ssId)

        assert(url.startsWith("https://example.com/dash?v=20200717&v=0307&app_version=policyboss-1.5.6.1"))
    }

    @Test
    fun `fallback url has every key once`() {
        val url = SyncDashboardUrlBuilder.fallback(
            ssId = ssId,
            fbaId = "121742",
            appVersion = appVersion,
            deviceId = deviceId
        )

        assertEquals(
            "https://www.policyboss.com/sync-contacts-dashboard?ss_id=150252&fba_id=121742&sub_fba_id=0" +
                "&is_paid=yes&v=0307&app_version=policyboss-1.5.6.1&product_id=43&login_ssid=150252" +
                "&ip_address=&mac_address=&device_id=52a5e5767dd7bfee",
            url
        )
    }
}
