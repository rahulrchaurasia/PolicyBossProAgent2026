package com.policyboss.policybosspro.feature.pospDocs

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.policyboss.policybosspro.feature.pospDocs.data.AndroidPospFileReader
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospFile
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class PospFileReaderTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = File(context.cacheDir, "posp_reader_test").apply { mkdirs() }
    private val reader = AndroidPospFileReader(context)

    @After fun tearDown() { folder.deleteRecursively() }

    private fun uri(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    private fun read(file: File): PospFile? = runBlocking { reader.read(uri(file).toString()) }

    /** Noise compresses badly, so the file is large, like a detailed phone photo. Top half is red. */
    private fun photo(name: String, width: Int, height: Int, format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG): File {
        val random = Random(1)
        val pixels = IntArray(width * height) {
            val noise = random.nextInt(120)
            if (it < width * height / 2) Color.rgb(255, noise, noise) else Color.rgb(noise, noise, 255)
        }
        val bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        return File(folder, name).apply { outputStream().use { bitmap.compress(format, 95, it) } }
    }

    @Test fun largePhotoIsShrunkAndUpright() {
        val file = photo("big.jpg", 4000, 3000)
        ExifInterface(file.path).apply { setAttribute(ExifInterface.TAG_ORIENTATION, "6"); saveAttributes() }
        assertTrue(file.length() > PospDocValidator.MAX_FILE_BYTES)

        val result = read(file)!!
        val bytes = result.open().use { it.readBytes() }
        assertEquals(result.sizeBytes, bytes.size.toLong())
        assertTrue(result.sizeBytes in 1..PospDocValidator.MAX_FILE_BYTES)
        assertEquals("image/jpeg", result.mimeType)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertTrue("${bitmap.width}x${bitmap.height} should be portrait", bitmap.height > bitmap.width)
        // Turned 90° clockwise, so the red top half is now on the right
        assertTrue(Color.red(bitmap.getPixel(bitmap.width * 3 / 4, bitmap.height / 2)) > 200)
    }

    @Test fun smallPhotoAndPdfAreSentUnchanged() {
        val small = photo("small.jpg", 200, 200)
        assertArrayEquals(small.readBytes(), read(small)!!.open().use { it.readBytes() })
        val pdf = File(folder, "c.pdf").apply { writeBytes(ByteArray(3 * 1024 * 1024)) }
        val result = read(pdf)!!
        assertEquals(pdf.length(), result.sizeBytes)
        assertEquals("application/pdf", result.mimeType)
    }

    @Test fun otherImageTypesBecomeJpeg() {
        @Suppress("DEPRECATION") val result = read(photo("x.webp", 300, 300, Bitmap.CompressFormat.WEBP))!!
        assertEquals("x.jpg", result.name)
        assertEquals("image/jpeg", result.mimeType)
    }

    @Test fun missingAndDamagedFilesAreNull() {
        assertNull(read(File(folder, "nope.jpg")))
        assertNull(read(File(folder, "bad.jpg").apply { writeBytes(ByteArray(3 * 1024 * 1024)) }))
    }

    @Test fun onlyOwnPhotosAreDeleted() {
        val own = photo("own.jpg", 50, 50)
        reader.deleteIfCameraPhoto(uri(own).toString())
        assertFalse(own.exists())
        reader.deleteIfCameraPhoto("content://media/external/images/media/1")
    }
}
