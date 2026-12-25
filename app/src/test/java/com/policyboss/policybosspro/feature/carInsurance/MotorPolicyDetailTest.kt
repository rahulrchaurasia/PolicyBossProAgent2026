package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumQuoteList
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumListResponseDto
import com.policyboss.policybosspro.feature.carInsurance.model.MotorAddOn
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        // Verify Base Cover (No Claim Bonus inside list, regular styling)
        assertEquals("Section IV", breakup.baseCoverGroup!!.categoryCaption)
        assertEquals("Loss of or Damage to the Vehicle Insured", breakup.baseCoverGroup!!.title)
        assertEquals(298, breakup.baseCoverGroup!!.totalAmount)
        assertEquals("₹298", breakup.baseCoverGroup!!.formattedTotalAmount)
        assertNull(breakup.baseCoverGroup!!.standaloneItem)
        assertEquals(
            listOf("Basic OD", "OD Discount", "No Claim Bonus"),
            breakup.baseCoverGroup!!.items.map { it.label }
        )

        // Verify Third Party Cover
        assertEquals("Section I", breakup.thirdPartyGroup.categoryCaption)
        assertEquals("Liability to Third Parties", breakup.thirdPartyGroup.title)
        assertEquals(2094, breakup.thirdPartyGroup.totalAmount)
        assertEquals("₹2,094", breakup.thirdPartyGroup.formattedTotalAmount)
        assertEquals(
            listOf("Basic Third Party Premium", "III (i) Mandatory Personal Accident Cover For Owner-Insured"),
            breakup.thirdPartyGroup.items.map { it.label }
        )

        // Verify Bundle
        assertEquals("Bundle", breakup.bundleGroup!!.categoryCaption)
        assertEquals("Bundle Details", breakup.bundleGroup!!.title)
        assertEquals(400, breakup.bundleGroup!!.totalAmount)

        // Verify Addons (Zero Dep inline label + Consumables, no unselected RSA)
        assertEquals("Addons", breakup.addonGroup!!.categoryCaption)
        assertEquals("Addon Details", breakup.addonGroup!!.title)
        assertEquals(701, breakup.addonGroup!!.totalAmount)
        assertEquals(
            listOf(
                "Zero Depreciation" to "₹501",
                "Consumables" to "₹200"
            ),
            breakup.addonGroup!!.items.map { it.label to it.formattedAmount }
        )
        assertEquals("1 Claim", breakup.addonGroup!!.items[0].inlineLabel)

        // Verify Taxes
        assertEquals("Taxes", breakup.taxesGroup.categoryCaption)
        assertEquals("Applicable GST (illustrative 18%)", breakup.taxesGroup.title)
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
        assertNull(details.baseCoverGroup!!.standaloneItem)
        assertEquals(
            listOf(
                "Basic OD" to "₹1,000",
                "OD Discount" to "- ₹100",
                "No Claim Bonus" to "- ₹75",
                "Non Electrical Accessories" to "₹225",
                "Electrical Accessories" to "₹400",
                "Bi Fuel Kit" to "N/A",
                "Anti Theft Discount" to "N/A",
                "Voluntary Discount" to "N/A",
                "Garage Benefit Discount" to "- ₹50"
            ),
            details.baseCoverGroup!!.items.map { it.label to it.formattedAmount }
        )

        // Sections I, II and III together are the insurer's third party premium: 2,569
        assertEquals(2094, details.thirdPartyGroup.totalAmount)
        assertEquals(50, details.sectionIIGroup!!.totalAmount)
        assertEquals(425, details.sectionIIIGroup!!.totalAmount)
        // The Buy Now summary lists every part of the premium
        assertEquals(
            listOf(
                "Loss of or Damage to the Vehicle Insured" to "₹1,400",
                "Liability to Third Parties" to "₹2,094",
                "Legal Liability to Occupants / Pillion Rider" to "₹50",
                "Personal Accident Cover" to "₹425",
                "Applicable GST (illustrative 18%)" to "₹749"
            ),
            details.summaryRows
        )
        assertEquals(false, details.showNoPaDisclaimer)

        // bundle_net_premium == 0 -> hidden
        assertEquals(null, details.bundleGroup)
        // No add-ons applied in the filter -> hidden, even though the insurer listed prices
        assertTrue(details.addOnItems.isEmpty())
        // Applied add-ons -> shown in exact Card Quote order with the insurer's prices
        val withAddOns = PolicyBreakupDetails.fromQuote(
            quote = quote,
            uiState = uiState.copy(
                appliedQuoteFilter = QuoteFilterState(
                    selectedAddOnIds = setOf("addon_zero_dep_cover", "addon_road_assist_cover")
                )
            )
        )
        assertEquals(599, withAddOns.addOnTotal)
        assertEquals(1400 + 599, withAddOns.baseCoverGroup!!.totalAmount)
        assertEquals(
            listOf(
                "Zero Depreciation" to "₹500",
                "Roadside Assistance" to "₹99"
            ),
            withAddOns.addOnItems.map { it.label to it.formattedAmount }
        )
        assertEquals("1 Claim", withAddOns.addOnItems[0].inlineLabel)

        assertEquals(749, details.taxesGroup.totalAmount)
        assertEquals(4912, details.finalPremium)
    }

    @Test
    fun `fromQuote syncs Addon Details with selected filter add-ons including NA and enforces 17-item order`() {
        val raw = """
            {
              "Summary": { "Request_Unique_Id": "SRN-2", "PB_CRN": 12733304, "Status": "complete", "Total": 1, "Pending": 0, "Complete": 1, "Success": 1, "Fail": 0 },
              "Response": [
                {
                  "Service_Log_Unique_Id": "ARN-LIVE-2",
                  "Insurer_Id": 14,
                  "Insurer": { "Insurer_Code": "United India", "Insurer_ID": 14 },
                  "Addon_List": {
                    "addon_key_lock_cover": 250,
                    "addon_zero_dep_cover": 3118,
                    "addon_road_assist_cover": 0,
                    "addon_consumable_cover": 600,
                    "addon_personal_belonging_loss_cover": 4910
                  },
                  "Plan_List": [ { "Plan_Id": 1, "Plan_Name": "Comprehensive" } ],
                  "Premium_Breakup": {
                    "net_premium": 11972,
                    "service_tax": 2154.96,
                    "final_premium": 14126.96,
                    "own_damage": { "od_final_premium": 1000, "od_basic": 1000, "od_disc": 0, "od_disc_ncb": 0 },
                    "liability": {
                      "tp_final_premium": 2094,
                      "tp_basic": 2094,
                      "tp_cover_owner_driver_pa": 0,
                      "tp_cover_unnamed_passenger_pa": 50,
                      "tp_cover_paid_driver_pa": 25,
                      "tp_cover_paid_driver_ll": 50,
                      "tp_cover_tppd": 100
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val quote = testJson.decodeFromString(PremiumListResponseDto.serializer(), raw)
            .toPremiumQuoteList("SRN-2").quotes.single()

        // 1. Subset selection: keeps selected items (including N/A) in exact Card Quote order
        val subsetUiState = NewCarUiState(
            appliedQuoteFilter = QuoteFilterState(
                selectedAddOnIds = setOf(
                    "addon_legal_assistance_cover",
                    "addon_road_assist_cover",
                    "addon_zero_dep_cover",
                    "addon_tyre_coverage_cover"
                )
            )
        )
        val subsetDetails = PolicyBreakupDetails.fromQuote(quote = quote, uiState = subsetUiState)
        // Only applied add-ons count: Zero Dep 3,118 (the others are N/A for this insurer)
        assertEquals(3118, subsetDetails.addOnTotal)
        assertEquals(
            listOf(
                "Zero Depreciation" to "₹3,118",
                "Roadside Assistance" to "N/A",
                "Tyre Cover" to "N/A",
                "Legal Assistance" to "N/A"
            ),
            subsetDetails.addOnItems.map { it.label to it.formattedAmount }
        )
        assertEquals("1 Claim", subsetDetails.addOnItems[0].inlineLabel)

        // 2. All 17 selected: all 17 appear in exact MotorQuoteFilterData.addOnItems order
        val all17UiState = NewCarUiState(
            appliedQuoteFilter = QuoteFilterState(
                selectedAddOnIds = MotorQuoteFilterData.addOnItems.map { it.id }.toSet()
            )
        )
        val all17Details = PolicyBreakupDetails.fromQuote(quote = quote, uiState = all17UiState)
        assertEquals(8878, all17Details.addOnTotal)
        assertEquals(
            listOf(
                "Zero Depreciation" to "₹3,118",
                "Roadside Assistance" to "N/A",
                "Engine Protection" to "N/A",
                "Consumables" to "₹600",
                "Key Cover" to "₹250",
                "Tyre Cover" to "N/A",
                "NCB Protect" to "N/A",
                "Invoice Cover" to "N/A",
                "Daily Allowance" to "N/A",
                "Loss of Personal Belonging" to "₹4,910",
                "Emergency Transport & Hotel" to "N/A",
                "Accident Shield" to "N/A",
                "Hydrostatic Lock" to "N/A",
                "Inconvenience Allowance" to "N/A",
                "Mandatory Deduction Protect" to "N/A",
                "Passenger Assistance" to "N/A",
                "Legal Assistance" to "N/A"
            ),
            all17Details.addOnItems.map { it.label to it.formattedAmount }
        )

        // Third Party assertions remain intact
        assertEquals(
            listOf(
                "Basic Third Party Premium" to "₹2,094",
                "Bi Fuel Kit Liability" to "N/A",
                "TPPD Discount" to "- ₹100"
            ),
            all17Details.thirdPartyGroup.items.map { it.label to it.formattedAmount }
        )
        assertEquals(50, all17Details.sectionIIGroup!!.totalAmount)
        assertEquals(75, all17Details.sectionIIIGroup!!.totalAmount)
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
        assertEquals("Loss of or Damage to the Vehicle Insured", details.baseCoverGroup?.title)
        assertEquals("N/A", details.baseCoverGroup?.formattedTotalAmount)
        assertEquals(listOf("OD Discount" to "₹0"), details.baseCoverGroup?.items?.map { it.label to it.formattedAmount })
        assertEquals(null, details.baseCoverGroup?.standaloneItem)
        // Zextra (the default) already includes a PA cover: the note is for No CPA only
        assertFalse(details.showNoPaDisclaimer)
        assertTrue(
            PolicyBreakupDetails.fromQuote(
                quote = quote,
                uiState = uiState.copy(
                    cpaCoverageOption = com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.NO_CPA
                )
            ).showNoPaDisclaimer
        )

        assertEquals("Liability to Third Parties", details.thirdPartyGroup.title)
        assertEquals("₹2,094", details.thirdPartyGroup.formattedTotalAmount)
        assertEquals(
            listOf(
                "Basic Third Party Premium" to "₹2,094",
                "Bi Fuel Kit Liability" to "N/A",
                "TPPD Discount" to "N/A"
            ),
            details.thirdPartyGroup.items.map { it.label to it.formattedAmount }
        )
    }
}
