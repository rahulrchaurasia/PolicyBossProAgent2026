package com.policyboss.policybosspro.feature.home.util

/**
 * Who sees the Home "Complete POSP set up" card.
 *
 * TODO(before release): TEMPORARY local rule. The server will decide who sees the card
 * (and send its status); replace this with that decision and remove
 * AppDataManager.pendingPospSetupMobile. Memory note: "posp-setup-card-local-flag".
 *
 * Rule for now: show it when the logged-in mobile is the one registered through this app's
 * Register screen. Comparing numbers (not a yes/no flag) keeps it from showing for someone
 * else who logs in on the same phone.
 */
object PospSetupVisibility {

    fun shouldShow(loggedInMobile: String, registeredMobile: String): Boolean {
        val loggedIn = normalize(loggedInMobile)
        val registered = normalize(registeredMobile)
        return registered.isNotEmpty() && loggedIn == registered
    }

    /** Last 10 digits, so "+91 98765 43210" and "9876543210" match. */
    private fun normalize(mobile: String): String {
        val digits = mobile.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else ""
    }
}
