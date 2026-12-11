package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListResponseDto
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuotePollEvent
import com.policyboss.policybosspro.feature.carInsurance.model.priceQuotes
import com.policyboss.policybosspro.feature.carInsurance.model.withAlacarteAddons
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Addon_Mode ALACARTE: only the applied add-ons join net premium, GST and final premium. */
@OptIn(ExperimentalCoroutinesApi::class)
class AlacartePricingTest {

    private val road = "addon_road_assist_cover"
    private val consumables = "addon_consumable_cover"
    private val shield = "addon_accident_shield_cover"

    /** Live National Insurance row; the Plan_List prices differ on purpose. */
    private fun national(mode: String? = "ALACARTE", tax: String = "8554.915799999999") = """
        {
          "Service_Log_Unique_Id": "ARN-NATIONAL", "Insurer_Id": 8,
          "Insurer": { "Insurer_Code": "National Insurance", "Insurer_ID": 8 },
          "Premium_Breakup": {
            "own_damage": { "od_basic": 49537.31, "od_disc_ncb": 9907, "od_final_premium": 39630.31 },
            "liability": { "tp_basic": 7897, "tp_final_premium": 7897 },
            "net_premium": 47527.31, "service_tax": $tax, "final_premium": 56082
          },
          "Addon_List": {
            "addon_zero_dep_cover": 8064, "addon_road_assist_cover": 15, "addon_ncb_protection_cover": 2448,
            "addon_engine_protector_cover": 1584, "addon_invoice_price_cover": 2880, "addon_key_lock_cover": 100,
            "addon_consumable_cover": 1728, "addon_daily_allowance_cover": 1000,
            "addon_tyre_coverage_cover": 1000, "addon_personal_belonging_loss_cover": 250
          },
          ${mode?.let { "\"Addon_Mode\": \"$it\"," }.orEmpty()}
          "Plan_List": [ {
            "Plan_Id": 801, "Plan_Name": "Basic",
            "Plan_Addon_Breakup": { "addon_road_assist_cover": 999, "addon_accident_shield_cover": 777 },
            "Full_Premium_Breakup": { "net_premium": 60000, "service_tax": 10800, "final_premium": 70800 }
          } ],
          "Error_Code": ""
        }"""

    private fun buffet(net: Int) = """
        {
          "Service_Log_Unique_Id": "ARN-BUFFET", "Insurer_Id": 6, "Insurer": { "Insurer_Code": "ICICI" },
          "Premium_Breakup": { "net_premium": $net, "service_tax": 1, "final_premium": $net },
          "Addon_List": { "addon_road_assist_cover": 500 }, "Addon_Mode": "BUFFET", "Plan_List": [], "Error_Code": ""
        }"""

    private fun list(vararg rows: String): PremiumQuoteList = testJson.decodeFromString(
        PremiumListResponseDto.serializer(),
        """{ "Summary": { "Request_Unique_Id": "SRN-1", "Status": "complete" }, "Response": [ ${rows.joinToString()} ] }"""
    ).toPremiumQuoteList("SRN-1")

    private fun state(vararg addOns: String, policyType: PolicyType = PolicyType.COMPREHENSIVE) = NewCarUiState(
        policyType = policyType,
        appliedQuoteFilter = QuoteFilterState(selectedAddOnIds = addOns.toSet())
    )

    private fun MotorQuote.details(state: NewCarUiState) = PolicyBreakupDetails.fromQuote(this, state)

    @Test
    fun `two matching add-ons join net, GST and final premium`() {
        val state = state(road, consumables)
        val quote = state.priceQuotes(list(national()).quotes).single()
        val details = quote.details(state)

        assertEquals(49270, quote.finalPremium)
        assertEquals(1743, details.addonGroup!!.totalAmount)
        assertEquals(8869, details.taxesGroup.totalAmount)
        assertEquals(58139, details.finalPremium)
    }

    @Test
    fun `an add-on missing from Addon_List shows NA and adds nothing`() {
        val state = state(road, shield)
        val quote = state.priceQuotes(list(national()).quotes).single()
        val details = quote.details(state)

        assertEquals(47542, quote.finalPremium)
        assertEquals(8558, details.taxesGroup.totalAmount)
        assertEquals(56100, details.finalPremium)
        // Plan_List prices (999 and 777) are ignored
        assertEquals(
            listOf("RoadSide Assistance" to "₹15", "Accident Shield" to "N/A"),
            details.addonGroup!!.items.map { it.label to it.formattedAmount }
        )
    }

