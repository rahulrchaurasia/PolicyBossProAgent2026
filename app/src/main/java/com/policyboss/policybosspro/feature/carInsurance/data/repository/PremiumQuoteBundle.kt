package com.policyboss.policybosspro.feature.carInsurance.data.repository

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarPremiumInput
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateInput
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuotePollEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The three quote APIs, always run together and in this order:
 *
 *   1. `premium_initiate`  -> search reference (`Summary.Request_Unique_Id`)
 *   2. `premium_summary`   -> insurer progress, called once; a failure is logged, not fatal
 *   3. `premium_list_db`   -> polled via [CarInsuranceRepository.pollPremiumQuotes]
 *                             (same merge / stop / timeout rules as the first screen load)
 *
 * Every quote refresh (Get Quotes, variant change, later IDV / add-on / CPA changes) runs this
 * bundle. The flow is cold and cancellable: collecting it again starts a fresh run, and
 * cancelling the collector stops the in-flight call and any polling delay.
 */
class PremiumQuoteBundle(private val repository: CarInsuranceRepository) {

    /** Renewal / registered car: premium_initiate from the vahan lookup + form. */
    fun run(input: PremiumInitiateInput): Flow<PremiumQuoteBundleEvent> =
        runWith { repository.premiumInitiate(input) }

    /** New car (no registration number): premium_initiate from the form only. */
    fun runNewCar(input: NewCarPremiumInput): Flow<PremiumQuoteBundleEvent> =
        runWith { repository.premiumInitiateNewCar(input) }

    /** Steps 1-3; only the premium_initiate call differs between renewal and new car. */
    private fun runWith(
        premiumInitiate: suspend () -> Resource<PremiumInitiateResult>
    ): Flow<PremiumQuoteBundleEvent> = flow {
        // 1. premium_initiate
        val initiate = try {
            premiumInitiate()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
        val result = when (initiate) {
            is Resource.Success -> initiate.data
            is Resource.Error -> {
                if (initiate.isValidation) {
                    emit(
                        PremiumQuoteBundleEvent.ValidationFailed(
                            title = initiate.title ?: MotorQuoteMessages.TITLE_VALIDATION,
                            message = initiate.message,
                            referenceToken = initiate.referenceToken
                        )
                    )
                } else {
                    emit(PremiumQuoteBundleEvent.Failed(PremiumQuoteBundleEvent.Step.INITIATE, initiate.appError))
                }
                return@flow
            }
        }
        val searchReference = result.requestUniqueId
        if (searchReference.isBlank()) {
            emit(
                PremiumQuoteBundleEvent.Failed(
                    PremiumQuoteBundleEvent.Step.INITIATE,
                    ErrorMessages.of(ErrorKind.BAD_RESPONSE)
                )
            )
            return@flow
        }
        emit(PremiumQuoteBundleEvent.Initiated(result))

        // 2. premium_summary (progress only; the plans come from premium_list_db)
        val summary = try {
            repository.premiumSummary(searchReference)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
        when (summary) {
            is Resource.Success -> emit(PremiumQuoteBundleEvent.Summary(summary.data))
            is Resource.Error -> VehicleApiLogger.e("premium_summary failed, continuing to premium_list_db: ${summary.message}")
        }

        // 3. premium_list_db polling
        repository.pollPremiumQuotes(searchReference).collect { event ->
            when (event) {
                is PremiumQuotePollEvent.Update ->
                    emit(PremiumQuoteBundleEvent.Quotes(event.quotes, event.status))
                is PremiumQuotePollEvent.Failed ->
                    emit(PremiumQuoteBundleEvent.Failed(PremiumQuoteBundleEvent.Step.LIST, event.error))
            }
        }
    }
}

sealed interface PremiumQuoteBundleEvent {
    /** premium_initiate succeeded with a search reference. */
    data class Initiated(val result: PremiumInitiateResult) : PremiumQuoteBundleEvent
    /** premium_summary progress (emitted at most once per run). */
    data class Summary(val progress: PremiumProgress) : PremiumQuoteBundleEvent
    /** One merged premium_list_db snapshot. */
    data class Quotes(val list: PremiumQuoteList, val status: PremiumPollStatus) : PremiumQuoteBundleEvent
    /** The run stopped at [step]. SUMMARY is never emitted: its failure does not stop the run. */
    data class Failed(val step: Step, val error: AppError) : PremiumQuoteBundleEvent {
        val message: String get() = error.message
    }
    /** Business rule validation error on `premium_initiate` ("Status": "VALIDATION"). */
    data class ValidationFailed(
        val title: String,
        val message: String,
        val referenceToken: String? = null
    ) : PremiumQuoteBundleEvent

    enum class Step { INITIATE, SUMMARY, LIST }
}
