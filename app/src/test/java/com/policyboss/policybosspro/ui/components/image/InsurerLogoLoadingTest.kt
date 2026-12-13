package com.policyboss.policybosspro.ui.components.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InsurerLogoLoadingTest {

    @Test
    fun `logo name becomes a webp url`() {
        val base = "https://origin-cdnh.policyboss.com/website/UI22/images/insurer_logo/"
        assertEquals(base + "chola.webp", insurerWebpLogoUrl("chola.png"))
        assertEquals(base + "chola.webp", insurerWebpLogoUrl(" chola "))
        assertEquals(base + "Go%20Digit.webp", insurerWebpLogoUrl("Go Digit.png"))
    }

    @Test
    fun `no logo name gives no url`() {
        listOf(null, "", "  ").forEach { assertNull(insurerWebpLogoUrl(it)) }
    }
}
