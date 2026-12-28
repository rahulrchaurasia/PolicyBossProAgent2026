package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepStatus

/*
 * ===========================================================================================
 *  TODO(before release): HAND-SET POSP STATUS. Replace with the server status API.
 *  Memory note: "posp-setup-card-local-flag".
 * ===========================================================================================
 *
 *  Change [PospManualStatus.stage] and run the app to see Home in each state:
 *    JUST_REGISTERED -> card at 20%, plus the real training and documents
 *    TRAINING_DONE   -> training done
 *    KYC_DONE        -> training + documents/KYC done, payment left
 *    COMPLETED       -> no card: the usual Home screen
 *
 *  The training, documents, KYC and payment parts are real: they are read from the server on top of the stage.
 *  All numbers below are placeholders until the real journey is confirmed. Edit them freely.
 */
object PospManualStatus {

    /** ✏️ The state Home shows. */
    val stage: PospStage = PospStage.JUST_REGISTERED

    /**
     * true  = only the mobile registered through this app's Register screen gets [stage];
     *         everyone else sees the usual Home (COMPLETED).
     * false = every logged-in user gets [stage] (handy for trying it with an existing account).
     */
    const val ONLY_FOR_APP_REGISTERED_USER = false

    /** Placeholder: what documents + KYC add to the percentage (50 -> 80 between the stages below). */
    const val DOCS_KYC_SHARE = 30

    /** Placeholder: what the 30 training hours add (20 -> 50 between the stages below). */
    const val TRAINING_SHARE = 30

    /** Placeholder: what the payment adds (80 -> 100). */
    const val PAYMENT_SHARE = 20
}

enum class PospStage(val status: PospStatus) {
    JUST_REGISTERED(
        PospStatus(
            journey = PospJourney.PENDING,
            progressPercent = 20,
            bossCoins = 1000,
        )
    ),
    TRAINING_DONE(
        PospStatus(
            journey = PospJourney.PENDING,
            progressPercent = 50,
            training = PospStepState(PospSetupStepStatus.DONE),
            bossCoins = 1000,
        )
    ),
    KYC_DONE(
        PospStatus(
            journey = PospJourney.PENDING,
            progressPercent = 80,
            training = PospStepState(PospSetupStepStatus.DONE),
            docsKyc = PospStepState(PospSetupStepStatus.DONE),
            bossCoins = 1000,
        )
    ),
    COMPLETED(PospStatus.Completed),
}
