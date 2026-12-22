package com.policyboss.policybosspro.feature.pospDocs.model

/** One-time events from the ViewModel: where to go, or a short message. */
sealed interface PospDocsEvent {
    data class OpenStep(val step: PospDocStep) : PospDocsEvent
    data object OpenEmail : PospDocsEvent
    data object OpenList : PospDocsEvent

    /** "Documents uploaded!" */
    data object OpenUploaded : PospDocsEvent

    /** Leaves the documents flow. */
    data object Close : PospDocsEvent

    /** Opens an uploaded document's URL to view or download it. */
    data class OpenUrl(val url: String) : PospDocsEvent
    data class ShowMessage(val text: String) : PospDocsEvent
}
