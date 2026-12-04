package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListResponseDto
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorPolicyDetailTest {

    @Test
    fun `createSample generates accurate breakdown matching reference`() {
        val quote = MotorQuote(
            id = "TATA-01",
            insurerName = "Tata AIG",
            insurerLogoType = "tata",
            finalPremium = 4122,
            idvValue = 110831,
            zextraSwitchCoverPrice = 400,
            addOns = listOf(
                MotorAddOn("1", "Zero Depreciation", 501, isSelected = true),
                MotorAddOn("2", "Consumables", 200, isSelected = true)
            )
        )
        val uiState = NewCarUiState(
            make = "Maruti",
            model = "Wagon R",
            fuel = "Petrol",
            variant = "1.0 VXI PLUS (998 CC)",
            crnNumber = "12682505",
            registrationDate = "18 Oct, 2011"
        )

        val breakup = PolicyBreakupDetails.createSample(quote = quote, uiState = uiState)

        // Verify Vehicle Info
        assertEquals("Maruti, Wagon R, Petrol, 1.0 VXI PLUS (998 CC)", breakup.vehicleInfo.carModel)
        assertEquals(110831, breakup.vehicleInfo.idv)
        assertEquals("12682505", breakup.vehicleInfo.crn)
        assertEquals("18 Oct, 2011", breakup.vehicleInfo.regDate)
        assertEquals("20%", breakup.vehicleInfo.newNcb)

        // Verify Base Cover
        assertEquals("Base Cover", breakup.baseCoverGroup!!.categoryCaption)
        assertEquals("Own Damage Premium (A)", breakup.baseCoverGroup!!.title)
        assertEquals(298, breakup.baseCoverGroup!!.totalAmount)
        assertEquals("₹298", breakup.baseCoverGroup!!.formattedTotalAmount)
        assertNotNull(breakup.baseCoverGroup!!.standaloneItem)
        assertEquals("No Claim Bonus", breakup.baseCoverGroup!!.standaloneItem?.label)

        // Verify Third Party Cover
        assertEquals("Third Party Cover", breakup.thirdPartyGroup.categoryCaption)
        assertEquals("Third Party Premium (B)", breakup.thirdPartyGroup.title)
        assertEquals(2094, breakup.thirdPartyGroup.totalAmount)
        assertEquals("₹2,094", breakup.thirdPartyGroup.formattedTotalAmount)

        // Verify Bundle
        assertEquals("Bundle", breakup.bundleGroup!!.categoryCaption)
        assertEquals("Bundle Details", breakup.bundleGroup!!.title)
        assertEquals(400, breakup.bundleGroup!!.totalAmount)

        // Verify Addons
        assertEquals("Addons", breakup.addonGroup!!.categoryCaption)
        assertEquals("Addon Details", breakup.addonGroup!!.title)
        assertEquals(701, breakup.addonGroup!!.totalAmount)

        // Verify Taxes
        assertEquals("Taxes", breakup.taxesGroup.categoryCaption)
        assertEquals("GST@18", breakup.taxesGroup.title)
        assertTrue(breakup.taxesGroup.totalAmount >= 629)

        // Verify Final Premium
        assertEquals(4122, breakup.finalPremium)
        assertEquals("₹4,122", breakup.formattedFinalPremium)
    }

    @Test
    fun `fromQuote binds live premium_list_db breakup fields and hides zero bundle and addons`() {
        val raw = """
            {
              "Summary": { "Request_Unique_Id": "SRN-1", "PB_CRN": 12733303, "Status": "complete", "Total": 1, "Pending": 0, "Complete": 1, "Success": 1, "Fail": 0 },
              "Response": [
                {
                  "Service_Log_Unique_Id": "ARN-LIVE-1",
                  "Insurer_Id": 14,
                  "Insurer": { "Insurer_Code": "United India", "Insurer_Name": "United India Insurance", "Insurer_ID": 14 },
                  "LM_Custom_Request": { "vehicle_expected_idv": 136551 },
                  "Addon_List": { "addon_road_assist_cover": 99, "addon_zero_dep_cover": 500 },
                  "Plan_List": [ { "Plan_Id": 1, "Plan_Name": "Basic" } ],
                  "Premium_Breakup": {
                    "net_premium": 4163,
                    "service_tax": 749.34,
                    "final_premium": 4912.34,
                    "own_damage": {
                      "od_final_premium": 1400,
                      "od_basic": 1000,
                      "od_disc": 100,
                      "od_disc_garage": 50,
                      "od_disc_ncb": 75,
                      "od_elect_access": 400,
                      "od_non_elect_access": 225
                    },
                    "liability": {
                      "tp_final_premium": 2569,
                      "tp_basic": 2094,
                      "tp_cover_owner_driver_pa": 325,
                      "tp_cover_paid_driver_ll": 50,
                      "tp_cover_paid_driver_pa": 50,
                      "tp_cover_unnamed_passenger_pa": 50,
                      "tp_cover_tppd": 0
                    },
                    "rsa_cpa_bundle_breakup": { "bundle_net_premium": 0 }
                  }
                }
              ]
            }
        """.trimIndent()

        val list = testJson.decodeFromString(
            PremiumListResponseDto.serializer(),
            raw
        ).toPremiumQuoteList("SRN-1")
        val quote = list.quotes.single()
        val uiState = NewCarUiState(crnNumber = "12733303", make = "Maruti", model = "Wagon R", fuel = "Petrol")
        val details = PolicyBreakupDetails.fromQuote(quote = quote, uiState = uiState)

        assertEquals("12733303", details.vehicleInfo.crn)
        assertEquals(1400, details.baseCoverGroup!!.totalAmount)
        assertEquals("- ₹75", details.baseCoverGroup!!.standaloneItem?.formattedAmount)
        assertTrue(details.baseCoverGroup!!.items.any { it.label == "O.D. Discount" && it.formattedAmount == "- ₹100" })
        assertTrue(details.baseCoverGroup!!.items.any { it.label == "Garage Benefit Discount" && it.formattedAmount == "- ₹50" })
        assertTrue(details.baseCoverGroup!!.items.any { it.label == "Electrical Accessories" && it.amount == 400 })
        assertTrue(details.baseCoverGroup!!.items.any { it.label == "Non-Electrical Accessories" && it.amount == 225 })

        assertEquals(2569, details.thirdPartyGroup.totalAmount)
        assertTrue(details.thirdPartyGroup.items.any { it.label == "PA Owner Driver" && it.amount == 325 })
        assertTrue(details.thirdPartyGroup.items.any { it.label == "Legal Liability To Paid Driver" && it.amount == 50 })
        assertTrue(details.thirdPartyGroup.items.any { it.label == "PA for Unnamed Passenger" && it.amount == 50 })
        assertTrue(details.thirdPartyGroup.items.none { it.label == "TPPD Discount" })
        assertEquals(false, details.showNoPaDisclaimer)

        // bundle_net_premium == 0 -> hidden
        assertEquals(null, details.bundleGroup)
        // Addon_List sum > 0 -> shown with readable titles
        assertEquals(599, details.addonGroup!!.totalAmount)
        assertTrue(details.addonGroup!!.items.any { it.label == "RoadSide Assistance" && it.amount == 99 })
        assertTrue(details.addonGroup!!.items.any { it.label == "Zero Depreciation" && it.amount == 500 })

        assertEquals(749, details.taxesGroup.totalAmount)
        assertEquals(4912, details.finalPremium)
    }

    @Test
    fun `fromQuote in TP mode always shows Base Cover with NA and O D Discount 0 and keeps Third Party B`() {
        val raw = """
            {
              "Summary": { "Request_Unique_Id": "SRN-TP", "PB_CRN": 12733303, "Status": "complete", "Total": 1, "Pending": 0, "Complete": 1, "Success": 1, "Fail": 0 },
              "Response": [
                {
                  "Service_Log_Unique_Id": "ARN-TP-1",
                  "Insurer_Id": 14,
                  "Insurer": { "Insurer_Code": "United India", "Insurer_ID": 14 },
                  "Plan_List": [ { "Plan_Id": 1, "Plan_Name": "TP" } ],
                  "Premium_Breakup": {
                    "net_premium": 2094,
                    "service_tax": 376.92,
                    "final_premium": 2470.92,
                    "own_damage": { "od_final_premium": 0, "od_disc": 0 },
                    "liability": { "tp_final_premium": 2094, "tp_basic": 2094 }
                  }
                }
              ]
            }
        """.trimIndent()

        val quote = testJson.decodeFromString(PremiumListResponseDto.serializer(), raw)
            .toPremiumQuoteList("SRN-TP").quotes.single()
        val uiState = NewCarUiState(
            policyType = com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.TP_ONLY,
            selectedPolicyType = com.policyboss.policybosspro.feature.carInsurance.model.PolicyType.TP_ONLY.displayName,
            crnNumber = "12733303"
        )
        val details = PolicyBreakupDetails.fromQuote(quote = quote, uiState = uiState)

        assertNotNull(details.baseCoverGroup)
        assertEquals("Own Damage Premium (A)", details.baseCoverGroup?.title)
        assertEquals("N/A", details.baseCoverGroup?.formattedTotalAmount)
        assertEquals(listOf("O.D. Discount" to "₹0"), details.baseCoverGroup?.items?.map { it.label to it.formattedAmount })
        assertEquals(null, details.baseCoverGroup?.standaloneItem)
        assertTrue(details.showNoPaDisclaimer)

        assertEquals("Third Party Premium (B)", details.thirdPartyGroup.title)
        assertEquals("₹2,094", details.thirdPartyGroup.formattedTotalAmount)
        assertEquals(listOf("Basic 3rd Party Premium" to "₹2,094"), details.thirdPartyGroup.items.map { it.label to it.formattedAmount })
    }
}
