package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyBreakupSnapshot
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesMapper
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** "New NCB" in Policy Details: what the new policy earns, not the previous policy's NCB. */
class NewNcbTest {

    private fun state(
        ncb: String,
        hasClaim: Boolean = false,
        type: PolicyType = PolicyType.COMPREHENSIVE,
        entryMode: CarEntryMode = CarEntryMode.entries.first { it != CarEntryMode.NEW_CAR },
        hasExistingPolicy: Boolean = true
    ) = NewCarUiState(
        entryMode = entryMode,
        hasExistingPolicy = hasExistingPolicy,
        policyType = type,
        hasClaim = hasClaim,
        selectedNcb = DropdownOption(ncb, "$ncb%")
    )

    private fun newNcb(state: NewCarUiState): String? = PolicyBreakupDetails.fromQuote(
        MotorQuote(
            id = "ARN-1",
            insurerName = "Shriram General",
            finalPremium = 28632,
            idvValue = 1408052,
            breakupSnapshot = PolicyBreakupSnapshot()
        ),
        state
    ).vehicleInfo.newNcb

    @Test
    fun `a claim shows NA whatever the previous NCB`() {
        listOf("0", "20", "50").forEach { assertEquals("N/A", newNcb(state(it, hasClaim = true))) }
        assertEquals("N/A", newNcb(state("20", hasClaim = true, type = PolicyType.OD_ONLY)))
    }

    @Test
    fun `without a claim NCB moves up one level and stays at 50`() {
        val expected = mapOf("0" to "20%", "20" to "25%", "25" to "35%", "35" to "45%", "45" to "50%", "50" to "50%")
        expected.forEach { (previous, new) -> assertEquals(new, newNcb(state(previous))) }
    }

    @Test
    fun `no previous policy earns no NCB`() {
        assertEquals("0%", newNcb(state("25", entryMode = CarEntryMode.NEW_CAR)))
        assertEquals("0%", newNcb(state("25", hasExistingPolicy = false)))
    }

    @Test
    fun `TP only still hides New NCB`() {
        assertNull(newNcb(state("20", hasClaim = true, type = PolicyType.TP_ONLY)))
    }

    @Test
    fun `compare PDF shows the same New NCB as Policy Details`() {
        listOf(
            state("20"),
            state("20", hasClaim = true),
            state("25", hasExistingPolicy = false),
            state("25", entryMode = CarEntryMode.NEW_CAR),
            state("20", type = PolicyType.TP_ONLY)
        ).forEach { state ->
            val pdfNcb = CompareQuotesMapper.map(emptyList(), state).vehicleInfo.newNcb
            assertEquals(newNcb(state) ?: "N/A", pdfNcb)
        }
    }
}
