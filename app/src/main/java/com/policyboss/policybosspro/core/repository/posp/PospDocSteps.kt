package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentRecord
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospOnboardingMapper
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedDetails
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Where the user is in the seven document steps. */
class PospDocSteps(
    val items: List<PospDocListItem>,
    /** What the server already holds; null when it has nothing or could not be asked. */
    val saved: PospSavedDetails?,
    /** A reviewer turned the KYC down. It is in the document log, not always in the KYC status. */
    val isKycRejected: Boolean = false,
    val lock: PospDocsLock = PospDocsLock.NONE,
)

/** Reads the steps for both the documents list and the Home card, so they always agree. */
class PospDocStepsLoader(
    private val repository: PospDocumentsRepository,
    private val appDataManager: AppDataManager,
) {
    suspend fun load(): PospResult<PospDocSteps> = coroutineScope {
        val savedCall = async { repository.getSavedDetails() }
        when (val statuses = repository.getDocumentStatuses()) {
            is PospResult.Success -> {
                // Only helps to continue, so a failure here doesn't block the list
                val details = savedCall.await()
                val saved = (details as? PospResult.Success)?.data
                val lock = when {
                    details !is PospResult.Success -> PospDocsLock.UNKNOWN
                    saved != null -> saved.lock
                    // A new user has no details yet, but no KYC either
                    PospOnboardingMapper.hasKyc(statuses.data) -> PospDocsLock.RECORD_MISSING
                    else -> PospDocsLock.NONE
                }
                // The server's answer, or this phone's own note that the final save succeeded
                val isSaved = saved?.isComplete == true || appDataManager.isPospDetailsSaved()
                PospResult.Success(PospDocSteps(items(statuses.data, isSaved), saved, PospOnboardingMapper.isKycRejected(statuses.data), lock))
            }
            is PospResult.Rejected -> statuses.also { savedCall.cancel() }
            is PospResult.Failed -> statuses.also { savedCall.cancel() }
        }
    }

    private fun items(records: List<PospDocumentRecord>, isDetailsSaved: Boolean) = PospDocStep.entries.map { step ->
        val (status, remark) = PospOnboardingMapper.stepStatus(step, records)
            ?: ((if (isDetailsSaved) PospDocStatus.SAVED else PospDocStatus.NOT_STARTED) to null)
        PospDocListItem(step, status, remark, docUrl = PospOnboardingMapper.stepDocUrl(step, records), backDocUrl = PospOnboardingMapper.stepBackDocUrl(step, records))
    }
}
