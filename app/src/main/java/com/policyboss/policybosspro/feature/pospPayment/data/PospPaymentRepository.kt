package com.policyboss.policybosspro.feature.pospPayment.data

import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.core.repository.posp.at
import com.policyboss.policybosspro.core.repository.posp.callPosp
import com.policyboss.policybosspro.core.repository.posp.text
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospOnboardingMapper
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospPayment.model.PospPayment
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import javax.inject.Inject
import javax.inject.Singleton

/** Only reads the payment. The website and Razorpay tell the server about it; the app never does. */
interface PospPaymentRepository {
    suspend fun getPayment(): PospResult<PospPayment>
}

@Singleton
class PospPaymentRepositoryImpl internal constructor(
    private val api: PospOnboardingApi,
    private val currentUser: suspend () -> PospUser,
) : PospPaymentRepository {

    @Inject
    constructor(api: PospOnboardingApi, appDataManager: AppDataManager) : this(
        api = api,
        currentUser = { PospUser(ssId = appDataManager.getUserSsId(), mobile = appDataManager.getUserMobile()) },
    )

    override suspend fun getPayment(): PospResult<PospPayment> {
        val login = currentUser()
        return callPosp(
            api = api,
            user = login,
            request = { getUserStatus(it.ssId) },
            read = { body ->
                val user = body.at("data")
                val status = PospPaymentMapper.status(user)
                when {
                    !PospOnboardingMapper.hasStatus(body) -> badResponse()
                    // Without a POSP record the website's page would create one, so it must not be opened
                    !PospOnboardingMapper.isSuccess(body) -> PospResult.Rejected(PospRejection.POSP_NOT_FOUND)
                    status == PospPaymentStatus.UNKNOWN -> badResponse()
                    else -> PospResult.Success(
                        PospPayment(
                            status = status,
                            name = listOf("First_Name", "Middle_Name", "Last_Name")
                                .map { user.text(it) }.filter { it.isNotEmpty() }.joinToString(" "),
                            ssId = login.ssId,
                            paymentId = user.text("PayId"),
                        )
                    )
                }
            },
        )
    }

    private fun badResponse() = PospResult.Failed(ErrorMessages.of(ErrorKind.BAD_RESPONSE))
}
