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
import com.policyboss.policybosspro.feature.carInsurance.model.withBuffetPlan
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Addon_Mode BUFFET: the plan closest to the applied add-ons prices the quote, extras included. */
@OptIn(ExperimentalCoroutinesApi::class)
class BuffetPricingTest {

    private val zeroDep = "addon_zero_dep_cover"
    private val road = "addon_road_assist_cover"
    private val engine = "addon_engine_protector_cover"
    private val consumables = "addon_consumable_cover"
    private val key = "addon_key_lock_cover"
    private val tyre = "addon_tyre_coverage_cover"
    private val invoice = "addon_invoice_price_cover"
    private val belongings = "addon_personal_belonging_loss_cover"

    private val breakup = """
        { "own_damage": { "od_final_premium": 1816.16 }, "liability": { "tp_final_premium": 7897 },
          "net_premium": 9713.159999999996, "service_tax": 1748.3687999999993, "final_premium": 11462 }"""

    private fun plan(id: Int, name: String, premium: Double?, vararg addOns: Pair<String, Int>, full: String? = breakup) = """
        { "Plan_Id": $id, "Plan_Name": "$name", "Proposal_Url": "https://example.test/$id",
          "Plan_Addon_Breakup": { ${addOns.joinToString { "\"${it.first}\": ${it.second}" }} },
          "Plan_Addon_Premium": $premium, "Full_Premium_Breakup": $full }"""

    /** Addon_List is priced differently from every plan on purpose. */
    private fun row(vararg plans: String, insurerId: Int = 4, mode: String = "BUFFET") = """
        { "Service_Log_Unique_Id": "ARN-$insurerId", "Insurer_Id": $insurerId,
          "Insurer": { "Insurer_Code": "Insurer $insurerId" }, "Premium_Breakup": $breakup,
          "Addon_List": { "$zeroDep": 3278, "$road": 4444, "$engine": 5555 }, "Addon_Mode": "$mode",
          "Plan_List": [ ${plans.joinToString()} ], "Error_Code": "" }"""

    private val basic = plan(401, "Basic", 0.0)
    private val plan407 = plan(407, "ZD-CN-E", 4753.62, zeroDep to 1585, engine to 1585, consumables to 1585)
    private val plan408 = plan(408, "ZD-CN-T", 5296.91, zeroDep to 1766, consumables to 1766, tyre to 1766)
    private val plan409 = plan(
        409, "ZD-C-E-T", 6111.8, zeroDep to 1528, engine to 1528, consumables to 1528, tyre to 1528
    )
    private val plan410 = plan(
        410, "Z-C-E-T-R", 7470.0,
        zeroDep to 1494, engine to 1494, invoice to 1494, consumables to 1494, tyre to 1494
    )
    private val future = row(basic, plan(405, "STZDP", 0.0), plan(406, "ZD-CNS", 0.0), plan407, plan408, plan409, plan410)
    private val icici = row(
        plan(601, "Basic", 0.0),
        plan(604, "ZD+CC+RSA+KL+PBL", 8199.0, consumables to 1639, key to 100, belongings to 500, road to 879, zeroDep to 5081),
        insurerId = 6
    )
    private val bajaj = row(plan(25, "Basic", 87.0, key to 87), insurerId = 1)

    private fun list(vararg rows: String): PremiumQuoteList = testJson.decodeFromString(
        PremiumListResponseDto.serializer(),
        """{ "Summary": { "Request_Unique_Id": "SRN-1", "Status": "complete" }, "Response": [ ${rows.joinToString()} ] }"""
    ).toPremiumQuoteList("SRN-1")

    private fun state(vararg addOns: String, policyType: PolicyType = PolicyType.COMPREHENSIVE) = NewCarUiState(
        policyType = policyType,
        appliedQuoteFilter = QuoteFilterState(selectedAddOnIds = addOns.toSet())
    )

    private fun price(row: String, vararg addOns: String) = state(*addOns).priceQuotes(list(row).quotes).single()

    private fun MotorQuote.details(vararg addOns: String) = PolicyBreakupDetails.fromQuote(this, state(*addOns))

    private fun MotorQuote.extras() = buffetSelection!!.extraAddOns.map { it.name to it.price }

    private fun check(quote: MotorQuote, addOns: Array<String>, plan: String, net: Int, gst: Int, final: Int) {
        val details = quote.details(*addOns)
        assertEquals(plan, quote.planName)
        assertEquals(plan, details.vehicleInfo.planName)
        assertEquals(net, quote.finalPremium)
        assertEquals(gst, details.taxesGroup.totalAmount)
        assertEquals(final, details.finalPremium)
    }

    @Test
    fun `equal matches take the cheapest plan`() {
        val selected = arrayOf(zeroDep, road, engine, consumables)
        val quote = price(future, *selected)

        check(quote, selected, "ZD-CN-E", 14467, 2604, 17071)
        assertEquals("https://example.test/407", quote.buyNowUrl)
        assertEquals("ARN-4", quote.id)
        assertEquals(emptyList<Any>(), quote.extras())
        val addons = quote.details(*selected).addonGroup!!
        // Plan_Addon_Premium 4753.62, not the rounded rows (4755) or Addon_List
        assertEquals(4754, addons.totalAmount)
        assertEquals(
            listOf(
                "Zero Depreciation" to "₹1,585",
                "RoadSide Assistance" to "N/A",
                "Engine Protection" to "₹1,585",
                "Consumables" to "₹1,585"
            ),
            addons.items.map { it.label to it.formattedAmount }
        )
        // The card reads its rows from addonPrices
        assertEquals(setOf(zeroDep, engine, consumables), quote.addonPrices.keys)
    }