    @Test
    fun `no add-ons, no match or TP-only leaves the API price`() {
        val quotes = list(national()).quotes
        assertEquals(47527, quotes.single().finalPremium)
        assertEquals(quotes, state().priceQuotes(quotes))
        assertEquals(quotes, state(shield).priceQuotes(quotes))
        assertEquals(quotes, state(road, policyType = PolicyType.TP_ONLY).priceQuotes(quotes))
    }

    @Test
    fun `basic policy details stay on the API values`() {
        val plain = national().replace(
            "\"net_premium\": 60000, \"service_tax\": 10800, \"final_premium\": 70800",
            "\"net_premium\": 47527.31, \"service_tax\": 8554.9158, \"final_premium\": 56082"
        )
        val details = state().priceQuotes(list(plain).quotes).single().details(state())
        assertNull(details.addonGroup)
        assertEquals(8555, details.taxesGroup.totalAmount)
        assertEquals(56082, details.finalPremium)
    }

    @Test
    fun `an unknown or missing mode is not priced`() {
        listOf("OTHER", null).forEach { mode ->
            val quotes = list(national(mode)).quotes
            assertEquals(quotes, state(road, consumables).priceQuotes(quotes))
            // Other modes keep every price source
            assertEquals(777, quotes.single().addonPrices[shield])
        }
        val spaced = list(national(" alacarte ")).quotes
        assertEquals(49270, state(road, consumables).priceQuotes(spaced).single().finalPremium)
    }

    @Test
    fun `missing service_tax leaves the quote unchanged`() {
        val quotes = list(national(tax = "null")).quotes
        assertEquals(quotes, state(road).priceQuotes(quotes))
    }

    @Test
    fun `pricing twice adds the add-ons once`() {
        val once = list(national()).quotes.single().withAlacarteAddons(setOf(road, consumables))
        assertEquals(once, once.withAlacarteAddons(setOf(road, consumables)))
    }

    @Test
    fun `order and recommended use the price with add-ons`() {
        val quotes = list(national(), buffet(48000)).quotes
        assertEquals(listOf("ARN-NATIONAL", "ARN-BUFFET"), quotes.map { it.id })

        val state = state(road, consumables)
        val priced = state.copy(quotes = state.priceQuotes(quotes))
        assertEquals(listOf("ARN-BUFFET", "ARN-NATIONAL"), priced.quotes.map { it.id })
        assertEquals("ARN-BUFFET", priced.recommendedQuote?.id)
        assertEquals(48000, priced.minPremium)
    }

    @Test
    fun `applying add-ons reprices every poll once, and clearing them restores the API price`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val repo = object : FakeCarInsuranceRepository(
                premiumPollEvents = {
                    flow {
                        emit(PremiumQuotePollEvent.Update(list(national()), PremiumPollStatus.POLLING))
                        emit(PremiumQuotePollEvent.Update(list(national()), PremiumPollStatus.COMPLETE))
                    }
                }
            ) {
                override suspend fun saveAddonFilter(
                    searchReferenceNumber: String,
                    selectedAddOnIds: Set<String>
                ): Resource<Long> = Resource.Success(1L)
            }
            val vm = NewCarViewModel(repo)
            fun shown() = vm.uiState.value.quotes.single()

            vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
            advanceUntilIdle()
            vm.onAction(NewCarAction.OnGetQuotesClick)
            advanceUntilIdle()
            assertEquals(47527, shown().finalPremium)

            vm.onAction(NewCarAction.OnToggleDraftAddOn(road))
            vm.onAction(NewCarAction.OnToggleDraftAddOn(consumables))
            vm.onAction(NewCarAction.ApplyFilter)
            advanceUntilIdle()
            assertEquals(49270, shown().finalPremium)
            assertEquals(58139, shown().details(vm.uiState.value).finalPremium)

            // Cancelling an edit comes back with the add-on price
            vm.onAction(NewCarAction.OnEditVehicleClick)
            vm.onAction(NewCarAction.OnCancelEditFromResults)
            assertEquals(49270, shown().finalPremium)

            vm.onAction(NewCarAction.OnToggleDraftAddOn(road))
            vm.onAction(NewCarAction.OnToggleDraftAddOn(consumables))
            vm.onAction(NewCarAction.ApplyFilter)
            advanceUntilIdle()
            assertEquals(47527, shown().finalPremium)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
