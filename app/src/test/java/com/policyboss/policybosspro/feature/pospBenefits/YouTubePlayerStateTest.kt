package com.policyboss.policybosspro.feature.pospBenefits.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubePlayerStateTest {
    private val state = YouTubePlayerState()

    private fun report(value: String?) = state.onSnapshot(YouTubeSnapshot.parse(value))

    @Test
    fun `page answers are read, anything else is ignored`() {
        assertEquals(YouTubeSnapshot(1, 12.5f, 596f, 0), YouTubeSnapshot.parse("\"1|12.5|596|0\""))
        listOf(null, "null", "\"\"", "\"x|1|2|0\"").forEach { assertNull(it, YouTubeSnapshot.parse(it)) }
        assertEquals(0f, YouTubeSnapshot.parse("\"1|NaN|undefined|0\"")!!.duration)
    }

    @Test
    fun `playing, pausing and time follow the player`() {
        report("\"-9|0|0|0\"")
        assertFalse(state.isReady)
        report("\"1|12.5|596|0\"")
        assertTrue(state.isReady && state.isPlaying)
        assertEquals(12.5f, state.positionSeconds)
        assertEquals(596f, state.durationSeconds)
        report("\"2|13|596|0\"")
        assertFalse(state.isPlaying)
    }

    @Test
    fun `a YouTube error shows the message, and try again starts over`() {
        report("\"1|40|596|0\"")
        report("\"-1|0|0|153\"")
        assertTrue(state.hasFailed)
        state.retry()
        assertFalse(state.hasFailed || state.isReady)
        assertEquals("continues where it stopped", 40f, state.positionSeconds)
    }

    @Test
    fun `a page that never answers fails after 20 seconds`() {
        repeat(YouTubePlayerState.MAX_UNANSWERED_CHECKS - 1) { report(null) }
        assertFalse(state.hasFailed)
        report(null)
        assertTrue(state.hasFailed)
    }

    @Test
    fun `time is written like YouTube`() {
        assertEquals(listOf("0:07", "9:56", "1:02:03"), listOf(7.9f, 596f, 3723f).map(::videoTime))
    }
}
