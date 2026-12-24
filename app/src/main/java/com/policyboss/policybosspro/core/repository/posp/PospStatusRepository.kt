package com.policyboss.policybosspro.core.repository.posp

import kotlinx.coroutines.flow.Flow

/**
 * The user's POSP onboarding status for Home.
 *
 * Now: [LocalPospStatusRepository] (real training, documents and KYC status; the rest is hand-set in [PospManualStatus]).
 * Later: a server implementation; only the binding in RepositoryModule changes.
 */
interface PospStatusRepository {
    fun observeStatus(): Flow<PospStatus>

    /** Asks the server for the training, documents and KYC again; on failure the last known status stays. */
    suspend fun refresh()
}
