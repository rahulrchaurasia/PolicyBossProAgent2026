package com.policyboss.policybosspro.core.constant

/**
 * Centralized URL constants for the Sync Contacts onboarding & consent flow.
 */
object SyncContactUrls {
    const val SYNC_CONTACTS_INFO = "https://www.policyboss.com/sync-contacts-info"
    const val TERMS_AND_CONDITIONS = LegalUrls.TERMS_AND_CONDITIONS
    const val PRIVACY_POLICY = "https://www.policyboss.com/privacy-policy-policyboss-pro"

    /** Fallback base for the Sync Contact dashboard when user-constant gives no `LeadDashUrl`. */
    const val SYNC_CONTACTS_DASHBOARD = "https://www.policyboss.com/sync-contacts-dashboard"

    // Fixed product parameters of the fallback dashboard URL (same as the server's LeadDashUrl).
    const val DASHBOARD_SUB_FBA_ID = "0"
    const val DASHBOARD_IS_PAID = "yes"
    const val DASHBOARD_VERSION = "0307"
    const val DASHBOARD_PRODUCT_ID = "43"
}

