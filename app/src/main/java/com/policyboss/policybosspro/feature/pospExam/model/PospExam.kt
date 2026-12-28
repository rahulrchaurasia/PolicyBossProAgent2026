package com.policyboss.policybosspro.feature.pospExam.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining

/** The exam: one section after the other, as on the website. */
@Immutable
data class PospExamPaper(val trainingId: Int, val sections: List<PospExamSection>)

@Immutable
data class PospExamSection(val id: Int, val name: String, val questions: List<PospExamQuestion>)

/** The server also sends the correct answer. It is never read: the server marks the exam. */
@Immutable
data class PospExamQuestion(val id: Int, val sectionId: Int, val text: String, val options: List<String>)

/** One line of what is sent. [selected] is "" when the question has no answer yet. */
data class PospExamAnswer(val sectionId: Int, val questionId: Int, val selected: String)

/**
 * When the exam may be taken: training completed, the four documents sent and none rejected, KYC done,
 * and the PAN at IIB. The website asks for KYC before the application can be sent, and hides the exam
 * after a rejection; here both are part of the one check.
 */
enum class PospExamGate {
    TRAINING_LEFT, DOCUMENT_REJECTED, DOCUMENTS_LEFT,
    KYC_LEFT, KYC_FAILED, KYC_REJECTED, KYC_IN_REVIEW,

    /** The server has not told the KYC result; the exam screen asks again before it opens. */
    KYC_UNKNOWN,
    APPROVAL_PENDING, OPEN, PASSED;

    /** The user can fix it in the documents list, which also leads to KYC. */
    val isFixedInDocuments: Boolean
        get() = this == DOCUMENT_REJECTED || this == DOCUMENTS_LEFT || this == KYC_LEFT || this == KYC_FAILED || this == KYC_REJECTED

    companion object {
        /** What the website asks for before the exam. */
        private val DOCUMENTS = setOf(PospDocStep.SELF_PHOTO, PospDocStep.EDUCATION, PospDocStep.PAN, PospDocStep.BANK)

        fun of(training: PospTraining, steps: List<PospDocListItem>, kyc: PospKycStatus?): PospExamGate = when {
            training.isExamPassed -> PASSED
            !training.isCompleted -> TRAINING_LEFT
            steps.any { it.status == PospDocStatus.REJECTED } -> DOCUMENT_REJECTED
            steps.count { it.step in DOCUMENTS && it.status.isSubmitted } != DOCUMENTS.size -> DOCUMENTS_LEFT
            else -> when (kyc) {
                null -> KYC_UNKNOWN
                PospKycStatus.NOT_DONE -> KYC_LEFT
                PospKycStatus.FAILED -> KYC_FAILED
                PospKycStatus.REJECTED -> KYC_REJECTED
                PospKycStatus.IN_REVIEW -> KYC_IN_REVIEW
                PospKycStatus.DONE -> if (training.isPanAtIib) OPEN else APPROVAL_PENDING
            }
        }
    }
}

enum class PospExamPhase {
    /** Asking the server whether the exam is open. */
    CHECKING,

    /** Not open yet, or the check failed: [PospExamState.gate] or [PospExamState.notice] says why. */
    NOT_READY,
    READY,
    QUESTIONS,
    OTP,

    /** The code was right; the answers are on their way. A failure is retried from here. */
    SUBMITTING,
    CLEARED,
    FAILED,
}

@Immutable
data class PospExamState(
    val phase: PospExamPhase = PospExamPhase.CHECKING,
    val gate: PospExamGate? = null,
    val sections: List<PospExamSection> = emptyList(),
    val sectionIndex: Int = 0,
    val questionIndex: Int = 0,
    /** Question id to the chosen option. */
    val answers: Map<Int, String> = emptyMap(),
    /** The furthest question reached in this section; earlier ones can be opened again. */
    val reachedIndex: Int = 0,
    /** "Submit answer" was tapped with nothing chosen. */
    val isAnswerMissing: Boolean = false,
    val isLeaveDialogShown: Boolean = false,
    val isLoading: Boolean = false,
    val notice: PospNotice? = null,
    val mobile: String = "",
    val otp: String = "",
    val otpError: String? = null,
    val resendMessage: String? = null,
    val resendSeconds: Int = 0,
    val isResending: Boolean = false,
) {
    val section: PospExamSection? get() = sections.getOrNull(sectionIndex)
    val question: PospExamQuestion? get() = section?.questions?.getOrNull(questionIndex)
    /** Within this section only: the section before is already saved. */
    val hasPreviousQuestion: Boolean get() = questionIndex > 0
    val selectedOption: String? get() = question?.let { answers[it.id] }
}

sealed interface PospExamAction {
    data object OnBackClick : PospExamAction
    data object OnPrimaryClick : PospExamAction
    data class OnOptionClick(val option: String) : PospExamAction
    data class OnQuestionNumberClick(val index: Int) : PospExamAction
    data object OnLeaveConfirm : PospExamAction
    data object OnLeaveDismiss : PospExamAction
    data class OnOtpChange(val otp: String) : PospExamAction
    data object OnResendOtpClick : PospExamAction
    data object OnDownloadCertificateClick : PospExamAction
}

sealed interface PospExamEvent {
    /** Back to Home. */
    data object Close : PospExamEvent

    /** The documents list, in place of the exam. */
    data object OpenDocuments : PospExamEvent

    /** The training, in place of the exam. */
    data object OpenTraining : PospExamEvent
    data class DownloadUrl(val url: String, val fileName: String) : PospExamEvent
    data class ShowMessage(val text: String) : PospExamEvent
}
