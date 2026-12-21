package com.policyboss.policybosspro.feature.pospDocs.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospFile
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.InputStream
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/** Reads the files the user picks. */
interface PospFileReader {
    /** The file, ready to upload; null when it can't be opened (deleted, damaged, or access has ended). */
    suspend fun read(uriText: String): PospFile?

    /** Deletes a photo this app took. Files picked from the gallery or Files are never touched. */
    fun deleteIfCameraPhoto(uriText: String)
}

/**
 * The server takes JPG, PNG and PDF up to 2 MB, and phone photos are often larger or HEIC.
 * Such photos become a smaller JPG, in memory only. Anything that already fits is sent unchanged.
 */
class AndroidPospFileReader @Inject constructor(@ApplicationContext private val context: Context) : PospFileReader {

    override suspend fun read(uriText: String): PospFile? = withContext(Dispatchers.IO) {
        try {
            readFile(Uri.parse(uriText))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    override fun deleteIfCameraPhoto(uriText: String) {
        val uri = Uri.parse(uriText)
        if (uri.authority != "${context.packageName}.fileprovider") return
        runCatching { context.contentResolver.delete(uri, null, null) }
    }

    private fun readFile(uri: Uri): PospFile {
        val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val size = open(uri).use(::countBytes)
        val name = displayName(uri)
        val isSupportedType = mimeType == "image/jpeg" || mimeType == "image/png"
        val mustShrink = mimeType.startsWith("image/") && size > 0 &&
            (!isSupportedType || size > PospDocValidator.MAX_FILE_BYTES)
        if (!mustShrink) {
            return PospFile(withExtension(name, mimeType), mimeType, size) { open(uri) }
        }
        val bytes = shrinkToJpeg(decode(uri))
        return PospFile("${name.substringBeforeLast('.')}.jpg", "image/jpeg", bytes.size.toLong()) { bytes.inputStream() }
    }

    private fun open(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw FileNotFoundException("Picked file is gone")

    /** Counted, because a provider's own size can be missing or wrong. */
    private fun countBytes(input: InputStream): Long {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return total
            total += read
        }
    }

    private fun displayName(uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?.takeIf { it.isNotBlank() } ?: "document"

    private fun withExtension(name: String, mimeType: String): String {
        if ('.' in name) return name
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: return name
        return "$name.$extension"
    }

    // ---- shrinking ---------------------------------------------------------------------------

    /** The picture the right way up, at most [MAX_SIDE_PX] long. */
    private fun decode(uri: Uri): Bitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeModern(uri) else decodeLegacy(uri)

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeModern(uri: Uri): Bitmap =
        // Turns the picture upright by itself, HEIC included
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = MAX_SIDE_PX.toFloat() / max(info.size.width, info.size.height)
            if (scale < 1f) {
                decoder.setTargetSize(scaled(info.size.width, scale), scaled(info.size.height, scale))
            }
        }

    private fun decodeLegacy(uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / (inSampleSize * 2) >= MAX_SIDE_PX) inSampleSize *= 2
        }
        val bitmap = open(uri).use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalArgumentException("Not a readable image")
        val orientation = open(uri).use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    }

    /** Lowers the quality first, and the size only if that isn't enough, so text stays readable. */
    private fun shrinkToJpeg(source: Bitmap): ByteArray {
        var bitmap = if (source.hasAlpha()) onWhite(source) else source
        while (true) {
            for (quality in JPEG_QUALITIES) {
                val output = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
                if (output.size() <= PospDocValidator.MAX_FILE_BYTES) return output.toByteArray()
            }
            bitmap = Bitmap.createScaledBitmap(bitmap, scaled(bitmap.width, 0.75f), scaled(bitmap.height, 0.75f), true)
        }
    }

    /** JPG has no transparency: without this, clear areas turn black. */
    private fun onWhite(source: Bitmap): Bitmap =
        Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888).also {
            Canvas(it).apply {
                drawColor(Color.WHITE)
                drawBitmap(source, 0f, 0f, null)
            }
        }

    private fun scaled(side: Int, scale: Float) = (side * scale).roundToInt().coerceAtLeast(1)

    private companion object {
        const val MAX_SIDE_PX = 2560
        val JPEG_QUALITIES = listOf(90, 80, 70, 60)
    }
}
