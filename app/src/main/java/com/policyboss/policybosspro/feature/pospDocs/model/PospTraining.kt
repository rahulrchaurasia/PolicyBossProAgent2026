package com.policyboss.policybosspro.feature.pospDocs.model

/**
 * The user's 30-hour POSP training, as the server reports it.
 * The app never counts days itself: only the server decides when training is finished.
 */
data class PospTraining(
    val isStarted: Boolean = false,
    val isCompleted: Boolean = false,
    /** Reading time, 0..[TOTAL_SECONDS]. */
    val completedSeconds: Int = 0,
    /** The exam opens only after the user's PAN is registered with IIB. */
    val isPanAtIib: Boolean = false,
    val isExamPassed: Boolean = false,
) {
    companion object {
        const val TOTAL_SECONDS = 30 * 3600
    }
}
