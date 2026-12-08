package com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareAccordionSectionModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuoteColumn
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesUiState
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class GeneratedPdfResult(
    val uri: Uri,
    val fileName: String
)

/**
 * Generates an A4 multi-page comparison PDF (`Compare_Quote_<CRN>.pdf`) matching the
 * PolicyBoss Web comparison PDF layout using native Android [PdfDocument].
 */
object CompareQuotePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 28f
    private const val MARGIN_TOP = 28f
    private const val MARGIN_BOTTOM = 28f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_H * 2

    fun fileNameFor(crn: String): String {
        val cleanCrn = crn.trim().ifBlank { "Quote" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "Compare_Quote_$cleanCrn.pdf"
    }

    fun generateAndSaveToDownloads(
        context: Context,
        state: CompareQuotesUiState
    ): GeneratedPdfResult {
        val fileName = fileNameFor(state.crnNumber)
        val document = buildPdfDocument(context, state)
        return try {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collection, values)
                    ?: error("Unable to create Downloads entry")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        document.writeTo(out)
                    } ?: error("Unable to open Downloads output stream")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                } catch (e: Throwable) {
                    resolver.delete(itemUri, null, null)
                    throw e
                }
                itemUri
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val outFile = File(downloadsDir, fileName)
                FileOutputStream(outFile).use { out ->
                    document.writeTo(out)
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }
            GeneratedPdfResult(uri = uri, fileName = fileName)
        } finally {
            document.close()
        }
    }

    fun generateToCache(
        context: Context,
        state: CompareQuotesUiState
    ): GeneratedPdfResult {
        val fileName = fileNameFor(state.crnNumber)
        val dir = File(context.cacheDir, "compare_pdfs")
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, fileName)
        val document = buildPdfDocument(context, state)
        return try {
            FileOutputStream(outFile).use { out ->
                document.writeTo(out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            GeneratedPdfResult(uri = uri, fileName = fileName)
        } finally {
            document.close()
        }
    }

    private fun buildPdfDocument(
        context: Context,
        state: CompareQuotesUiState
    ): PdfDocument {
        val document = PdfDocument()
        val palette = PdfPalette(context)
        val policyBossLogo = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_policyboss_logo)
        }.getOrNull()
        val insurerLogos = state.columns.map { col ->
            col.insurerLogoUrl?.let { fetchLogoBitmap(it) }
        }

        val colCount = state.columns.size.coerceIn(1, 3)
        val labelColWidth = when (colCount) {
            1 -> CONTENT_WIDTH * 0.56f
            2 -> CONTENT_WIDTH * 0.44f
            else -> CONTENT_WIDTH * 0.37f
        }
        val valueColWidth = (CONTENT_WIDTH - labelColWidth) / colCount

        val ctx = PdfCanvasContext(
            document = document,
            palette = palette,
            labelColWidth = labelColWidth,
            valueColWidth = valueColWidth,
            colCount = colCount
        )

        try {
            ctx.startNewPage()
            drawHeaderBlock(ctx, state, policyBossLogo, insurerLogos)
            drawComparisonTable(ctx, state)
            drawFooterBlock(ctx, state)
            ctx.finishCurrentPage()
        } finally {
            policyBossLogo?.recycle()
            insurerLogos.forEach { it?.recycle() }
        }
        return document
    }

    private fun drawHeaderBlock(
        ctx: PdfCanvasContext,
        state: CompareQuotesUiState,
        policyBossLogo: Bitmap?,
        insurerLogos: List<Bitmap?>
    ) {
        val p = ctx.palette
        val topY = ctx.cursorY

        // Top meta row: centered CRN + right-aligned Quote Date / PDF Date
        val crnText = if (state.crnNumber.isNotBlank()) "CRN : ${state.crnNumber}" else "CRN"
        ctx.canvas.drawText(
            crnText,
            PAGE_WIDTH / 2f,
            topY + 11f,
            p.centerBold10
        )
        ctx.canvas.drawText(
            "Quote Date : ${state.vehicleInfo.quoteDate}",
            PAGE_WIDTH - MARGIN_H,
            topY + 11f,
            p.rightRegular9
        )
        ctx.canvas.drawText(
            "PDF Date : ${state.vehicleInfo.pdfDate}",
            PAGE_WIDTH - MARGIN_H,
            topY + 23f,
            p.rightRegular9
        )
        ctx.cursorY = topY + 32f

        // Vehicle & Policy summary strip
        val v = state.vehicleInfo
        val summaryLine = buildString {
            append("Make Model : ").append(v.makeModel)
            append("  |  Fuel : ").append(v.fuel)
            append("  |  Variant : ").append(v.variant)
            append("  |  RTO : ").append(v.rto)
            append("  |  Reg Date : ").append(v.regDate)
            append("  |  Expiry Date : ").append(v.expiryDate)
            append("  |  Last Claim Status : ").append(v.lastClaimStatus)
            append("  |  Last Year NCB : ").append(v.lastYearNcb)
            append("  |  New NCB : ").append(v.newNcb)
        }
        val summaryLayout = createStaticLayout(
            text = summaryLine,
            paint = p.summaryTextPaint,
            width = CONTENT_WIDTH.toInt(),
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        ctx.canvas.save()
        ctx.canvas.translate(MARGIN_H, ctx.cursorY)
        summaryLayout.draw(ctx.canvas)
        ctx.canvas.restore()
        ctx.cursorY += summaryLayout.height + 14f

        // Brand logo + Insurer logos row
        val logoRowHeight = 46f
        ctx.ensureSpace(logoRowHeight + 8f)
        val rowTop = ctx.cursorY

        if (policyBossLogo != null) {
            val scaledW = 96f
            val scaledH = (policyBossLogo.height.toFloat() / policyBossLogo.width.coerceAtLeast(1)) * scaledW
            val clampedH = scaledH.coerceAtMost(26f)
            val finalW = (policyBossLogo.width.toFloat() / policyBossLogo.height.coerceAtLeast(1)) * clampedH
            val dst = RectF(MARGIN_H, rowTop, MARGIN_H + finalW, rowTop + clampedH)
            ctx.canvas.drawBitmap(policyBossLogo, null, dst, p.bitmapPaint)
            ctx.canvas.drawText(
                "Landmark Insurance Brokers Pvt. Ltd.",
                MARGIN_H,
                rowTop + clampedH + 10f,
                p.mutedSmall7
            )
        } else {
            ctx.canvas.drawText("PolicyBoss.com", MARGIN_H, rowTop + 14f, p.bold10)
            ctx.canvas.drawText(
                "Landmark Insurance Brokers Pvt. Ltd.",
                MARGIN_H,
                rowTop + 26f,
                p.mutedSmall7
            )
        }

        state.columns.forEachIndexed { index, col ->
            val colLeft = ctx.valueColLeft(index)
            val colCenterX = colLeft + ctx.valueColWidth / 2f
            val logo = insurerLogos.getOrNull(index)
            if (logo != null) {
                val maxW = (ctx.valueColWidth - 18f).coerceAtLeast(36f)
                val maxH = 30f
                val aspect = logo.width.toFloat() / logo.height.coerceAtLeast(1)
                var w = maxH * aspect
                var h = maxH
                if (w > maxW) {
                    w = maxW
                    h = w / aspect
                }
                val topOffset = rowTop + (logoRowHeight - h) / 2f - 4f
                val dst = RectF(colCenterX - w / 2f, topOffset, colCenterX + w / 2f, topOffset + h)
                ctx.canvas.drawBitmap(logo, null, dst, p.bitmapPaint)
            } else {
                val titleLayout = createStaticLayout(
                    text = col.insurerName,
                    paint = p.insurerFallbackPaint,
                    width = (ctx.valueColWidth - 8f).toInt().coerceAtLeast(40),
                    alignment = Layout.Alignment.ALIGN_CENTER
                )
                ctx.canvas.save()
                ctx.canvas.translate(colLeft + 4f, rowTop + (logoRowHeight - titleLayout.height) / 2f)
                titleLayout.draw(ctx.canvas)
                ctx.canvas.restore()
            }
        }

        ctx.cursorY = rowTop + logoRowHeight + 6f
        ctx.drawDivider()
        ctx.cursorY += 8f
    }

    private fun drawComparisonTable(
        ctx: PdfCanvasContext,
        state: CompareQuotesUiState
    ) {
        val p = ctx.palette

        // 1. Premium Row (blue pill per insurer)
        ctx.ensureSpace(34f)
        val premTop = ctx.cursorY
        ctx.canvas.drawText("Premium", MARGIN_H, premTop + 16f, p.bold10)
        state.columns.forEachIndexed { index, col ->
            val colLeft = ctx.valueColLeft(index)
            val pillW = (ctx.valueColWidth - 18f).coerceIn(58f, 92f)
            val pillLeft = colLeft + (ctx.valueColWidth - pillW) / 2f
            val pillRect = RectF(pillLeft, premTop + 2f, pillLeft + pillW, premTop + 23f)
            ctx.canvas.drawRoundRect(pillRect, 5f, 5f, p.bluePillPaint)
            ctx.canvas.drawText(
                col.formattedFinalPremium,
                pillRect.centerX(),
                pillRect.centerY() + 3.5f,
                p.whiteCenterBold95
            )
        }
        ctx.cursorY = premTop + 30f

        // 2. IDV Row
        drawKeyValueRow(ctx, "IDV", state.columns.map { it.formattedIdv }, isBoldLabel = true)

        // 3. Own Damage Premium (A)
        drawAccordionSection(ctx, state.odSection)

        // 4. Third Party Premium (B)
        drawAccordionSection(ctx, state.tpSection)

        // 5. Addon Details (C)
        state.addonSection?.let { section ->
            drawAccordionSection(ctx, section)
        }

        // 6. Service Tax/GST (D)
        ctx.cursorY += 4f
        ctx.drawDivider()
        ctx.cursorY += 6f
        drawKeyValueRow(
            ctx = ctx,
            label = state.gstRow.label,
            values = state.gstRow.values,
            isBoldLabel = true,
            isBoldValues = true
        )
        ctx.cursorY += 4f
        ctx.drawDivider()
    }

    private fun drawAccordionSection(
        ctx: PdfCanvasContext,
        section: CompareAccordionSectionModel
    ) {
        val p = ctx.palette
        ctx.cursorY += 4f
        ctx.ensureSpace(26f)

        val bandRect = RectF(MARGIN_H, ctx.cursorY, PAGE_WIDTH - MARGIN_H, ctx.cursorY + 22f)
        ctx.canvas.drawRect(bandRect, p.sectionBgPaint)
        ctx.canvas.drawText(section.title, MARGIN_H + 4f, ctx.cursorY + 14.5f, p.bold10)

        section.totals.forEachIndexed { index, total ->
            val centerX = ctx.valueColLeft(index) + ctx.valueColWidth / 2f
            ctx.canvas.drawText(total, centerX, ctx.cursorY + 14.5f, p.centerBold95)
        }
        ctx.cursorY += 25f

        section.rows.forEach { row ->
            val labelText = if (!row.inlineLabel.isNullOrBlank()) {
                "${row.label} (${row.inlineLabel})"
            } else {
                row.label
            }
            drawKeyValueRow(ctx, labelText, row.values)
        }
    }

    private fun drawKeyValueRow(
        ctx: PdfCanvasContext,
        label: String,
        values: List<String>,
        isBoldLabel: Boolean = false,
        isBoldValues: Boolean = false
    ) {
        val p = ctx.palette
        val labelPaint = if (isBoldLabel) p.labelBoldPaint else p.labelRegularPaint
        val labelLayout = createStaticLayout(
            text = label,
            paint = labelPaint,
            width = (ctx.labelColWidth - 8f).toInt().coerceAtLeast(60),
            alignment = Layout.Alignment.ALIGN_NORMAL
        )
        val rowHeight = (labelLayout.height + 10f).coerceAtLeast(22f)
        ctx.ensureSpace(rowHeight)

        val rowTop = ctx.cursorY
        ctx.canvas.save()
        ctx.canvas.translate(MARGIN_H + 4f, rowTop + 4f)
        labelLayout.draw(ctx.canvas)
        ctx.canvas.restore()

        val valuePaint = if (isBoldValues) p.centerBold95 else p.centerRegular95
        val baselineY = rowTop + rowHeight / 2f + 3f
        values.forEachIndexed { index, value ->
            val centerX = ctx.valueColLeft(index) + ctx.valueColWidth / 2f
            ctx.canvas.drawText(value, centerX, baselineY, valuePaint)
        }

        ctx.cursorY = rowTop + rowHeight
    }

    private fun drawFooterBlock(
        ctx: PdfCanvasContext,
        state: CompareQuotesUiState
    ) {
        val p = ctx.palette
        val posp = state.pospInfo
        val lines = buildList {
            add("PS: The above Quotations are subject to verification by respective insurance companies." to false)
            if (posp.name.isNotBlank()) add("Name: ${posp.name}" to true)
            if (posp.email.isNotBlank()) add("Email: ${posp.email}" to true)
            if (posp.mobile.isNotBlank()) add("Mobile: ${posp.mobile}" to true)
            add("LANDMARK INSURANCE BROKERS PRIVATE LIMITED" to true)
            add("Regd. Off: 1187/22, 4th Floor (above ICICI Bank ATM), Venkatesh Meher, Ghole Road, Shivaji Nagar, Pune (Maharashtra) - 411005." to false)
            add("IRDAI COR No: 216 | Broker Code: DB 089/03" to false)
            add("Website: www.policyboss.com | Toll Free: 1800-419-419-9" to false)
        }

        ctx.cursorY += 12f
        lines.forEach { (text, isBold) ->
            val paint = if (isBold) p.footerBoldPaint else p.footerRegularPaint
            val layout = createStaticLayout(
                text = text,
                paint = paint,
                width = CONTENT_WIDTH.toInt(),
                alignment = Layout.Alignment.ALIGN_CENTER
            )
            ctx.ensureSpace(layout.height + 4f)
            ctx.canvas.save()
            ctx.canvas.translate(MARGIN_H, ctx.cursorY)
            layout.draw(ctx.canvas)
            ctx.canvas.restore()
            ctx.cursorY += layout.height + 3f
        }
    }

    private fun fetchLogoBitmap(rawUrl: String): Bitmap? {
        val cleanUrl = rawUrl.trim().replace(" ", "%20")
        if (!cleanUrl.startsWith("http", ignoreCase = true)) return null
        return runCatching {
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                instanceFollowRedirects = true
            }
            conn.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    private fun createStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
        .setAlignment(alignment)
        .setLineSpacing(0f, 1.12f)
        .setIncludePad(false)
        .build()

    private class PdfCanvasContext(
        private val document: PdfDocument,
        val palette: PdfPalette,
        val labelColWidth: Float,
        val valueColWidth: Float,
        val colCount: Int
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas
            private set
        var cursorY: Float = MARGIN_TOP

        fun startNewPage() {
            finishCurrentPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(info)
            currentPage = page
            canvas = page.canvas
            cursorY = MARGIN_TOP
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun valueColLeft(index: Int): Float = MARGIN_H + labelColWidth + index * valueColWidth

        fun drawDivider() {
            canvas.drawLine(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY, palette.dividerPaint)
        }

        fun finishCurrentPage() {
            currentPage?.let {
                document.finishPage(it)
                currentPage = null
            }
        }
    }

    private class PdfPalette(context: Context) {
        private val regularTypeface: Typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.geist_regular)
        }.getOrNull() ?: Typeface.DEFAULT

        private val mediumTypeface: Typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.geist_medium)
        }.getOrNull() ?: regularTypeface

        private val boldTypeface: Typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.geist_bold)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        private val textDark = Color.parseColor("#101828")
        private val textSecondary = Color.parseColor("#475569")
        private val brandBlue = Color.parseColor("#4B9DF9")

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }

        val sectionBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }

        val bluePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandBlue
            style = Paint.Style.FILL
        }

        val bold10 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10f
            typeface = boldTypeface
        }

        val centerBold10 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 10f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }

        val centerBold95 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9.5f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }

        val centerRegular95 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9.5f
            typeface = regularTypeface
            textAlign = Paint.Align.CENTER
        }

        val whiteCenterBold95 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
        }

        val rightRegular9 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 9f
            typeface = mediumTypeface
            textAlign = Paint.Align.RIGHT
        }

        val mutedSmall7 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 7f
            typeface = regularTypeface
        }

        val summaryTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 8.5f
            typeface = mediumTypeface
        }

        val insurerFallbackPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9.5f
            typeface = boldTypeface
        }

        val labelRegularPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 9.2f
            typeface = regularTypeface
        }

        val labelBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 9.8f
            typeface = boldTypeface
        }

        val footerRegularPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 8.5f
            typeface = regularTypeface
        }

        val footerBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textDark
            textSize = 8.8f
            typeface = boldTypeface
        }
    }
}
