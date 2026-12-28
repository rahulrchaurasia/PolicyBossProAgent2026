package com.policyboss.policybosspro.feature.pospDocs.model

import androidx.compose.runtime.Immutable

/**
 * The steps of the POSP documents flow, in order. Website rules decide the steps
 * (address and other details are required there but are not in Figma).
 */
enum class PospDocStep(
    val title: String,
    val subtitle: String,
    val listTitle: String,
    val listSubtitle: String,
) {
    SELF_PHOTO("Self Photo", "Take a self portrait for verification", "Self Photo", "Take a self portrait"),
    EDUCATION("Education Certificate", "Add education certificate for verification", "Education", "Upload passing certificate"),
    PAN("PAN Verification", "Upload your PAN card", "PAN card", "Scan your PAN card"),
    ADDRESS("Address", "Add your address and one proof", "Address", "Upload an address proof"),
    BANK("Bank Details", "Add bank details to receive your earnings", "Bank Details", "Upload cancelled cheque"),
    NOMINEE("Nominee Details", "Fill in the nominee details below", "Nominee Details", "Fill in your nominee details"),
    OTHER_DETAILS("Other Details", "A few last questions", "Other Details", "Marital status, GST and more");

    /** "3/7" */
    val label: String get() = "${ordinal + 1}/${entries.size}"

    val isFirst: Boolean get() = ordinal == 0
}

/** Status of one step on the upload list. Labels follow the website. */
enum class PospDocStatus(val label: String?) {
    NOT_STARTED(null),
    VERIFICATION_PENDING("Verification Pending"),
    VERIFIED("Verified"),

    /** Details the user typed and the server saved; nobody verifies them. */
    SAVED("Saved"),
    INVALID("Invalid"),
    REJECTED("Rejected");

    /** Nothing more to do for the user on this step. */
    val isDone: Boolean get() = this == VERIFIED || this == VERIFICATION_PENDING || this == SAVED

    /** Reached the server, and no reviewer has turned it down. */
    val isSubmitted: Boolean get() = isDone || this == INVALID
}

@Immutable
data class PospDocListItem(
    val step: PospDocStep,
    val status: PospDocStatus = PospDocStatus.NOT_STARTED,
    /** The reviewer's reason when [status] is REJECTED. */
    val remark: String? = null,
    /** The uploaded file's URL, "" when the step has no document on the server. For download. */
    val docUrl: String = "",
    /** [docUrl] as the screens show it, see [withDocVersion]. */
    val previewUrl: String = "",
    /** The back of a Voter ID, "" for everything else. */
    val backDocUrl: String = "",
    val backPreviewUrl: String = "",
) {
    /** Makes the screens load this document again. */
    fun withFreshPreview(version: Long) = copy(
        previewUrl = withDocVersion(docUrl, version),
        backPreviewUrl = withDocVersion(backDocUrl, version),
    )
}

/**
 * The server keeps the same URL when a document is replaced, so the image cache would keep showing the
 * old one. A new number at the end makes it a new URL for the cache; the server ignores it.
 */
fun withDocVersion(docUrl: String, version: Long): String = when {
    docUrl.isBlank() -> ""
    '?' in docUrl -> "$docUrl&v=$version"
    else -> "$docUrl?v=$version"
}

/**
 * Once KYC is completed, the documents it was checked against can only be viewed and downloaded. After
 * the final submit the reviewers check them. As on the website, a rejected document is the exception.
 */
enum class PospDocsLock(val notice: PospNotice?) {
    /** KYC is not completed yet: everything can change. */
    NONE(null),

    /** Not submitted yet: the agreement comes next. */
    KYC_DONE(PospNotice("Your KYC is completed", "You can view your documents but not change them.", isError = false)),
    IN_REVIEW(PospNotice("Document verification is pending", "Your application is submitted. You can view your documents but not change them.", isError = false)),
    VERIFIED(PospNotice("Document approval is pending", "Your documents are verified. You can view them but not change them.", isError = false)),
    APPROVED(PospNotice("Your documents are approved", "You can view them but not change them.", isError = false)),

    /** The server didn't tell. Never let a user remove a document that may be under review. */
    UNKNOWN(PospNotice("This can't be changed right now", "We couldn't check your application. Go back to the list and try again.", isError = false)),

    /** KYC was started, but the server has lost the POSP details that tell how far it is. Nothing can change until they are back. */
    RECORD_MISSING(PospNotice("Your documents can't be changed right now", "We couldn't find your POSP details on the server. Please check again later or contact support.", isError = false)),
}

private val SUBMITTED = setOf(PospDocsLock.IN_REVIEW, PospDocsLock.VERIFIED, PospDocsLock.APPROVED)

@Immutable
data class PospDocListState(
    val items: List<PospDocListItem> = PospDocStep.entries.map { PospDocListItem(it) },
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** About the step just sent, e.g. a photo that could not be verified. */
    val notice: PospNotice? = null,
    val lock: PospDocsLock = PospDocsLock.NONE,
    /** Something was rejected after the submit: once it is sent again, the application is submitted again. */
    val needsSubmitAgain: Boolean = false,
) {
    /** A rejected step, or one the server has nothing for, stays open, unless the POSP details are missing. */
    fun isViewOnly(step: PospDocStep): Boolean =
        lock == PospDocsLock.RECORD_MISSING || lock != PospDocsLock.NONE && items.any { it.step == step && it.status.isSubmitted }

    /** Why [step] can only be viewed, or null when it can change. */
    fun lockNotice(step: PospDocStep): PospNotice? = lock.notice.takeIf { isViewOnly(step) }

    val canChangeDocuments: Boolean get() = lock == PospDocsLock.NONE || lock == PospDocsLock.UNKNOWN

    /** Submitted, and nothing left to do but wait for the reviewers. */
    val isWaitingForReview: Boolean
        get() = lock in SUBMITTED && isAllSubmitted && !needsSubmitAgain

    /**
     * Where Start / Continue leads; null when all are done. An INVALID document is uploaded already,
     * so the steps with nothing accepted come first.
     */
    val nextStep: PospDocStep?
        get() = (items.firstOrNull { !it.status.isDone && it.status != PospDocStatus.INVALID }
            ?: items.firstOrNull { !it.status.isDone })?.step

    /** Ready for KYC. As on the website, a document the API could not verify (INVALID) doesn't block it. */
    val isAllSubmitted: Boolean get() = items.all { it.status.isSubmitted }

    val isStarted: Boolean get() = items.any { it.status != PospDocStatus.NOT_STARTED }
}
