package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.feature.home.util.PospSetupVisibility
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * The documents step is real (from the server).
 * TODO(before release): the rest is temporary: the hand-set [PospManualStatus] instead of the server.
 */
class LocalPospStatusRepository @Inject constructor(
    private val appDataManager: AppDataManager,
    documentsRepository: PospDocumentsRepository,
) : PospStatusRepository {

    private val stepsLoader = PospDocStepsLoader(documentsRepository, appDataManager)

    /** Kept with the mobile it belongs to, so another user never sees it. */
    private val documents = MutableStateFlow<Pair<String, List<PospDocListItem>>?>(null)

    override fun observeStatus(): Flow<PospStatus> = combine(
        appDataManager.userMobile,
        appDataManager.pendingPospSetupMobile,
        documents,
    ) { loggedIn, registered, documents ->
        resolve(
            stage = PospManualStatus.stage,
            onlyForAppRegisteredUser = PospManualStatus.ONLY_FOR_APP_REGISTERED_USER,
            isAppRegisteredUser = PospSetupVisibility.shouldShow(loggedIn, registered),
        ).withDocuments(documents?.takeIf { it.first == loggedIn }?.second.orEmpty())
    }.distinctUntilChanged()

    override suspend fun refresh() {
        // No card, no call
        if (observeStatus().first().journey == PospJourney.COMPLETED) return
        val mobile = appDataManager.userMobile.first()
        val result = stepsLoader.load()
        if (result is PospResult.Success) documents.value = mobile to result.data.items
    }

    companion object {
        fun resolve(
            stage: PospStage,
            onlyForAppRegisteredUser: Boolean,
            isAppRegisteredUser: Boolean,
        ): PospStatus =
            if (onlyForAppRegisteredUser && !isAppRegisteredUser) PospStatus.Completed else stage.status
    }
}
