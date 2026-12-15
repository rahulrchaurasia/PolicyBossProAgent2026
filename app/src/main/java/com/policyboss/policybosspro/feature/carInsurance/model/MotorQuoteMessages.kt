package com.policyboss.policybosspro.feature.carInsurance.model

/**
 * Every user-facing text of the car insurance quote flow that is not a network/server error
 * (those live in [com.policyboss.policybosspro.core.network.ErrorMessages]).
 */
object MotorQuoteMessages {

    // Screen titles used when an error has no title of its own
    const val TITLE_FETCH_QUOTES = "Unable to fetch quotes"
    const val TITLE_FETCH_CAR_DETAILS = "Unable to fetch car details"
    const val TITLE_UPDATE_QUOTES = "Quotes couldn't be updated"
    const val TITLE_VALIDATION = "Quote Validation Notice"

    // Quote results
    const val NO_QUOTES_AVAILABLE = "No quotes are available for these details. Please review and try again."
    const val NEW_CAR_DETAILS_MISSING = "Please select the car variant and RTO again, then get quotes."
    const val QUOTES_EXPIRED = "Your quotes have expired. Please fetch them again."
    const val QUOTES_UPDATED = "Quotes updated"
    const val SELECTIONS_SAVED_RETRY = "Your selections are saved. Tap Retry to fetch quotes for them."
    const val CHANGE_SELECTIONS = "Please change your selections and try again."
    const val VARIANTS_LOAD_FAILED = "Couldn't load variants."
    const val COMPARE_LIMIT = "You can compare up to 3 quotes at a time."
    const val FEEDBACK_THANKS = "Thank you for your feedback!"
    const val CPA_SETTINGS_OPENED = "Personal Accident Cover settings opened"

    // Offline / server down on the results screen (real quotes only, never sample data)
    const val TITLE_OFFLINE = "You're offline"
    const val OFFLINE_AUTO_RETRY = "Your selections are saved. Quotes load as soon as you're back online."
    const val OFFLINE_ACTION_BLOCKED = "You're offline. Connect to the internet to continue."
    const val PULL_TO_RETRY_HINT = "or pull down to retry"
    const val POLLING_PAUSED_OFFLINE = "Paused while you're offline. More quotes load when you're back online."
    const val POLLING_STOPPED_SERVER = "Some insurers didn't respond. Tap Retry to check again."

    // Form
    const val FILL_MANDATORY_FIELDS = "Please fill all mandatory fields and give consent"
    const val VALIDATION_FALLBACK = "Please review your details and try again."

    // CPA notice under the toggle
    const val CPA_NOTICE_ZEXTRA = "Special Zextra Bundle (CPA + RSA) included"
    const val CPA_NOTICE_INSURER = "Insurer CPA included"
    const val CPA_NOTICE_NONE = "CPA: Don't have Personal Accident cover"

    fun cpaNotice(option: CpaCoverageOption): String = when (option) {
        CpaCoverageOption.ZEXTRA_SWITCH -> CPA_NOTICE_ZEXTRA
        CpaCoverageOption.INSURER_CPA -> CPA_NOTICE_INSURER
        CpaCoverageOption.NO_CPA -> CPA_NOTICE_NONE
    }

    fun vehicleNotFound(registrationNumber: String): String =
        "We couldn't find vehicle details for $registrationNumber. Please enter the car details manually."
}
