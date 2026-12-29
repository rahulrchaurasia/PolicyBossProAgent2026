package com.policyboss.policybosspro.feature.pospTraining.model

/** A piece of a training page, ready to draw. */
sealed interface PospTrainingBlock {
    data class Heading(val text: String) : PospTrainingBlock
    data class Paragraph(val text: List<PospTrainingText>) : PospTrainingBlock

    /** [marker] is "•" or a number, "2." */
    data class Bullet(val marker: String, val text: List<PospTrainingText>) : PospTrainingBlock
    data class Image(val url: String) : PospTrainingBlock
    data class Table(val rows: List<List<PospTrainingCell>>) : PospTrainingBlock
}

data class PospTrainingText(val text: String, val isBold: Boolean = false, val isItalic: Boolean = false, val isUnderlined: Boolean = false)

data class PospTrainingCell(val text: String, val isHeader: Boolean)

/**
 * Turns the course's HTML into blocks. It knows the tags the course uses and copes with the ones
 * left open; an unknown tag is dropped and its text is kept.
 */
object PospTrainingHtml {

    private val TOKEN = Regex("<!--.*?-->|</?[a-zA-Z][^>]*>", RegexOption.DOT_MATCHES_ALL)
    private val SPACES = Regex("[\\s\\u00A0]+")
    private val ENTITY = Regex("&(#\\d+|[a-zA-Z]+);")

    /** Where the website keeps the course pictures. */
    private const val IMAGES = "https://origin-cdnh.policyboss.com/website/UI22/images/"

    fun parse(html: String): List<PospTrainingBlock> = Reader(html).read()

    private class ListLevel(val isNumbered: Boolean) { var count = 0 }

    private class Reader(private val html: String) {
        private val blocks = mutableListOf<PospTrainingBlock>()
        private val line = mutableListOf<PospTrainingText>()
        private val lists = ArrayDeque<ListLevel>()
        /** One entry per open span: is it one of the course's headings? */
        private val spans = ArrayDeque<Boolean>()
        private var bold = 0
        private var italic = 0
        private var underline = 0
        private var isHeading = false
        private var marker: String? = null

        /** Null outside a table of data. */
        private var rows: MutableList<MutableList<PospTrainingCell>>? = null
        private var cell: StringBuilder? = null
        private var isHeaderCell = false

        fun read(): List<PospTrainingBlock> {
            var from = 0
            TOKEN.findAll(html).forEach { token ->
                text(html.substring(from, token.range.first))
                from = token.range.last + 1
                if (!token.value.startsWith("<!--")) tag(token.value, from)
            }
            text(html.substring(from))
            endCell()
            endTable()
            flush()
            return blocks
        }

        private fun text(raw: String) {
            if (raw.isEmpty()) return
            val clean = decode(raw).replace(SPACES, " ")
            cell?.let { it.append(clean); return }
            if (rows != null) return // spaces between cells
            line += PospTrainingText(clean, bold > 0 || spans.any { it }, italic > 0, underline > 0)
        }

        private fun tag(tag: String, next: Int) {
            val isEnd = tag.startsWith("</")
            val name = tag.drop(if (isEnd) 2 else 1).takeWhile { it.isLetterOrDigit() }.lowercase()
            when (name) {
                "br" -> newLine()
                "b", "strong" -> bold = step(bold, isEnd)
                "i", "em" -> italic = step(italic, isEnd)
                "u" -> underline = step(underline, isEnd)
                "span" -> if (isEnd) spans.removeLastOrNull() else spans.addLast("heading" in tag)
                "h1", "h2", "h3", "h4" -> { flush(); isHeading = !isEnd }
                "p", "div" -> flush()
                "ul", "ol" -> { flush(); if (isEnd) lists.removeLastOrNull() else lists.addLast(ListLevel(name == "ol")) }
                "li" -> { flush(); marker = if (isEnd) null else nextMarker(tag) }
                "img" -> if (cell == null) image(tag)
                "table" -> if (isEnd) { endCell(); endTable() } else { flush(); if (isData(next)) rows = mutableListOf() }
                "tr" -> { endCell(); if (rows == null) flush() else if (!isEnd) rows?.add(mutableListOf()) }
                "td", "th" -> {
                    endCell()
                    if (rows == null) flush() else if (!isEnd) { cell = StringBuilder(); isHeaderCell = name == "th" }
                }
            }
        }

