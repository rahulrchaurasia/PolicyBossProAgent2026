package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSearchRequest
import com.policyboss.policybosspro.feature.carInsurance.data.repository.CarInsuranceRepository
import com.policyboss.policybosspro.feature.carInsurance.data.repository.InsurerCpaRates
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/** Zextra saving, as on the website: insurer's own CPA price (motor_pb_rates) minus the bundle. */
class InsurerCpaRatesTest {

    private val ratesJson = testJson.parseToJsonElement(
        """{"1":{"9":{"tppd":"100","cpa":"375"},"14":{"tppd":"0","cpa":"0"}},"10":{"6":{"tppd":"0","cpa":"525"}}}"""
    )

    @Test
    fun `rates are read per product and zero prices are left out`() {
        assertEquals(mapOf(9 to 375), InsurerCpaRates.parse(ratesJson, productId = 1))
        assertEquals(mapOf(6 to 525), InsurerCpaRates.parse(ratesJson, productId = 10))
        assertTrue(InsurerCpaRates.parse(ratesJson, productId = 12).isEmpty())
        assertTrue(InsurerCpaRates.parse(testJson.parseToJsonElement("[]"), productId = 1).isEmpty())
    }

    @Test
    fun `only a real saving counts`() {
        assertEquals(50, InsurerCpaRates.saving(insurerCpa = 375, bundlePremium = 325))
        assertNull("same price", InsurerCpaRates.saving(375, 375))
        assertNull("bundle costs more", InsurerCpaRates.saving(315, 350))
        assertNull("no rate for the insurer", InsurerCpaRates.saving(null, 325))
        assertNull("no bundle", InsurerCpaRates.saving(375, 0))
    }

    @Test
    fun `loaded once, and tried again after a failure or a slow answer`() = runTest {
        var calls = 0
        val rates = InsurerCpaRates(productId = 1) {
            when (++calls) {
                1 -> error("no internet")
                2 -> awaitCancellation()
                else -> Response.success(ratesJson)
            }
        }
        assertTrue(rates.get().isEmpty())
        assertTrue(rates.get().isEmpty())
        assertEquals(mapOf(9 to 375), rates.get())
        assertEquals(mapOf(9 to 375), rates.get())
        assertEquals(3, calls)
    }

    private fun repository(rates: suspend () -> Response<JsonElement>) = CarInsuranceRepository(
        object : ThrowingCarInsuranceApi() {
            override suspend fun getMotorPbRates() = rates()
            override suspend fun premiumList(request: PremiumSearchRequest): Response<PremiumListResponseDto> =
                Response.success(
                    testJson.decodeFromString(
                        PremiumListResponseDto.serializer(),
                        """
                        {"Summary":{"Request_Unique_Id":"SRN-1","PB_CRN":1,"Status":"complete","Total":2,"Pending":0,"Success":2,"Fail":0},
                         "Response":[
                          {"Service_Log_Id":1,"Insurer_Id":9,"Insurer":{"Insurer_ID":9,"Insurer_Code":"Reliance"},
                           "Premium_Breakup":{"net_premium":5000,"final_premium":5900,"rsa_cpa_bundle_breakup":{"bundle_net_premium":325}}},
                          {"Service_Log_Id":2,"Insurer_Id":14,"Insurer":{"Insurer_ID":14,"Insurer_Code":"United"},
                           "Premium_Breakup":{"net_premium":6000,"final_premium":7080,"rsa_cpa_bundle_breakup":{"bundle_net_premium":325}}}]}
                        """.trimIndent()
                    )
                )
        },
        testAppDataManager(), testJson, VehicleInfoSessionProvider()
    )

    @Test
    fun `car quotes carry the real saving, never a made-up one`() = runTest {
        val quotes = (repository { Response.success(ratesJson) }.premiumList("SRN-1") as Resource.Success).data.quotes
        assertEquals(listOf(50, null), quotes.map { it.zextraDiscountAmount })
        assertEquals("the price to pay is unchanged", 5325, quotes.first().effectivePremium(isZextraEnabled = true))
    }

    @Test
    fun `car quotes still load when the rates do not`() = runTest {
        val quotes = (repository { error("no internet") }.premiumList("SRN-1") as Resource.Success).data.quotes
        assertEquals(2, quotes.size)
        assertTrue(quotes.all { it.zextraDiscountAmount == null })
    }
}
