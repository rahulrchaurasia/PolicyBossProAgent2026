package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus

/** Where the user is in POSP onboarding. Later this comes from the server. */
data class PospStatus(
    val journey: PospJourney,
    /** 0..100, or null when unknown. */
    val progressPercent: Int? = null,
    val training: PospStepState = PospStepState(),
    val docsKyc: PospStepState = PospStepState(),
    val payment: PospStepState = PospStepState(),
    val bossCoins: Int? = null,
) {
    /**
     * This status with the real state of the documents. KYC is counted as one more part after the steps,
     * so "Documentation & KYC" is never Completed from the documents alone.
     */
    fun withDocuments(steps: List<PospDocListItem>): PospStatus {
        if (journey == PospJourney.COMPLETED || docsKyc.status == PospSetupStepStatus.DONE || steps.isEmpty()) return this
        val sent = steps.count { it.status.isSubmitted }
        val docs = when {
            steps.any { it.status == PospDocStatus.REJECTED } ->
                PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "Requested re-upload")
            sent == steps.size -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "KYC pending")
            sent == 0 -> PospStepState(PospSetupStepStatus.NOT_STARTED)
            else -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "$sent of ${steps.size} sent")
        }
        val gained = PospManualStatus.DOCS_KYC_SHARE * sent / (steps.size + 1)
        return copy(docsKyc = docs, progressPercent = progressPercent?.plus(gained))
    }

    companion object {
        val Completed = PospStatus(journey = PospJourney.COMPLETED, progressPercent = 100)
    }
}

/** COMPLETED = the usual Home screen. PENDING = Home also shows the "Complete POSP set up" card. */
enum class PospJourney { PENDING, COMPLETED }

data class PospStepState(
    val status: PospSetupStepStatus = PospSetupStepStatus.NOT_STARTED,
    /** Chip text instead of the status label, e.g. "Exam unlocks in 3 days". */
    val note: String? = null,
)
