package com.policyboss.policybosspro.feature.syncContact

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.policyboss.policybosspro.feature.syncContact.ui.components.PillCtaButton
import com.policyboss.policybosspro.feature.syncContact.ui.dashboard.SYNC_CONTACT_DASHBOARD_TITLE
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The text never goes under the arrow, on narrow phones or with a large font. */
@RunWith(AndroidJUnit4::class)
class PillCtaButtonTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun textStaysClearOfTheArrow() {
        // Button width in dp, and the phone's font scale
        val cases = listOf(300 to 1f, 240 to 1f, 300 to 1.3f, 300 to 2f, 240 to 2f)
        compose.setContent {
            PolicyBossTheme {
                Column(Modifier.testTag("all").padding(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    cases.forEachIndexed { index, (width, fontScale) ->
                        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                            PillCtaButton(SYNC_CONTACT_DASHBOARD_TITLE, onClick = {}, modifier = Modifier.width(width.dp).testTag("button$index"))
                        }
                    }
                }
            }
        }
        val texts = compose.onAllNodesWithText(SYNC_CONTACT_DASHBOARD_TITLE, useUnmergedTree = true)
        cases.forEachIndexed { index, case ->
            val layouts = mutableListOf<TextLayoutResult>()
            compose.runOnIdle { }
            texts[index].fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
            assertEquals("$case lines", 1, layouts.single().lineCount)
            assertFalse("$case cut off", layouts.single().hasVisualOverflow || layouts.single().isLineEllipsized(0))
            // 10 dp to the edge + 34 dp arrow
            val arrowLeft = compose.onNodeWithTag("button$index").getUnclippedBoundsInRoot().right - 44.dp
            val textRight = texts[index].getUnclippedBoundsInRoot().right
            assertTrue("$case: text ends at $textRight, arrow starts at $arrowLeft", textRight <= arrowLeft)
        }
        val folder = InstrumentationRegistry.getInstrumentation().targetContext.externalCacheDir
        File(folder, "pill_button.png").outputStream().use {
            compose.onNodeWithTag("all").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
