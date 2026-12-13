package com.policyboss.policybosspro.ui.components.image

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Pixel bounds of non-whitespace, non-transparent content within an image.
 */
internal data class TrimBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left + 1
    val height: Int get() = bottom - top + 1
}

/**
 * Scans [pixels] (row-major ARGB_8888) and returns the tight bounding box of pixels that are
 * neither transparent nor near-white JPEG padding, plus a small [edgePaddingPx] safety margin.
 * Returns `null` when the image has no meaningful content or when trimming is unnecessary.
 */
internal fun findContentTrimBounds(
    pixels: IntArray,
    width: Int,
    height: Int,
    whiteThreshold: Int = 245,
    alphaThreshold: Int = 20,
    edgePaddingPx: Int = 2
): TrimBounds? {
    if (width <= 2 || height <= 2 || pixels.size < width * height) return null

    var minX = width
    var minY = height
    var maxX = -1
    var maxY = -1

    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            val pixel = pixels[rowOffset + x]
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < alphaThreshold) continue

            val red = (pixel ushr 16) and 0xFF
            val green = (pixel ushr 8) and 0xFF
            val blue = pixel and 0xFF

            val isWhiteBackground =
                red >= whiteThreshold && green >= whiteThreshold && blue >= whiteThreshold
            if (!isWhiteBackground) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
    }

    if (maxX < minX || maxY < minY) return null

    val left = (minX - edgePaddingPx).coerceAtLeast(0)
    val top = (minY - edgePaddingPx).coerceAtLeast(0)
    val right = (maxX + edgePaddingPx).coerceAtMost(width - 1)
    val bottom = (maxY + edgePaddingPx).coerceAtMost(height - 1)

    val croppedWidth = right - left + 1
    val croppedHeight = bottom - top + 1

    // Skip allocation when the image already fills virtually the entire canvas
    if (croppedWidth >= width - 2 && croppedHeight >= height - 2) return null

    return TrimBounds(left = left, top = top, right = right, bottom = bottom)
}

/**
 * Coil [Transformation] that strips baked-in white margins and transparent padding from
 * remote insurer logos so they fill their UI containers cleanly and consistently.
 *
 * Cached by Coil via [cacheKey] so pixel scanning runs only once per logo URL.
 */
class TrimWhitespaceTransformation(
    private val whiteThreshold: Int = 245,
    private val alphaThreshold: Int = 20,
    private val edgePaddingPx: Int = 2
) : Transformation() {

    override val cacheKey: String =
        "trim_whitespace_${whiteThreshold}_${alphaThreshold}_${edgePaddingPx}_v1"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val width = input.width
        val height = input.height
        if (width <= 2 || height <= 2) return input

        val readable = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            input.config == Bitmap.Config.HARDWARE
        ) {
            input.copy(Bitmap.Config.ARGB_8888, false) ?: return input
        } else {
            input
        }

        return try {
            val pixels = IntArray(width * height)
            readable.getPixels(pixels, 0, width, 0, 0, width, height)

            val bounds = findContentTrimBounds(
                pixels = pixels,
                width = width,
                height = height,
                whiteThreshold = whiteThreshold,
                alphaThreshold = alphaThreshold,
                edgePaddingPx = edgePaddingPx
            ) ?: return input

            Bitmap.createBitmap(
                readable,
                bounds.left,
                bounds.top,
                bounds.width,
                bounds.height
            )
        } finally {
            if (readable !== input) {
                readable.recycle()
            }
        }
    }
}

private val LogoTrimTransformation = TrimWhitespaceTransformation()

/**
 * Builds a Coil [ImageRequest] configured for remote insurer logos so built-in white
 * canvas padding from `Insurer_Logo_Name_Whatsapp` assets is automatically trimmed and cached.
 * [backupUrl] is loaded instead if [url] fails (see [LogoBackupInterceptor]).
 */
fun buildTrimmedLogoRequest(context: Context, url: String, backupUrl: String? = null): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .size(Size(400, 400))
        .allowHardware(false)
        .transformations(LogoTrimTransformation)
        .crossfade(true)
        .apply { extras[BackupLogoUrlKey] = backupUrl }
        .build()
