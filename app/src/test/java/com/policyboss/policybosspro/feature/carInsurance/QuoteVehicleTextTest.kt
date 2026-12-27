package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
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
        assertEquals("RTO: MH01", state.formattedRegistrationNumber)
        assertEquals("RTO: MH01", state.copy(selectedRtoItem = null).formattedRegistrationNumber)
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
}
