package com.policyboss.policybosspro.feature.pospDocs

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.RectF
import android.net.Uri
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.canhub.cropper.CropImageView
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.pospDocs.ui.crop.PospCropActivity
import com.policyboss.policybosspro.feature.pospDocs.ui.crop.PospCropContract
import com.policyboss.policybosspro.feature.pospDocs.ui.crop.PospCropRequest
import com.policyboss.policybosspro.utils.createTempPictureUri
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Opens the real crop screen on a 1200 × 800 photo and checks the file it gives back. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class PospCropActivityTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val created = mutableListOf<Uri>()

    @After
    fun cleanUp() = created.forEach { context.contentResolver.delete(it, null, null) }

    @Test
    fun usePhoto_withoutCropping_keepsTheWholePhoto() =
        assertEquals(1200 to 800, crop(isSquare = false) { tap("Use Photo") })

    @Test
    fun draggingACorner_cropsThePhoto() {
        val (width, height) = crop(isSquare = false) { dragTopLeftCornerToCenter(it); tap("Use Photo") }!!
        assertTrue("$width x $height", width in 400..900 && height in 250..600)
    }

    @Test
    fun rotate_turnsThePhoto() =
        assertEquals(800 to 1200, crop(isSquare = false) { tap("Rotate"); tap("Use Photo") })

    @Test
    fun selfPhoto_isSquare() =
        assertEquals(800 to 800, crop(isSquare = true) { tap("Use Photo") })

    @Test
    fun screenRestart_keepsThePhoto() =
        assertEquals(800 to 1200, crop(isSquare = false) { tap("Rotate"); it.recreate(); tap("Use Photo") })

    @Test
    fun cancel_givesNothingBack() = assertNull(crop(isSquare = false) { tap("Cancel") })

    private fun dragTopLeftCornerToCenter(scenario: ActivityScenario<PospCropActivity>) {
        compose.waitUntilExactlyOneExists(hasText("Use Photo") and isEnabled(), 8_000)
        var box = RectF()
        scenario.onActivity {
            val view = it.findViewById<CropImageView>(R.id.posp_crop_view)
            val corner = IntArray(2).also(view::getLocationOnScreen)
            box = RectF(view.cropWindowRect).apply { offset(corner[0].toFloat(), corner[1].toFloat()) }
        }
        val start = SystemClock.uptimeMillis()
        fun touch(action: Int, part: Float) {
            val x = box.left + 10 + (box.centerX() - box.left) * part
            val y = box.top + 10 + (box.centerY() - box.top) * part
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
            InstrumentationRegistry.getInstrumentation().sendPointerSync(event)
            event.recycle()
        }
        touch(MotionEvent.ACTION_DOWN, 0f)
        for (step in 1..10) touch(MotionEvent.ACTION_MOVE, step / 10f)
        touch(MotionEvent.ACTION_UP, 1f)
    }

    private fun tap(text: String) {
        compose.waitUntilExactlyOneExists(hasText(text) and isEnabled(), 8_000)
        compose.onNodeWithText(text).performClick()
    }

    /** The size of the cropped file, or null when nothing came back. */
    private fun crop(isSquare: Boolean, steps: (ActivityScenario<PospCropActivity>) -> Unit): Pair<Int, Int>? {
        val source = context.createTempPictureUri().also { created += it }
        val photo = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        context.contentResolver.openOutputStream(source)!!.use { photo.compress(Bitmap.CompressFormat.JPEG, 90, it) }

        val contract = PospCropContract()
        val intent = contract.createIntent(context, PospCropRequest(source, isSquare))
        // Not closed here: every test ends with the screen closing itself, and closing it twice hangs
        val scenario = ActivityScenario.launchActivityForResult<PospCropActivity>(intent)
        steps(scenario)
        val result = scenario.result
        val cropped = contract.parseResult(result.resultCode, result.resultData)
        if (cropped == null) {
            assertEquals(Activity.RESULT_CANCELED, result.resultCode)
            return null
        }
        created += cropped
        assertEquals("image/jpeg", context.contentResolver.getType(cropped))
        val bitmap = context.contentResolver.openInputStream(cropped).use(BitmapFactory::decodeStream)
        assertNotNull(bitmap)
        return bitmap.width to bitmap.height
    }
}
