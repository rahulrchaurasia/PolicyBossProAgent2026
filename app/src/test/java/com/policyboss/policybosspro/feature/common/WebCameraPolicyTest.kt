package com.policyboss.policybosspro.feature.common

import org.junit.Assert.assertEquals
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
    fun `camera and microphone are asked for, anything else refuses the whole request`() {
        val video = "android.webkit.resource.VIDEO_CAPTURE"
        val audio = "android.webkit.resource.AUDIO_CAPTURE"
        assertEquals(listOf("android.permission.CAMERA"), WebCameraPolicy.permissionsFor(arrayOf(video)))
        assertEquals(
            listOf("android.permission.CAMERA", "android.permission.RECORD_AUDIO"),
            WebCameraPolicy.permissionsFor(arrayOf(video, audio))
        )
        assertTrue(WebCameraPolicy.permissionsFor(emptyArray()).isEmpty())
        assertTrue(WebCameraPolicy.permissionsFor(arrayOf(video, "android.webkit.resource.MIDI_SYSEX")).isEmpty())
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
