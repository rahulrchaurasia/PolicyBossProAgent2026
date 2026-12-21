package com.policyboss.policybosspro.feature.pospDocs.util

/** Splits the one-line address from the PAN check into the form's three lines, as the website does. */
object PospAddressSplitter {

    fun split(fullAddress: String): Triple<String, String, String> {
        val text = fullAddress.trim()
        if (text.length <= PospDocValidator.MAX_ADDRESS_LINE) return Triple(text.replace(',', ' ').trim(), "", "")

        val lines = mutableListOf("", "", "")
        var index = 0
        val words = text.replace(",", ", ").replace("-", "- ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        words.forEach { word ->
            // The last line takes whatever is left; the form asks the user to shorten it
            while (index < 2 && "${lines[index]} $word".trim().length > PospDocValidator.MAX_ADDRESS_LINE) index++
            lines[index] = "${lines[index]} $word".trim()
        }
        val (first, second, third) = lines.map { it.replace("- ", "-") }
        return Triple(first, second, third)
    }
}
