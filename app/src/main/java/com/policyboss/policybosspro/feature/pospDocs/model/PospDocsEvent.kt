package com.policyboss.policybosspro.feature.pospDocs.model

/** One-time events from the ViewModel: where to go, or a short message. */
sealed interface PospDocsEvent {
    data class OpenStep(val step: PospDocStep) : PospDocsEvent
    data object OpenEmail : PospDocsEvent
    data object OpenList : PospDocsEvent

    /** "Documents uploaded!" */
    data object OpenUploaded : PospDocsEvent

    data class OpenKyc(val url: String) : PospDocsEvent

    /** The agreement + final OTP step, after KYC is done. */
    data object OpenFinalSubmit : PospDocsEvent

    /** Leaves the documents flow. */
    data object Close : PospDocsEvent

    /** Saves an uploaded document to the device's Downloads folder, under [fileName]. */
    data class DownloadUrl(val url: String, val fileName: String) : PospDocsEvent
    data class ShowMessage(val text: String) : PospDocsEvent
}
