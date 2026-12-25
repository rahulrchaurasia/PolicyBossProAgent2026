package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListResponseDto
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.ComparePdfPospInfo
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesMapper
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.pdf.CompareQuotePdfGenerator
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class CompareQuotesTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        testDispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun sampleMultiInsurerQuotes() = testJson.decodeFromString(
        PremiumListResponseDto.serializer(),
        """
        {
          "Summary": { "Request_Unique_Id": "SRN-CMP", "PB_CRN": 12760012, "Status": "complete", "Total": 3, "Pending": 0, "Complete": 3, "Success": 3, "Fail": 0 },
          "Response": [
            {
              "Service_Log_Unique_Id": "ARN-Q1",
              "Insurer_Id": 1,
              "Insurer": { "Insurer_Code": "National", "Insurer_ID": 1 },
              "LM_Custom_Request": { "vehicle_expected_idv": 1440038 },
              "Addon_List": { "addon_zero_dep_cover": 8064, "addon_road_assist_cover": 15, "addon_consumable_cover": 1728 },
              "Plan_List": [ { "Plan_Id": 1, "Plan_Name": "Comprehensive" } ],
              "Premium_Breakup": {
                "net_premium": 60393,
                "service_tax": 10871,
                "final_premium": 71264,
                "own_damage": {
                  "od_final_premium": 39630,
                  "od_basic": 49537,
                  "od_disc": 0,
                  "od_disc_garage": 500,
                  "od_elect_access": 250,
                  "od_non_elect_access": 150,
                  "od_disc_ncb": 9907
                },
                "liability": {
                  "tp_final_premium": 8272,
                  "tp_basic": 7897,
                  "tp_cover_owner_driver_pa": 275,
                  "tp_cover_unnamed_passenger_pa": 100,
                  "tp_cover_paid_driver_pa": 50,
                  "tp_cover_paid_driver_ll": 50,
                  "tp_cover_employee_ll": 25,
                  "tp_cover_tppd": 100
                }
              }
            },
            {
              "Service_Log_Unique_Id": "ARN-Q2",
              "Insurer_Id": 2,
              "Insurer": { "Insurer_Code": "SBI General", "Insurer_ID": 2 },
              "LM_Custom_Request": { "vehicle_expected_idv": 1355621 },
              "Addon_List": { "addon_zero_dep_cover": 3118, "addon_road_assist_cover": 0, "addon_consumable_cover": 1085 },
              "Plan_List": [ { "Plan_Id": 2, "Plan_Name": "Comprehensive" } ],
              "Premium_Breakup": {
                "net_premium": 17422,
                "service_tax": 3136,
                "final_premium": 20558,
                "own_damage": {
                  "od_final_premium": 1813,
                  "od_basic": 2266,
                  "od_disc": 0,
                  "od_disc_ncb": 453
                },
                "liability": {
                  "tp_final_premium": 8222,
                  "tp_basic": 7897,
                  "tp_cover_owner_driver_pa": 325,
                  "tp_cover_paid_driver_ll": 50
                }
              }
            },
            {
              "Service_Log_Unique_Id": "ARN-Q3",
              "Insurer_Id": 3,
              "Insurer": { "Insurer_Code": "Raheja QBE", "Insurer_ID": 3 },
              "LM_Custom_Request": { "vehicle_expected_idv": 1503380 },
              "Addon_List": { "addon_zero_dep_cover": 4510, "addon_road_assist_cover": 100 },
              "Plan_List": [ { "Plan_Id": 3, "Plan_Name": "Comprehensive" } ],
              "Premium_Breakup": {
                "net_premium": 21634,
                "service_tax": 3894,
                "final_premium": 25528,
                "own_damage": {
                  "od_final_premium": 4138,
                  "od_basic": 5172,
                  "od_disc": 0,
                  "od_disc_ncb": 1034
                },
                "liability": {
                  "tp_final_premium": 8192,
                  "tp_basic": 7897,
                  "tp_cover_owner_driver_pa": 345,
                  "tp_cover_paid_driver_ll": 50
                }
              }
            }
          ]
        }
        """.trimIndent()
    ).toPremiumQuoteList("SRN-CMP").quotes

    @Test
    fun `CompareQuotesMapper maps 1 2 and 3 columns with exact OD TP Addon and GST rules`() {
        val quotes = sampleMultiInsurerQuotes()
        val uiState = NewCarUiState(
            entryMode = CarEntryMode.WITH_CAR_NUMBER,
            crnNumber = "12760012",
            make = "Mahindra",
            model = "Scorpio",
            fuel = "Diesel",
            variant = "N Z8 SELECT DIESEL",
            registrationNumber = "MH05AB1234",
            registrationDate = "05 Jul, 2025",
            policyExpiryDate = "08 Dec, 2026",
            hasClaim = false,
            selectedNcb = DropdownOption("0", "0%"),
            appliedQuoteFilter = QuoteFilterState(
                selectedAddOnIds = setOf(
                    "addon_zero_dep_cover",
                    "addon_road_assist_cover",
                    "addon_consumable_cover",
                    "addon_tyre_coverage_cover"
                )
            )
        )

        val mapped3 = CompareQuotesMapper.map(
            selectedQuotes = quotes,
            uiState = uiState,
            pospInfo = ComparePdfPospInfo(name = "Umesh", email = "umesh@policyboss.com", mobile = "9224624999"),
            today = LocalDate.of(2026, 12, 8)
        )

        // toPremiumQuoteList sorts quotes cheapest-first: SBI General (20558), Raheja QBE (25528), National (71264)
        assertEquals("12760012", mapped3.crnNumber)
        assertEquals(3, mapped3.columns.size)
        assertEquals(listOf("₹20,558", "₹25,528", "₹71,264"), mapped3.columns.map { it.formattedFinalPremium })
        assertEquals(listOf("₹13,55,621", "₹15,03,380", "₹14,40,038"), mapped3.columns.map { it.formattedIdv })

        // Every OD row is always listed, as on the website, and shows N/A for 0
        assertEquals(listOf("₹1,813", "₹4,138", "₹39,630"), mapped3.odSection.totals)
        assertEquals(
            listOf(
                "Basic OD",
                "O.D. Discount",
                "Bi Fuel Kit",
                "Electrical Accessories",
                "Non Electrical Accessories",
                "Anti Theft Discount",
                "Pay As You Drive Discount",
                "Garage Benefit Discount",
                "Member of Auto Mobile Association",
                "Voluntary Discount",
                "No Claim Bonus"
            ),
            mapped3.odSection.rows.map { it.label }
        )
        assertEquals(listOf("N/A", "N/A", "₹250"), mapped3.odSection.rows[3].values)

        // TP rows follow exact required sequence including LL to Employee and TPPD
        assertEquals(listOf("₹8,222", "₹8,192", "₹8,272"), mapped3.tpSection.totals)
        assertEquals(
            listOf(
                "Basic 3rd Party Premium",
                "Bi Fuel Kit Liability",
                "PA Owner Driver",
                "PA for Unnamed Passenger",
                "PA Cover For Paid Driver",
                "Legal Liability To Paid Driver",
                "Legal Liability To Employee",
                "Third Party Property Damage"
            ),
            mapped3.tpSection.rows.map { it.label }
        )
        assertEquals(listOf("N/A", "N/A", "₹25"), mapped3.tpSection.rows[6].values)
        assertEquals(listOf("N/A", "N/A", "₹100"), mapped3.tpSection.rows[7].values)

        assertEquals(listOf("N/A", "N/A", "₹100"), mapped3.tpSection.rows[3].values)

        // Addon rows follow exact Card Quote sequence and include N/A for selected unpriced items
        val addonSection = mapped3.addonSection!!
        assertEquals(
            listOf("Zero Depreciation", "RoadSide Assistance", "Consumables", "Tyre Cover"),
            addonSection.rows.map { it.label }
        )
        assertEquals("As per policy wording", addonSection.rows[0].inlineLabel)
        assertEquals(listOf("N/A", "₹100", "₹15"), addonSection.rows[1].values)
        assertEquals(listOf("N/A", "N/A", "N/A"), addonSection.rows[3].values)
        assertEquals(listOf("₹4,203", "₹4,610"), addonSection.totals.take(2))

        // GST row
        assertEquals("Service Tax/GST (D)", mapped3.gstRow.label)
        assertEquals(listOf("₹3,136", "₹3,894", "₹10,871"), mapped3.gstRow.values)

        // PDF metadata
        assertEquals("Compare_Quote_12760012.pdf", CompareQuotePdfGenerator.fileNameFor(mapped3.crnNumber))
        assertEquals("MH-05", mapped3.vehicleInfo.rto)
        assertEquals("20%", mapped3.vehicleInfo.newNcb)

        // Dynamic 1-column and 2-column scaling
        val mapped1 = CompareQuotesMapper.map(selectedQuotes = quotes.take(1), uiState = uiState)
        assertEquals(1, mapped1.columns.size)
        assertEquals(1, mapped1.odSection.rows.first().values.size)

        val mapped2 = CompareQuotesMapper.map(selectedQuotes = quotes.take(2), uiState = uiState)
        assertEquals(2, mapped2.columns.size)
        assertEquals(2, mapped2.tpSection.rows.first().values.size)
    }

    @Test
    fun `kit and discount rows show each insurer's amount and N-A when empty`() {
        fun body(amounts: String, tp: String) = testJson.decodeFromString(
            PremiumListResponseDto.serializer(),
            """
            {
              "Summary": { "Request_Unique_Id": "SRN-KIT", "PB_CRN": 1, "Status": "complete", "Total": 1, "Success": 1 },
              "Response": [ {
                "Service_Log_Unique_Id": "ARN-KIT", "Insurer_Id": 1, "Insurer_Name": "A", "Error_Code": "",
                "Insurer": { "Insurer_ID": 1, "Insurer_Name": "A" },
                "Premium_Breakup": {
                  "own_damage": { "od_basic": 5000, "od_final_premium": 4000, $amounts },
                  "liability": { "tp_basic": 2000, "tp_final_premium": 2060, "tp_cng_lpg": $tp },
                  "net_premium": 6060, "service_tax": 1091, "final_premium": 7151
                }
              } ]
            }
            """.trimIndent()
        ).toPremiumQuoteList("SRN-KIT").quotes.single()

        val priced = body(
            """"od_cng_lpg": 1000, "od_disc_anti_theft": 11, "od_disc_payd": 12, "od_disc_garage": 13,
                "od_disc_aai": 14, "od_disc_vol_deduct": 15""", "60"
        )
        val empty = body(""""od_cng_lpg": null, "od_disc_aai": 0""", "null").copy(id = "EMPTY")
        val mapped = CompareQuotesMapper.map(listOf(priced, empty), NewCarUiState())
        val rows = (mapped.odSection.rows + mapped.tpSection.rows).associate { it.label to it.values }

        assertEquals(listOf("₹1,000", "N/A"), rows["Bi Fuel Kit"])
        assertEquals(listOf("₹11", "N/A"), rows["Anti Theft Discount"])
        assertEquals(listOf("₹12", "N/A"), rows["Pay As You Drive Discount"])
        assertEquals(listOf("₹13", "N/A"), rows["Garage Benefit Discount"])
        assertEquals(listOf("₹14", "N/A"), rows["Member of Auto Mobile Association"])
        assertEquals(listOf("₹15", "N/A"), rows["Voluntary Discount"])
        assertEquals(listOf("₹60", "N/A"), rows["Bi Fuel Kit Liability"])
    }

    @Test
    fun `CompareQuotesMapper renders all 17 add-ons in exact order when all 17 are selected`() {
        val quotes = sampleMultiInsurerQuotes().take(2)
        val uiState = NewCarUiState(
            appliedQuoteFilter = QuoteFilterState(
                selectedAddOnIds = MotorQuoteFilterData.addOnItems.map { it.id }.toSet()
            )
        )
        val mapped = CompareQuotesMapper.map(selectedQuotes = quotes, uiState = uiState)
        assertEquals(
            MotorQuoteFilterData.addOnItems.map { it.title },
            mapped.addonSection!!.rows.map { it.label }
        )
    }

    @Test
    fun `OnCompareQuotesClick emits NavigateToCompareQuotes when quotes selected and limit message matches`() = runTest {
        val vm = NewCarViewModel(FakeCarInsuranceRepository())
        vm.ensureQuotesLoaded()

        val events = mutableListOf<NewCarUiEvent>()
        val job = launch { vm.uiEvent.collect { events.add(it) } }

        // Clicking compare with 0 selected does not navigate
        vm.onAction(NewCarAction.OnCompareQuotesClick)
        advanceUntilIdle()
        assertFalse(events.any { it is NewCarUiEvent.NavigateToCompareQuotes })

        // Selecting 3 quotes works, 4th triggers exact limit message
        vm.onAction(NewCarAction.ToggleCompareQuote("ACKO-01"))
        vm.onAction(NewCarAction.ToggleCompareQuote("ACKO-02"))
        vm.onAction(NewCarAction.ToggleCompareQuote("TATA-01"))
        vm.onAction(NewCarAction.ToggleCompareQuote("HDFC-01"))
        vm.onAction(NewCarAction.OnCompareQuotesClick)
        advanceUntilIdle()

        assertTrue(events.any { it is NewCarUiEvent.ShowSnackbar && it.message == "You can compare up to 3 quotes at a time." })
        assertTrue(events.any { it is NewCarUiEvent.NavigateToCompareQuotes })

        // Returning from CompareQuotesScreen clears all selected quotes
        vm.onAction(NewCarAction.ClearCompareSelection)
        assertTrue(vm.uiState.value.selectedQuotesForComparison.isEmpty())

        job.cancel()
    }
}
