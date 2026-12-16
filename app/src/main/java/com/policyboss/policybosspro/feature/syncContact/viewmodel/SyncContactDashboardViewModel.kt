package com.policyboss.policybosspro.feature.syncContact.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.feature.syncContact.data.dashboard.SyncDashboardUrlResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Resolves the Sync Contact dashboard URL once. [dashboardUrl] is null while
 * "Fetching details..." is shown, then the URL to load in the WebView.
 */
@HiltViewModel
class SyncContactDashboardViewModel @Inject constructor(
    private val urlResolver: SyncDashboardUrlResolver
) : ViewModel() {

    private val _dashboardUrl = MutableStateFlow<String?>(null)
    val dashboardUrl: StateFlow<String?> = _dashboardUrl.asStateFlow()

    init {
        viewModelScope.launch {
            _dashboardUrl.value = urlResolver.resolve()
        }
    }
}
