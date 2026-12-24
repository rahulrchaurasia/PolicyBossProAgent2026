package com.policyboss.policybosspro.feature.pospDocs

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.policyboss.policybosspro.feature.pospDocs.model.PospBankState
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressProof
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycState
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospEducationState
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospPanState
import com.policyboss.policybosspro.feature.pospDocs.model.PospQualification
import com.policyboss.policybosspro.feature.pospDocs.model.PospVerifyStage
import com.policyboss.policybosspro.feature.pospDocs.ui.PospAddressScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.PospBankScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.PospDocumentsUploadedScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.PospEducationScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.PospPanScreen
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The PAN sheet, and the saved PAN, bank and education steps, with sample values and no server. */
@RunWith(AndroidJUnit4::class)
class PospPanScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<PospDocsAction>()
    private var state by mutableStateOf(
        PospPanState(
            fileUri = "sample.jpg", pan = "ABCPX1234Z", dob = "01/01/1990", stage = PospVerifyStage.READ,
            showManualEntry = true, manualTitle = PospDocsMessages.PAN_NOT_READ.title,
        )
    )

    private fun show() = compose.setContent {
        PolicyBossTheme { PospPanScreen(state, { actions += it }) }
    }

    @Test
    fun sheet_submits_andWaitsWhileLoading() {
        show()
        compose.onNodeWithText("Submit").assertIsDisplayed()
        screenshot("sheet")
        compose.onNodeWithText("Submit").performClick()
        assertEquals(listOf<PospDocsAction>(PospDocsAction.OnManualPanSubmit), actions)
        state = state.copy(isLoading = true)
        // The sheet's button and the one on the screen behind it
        compose.onAllNodesWithText("Please wait").assertCountEquals(2).assertAll(isNotEnabled())
    }

    @Test
    fun duplicatePan_showsUnderThePan() {
        show()
        state = state.copy(errors = mapOf(PospField.PAN_NUMBER to PospDocsMessages.PAN_ALREADY_REGISTERED))
        // Also on the card behind the sheet
        compose.onAllNodesWithText(PospDocsMessages.PAN_ALREADY_REGISTERED).onLast().assertIsDisplayed()
        compose.onNodeWithText("Submit").assertIsDisplayed()
        screenshot("duplicate")
    }

    @Test
    fun readCheque_saysWhatToTapNext() {
        compose.setContent {
            PolicyBossTheme {
                PospBankScreen(PospBankState("sample.jpg", "1234567890", "ABCD0123456", stage = PospVerifyStage.READ, notice = PospDocsMessages.CHEQUE_READ), { actions += it })
            }
        }
        screenshot("cheque_read")
        // All of it above the button, without scrolling
        val message = compose.onNodeWithText(PospDocsMessages.CHEQUE_READ.message).assertIsDisplayed().getUnclippedBoundsInRoot()
        val button = compose.onNodeWithText("Fetch account details").getUnclippedBoundsInRoot()
        assertTrue(message.bottom < button.top)
        compose.onNodeWithText("Fetch account details").performClick()
        assertEquals(listOf<PospDocsAction>(PospDocsAction.OnPrimaryClick), actions)
    }

    @Test
    fun savedSteps_showTheirDetails_andContinue() {
        val url = "https://example.invalid/a.jpg"
        var step by mutableStateOf(0)
        val taps = mutableListOf<PospDocsAction>()
        compose.setContent {
            PolicyBossTheme {
                when (step) {
                    0 -> PospPanScreen(PospPanState(pan = "ABCPX1234Z", stage = PospVerifyStage.VERIFIED, docUrl = url, previewUrl = url, isSaved = true), { taps += it })
                    1 -> PospBankScreen(PospBankState(accountNumber = "1234567890", ifsc = "ABCD0123456", bankName = "Sample Bank", branch = "Sample Branch", stage = PospVerifyStage.VERIFIED, docUrl = url, previewUrl = url, isSaved = true), { taps += it })
                    else -> PospEducationScreen(PospEducationState(qualification = PospQualification.TENTH, docUrl = url, previewUrl = url, isSaved = true), { taps += it })
                }
            }
        }
        listOf("saved_pan" to "ABCPX1234Z", "saved_bank" to "1234567890", "saved_education" to "10th").forEachIndexed { i, (name, value) ->
            step = i
            compose.onNodeWithText(value).assertExists()
            compose.onNodeWithText("Retake image").assertDoesNotExist()
            screenshot(name)
            compose.onNodeWithText("Continue").performClick()
        }
        assertEquals(List(3) { PospDocsAction.OnPrimaryClick }, taps)
    }

    @Test
    fun savedAddress_showsEverything_andContinues() {
        val url = "https://example.invalid/a.jpg"
        val taps = mutableListOf<PospDocsAction>()
        val saved = PospAddressState(
            proof = PospAddressProof.VOTER_ID, line1 = "1 SAMPLE STREET", pincode = "400001", city = "MUMBAI", state = "MAHARASHTRA",
            docUrl = url, previewUrl = url, backDocUrl = url, backPreviewUrl = url, isSaved = true,
        )
        compose.setContent { PolicyBossTheme { PospAddressScreen(saved, { taps += it }) } }
        listOf("1 SAMPLE STREET", "400001", "MUMBAI", "MAHARASHTRA", "Download", "Remove").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithText("Address line 2 (optional)").assertDoesNotExist()
        compose.onNodeWithText("Retake image").assertDoesNotExist()
        screenshot("saved_address")
        // The popup says that the address stays; Cancel removes nothing
        compose.onNodeWithText("Remove").performClick()
        compose.onNodeWithText("Remove address proof").assertIsDisplayed()
        compose.onNodeWithText("Your address will stay.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Continue").performClick()
        assertEquals(listOf<PospDocsAction>(PospDocsAction.OnPrimaryClick), taps)
    }

    @Test
    fun kycTips_showOnlyWhenKycCanStart() {
        var state by mutableStateOf(PospKycState(PospKycStatus.NOT_DONE))
        compose.setContent { PolicyBossTheme { PospDocumentsUploadedScreen(state, {}) } }
        val tip = "Finish within 5 minutes."
        listOf(PospKycStatus.NOT_DONE to "Proceed to KYC", PospKycStatus.FAILED to "Try KYC again").forEach { (status, button) ->
            state = PospKycState(status)
            compose.onNodeWithText(tip).assertIsDisplayed()
            compose.onNodeWithText(button).assertIsDisplayed()
            screenshot("kyc_${status.name.lowercase()}")
        }
        state = PospKycState(PospKycStatus.DONE)
        compose.onNodeWithText(tip).assertDoesNotExist()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        Thread.sleep(700) // the windows themselves animate in
        val test = InstrumentationRegistry.getInstrumentation()
        File(test.targetContext.externalCacheDir, "pan_$name.png").outputStream().use {
            test.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
