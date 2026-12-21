package com.policyboss.policybosspro.feature.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebCameraPolicyTest {

    @Test
    fun `policyboss pages may use the camera`() {
        assertTrue(WebCameraPolicy.isTrusted("https://www.policyboss.com/"))
        assertTrue(WebCameraPolicy.isTrusted("https://policyboss.com"))
    }

    @Test
    fun `other, lookalike and insecure pages may not`() {
        listOf(
            "https://example.com/",
            "https://policyboss.com.example.com/",
            "https://notpolicyboss.com/",
            "http://www.policyboss.com/",
            "",
        ).forEach { assertFalse(it, WebCameraPolicy.isTrusted(it)) }
    }
}
