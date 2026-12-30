package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining
import com.policyboss.policybosspro.feature.pospExam.model.PospExamGate
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime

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
     * so "Documentation & KYC" is never Completed from the documents alone. Nor from KYC: the agreement
     * comes after it, and only the appointment letter tells that it is signed.
     * [kyc] is null when the server has not told yet.
     */
    fun withDocuments(
        steps: List<PospDocListItem>,
        kyc: PospKycStatus? = null,
        hasAppointmentLetter: Boolean = false,
    ): PospStatus {
        if (journey == PospJourney.COMPLETED || docsKyc.status == PospSetupStepStatus.DONE || steps.isEmpty()) return this
        val sent = steps.count { it.status.isSubmitted }
        val docs = when {
            steps.any { it.status == PospDocStatus.REJECTED } ->
                PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "Requested re-upload")
            sent == steps.size && kyc == PospKycStatus.DONE && hasAppointmentLetter -> PospStepState(PospSetupStepStatus.DONE)
            sent == steps.size -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = kycNote(kyc))
            sent == 0 -> PospStepState(PospSetupStepStatus.NOT_STARTED)
            else -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "$sent of ${steps.size} sent")
        }
        val parts = if (sent == steps.size && kyc == PospKycStatus.DONE) sent + 1 else sent
        val gained = PospManualStatus.DOCS_KYC_SHARE * parts / (steps.size + 1)
        return copy(docsKyc = docs, progressPercent = progressPercent?.plus(gained))
    }

    /**
     * This status with the real training. Null = the server has not told yet, or has no POSP record.
     * [hasFailedExam]: taken and not passed, so it can be taken again.
     * [PospExamGate] tells when the exam opens. What the user must fix is explained on the exam screen.
     */
    fun withTraining(
        real: PospTraining?,
        steps: List<PospDocListItem>,
        kyc: PospKycStatus?,
        hasFailedExam: Boolean = false,
    ): PospStatus {
        if (journey == PospJourney.COMPLETED || training.status == PospSetupStepStatus.DONE || real == null) return this
        val gate = PospExamGate.of(real, steps, kyc)
        val step = when {
            gate == PospExamGate.PASSED -> PospStepState(PospSetupStepStatus.DONE, opensExam = true)
            !real.isStarted -> PospStepState(PospSetupStepStatus.NOT_STARTED)
            !real.isCompleted -> PospStepState(
                PospSetupStepStatus.IN_PROGRESS,
                note = "${PospTrainingTime.label(real.completedSeconds)} of ${PospTrainingTime.label(PospTraining.TOTAL_SECONDS)} done"
            )
            gate == PospExamGate.DOCUMENTS_LEFT -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "Upload documents to unlock exam")
            gate == PospExamGate.APPROVAL_PENDING -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "Exam pending approval")
            gate == PospExamGate.OPEN && hasFailedExam ->
                PospStepState(PospSetupStepStatus.IN_PROGRESS, note = "Exam not passed, try again", opensExam = true)
            else -> PospStepState(PospSetupStepStatus.IN_PROGRESS, note = examNote(gate), opensExam = true)
        }
        val seconds = if (real.isCompleted) PospTraining.TOTAL_SECONDS else real.completedSeconds
        val gained = PospManualStatus.TRAINING_SHARE * seconds / PospTraining.TOTAL_SECONDS
        return copy(training = step, progressPercent = progressPercent?.plus(gained))
    }

    /** This status with the real payment. Unknown changes nothing. */
    fun withPayment(real: PospPaymentStatus): PospStatus {
        if (journey == PospJourney.COMPLETED || payment.status == PospSetupStepStatus.DONE) return this
        val step = when (real) {
            PospPaymentStatus.PAID -> PospStepState(PospSetupStepStatus.DONE)
            PospPaymentStatus.WAIVED -> PospStepState(PospSetupStepStatus.DONE, note = "Waived")
            PospPaymentStatus.PLAN_NEEDED -> PospStepState(PospSetupStepStatus.NOT_STARTED, note = "Choose a plan")
            PospPaymentStatus.DUE, PospPaymentStatus.UNKNOWN -> return this
        }
        val gained = if (step.status == PospSetupStepStatus.DONE) PospManualStatus.PAYMENT_SHARE else 0
        return copy(payment = step, progressPercent = progressPercent?.plus(gained))
    }

    private fun examNote(gate: PospExamGate) = when (gate) {
        PospExamGate.OPEN -> "Start exam"
        PospExamGate.DOCUMENT_REJECTED -> "Re-upload document to unlock exam"
        PospExamGate.KYC_LEFT, PospExamGate.KYC_FAILED, PospExamGate.KYC_REJECTED -> "Complete KYC to unlock exam"
        PospExamGate.KYC_IN_REVIEW -> "KYC in review"
        else -> null
    }

    private fun kycNote(kyc: PospKycStatus?) = when (kyc) {
        null -> "Documents sent"
        PospKycStatus.NOT_DONE -> "KYC pending"
        PospKycStatus.IN_REVIEW -> "KYC in review"
        PospKycStatus.FAILED -> "KYC failed, try again"
        PospKycStatus.REJECTED -> "KYC rejected, do it again"
        PospKycStatus.DONE -> "KYC completed"
    }

    companion object {
        val Completed = PospStatus(journey = PospJourney.COMPLETED, progressPercent = 100)
    }
}

/** COMPLETED = the usual Home screen. PENDING = Home also shows the "Complete POSP set up" card. */
enum class PospJourney { PENDING, COMPLETED }

data class PospStepState(
    val status: PospSetupStepStatus = PospSetupStepStatus.NOT_STARTED,
    /** Chip text instead of the status label, e.g. "12h 5m of 30h done". */
    val note: String? = null,
    /** Training only: the row opens the app's exam (or its result) instead of the training page. */
    val opensExam: Boolean = false,
)
