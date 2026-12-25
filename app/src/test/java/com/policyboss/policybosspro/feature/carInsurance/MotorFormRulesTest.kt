package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.otherProductName
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.QuoteFeedbackSubmitter
import com.policyboss.policybosspro.feature.carInsurance.data.repository.toSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.model.MotorFormRules
import com.policyboss.policybosspro.feature.carInsurance.model.PreviousPolicyFields
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorFormRulesTest {

    private val today = LocalDate.of(2026, 12, 25)

    private fun previousPolicy(
        exists: Boolean = true,
        expiry: String = "31-Dec-2026",
        ncb: String = "50",
        claim: Boolean = false,
        tpOnly: Boolean = false
    ) = MotorFormRules.previousPolicy(exists, expiry, "45", ncb, claim, tpOnly, today)

    @Test
    fun `date ranges match the website`() {
        assertEquals(LocalDate.of(2026, 6, 25)..today, MotorFormRules.registrationRange(isNewVehicle = true, today = today))
        assertEquals(
            LocalDate.of(2001, 12, 25)..LocalDate.of(2026, 6, 25),
            MotorFormRules.registrationRange(isNewVehicle = false, today = today)
        )
        assertEquals(LocalDate.of(2026, 8, 27)..LocalDate.of(2027, 2, 25), MotorFormRules.expiryRange(today))
    }

    @Test
    fun `no existing policy is sent as a break-in with a 91 day old expiry`() {
        assertEquals(
            PreviousPolicyFields(
                exists = false,
                expiryDateApi = "2026-09-25",
                insurerId = 0,
                ncb = "0",
                hasClaim = true,
                isBreakin = true
            ),
            previousPolicy(exists = false)
        )
    }

    @Test
    fun `a running policy keeps the agent's NCB and claim`() {
        val policy = previousPolicy()
        assertEquals("50", policy.ncb)
        assertEquals(45, policy.insurerId)
        assertEquals("2026-12-31", policy.expiryDateApi)
        assertFalse(policy.hasClaim)
        assertFalse(policy.isBreakin)
        assertFalse("today is not expired yet", previousPolicy(expiry = "25-Dec-2026").isBreakin)
    }

    @Test
    fun `NCB is lost only after 90 days`() {
        val on90 = previousPolicy(expiry = "26/09/2026")
        assertEquals("50", on90.ncb)
        assertTrue(on90.isBreakin)
        val on91 = previousPolicy(expiry = "25/09/2026")
        assertEquals("0", on91.ncb)
        assertTrue(on91.hasClaim)
    }

    @Test
    fun `TP Only never sends an NCB`() {
        val policy = previousPolicy(tpOnly = true)
        assertEquals("0", policy.ncb)
        assertTrue(policy.hasClaim)
    }

    @Test
    fun `a number of another product is named, the searched product is not`() {
        fun dto(productId: String) = testJson.decodeFromString(
            VehicleInfoResponseDto.serializer(),
            """{"status":"Success","Product_Id":$productId}"""
        )
        assertEquals("Car", dto("1").otherProductName(searchedProductId = 10))
        assertEquals("Commercial Vehicle", dto("12").otherProductName(searchedProductId = 10))
        assertEquals("Bike", dto("10").otherProductName(searchedProductId = 12))
        assertNull(dto("10").otherProductName(searchedProductId = 10))
        assertNull(dto("1").otherProductName())
    }

    private val feedback = QuoteFeedback("Test User", 1001, "SRN-1_2002", isPositive = true)

    @Test
    fun `feedback saves the rating, then the comment, and a retry does not save twice`() = runTest {
        var saves = 0
        val updates = mutableListOf<Pair<String, String>>()
        var updateWorks = false
        val submitter = QuoteFeedbackSubmitter(
            save = { saves++; Resource.Success("id-1") },
            update = { id, remarks ->
                updates += id to remarks
                if (updateWorks) Resource.Success("id-1") else Resource.Error("down")
            }
        )
        assertFalse(submitter.submit(feedback, " good "))
        updateWorks = true
        assertTrue(submitter.submit(feedback, " good "))
        assertEquals(1, saves)
        assertEquals(listOf("id-1" to "good", "id-1" to "good"), updates)

        assertTrue("a comment is optional", submitter.submit(feedback, "  "))
        assertEquals(2, saves)
        assertEquals(2, updates.size)
    }

    @Test
    fun `feedback request carries the search and the rating`() {
        val request = feedback.toSaveRequest(ssId = "0", agentName = "Agent", agentUid = "")
        assertEquals("2002", request.udid)
        assertEquals(1001L, request.crn)
        assertEquals("Positive", request.feedback)
        assertEquals("Negative", feedback.copy(isPositive = false).toSaveRequest("0", "Agent", "").feedback)
    }
}
