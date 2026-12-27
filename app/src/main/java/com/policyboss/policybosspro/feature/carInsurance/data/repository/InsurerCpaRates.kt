package com.policyboss.policybosspro.feature.carInsurance.data.repository

import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import retrofit2.Response

/**
 * Insurers' own CPA prices, used only to show what the Zextra bundle saves. Same source as the
 * website: GET https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json
 *
 * Kept in memory once loaded. When they can't be loaded [get] is empty and no saving is shown;
 * the next call tries again.
 */
class InsurerCpaRates(
    private val productId: Int,
    private val fetch: suspend () -> Response<JsonElement>
) {
    private val cached = AtomicReference<Map<Int, Int>>(emptyMap())

    suspend fun get(): Map<Int, Int> {
        cached.get().takeIf { it.isNotEmpty() }?.let { return it }
        val loaded = try {
            withTimeoutOrNull(LOAD_TIMEOUT) { fetch().body() }?.let { parse(it, productId) }.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyMap()
        }
        if (loaded.isNotEmpty()) cached.set(loaded)
        return loaded
    }

    companion object {
        const val URL = "https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json"

        /** The quotes never wait longer than this for the rates. */
        private val LOAD_TIMEOUT = 3.seconds

        /** `{"1": {"9": {"cpa": "375"}}}` -> insurer id to CPA price; insurers without a price are left out. */
        fun parse(body: JsonElement, productId: Int): Map<Int, Int> {
            val insurers = (body as? JsonObject)?.get(productId.toString()) as? JsonObject ?: return emptyMap()
            return buildMap {
                insurers.forEach { (id, rates) ->
                    val cpa = ((rates as? JsonObject)?.get("cpa") as? JsonPrimitive)?.doubleOrNull?.roundToInt() ?: 0
                    val insurerId = id.toIntOrNull()
                    if (insurerId != null && cpa > 0) put(insurerId, cpa)
                }
            }
        }

        /** What the Zextra bundle saves over the insurer's own CPA; null when it saves nothing. */
        fun saving(insurerCpa: Int?, bundlePremium: Int): Int? =
            if (insurerCpa != null && bundlePremium > 0 && insurerCpa > bundlePremium) insurerCpa - bundlePremium else null
    }
}
