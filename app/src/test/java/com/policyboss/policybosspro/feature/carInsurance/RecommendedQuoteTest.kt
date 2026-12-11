package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.pickRecommendedQuote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** "Recommended" = cheapest price shown on the cards; held only while polling. */
class RecommendedQuoteTest {

    // Net: A < B < C. With Zextra on (net + bundle): B 3200 < A 3700 < C 3800.
    private val quoteA = MotorQuote(id = "A", insurerName = "A", finalPremium = 2800, zextraBundlePremium = 900)
    private val quoteB = MotorQuote(id = "B", insurerName = "B", finalPremium = 3000, zextraBundlePremium = 200)
    private val quoteC = MotorQuote(id = "C", insurerName = "C", finalPremium = 3500, zextraBundlePremium = 300)
    private val quotes = listOf(quoteA, quoteB, quoteC)

    @Test
    fun `picks the cheapest net premium when Zextra is off`() {
        assertEquals("A", pickRecommendedQuote(quotes, isZextraBundleEnabled = false)?.id)
    }

    @Test
    fun `picks the cheapest shown price when Zextra is on`() {
        assertEquals("B", pickRecommendedQuote(quotes, isZextraBundleEnabled = true)?.id)
    }

    @Test
    fun `held quote wins while it is still in the list`() {
        assertEquals("C", pickRecommendedQuote(quotes, false, heldQuoteId = "C")?.id)
        assertEquals("A", pickRecommendedQuote(quotes, false, heldQuoteId = "GONE")?.id)
    }

    @Test
    fun `no quotes means no recommendation`() {
        assertNull(pickRecommendedQuote(emptyList(), isZextraBundleEnabled = true))
    }

    @Test
    fun `ui state recommends the Zextra-aware cheapest and pins it first`() {
        val state = NewCarUiState(quotes = quotes, isZextraBundleEnabled = true)
        assertEquals("B", state.recommendedQuote?.id)
        assertEquals(listOf("B", "A", "C"), state.sortedQuotes.map { it.id })
        assertEquals(listOf("A", "C"), state.otherQuotes.map { it.id })
        // Toggling Zextra re-picks without any extra call
        assertEquals("A", state.copy(isZextraBundleEnabled = false).recommendedQuote?.id)
    }

    @Test
    fun `hold applies only while polling`() {
        val polling = NewCarUiState(
            quotes = quotes,
            isZextraBundleEnabled = false,
            heldRecommendedQuoteId = "C",
            premiumPollStatus = PremiumPollStatus.POLLING
        )
        assertEquals("C", polling.recommendedQuote?.id)
        assertEquals("A", polling.copy(premiumPollStatus = PremiumPollStatus.COMPLETE).recommendedQuote?.id)
    }
}
