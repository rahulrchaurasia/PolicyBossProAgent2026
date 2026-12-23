package com.policyboss.policybosspro.feature.pospDocs

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospPanState
import com.policyboss.policybosspro.feature.pospDocs.model.PospVerifyStage
import com.policyboss.policybosspro.feature.pospDocs.ui.PospPanScreen
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The PAN manual-entry sheet and the "already exists" popup, with sample values and no server. */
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
    fun duplicatePan_showsAboveTheSheet() {
        show()
        state = state.copy(duplicatePan = state.pan)
        compose.onNodeWithText(PospDocsMessages.PAN_EXISTS_TITLE).assertIsDisplayed()
        screenshot("duplicate")
        compose.onNodeWithText("OK").performClick()
        compose.waitUntil(3_000) { actions.isNotEmpty() }
        assertEquals(listOf<PospDocsAction>(PospDocsAction.OnDismissDuplicatePan), actions)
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
