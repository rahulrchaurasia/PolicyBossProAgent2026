package com.policyboss.policybosspro.feature.pospTraining

import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingBlock.Bullet
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingBlock.Heading
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingBlock.Image
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingBlock.Paragraph
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingBlock.Table
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingCell
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingHtml.parse
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingText
import org.junit.Assert.assertEquals
import org.junit.Test

class PospTrainingHtmlTest {

    private fun plain(text: String) = Paragraph(listOf(PospTrainingText(text)))

    @Test fun `paragraphs, line breaks and marked words`() {
        assertEquals(
            listOf(
                Paragraph(listOf(PospTrainingText("Risk", isBold = true), PospTrainingText(" is chance."))),
                Paragraph(listOf(PospTrainingText("one"), PospTrainingText("\n"), PospTrainingText("two"))),
            ),
            parse("<p>\n<span class=\"chapter-heading x\"> Risk</span> is\n  chance.<br><br>one<br>two</p>")
        )
        assertEquals(listOf(plain("5 < 6 & more")), parse("5 < 6 &amp; more"))
        assertEquals(emptyList<Any>(), parse(" <p>&nbsp;</p><!-- a <b> --> "))
    }

    @Test fun `headings and lists, also the course's list inside a heading`() {
        assertEquals(
            listOf(Heading("Contents"), Bullet("•", listOf(PospTrainingText("a"))), Bullet("•", listOf(PospTrainingText("b")))),
            parse("<h3 class='x'>Contents</h3><ul><li>a</li><li>b</ul>")
        )
        val bold = { text: String -> listOf(PospTrainingText(text, isBold = true)) }
        assertEquals(
            listOf(Bullet("1.", bold("IRDAI")), Bullet("2.", bold("Insurers"))),
            parse("<ol>\n<h3><li>IRDAI</li></h3>\n<h3><li>Insurers</li></h3></ol>")
        )
    }

    @Test fun `typed bullets become bullets`() {
        assertEquals(
            listOf(plain("Such as:"), Bullet("•", listOf(PospTrainingText("fire"))), Bullet("•", listOf(PospTrainingText("theft")))),
            parse("Such as:<br>\u2022 fire<br>\u2022\u00a0\u00a0theft")
        )
    }

    @Test fun `a table of data stays a table, a table for layout does not`() {
        assertEquals(
            listOf(Table(listOf(
                listOf(PospTrainingCell("Type", true), PospTrainingCell("Cover", true)),
                listOf(PospTrainingCell("Fire", false), PospTrainingCell("a\nb", false)),
            ))),
            parse("<table><tr><th style='border: 1px'>Type</th><th>Cover</th></tr><tr><td>Fire</td><td><p>a</p><br>b</td></tr></table>")
        )
        assertEquals(
            listOf(Image("https://x.example/a.png"), plain("text")),
            parse("<table><tr><td class='mv'><img src='https://x.example/a.png' /></td><td class='mv'><p>text</p></td></tr></table>")
        )
    }

    @Test fun `a relative picture is taken from the pictures folder`() {
        assertEquals(
            listOf(Image("https://origin-cdnh.policyboss.com/website/UI22/images/PhyHaz.png")),
            parse("<img src='images/Training-Images/PhyHaz.png' />")
        )
    }
}
