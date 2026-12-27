package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import retrofit2.Response

/** One POSP call for [user]: sends nothing without a login, and turns every failure into a [PospResult]. */
internal suspend fun <T> callPosp(
    api: PospOnboardingApi,
    user: PospUser,
    request: suspend PospOnboardingApi.(PospUser) -> Response<JsonElement>,
    read: (JsonElement) -> PospResult<T>,
): PospResult<T> {
    if (user.ssId.isBlank() || user.ssId == "0" || user.mobile.isBlank()) {
        return PospResult.Rejected(PospRejection.NOT_SIGNED_IN)
    }
    return try {
        val response = api.request(user)
        val body = response.body()
        if (response.isSuccessful && body != null) read(body)
        else PospResult.Failed(ErrorMessages.forHttpCode(response.code()))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        PospResult.Failed(ErrorMessages.forThrowable(e))
    }
}
