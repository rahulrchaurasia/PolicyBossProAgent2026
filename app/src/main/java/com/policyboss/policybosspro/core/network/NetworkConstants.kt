package com.policyboss.policybosspro.core.network

/**
 * Global Network Constants for API communication across PolicyBoss Pro.
 * Single source of truth for base URLs, tokens, and network configurations.
 */
object NetworkConstants {

    /**
     * Horizon Base API URL.
     * Note: Retrofit requires the base URL to end with a trailing slash '/'.
     */
    const val BASE_URL = "https://horizon.policyboss.com:5443/"

    /**
     * Quote / vehicle API host. horizon.policyboss.com permanently redirects (HTTP 308)
     * these endpoints here, so they are called directly to avoid the extra hop.
     */
    const val QUOTE_API_BASE_URL = "https://api.policyboss.com:5443/"

    /**
     * Default authentication/authorization header token for Horizon services.
     */
    const val DEFAULT_TOKEN = "1234567890"

    // =========================================================================
    // Vehicle & Quote Security Credentials (Shared across Quote & Vahan APIs)
    // =========================================================================
    /**
     * Fixed secret key for PolicyBoss vehicle & quote lookup services.
     */
    const val SECRET_KEY = "SECRET-HZ07QRWY-JIBT-XRMQ-ZP95-J0RWP3DYRACW"

    /**
     * Fixed client key for PolicyBoss vehicle & quote lookup services.
     */
    const val CLIENT_KEY = "CLIENT-CNTP6NYE-CU9N-DUZW-CSPI-SH1IS4DOVHB9"

    /**
     * Primary active SESSION_ID used across all quote request bodies.
     * Easily modify this value here whenever a new daily/session key is issued.
     */
   // const val SESSION_ID = "mrdj4tDaJgf6lko-AbZVjH95Us86lqRP"
    const val SESSION_ID = "y0YUZRGNHstFqnXlYzR7J8ucfnHxbJbz"

    // =========================================================================
    // Client identity sent on EVERY quote / vehicle API call (QUOTE_API_BASE_URL host).
    // Added in one place by QuoteRequestIdentityInterceptor: `source` + `device_id`
    // go into the JSON body of POST calls and into the query of GET calls.
    // =========================================================================
    /** `source` for every quote / vehicle API call. */
    const val QUOTE_SOURCE = "PB-BETA-MOBILE"

    /** Hardcoded test `device_id`; sent only when [USE_HARDCODED_DEVICE_ID] is true. */
    const val HARDCODED_DEVICE_ID = "bdc7764932a19615"

    /**
     * false: send this phone's real id (ANDROID_ID via DeviceIdProvider).
     * true: send [HARDCODED_DEVICE_ID] on every call.
     */
    const val USE_HARDCODED_DEVICE_ID = false

    /**
     * Network request timeouts in seconds.
     */
    const val CONNECT_TIMEOUT_SECONDS = 30L
    const val READ_TIMEOUT_SECONDS = 30L
    const val WRITE_TIMEOUT_SECONDS = 30L
}

