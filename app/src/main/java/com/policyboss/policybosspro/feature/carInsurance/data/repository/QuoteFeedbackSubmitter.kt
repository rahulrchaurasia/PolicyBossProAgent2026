package com.policyboss.policybosspro.feature.carInsurance.data.repository

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * Sends the agent's rating of the Bike / Commercial Vehicle quotes: the rating first
 * (`pb_feedbacks/save`), then the comment, if any (`pb_feedbacks/update`). A rating already saved
 * is remembered, so trying again only sends the comment.
 */
class QuoteFeedbackSubmitter(
    private val save: suspend (QuoteFeedback) -> Resource<String>,
    private val update: suspend (feedbackId: String, remarks: String) -> Resource<String>
) {
    private var savedFeedback: Pair<QuoteFeedback, String>? = null

    /** True only when the server confirmed everything. */
    suspend fun submit(feedback: QuoteFeedback, remarks: String): Boolean {
        val feedbackId = savedFeedback?.takeIf { it.first == feedback }?.second
            ?: when (val saved = save(feedback)) {
                is Resource.Success -> saved.data.also { savedFeedback = feedback to it }
                is Resource.Error -> return false
            }
        val cleanRemarks = remarks.trim()
        if (cleanRemarks.isNotEmpty() && update(feedbackId, cleanRemarks) is Resource.Error) return false
        savedFeedback = null
        return true
    }
}

fun QuoteFeedback.toSaveRequest(ssId: String, agentName: String, agentUid: String) = QuoteFeedbackSaveRequest(
    customerName = customerName,
    crn = crn,
    udid = searchReferenceNumber.split("_").getOrNull(1).orEmpty(),
    ssId = ssId.trim().toIntOrNull() ?: 0,
    agentName = agentName,
    agentUid = agentUid,
    feedback = if (isPositive) "Positive" else "Negative"
)

/** Runs a `pb_feedbacks` call; an error unless the server answered `Status = SUCCESS`. */
suspend fun quoteFeedbackCall(
    call: suspend () -> Response<QuoteFeedbackResponseDto>
): Resource<String> = withContext(Dispatchers.IO) {
    try {
        val response = call()
        val body = response.body()
        when {
            !response.isSuccessful -> ErrorMessages.forHttpCode(response.code()).toResourceError()
            !body?.status.equals("SUCCESS", ignoreCase = true) ->
                Resource.Error(MotorQuoteMessages.FEEDBACK_FAILED)
            else -> Resource.Success(body?.data.orEmpty())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ErrorMessages.forThrowable(e).toResourceError()
    }
}