        private fun step(depth: Int, isEnd: Boolean) = if (isEnd) (depth - 1).coerceAtLeast(0) else depth + 1

        /** The course also uses tables only to put a picture beside text; their cells have no border. */
        private fun isData(from: Int): Boolean {
            val end = html.indexOf("</table", from, ignoreCase = true).let { if (it < 0) html.length else it }
            return "border" in html.substring(from, end)
        }

        private fun nextMarker(tag: String): String {
            val list = lists.lastOrNull()
            if (list == null || !list.isNumbered || "disc" in tag) return "•"
            list.count++
            return "${list.count}."
        }

        private fun newLine() {
            cell?.append('\n') ?: run { line += PospTrainingText("\n") }
        }

        private fun image(tag: String) {
            val source = Regex("src\\s*=\\s*[\"']([^\"']+)").find(tag)?.groupValues?.get(1)?.trim() ?: return
            flush()
            // A relative address is broken on the website itself; the file is in the pictures folder
            blocks += PospTrainingBlock.Image(if (source.startsWith("http")) source else IMAGES + source.substringAfterLast('/'))
        }

        private fun endCell() {
            val text = cell?.toString() ?: return
            cell = null
            val tidy = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
            val table = rows ?: return
            if (table.isEmpty()) table += mutableListOf<PospTrainingCell>()
            table.last() += PospTrainingCell(tidy, isHeaderCell)
        }

        private fun endTable() {
            val table = rows?.filter { row -> row.any { it.text.isNotEmpty() } } ?: return
            rows = null
            if (table.isNotEmpty()) blocks += PospTrainingBlock.Table(table)
        }

        /** Ends the paragraph. An empty line, or a line with its own bullet, starts a new one. */
        private fun flush() {
            if (cell != null) {
                cell?.append('\n')
                return
            }
            val lines = mutableListOf(mutableListOf<PospTrainingText>())
            line.forEach { if (it.text == "\n") lines += mutableListOf<PospTrainingText>() else lines.last() += it }
            line.clear()
            val open = mutableListOf<List<PospTrainingText>>()
            lines.map { trim(it) }.forEach { text ->
                val first = text.firstOrNull()?.text
                when {
                    first == null -> emit(open)
                    first[0] == '•' || first[0] == '✓' -> {
                        emit(open)
                        marker = first.take(1)
                        open += trim(listOf(text[0].copy(text = first.drop(1))) + text.drop(1))
                        emit(open)
                    }
                    else -> open += text
                }
            }
            emit(open)
        }

        private fun emit(open: MutableList<List<PospTrainingText>>) {
            val text = open.filter { it.isNotEmpty() }
                .flatMapIndexed { index, runs -> if (index == 0) runs else listOf(PospTrainingText("\n")) + runs }
            open.clear()
            if (text.isEmpty()) return
            val mark = marker
            blocks += when {
                mark != null -> PospTrainingBlock.Bullet(mark, if (isHeading) text.map { it.copy(isBold = true) } else text)
                isHeading -> PospTrainingBlock.Heading(text.joinToString("") { it.text })
                else -> PospTrainingBlock.Paragraph(text)
            }
            marker = null
        }

        private fun trim(runs: List<PospTrainingText>): List<PospTrainingText> {
            val list = runs.dropWhile { it.text.isBlank() }.dropLastWhile { it.text.isBlank() }.toMutableList()
            if (list.isEmpty()) return list
            list[0] = list[0].copy(text = list[0].text.trimStart())
            list[list.lastIndex] = list.last().copy(text = list.last().text.trimEnd())
            return list
        }

        private fun decode(text: String): String = if ('&' !in text) text else ENTITY.replace(text) { match ->
            when (val name = match.groupValues[1]) {
                "amp" -> "&"
                "lt" -> "<"
                "gt" -> ">"
                "quot" -> "\""
                "apos" -> "'"
                "nbsp" -> " "
                else -> name.removePrefix("#").toIntOrNull()?.takeIf { name[0] == '#' && it in 32..0xFFFF }?.toChar()?.toString()
                    ?: match.value
            }
        }
    }
}
