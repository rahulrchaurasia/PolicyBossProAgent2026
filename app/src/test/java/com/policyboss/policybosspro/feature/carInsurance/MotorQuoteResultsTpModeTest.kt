package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Results screen and Policy Details for a third-party-only policy. */
class MotorQuoteResultsTpModeTest {

    private fun state(type: PolicyType) = NewCarUiState(
        policyType = type,
        selectedPolicyType = type.displayName,
        selectedModel = DropdownOption("138", "WAGON R"),
        selectedFuel = DropdownOption("1", "PETROL"),
        selectedVariant = DropdownOption("6917", "VXI+"),
        selectedNcb = DropdownOption("0", "0%")
    )

    private val quote = MotorQuote(id = "ARN-1", insurerName = "Bajaj Allianz", finalPremium = 4031, idvValue = 110831)

    @Test
    fun `summary strip drops NCB for TP only`() {
        assertEquals("WAGON R • PETROL • VXI+ • ${PolicyType.TP_ONLY.displayName}", state(PolicyType.TP_ONLY).vehicleSummaryText)
        listOf(PolicyType.OD_ONLY, PolicyType.COMPREHENSIVE).forEach { type ->
            assertTrue(state(type).vehicleSummaryText.endsWith("NCB status: 0%"))
        }
    }

    @Test
    fun `TP policy details have no own damage, discounts, NCB, add-ons or IDV`() {
        val breakup = PolicyBreakupDetails.createSample(quote = quote, uiState = state(PolicyType.TP_ONLY))

        assertNotNull(breakup.baseCoverGroup)
        assertEquals("Loss of or Damage to the Vehicle Insured", breakup.baseCoverGroup?.title)
        assertEquals("N/A", breakup.baseCoverGroup?.formattedTotalAmount)
        assertEquals(listOf("OD Discount" to "₹0"), breakup.baseCoverGroup?.items?.map { it.label to it.formattedAmount })
        assertNull(breakup.baseCoverGroup?.standaloneItem)
        assertNull(breakup.addonGroup)
        assertNull(breakup.vehicleInfo.idv)
        assertNull(breakup.vehicleInfo.newNcb)
        assertEquals("Liability to Third Parties", breakup.thirdPartyGroup.title)

        val labels = listOfNotNull(breakup.thirdPartyGroup, breakup.bundleGroup, breakup.taxesGroup)
            .flatMap { group -> group.items.map { it.label } + listOfNotNull(group.standaloneItem?.label) }
        assertFalse(labels.any { it.contains("Discount") || it.contains("No Claim Bonus") || it.contains("OD") })
    }

    @Test
    fun `comprehensive policy details keep own damage, add-ons, IDV and NCB`() {
        val breakup = PolicyBreakupDetails.createSample(quote = quote, uiState = state(PolicyType.COMPREHENSIVE))

        assertNotNull(breakup.baseCoverGroup)
        assertNotNull(breakup.addonGroup)
        assertEquals(110831, breakup.vehicleInfo.idv)
        assertEquals("20%", breakup.vehicleInfo.newNcb)
        assertEquals("Liability to Third Parties", breakup.thirdPartyGroup.title)
    }

    @Test
    fun `TP fallback total adds up from the remaining groups only`() {
        // finalPremium 0 forces the computed total
        val breakup = PolicyBreakupDetails.createSample(quote = quote.copy(finalPremium = 0), uiState = state(PolicyType.TP_ONLY))
        val net = breakup.thirdPartyGroup.totalAmount + (breakup.bundleGroup?.totalAmount ?: 0)
        assertEquals(net + breakup.taxesGroup.totalAmount, breakup.finalPremium)
    }

    @Test
    fun `TP additional cover summary ignores accessories`() {
        val filter = QuoteFilterState(
            selectedLiabilityCoverIds = setOf("owner_driver_pa"),
            selectedUnNamedPassengerCover = "No",
            electricalAccessoriesAmount = "15000",
            nonElectricalAccessoriesAmount = "20000"
        )
        assertEquals(1, filter.additionalCoverFilterCount)
    }

    @Test
    fun `quote card Additional Cover breakdown shows only active selections and excludes accessories in TP`() {
        val tpState = com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState(
            policyType = PolicyType.TP_ONLY,
            selectedPolicyType = PolicyType.TP_ONLY.displayName,
            appliedQuoteFilter = QuoteFilterState(
                selectedLiabilityCoverIds = setOf(
                    "owner_driver_pa",
                    "paid_driver_liability",
                    "paid_driver_pa",
                    "limited_tp_damage"
                ),
                selectedUnNamedPassengerCover = "₹ 50,000",
                electricalAccessoriesAmount = "15000",
                nonElectricalAccessoriesAmount = "20000"
            )
        )

        assertEquals(
            setOf(
                "owner_driver_pa",
                "paid_driver_liability",
                "paid_driver_pa",
                "limited_tp_damage",
                "unnamed_passenger"
            ),
            tpState.selectedAdditionalCoverBreakdownKeys
        )
        assertFalse(tpState.selectedAdditionalCoverBreakdownKeys.contains("electrical_accessories"))
        assertFalse(tpState.selectedAdditionalCoverBreakdownKeys.contains("non_electrical_accessories"))
    }
}
