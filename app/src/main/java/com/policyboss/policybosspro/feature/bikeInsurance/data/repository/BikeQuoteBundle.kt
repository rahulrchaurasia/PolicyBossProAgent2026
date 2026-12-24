package com.policyboss.policybosspro.feature.bikeInsurance.data.repository

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteList
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuotePollEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeRenewPremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikePremiumInput
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class BikeQuoteBundle(private val repository: BikeInsuranceRepository) {

    fun runRenew(input: BikeRenewPremiumInput): Flow<BikeQuoteBundleEvent> =
        runWith { repository.premiumInitiateRenew(input) }

    fun runNewBike(input: NewBikePremiumInput): Flow<BikeQuoteBundleEvent> =
        runWith { repository.premiumInitiateNewBike(input) }

    private fun runWith(
        premiumInitiate: suspend () -> Resource<PremiumInitiateResult>
    ): Flow<BikeQuoteBundleEvent> = flow {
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
                        BikeQuoteBundleEvent.ValidationFailed(
                            title = initiate.title ?: MotorQuoteMessages.TITLE_VALIDATION,
                            message = initiate.message,
                            referenceToken = initiate.referenceToken
                        )
                    )
                } else {
                    emit(BikeQuoteBundleEvent.Failed(BikeQuoteBundleEvent.Step.INITIATE, initiate.appError))
                }
                return@flow
            }
        }
        val searchReference = result.requestUniqueId
        if (searchReference.isBlank()) {
            emit(BikeQuoteBundleEvent.Failed(BikeQuoteBundleEvent.Step.INITIATE, ErrorMessages.of(ErrorKind.BAD_RESPONSE)))
            return@flow
        }
        emit(BikeQuoteBundleEvent.Initiated(result))

        val summary = try {
            repository.premiumSummary(searchReference)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorMessages.forThrowable(e).toResourceError()
        }
        if (summary is Resource.Success) {
            emit(BikeQuoteBundleEvent.Summary(summary.data))
        }

        repository.pollPremiumQuotes(searchReference).collect { event ->
            when (event) {
                is BikeQuotePollEvent.Update -> emit(BikeQuoteBundleEvent.Quotes(event.quotes, event.status))
                is BikeQuotePollEvent.Failed -> emit(BikeQuoteBundleEvent.Failed(BikeQuoteBundleEvent.Step.LIST, event.error))
            }
        }
    }
}

sealed interface BikeQuoteBundleEvent {
    enum class Step { INITIATE, SUMMARY, LIST }

    data class Initiated(val result: PremiumInitiateResult) : BikeQuoteBundleEvent
    data class Summary(val progress: PremiumProgress) : BikeQuoteBundleEvent
    data class Quotes(val list: BikeQuoteList, val status: PremiumPollStatus) : BikeQuoteBundleEvent
    data class ValidationFailed(
        val title: String,
        val message: String,
        val referenceToken: String? = null
    ) : BikeQuoteBundleEvent

    data class Failed(val step: Step, val error: AppError) : BikeQuoteBundleEvent
}
