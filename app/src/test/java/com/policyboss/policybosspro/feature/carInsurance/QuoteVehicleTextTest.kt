package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import org.junit.Assert.assertEquals
import org.junit.Test

/** Vehicle texts on the car quote page come from the search only, never from sample values. */
class QuoteVehicleTextTest {

    @Test
    fun `quote without a number shows the RTO code, not the server's id`() {
        val state = NewCarUiState(
            entryMode = CarEntryMode.WITHOUT_CAR_NUMBER,
            selectedRto = DropdownOption("579", "MH01 - Mumbai-Tardeo"),
            selectedRtoItem = RtoItem(579, "MH01", "Mumbai-Tardeo", "A")
        )
        assertEquals("MH-01", state.formattedRegistrationNumber)
        assertEquals("MH-01", state.copy(selectedRtoItem = null).formattedRegistrationNumber)
    }

    @Test
    fun `RTO code is written as on the website`() {
        assertEquals("MH-01", RtoItem(579, "MH01", "Mumbai-Tardeo", "A").codeWithHyphen)
        assertEquals("HP-123", RtoItem(1, "HP123", "").codeWithHyphen)
        assertEquals("MH-01", RtoItem(1, "MH-01", "").codeWithHyphen)
        assertEquals("", RtoItem(1, "", "").codeWithHyphen)
    }

    @Test
    fun `missing vehicle details stay empty`() {
        val state = NewCarUiState()
        assertEquals("", state.formattedVehicleTitle)
        assertEquals("", state.formattedVehicleSubtitle)
        assertEquals("", state.vahanDescriptionText)
        assertEquals("Comprehensive • NCB status: 0%", state.vehicleSummaryText)
        assertEquals("PETROL", state.copy(fuel = "PETROL").formattedVehicleSubtitle)
    }

    @Test
    fun `quote without a server breakup shows only its own values in Policy Details`() {
        val quote = MotorQuote(id = "1", insurerName = "Zuno", insurerLogoType = "", finalPremium = 4313, idvValue = 212175)
        val details = PolicyBreakupDetails.fromQuote(quote, NewCarUiState(make = "MARUTI", model = "SWIFT"))
        assertEquals("Zuno", details.insurerName)
        assertEquals("MARUTI, SWIFT", details.vehicleInfo.carModel)
        assertEquals("", details.vehicleInfo.regDate)
        assertEquals(4313, details.finalPremium)
        assertEquals(0, details.thirdPartyGroup.totalAmount)
        assertEquals(0, details.taxesGroup.totalAmount)
    }

    @Test
    fun `no quote means empty Policy Details, not a sample policy`() {
        val details = PolicyBreakupDetails.fromQuote(null, null)
        assertEquals("", details.insurerName)
        assertEquals("", details.vehicleInfo.carModel)
        assertEquals(0, details.finalPremium)
    }

    @Test
    fun `earnings are zero until the server sends them`() {
        val quote = MotorQuote(id = "1", insurerName = "Zuno", insurerLogoType = "", finalPremium = 4313)
        assertEquals(0, quote.totalEarnings)
        assertEquals(0, quote.earningsBreakdown.total)
        assertEquals("", quote.earningsBreakdown.specialDealTitle)
    }

    @Test
    fun `bike and CV start without a fuel`() {
        assertEquals("", BikeUiState().fuel)
        assertEquals("", CvUiState().displayFuel)
    }
}
