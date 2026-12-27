package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.feature.home.util.PospSetupVisibility
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * The training, documents and KYC are real (from the server).
 * TODO(before release): the rest is temporary: the hand-set [PospManualStatus] instead of the server.
 */
class LocalPospStatusRepository @Inject constructor(
    private val appDataManager: AppDataManager,
    private val documentsRepository: PospDocumentsRepository,
) : PospStatusRepository {

    private val stepsLoader = PospDocStepsLoader(documentsRepository, appDataManager)

    /** Kept with the mobile it belongs to, so another user never sees it. */
    private val documents = MutableStateFlow<ServerStatus?>(null)

    private class ServerStatus(val mobile: String, val steps: PospDocSteps, val kyc: PospKycStatus?)

    override fun observeStatus(): Flow<PospStatus> = combine(
        appDataManager.userMobile,
        appDataManager.pendingPospSetupMobile,
        documents,
    ) { loggedIn, registered, documents ->
        val real = documents?.takeIf { it.mobile == loggedIn }
        val saved = real?.steps?.saved
        val steps = real?.steps?.items.orEmpty()
        resolve(
            stage = PospManualStatus.stage,
            onlyForAppRegisteredUser = PospManualStatus.ONLY_FOR_APP_REGISTERED_USER,
            isAppRegisteredUser = PospSetupVisibility.shouldShow(loggedIn, registered),
        ).withDocuments(steps, real?.kyc, saved?.hasAppointmentLetter == true).withTraining(saved?.training, steps, real?.kyc)
    }.distinctUntilChanged()

    override suspend fun refresh() {
        // No card, no call
        if (observeStatus().first().journey == PospJourney.COMPLETED) return
        val mobile = appDataManager.userMobile.first()
        val new = (stepsLoader.load() as? PospResult.Success)?.data ?: return
        // KYC comes after the documents, so before that there is nothing to ask. The exam needs it as well
        val needsKyc = new.items.all { it.status.isSubmitted } || new.saved?.training?.isCompleted == true
        val kyc = when {
            new.isKycRejected -> PospResult.Success(PospKycStatus.REJECTED)
            needsKyc -> documentsRepository.getKycStatus()
            else -> null
        }
        // The saved details and KYC can fail on their own: then the last known ones stay
        val known = documents.value?.takeIf { it.mobile == mobile }
        documents.value = ServerStatus(
            mobile = mobile,
            steps = PospDocSteps(new.items, new.saved ?: known?.steps?.saved),
            kyc = (kyc as? PospResult.Success)?.data ?: known?.kyc,
        )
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
