package com.policyboss.policybosspro.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import com.policyboss.policybosspro.navigation.Dest

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    private val appDataManager: AppDataManager,
    /** Null in tests that don't care about connectivity: the app is then always online. */
    connectivityObserver: ConnectivityObserver? = null
) : ViewModel() {

    /**
     * App-wide online state for the offline banner in AppRoot. Going offline is reported after
     * [OFFLINE_DEBOUNCE_MS] so a quick Wi-Fi -> mobile data switch doesn't flash the banner;
     * coming back online is reported at once.
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val isOnline: StateFlow<Boolean> = connectivityObserver?.isConnected
        ?.debounce { connected -> if (connected) 0L else OFFLINE_DEBOUNCE_MS }
        ?.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = connectivityObserver.isCurrentlyConnected()
        )
        ?: MutableStateFlow(true)

    private val _uiState =
        MutableStateFlow(RootUiState())

    val uiState =
        _uiState.asStateFlow()

    val pendingHomeTour: StateFlow<Boolean> = appDataManager.pendingHomeTour
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    init {
        checkSession()
    }

    fun dismissHomeTour() {
        viewModelScope.launch {
            appDataManager.markHomeTourCompleted()
        }
    }

    private fun checkSession() {
        viewModelScope.launch {
            val isLoggedIn = appDataManager.isUserLoggedIn()
            val ssId = appDataManager.getSsId()
            val isSyncDone = appDataManager.isContactSyncCompleted(ssId)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    startDestination = when {
                        !isLoggedIn -> Dest.CustomSplash
                        !isSyncDone -> Dest.AuthGraph
                        else -> Dest.MainGraph
                    },
                    authStartDestination = if (isLoggedIn && !isSyncDone) {
                        Dest.WelcomeSyncContact
                    } else {
                        Dest.Welcome
                    }
                )
            }
        }
    }

    private companion object {
        const val OFFLINE_DEBOUNCE_MS = 1_500L
    }
}
