package com.policyboss.policybosspro.feature.syncContact.data.dashboard

import android.util.Log
import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.repository.home.HomeRepository
import com.policyboss.policybosspro.feature.login.data.model.leadDashUrl
import com.policyboss.policybosspro.utils.AppVersionProvider
import com.policyboss.policybosspro.utils.DeviceIdProvider
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * Works out the Sync Contact dashboard URL:
 * 1. `LeadDashUrl` saved from user-constant-pb (login / Home),
 * 2. otherwise one user-constant-pb call (which also saves it),
 * 3. otherwise [SyncDashboardUrlBuilder.fallback] built from the session and providers.
 */
class SyncDashboardUrlResolver @Inject constructor(
    private val appDataManager: AppDataManager,
    private val homeRepository: HomeRepository,
    private val appVersionProvider: AppVersionProvider,
    private val deviceIdProvider: DeviceIdProvider
) {

    suspend fun resolve(): String {
        val session = appDataManager.getUserSession()
        val ssId = session.ssId.ifBlank { "0" }
        val fbaId = session.fbaId.ifBlank { "0" }
        val appVersion = appVersionProvider.getAppVersion()
        val deviceId = deviceIdProvider.getDeviceId()

        val leadDashUrl = appDataManager.getLeadDashUrl().takeIf { it.isNotBlank() }
            ?: fetchLeadDashUrl()

        val url = if (leadDashUrl != null) {
            SyncDashboardUrlBuilder.fromLeadDashUrl(leadDashUrl, appVersion, deviceId, ssId)
        } else {
            Log.w(TAG, "LeadDashUrl unavailable, using fallback dashboard URL")
            SyncDashboardUrlBuilder.fallback(ssId, fbaId, appVersion, deviceId)
        }
        // The URL carries ss_id / device_id: log it only in debug builds.
        if (BuildConfig.DEBUG) Log.d(TAG, "Dashboard URL (source=${if (leadDashUrl != null) "LeadDashUrl" else "fallback"}): $url")
        return url
    }

    private suspend fun fetchLeadDashUrl(): String? =
        withTimeoutOrNull(FETCH_TIMEOUT_MS) {
            homeRepository.fetchAndSaveUserConstants()
                .onFailure { Log.w(TAG, "user-constant fetch failed: ${it.message}") }
                .getOrNull()
                ?.leadDashUrl()
        }

    private companion object {
        const val TAG = "SyncDashboardUrl"
        const val FETCH_TIMEOUT_MS = 15_000L
    }
}
