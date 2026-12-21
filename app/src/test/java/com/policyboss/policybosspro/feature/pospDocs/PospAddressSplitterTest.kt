package com.policyboss.policybosspro.feature.pospDocs

import com.policyboss.policybosspro.feature.pospDocs.util.PospAddressSplitter.split
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PospAddressSplitterTest {

    @Test fun `a short address stays on one line`() {
        assertEquals(Triple("", "", ""), split("  "))
        assertEquals(Triple("12  Some Street", "", ""), split("12, Some Street"))
    }

    @Test fun `a long address keeps every word, in order`() {
        val address = "FLAT 12-B SAMPLE HEIGHTS,SOME VERY LONG ROAD NAME,NEAR THE OLD MARKET,EXAMPLE NAGAR WEST,MUMBAI,MAHARASHTRA"
        val (first, second, third) = split(address)
        assertTrue(first.length <= 50 && second.length <= 50)
        assertEquals(address.replace(",", ", "), "$first $second $third")
    }
}
