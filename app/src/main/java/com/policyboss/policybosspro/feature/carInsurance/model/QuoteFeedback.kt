package com.policyboss.policybosspro.feature.carInsurance.model

/** The agent's rating of one quote search. The server only knows positive / negative. */
data class QuoteFeedback(
    val customerName: String,
    val crn: Long,
    val searchReferenceNumber: String,
    val isPositive: Boolean
) {
    companion object {
        /** 4 and 5 stars are positive, 1 to 3 negative. */
        fun isPositiveRating(stars: Int): Boolean = stars >= 4
    }
}