    @Test
    fun `full match beats a cheaper partial match`() {
        val selected = arrayOf(zeroDep, engine, consumables, tyre)
        check(price(future, *selected), selected, "ZD-C-E-T", 15825, 2848, 18673)
    }

    @Test
    fun `three matches beat a cheaper two and the rest is extra`() {
        val quote = price(future, zeroDep, engine, tyre)
        assertEquals("ZD-C-E-T", quote.planName)
        assertEquals(listOf("Consumables" to 1528), quote.extras())
    }

    @Test
    fun `no match and no add-on premium keeps the API price`() {
        val quote = price(future, key)
        check(quote, arrayOf(key), "Basic", 9713, 1748, 11462)
        assertEquals(emptyList<Any>(), quote.extras())
        assertEquals(listOf("Key Cover" to "N/A"), quote.details(key).addonGroup!!.items.map { it.label to it.formattedAmount })
    }

    @Test
    fun `unselected add-ons of the plan are extras and are listed in the details`() {
        val quote = price(icici, road, consumables)
        assertEquals(17912, quote.finalPremium)
        assertEquals(
            listOf("Key Cover" to 100, "Loss of Personal Belonging" to 500, "Zero Depreciation" to 5081),
            quote.extras()
        )
        val addons = quote.details(road, consumables).addonGroup!!
        assertEquals(8199, addons.totalAmount)
        assertEquals(
            listOf("RoadSide Assistance", "Consumables", "Key Cover", "Loss of Personal Belonging", "Zero Depreciation"),
            addons.items.map { it.label }
        )
    }

    @Test
    fun `no match still pays for what the only plan includes`() {
        val selected = arrayOf(zeroDep, road, engine, consumables)
        val quote = price(bajaj, *selected)
        assertEquals(9800, quote.finalPremium)
        assertEquals(listOf("Key Cover" to 87), quote.extras())
        assertEquals(
            listOf("N/A", "N/A", "N/A", "N/A", "₹87"),
            quote.details(*selected).addonGroup!!.items.map { it.formattedAmount }
        )
    }

    @Test
    fun `missing plan values fall back to the insurer price and the add-on sum`() {
        val quote = price(row(plan(1, "Gold", null, zeroDep to 1000, full = null)), zeroDep)
        assertEquals(10713, quote.finalPremium)
        assertEquals("Gold", quote.planName)
    }

    @Test
    fun `no add-ons, TP-only, other modes and no plans stay on the API price`() {
        val quotes = list(future).quotes
        assertEquals(quotes, state().priceQuotes(quotes))
        assertEquals(quotes, state(zeroDep, policyType = PolicyType.TP_ONLY).priceQuotes(quotes))
        assertNull(state().priceQuotes(quotes).single().buffetSelection)
        listOf(row(basic, plan407, mode = "OTHER"), row()).forEach {
            val other = list(it).quotes
            assertEquals(other, state(zeroDep).priceQuotes(other))
        }
        assertEquals("ZD-CN-E", price(row(basic, plan407, mode = " buffet "), zeroDep).planName)
    }

    @Test
    fun `pricing twice counts the plan once`() {
        val once = price(icici, road, consumables)
        assertEquals(once, once.withBuffetPlan(setOf(road, consumables)))
    }

    @Test
    fun `order and recommended use the plan price`() {
        val state = state(road, consumables)
        // API order is equal; with add-ons Bajaj (+87) is below ICICI (+8199)
        val priced = state.copy(quotes = state.priceQuotes(list(icici, bajaj).quotes))
        assertEquals(listOf("ARN-1", "ARN-6"), priced.quotes.map { it.id })
        assertEquals("ARN-1", priced.recommendedQuote?.id)
    }

    @Test
    fun `a later poll moves to a closer plan and clearing add-ons restores the quote`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = object : FakeCarInsuranceRepository(
                premiumPollEvents = {
                    flow {
                        emit(PremiumQuotePollEvent.Update(list(row(basic, plan407)), PremiumPollStatus.POLLING))
                        delay(60_000)
                        emit(PremiumQuotePollEvent.Update(list(future), PremiumPollStatus.COMPLETE))
                    }
                }
            ) {
                override suspend fun saveAddonFilter(
                    searchReferenceNumber: String,
                    selectedAddOnIds: Set<String>
                ): Resource<Long> = Resource.Success(1L)
            }
            val vm = NewCarViewModel(repo)
            val selected = listOf(zeroDep, engine, consumables, tyre)
            fun shown() = vm.uiState.value.quotes.single()
            fun toggleAll() {
                selected.forEach { vm.onAction(NewCarAction.OnToggleDraftAddOn(it)) }
                vm.onAction(NewCarAction.ApplyFilter)
            }

            vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
            advanceUntilIdle()
            vm.onAction(NewCarAction.OnGetQuotesClick)
            advanceUntilIdle()
            assertEquals("Basic", shown().planName)

            toggleAll()
            advanceTimeBy(30_000)
            assertEquals("ZD-CN-E", shown().planName)
            assertEquals(14467, shown().finalPremium)
            advanceUntilIdle()
            assertEquals("ZD-C-E-T", shown().planName)
            assertEquals(15825, shown().finalPremium)

            toggleAll()
            advanceUntilIdle()
            assertEquals("Basic", shown().planName)
            assertEquals("https://example.test/401", shown().buyNowUrl)
            assertEquals(9713, shown().finalPremium)
            assertNull(shown().buffetSelection)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
