package com.policyboss.policybosspro.feature.pospDocs

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.policyboss.policybosspro.core.repository.posp.PospStage
import com.policyboss.policybosspro.feature.home.component.home.card.PospSetupCard
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupUi
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalPhase
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalState
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining
import com.policyboss.policybosspro.feature.pospDocs.ui.PospFinalSubmitScreen
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Start Training before the agreement, and the training row on Home, with sample values and no server. */
@RunWith(AndroidJUnit4::class)
class PospTrainingScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun startTraining_comesBeforeTheAgreement() {
        var state by mutableStateOf(PospFinalState(phase = PospFinalPhase.TRAINING))
        val taps = mutableListOf<PospDocsAction>()
        compose.setContent { PolicyBossTheme { PospFinalSubmitScreen(state) { taps += it } } }
        compose.onNodeWithText("Start your training").assertIsDisplayed()
        screenshot("start")
        compose.onNodeWithText("Start training").performClick()
        assertEquals(listOf<PospDocsAction>(PospDocsAction.OnPrimaryClick), taps)

        state = PospFinalState(notice = PospNotice("No internet connection", "Check your connection and try again."))
        compose.onNodeWithText("Try again").assertIsDisplayed()
        screenshot("check_failed")

        state = PospFinalState(phase = PospFinalPhase.TERMS)
        compose.onNodeWithText("POSP Agreement").assertIsDisplayed()
        screenshot("terms")
    }

    @Test
    fun homeCard_showsTheRealTraining() {
        val sent = PospDocStep.entries.map { PospDocListItem(it, PospDocStatus.VERIFIED) }
        var training by mutableStateOf(PospTraining(isStarted = true, completedSeconds = 12 * 3600))
        var steps by mutableStateOf(emptyList<PospDocListItem>())
        var kyc by mutableStateOf<PospKycStatus?>(null)
        compose.setContent {
            PolicyBossTheme {
                PospSetupCard(
                    state = PospSetupUi.from(PospStage.JUST_REGISTERED.status.withDocuments(steps, kyc).withTraining(training, steps, kyc))!!,
                    onStepClick = {}, onViewBenefitsClick = {},
                )
            }
        }
        compose.onNodeWithText("12h of 30h done").assertIsDisplayed()
        training = PospTraining(isStarted = true, isCompleted = true, completedSeconds = 30 * 3600)
        compose.onNodeWithText("Upload documents to unlock exam").assertIsDisplayed()
        screenshot("home_documents_left")
        steps = sent
        compose.onNodeWithText("Exam pending approval").assertIsDisplayed()
        kyc = PospKycStatus.REJECTED
        compose.onNodeWithText("KYC rejected, do it again").assertIsDisplayed()
        screenshot("home_kyc_rejected")
        kyc = PospKycStatus.DONE
        compose.onNodeWithText("KYC completed").assertIsDisplayed()
        screenshot("home_kyc_completed")
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        Thread.sleep(700)
        val test = InstrumentationRegistry.getInstrumentation()
        File(test.targetContext.externalCacheDir, "training_$name.png").outputStream().use {
            test.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
