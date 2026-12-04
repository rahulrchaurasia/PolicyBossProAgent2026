package com.policyboss.policybosspro.ui.components.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TrimWhitespaceTransformationTest {

    @Test
    fun `trims baked-in white and near-white JPEG margins around centered logo`() {
        val width = 40
        val height = 40
        val nearWhite = 0xFFFCFCFC.toInt()
        val brandBlue = 0xFF0055AA.toInt()
        val pixels = IntArray(width * height) { nearWhite }

        // Draw a wide 20x8 logo block at x=[10..29], y=[16..23]
        for (y in 16..23) {
            for (x in 10..29) {
                pixels[y * width + x] = brandBlue
            }
        }

        val bounds = findContentTrimBounds(pixels, width, height, edgePaddingPx = 2)
        assertNotNull(bounds)
        assertEquals(TrimBounds(left = 8, top = 14, right = 31, bottom = 25), bounds)
    }

    @Test
    fun `trims transparent padding around opaque logo content`() {
        val width = 30
        val height = 30
        val transparent = 0x00FFFFFF
        val whiteOpaqueLogo = 0xFF101010.toInt()
        val pixels = IntArray(width * height) { transparent }

        for (y in 10..15) {
            for (x in 8..21) {
                pixels[y * width + x] = whiteOpaqueLogo
            }
        }

        val bounds = findContentTrimBounds(pixels, width, height, edgePaddingPx = 1)
        assertEquals(TrimBounds(left = 7, top = 9, right = 22, bottom = 16), bounds)
    }

    @Test
    fun `returns null when canvas is completely white or empty`() {
        val width = 20
        val height = 20
        val pixels = IntArray(width * height) { 0xFFFFFFFF.toInt() }

        assertNull(findContentTrimBounds(pixels, width, height))
    }

    @Test
    fun `returns null when content already fills the canvas`() {
        val width = 20
        val height = 20
        val pixels = IntArray(width * height) { 0xFF112233.toInt() }

        assertNull(findContentTrimBounds(pixels, width, height))
    }
}
