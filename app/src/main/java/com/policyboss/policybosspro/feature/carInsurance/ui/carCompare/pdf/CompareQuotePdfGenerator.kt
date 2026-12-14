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
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil3.SingletonImageLoader
import coil3.request.SuccessResult
import coil3.toBitmap
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareAccordionSectionModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareGridRowModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carCompare.model.CompareQuotesUiState
import com.policyboss.policybosspro.ui.components.image.buildTrimmedLogoRequest
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class GeneratedPdfResult(
    val uri: Uri,
    val fileName: String
)

/**
 * Generates an A4 multi-page comparison PDF (`Compare_Quote_<CRN>.pdf`) laid out like the Compare
 * screen: one column per insurer, with each label repeated above its value.
 */
object CompareQuotePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 28f
    private const val MARGIN_TOP = 20f
    /** Leaves room for the page number below the content. */
    private const val MARGIN_BOTTOM = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_H * 2

    private const val CELL_PADDING_H = 10f
    private const val ROW_PADDING_V = 3f
    private const val LOGO_MAX_WIDTH = 110f
    private const val LOGO_HEIGHT = 44f
    private const val REPEATED_LOGO_HEIGHT = 32f
    private const val LOGO_TIMEOUT_MS = 5_000L

    fun fileNameFor(crn: String, isPolicyDetailPdf: Boolean = false): String {
        val cleanCrn = crn.trim().ifBlank { "Quote" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val prefix = if (isPolicyDetailPdf) "Quote Details" else "Compare_Quote"
        return "${prefix}_$cleanCrn.pdf"
    }

    suspend fun generateAndSaveToDownloads(
        context: Context,
        state: CompareQuotesUiState
    ): GeneratedPdfResult = withContext(Dispatchers.IO) {
        val fileName = fileNameFor(state.crnNumber, isPolicyDetailPdf = state.isPolicyDetailPdf)
        val document = buildPdfDocument(context, state)
        try {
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
                writeDocumentToFile(document, outFile)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }
            GeneratedPdfResult(uri = uri, fileName = fileName)
        } finally {
            document.close()
        }
    }

    suspend fun generateToCache(
        context: Context,
        state: CompareQuotesUiState
    ): GeneratedPdfResult = withContext(Dispatchers.IO) {
        val fileName = fileNameFor(state.crnNumber, isPolicyDetailPdf = state.isPolicyDetailPdf)
        val dir = File(context.cacheDir, "compare_pdfs")
        if (!dir.exists()) dir.mkdirs()
        val outFile = File(dir, fileName)
        val document = buildPdfDocument(context, state)
        try {
            writeDocumentToFile(document, outFile)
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

    private fun writeDocumentToFile(document: PdfDocument, outFile: File) {
        FileOutputStream(outFile).use { out ->
            document.writeTo(out)
        }
    }

    private suspend fun buildPdfDocument(
        context: Context,
        state: CompareQuotesUiState
    ): PdfDocument {
        val policyBossLogo = runCatching {
            BitmapFactory.decodeResource(
                context.resources,
                R.drawable.ic_policyboss_logo,
                BitmapFactory.Options().apply { inScaled = false }
            )
        }.getOrNull()
        // Owned by Coil's cache: never recycle
        val insurerLogos = coroutineScope {
            state.columns.map { col -> async { loadLogo(context, col.insurerLogoUrl, col.insurerLogoBackupUrl) } }.awaitAll()
        }
        val palette = PdfPalette(context)

        // The first pass only counts pages, for "Page 1 of 2"
        val draft = PdfDocument()
        val pageCount = try {
            drawDocument(draft, palette, state, policyBossLogo, insurerLogos, pageCount = 1)
        } finally {
            draft.close()
        }

        val document = PdfDocument()
        try {
            drawDocument(document, palette, state, policyBossLogo, insurerLogos, pageCount)
        } catch (e: Throwable) {
            document.close()
            throw e
        }
        return document
    }

    /** Returns the number of pages drawn. */
    private fun drawDocument(
        document: PdfDocument,
        palette: PdfPalette,
        state: CompareQuotesUiState,
        policyBossLogo: Bitmap?,
        insurerLogos: List<Bitmap?>,
        pageCount: Int
    ): Int {
        val ctx = PdfCanvasContext(
            document = document,
            palette = palette,
            colCount = state.columns.size.coerceIn(1, 3),
            pageCount = pageCount
        )
        try {
            ctx.startNewPage()
            drawHeaderBlock(ctx, state, policyBossLogo)
            drawInsurerHeader(ctx, state, insurerLogos, isRepeated = false)
            ctx.onContinuationPage = { drawInsurerHeader(ctx, state, insurerLogos, isRepeated = true) }

            drawSection(ctx, state.odSection)
            drawSection(ctx, state.tpSection)
            state.addonSection?.let { drawSection(ctx, it) }

            // GST + Final Premium (only for Policy Detail PDF) stay with the footer, so the footer is never alone on a page
            val footer = footerLayouts(ctx, state)
            val gst = bandLayouts(ctx, state.gstRow.label, state.gstRow.values)
            val finalPremiumBand = if (state.isPolicyDetailPdf && ctx.isSingleColumn) {
                state.columns.firstOrNull()?.let { col ->
                    bandLayouts(ctx, "Final Premium", listOf(col.formattedFinalPremium))
                }
            } else {
                null
            }
            ctx.ensureSpace(gst.height + (finalPremiumBand?.height ?: 0f) + footerHeight(footer))
            drawBand(ctx, gst, isFilled = false)
            finalPremiumBand?.let { drawBand(ctx, it, isFilled = true) }
            drawFooter(ctx, footer)
        } finally {
            ctx.finishCurrentPage()
        }
        return ctx.pageNumber
    }

    private fun drawHeaderBlock(
        ctx: PdfCanvasContext,
        state: CompareQuotesUiState,
        policyBossLogo: Bitmap?
    ) {
        val p = ctx.palette
        val topY = ctx.cursorY
        val v = state.vehicleInfo

        // One line: brand on the left, CRN centered, dates on the right
        val crnText = if (state.crnNumber.isNotBlank()) "CRN : ${state.crnNumber}" else "CRN"
        val logoHeight = 28f
        val crn = layout(crnText, p.crn, CONTENT_WIDTH, Layout.Alignment.ALIGN_CENTER)
        ctx.drawLayout(crn, MARGIN_H, topY + (logoHeight - crn.height) / 2f)
        val dateText = if (state.isPolicyDetailPdf) {
            "Date : ${v.pdfDate.ifBlank { v.quoteDate }}"
        } else {
            "Quote Date : ${v.quoteDate}\nPDF Date : ${v.pdfDate}"
        }
        val dates = layout(
            dateText,
            p.muted,
            CONTENT_WIDTH,
            Layout.Alignment.ALIGN_OPPOSITE
        )
        ctx.drawLayout(dates, MARGIN_H, topY + (logoHeight - dates.height) / 2f)

        var brandY = topY
        if (policyBossLogo != null) {
            val logoWidth = logoHeight * policyBossLogo.width / policyBossLogo.height.coerceAtLeast(1)
            ctx.canvas.drawBitmap(
                policyBossLogo,
                null,
                RectF(MARGIN_H, topY, MARGIN_H + logoWidth, topY + logoHeight),
                p.bitmap
            )
            brandY += logoHeight + 2f
        }
        // Wraps rather than running into the CRN
        val brandWidth = (CONTENT_WIDTH - p.crn.measureText(crnText)) / 2f - 8f
        val brand = layout("Landmark Insurance Brokers Pvt. Ltd.", p.muted, brandWidth)
        ctx.drawLayout(brand, MARGIN_H, brandY)
        ctx.cursorY = maxOf(topY + logoHeight, brandY + brand.height) + 8f

        // Vehicle & policy summary inside a soft rounded card
        val summaryText = listOf(
            "Make Model : ${v.makeModel}",
            "Fuel : ${v.fuel}",
            "Variant : ${v.variant}",
            "RTO : ${v.rto}",
            "Reg Date : ${v.regDate}",
            "Expiry Date : ${v.expiryDate}",
            "Last Claim Status : ${v.lastClaimStatus}",
            "Last Year NCB : ${v.lastYearNcb}",
            "New NCB : ${v.newNcb}"
        ).joinToString("\u00A0\u00A0| ") { it.replace(' ', '\u00A0') }
        val summaryPadH = 10f
        val summaryPadV = 7f
        val summary = layout(summaryText, p.summary, CONTENT_WIDTH - summaryPadH * 2, Layout.Alignment.ALIGN_CENTER)
        val boxTop = ctx.cursorY
        val boxBottom = boxTop + summary.height + summaryPadV * 2
        val summaryRect = RectF(MARGIN_H, boxTop, PAGE_WIDTH - MARGIN_H, boxBottom)
        ctx.canvas.drawRoundRect(summaryRect, 8f, 8f, p.summaryFill)
        ctx.canvas.drawRoundRect(summaryRect, 8f, 8f, p.borderStroke)
        ctx.drawLayout(summary, MARGIN_H + summaryPadH, boxTop + summaryPadV)
        ctx.cursorY = boxBottom + 10f
    }

    /** Logo and name of each insurer, plus premium and IDV unless [isRepeated] on a later page. */
    private fun drawInsurerHeader(
        ctx: PdfCanvasContext,
        state: CompareQuotesUiState,
        insurerLogos: List<Bitmap?>,
        isRepeated: Boolean
    ) {
        if (ctx.isSingleColumn) {
            drawSingleInsurerHeader(ctx, state, insurerLogos.firstOrNull(), isRepeated)
            return
        }
        val p = ctx.palette
        val top = ctx.cursorY
        val innerWidth = ctx.colWidth - CELL_PADDING_H * 2
        ctx.drawHorizontalLine(top)
        var y = top + 6f

        // Logos: fitted, never stretched; a missing logo becomes a plain light-blue box
        val maxH = if (isRepeated) REPEATED_LOGO_HEIGHT else LOGO_HEIGHT
        val maxW = LOGO_MAX_WIDTH.coerceAtMost(innerWidth)
        state.columns.indices.forEach { index ->
            val cx = ctx.colCenter(index)
            val cy = y + maxH / 2f
            val logo = insurerLogos.getOrNull(index)
            if (logo != null) {
                val scale = minOf(maxW / logo.width, maxH / logo.height)
                val w = logo.width * scale
                val h = logo.height * scale
                ctx.canvas.drawBitmap(
                    logo,
                    null,
                    RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f),
                    p.bitmap
                )
            } else {
                val boxHeight = maxH * 0.8f
                val box = RectF(cx - boxHeight, cy - boxHeight / 2f, cx + boxHeight, cy + boxHeight / 2f)
                ctx.canvas.drawRoundRect(box, 8f, 8f, p.logoPlaceholder)
            }
        }
        y += maxH + 5f

        // Names share one height, so everything below stays aligned
        val names = state.columns.map {
            layout(it.insurerName, p.insurerName, innerWidth, Layout.Alignment.ALIGN_CENTER, maxLines = 2)
        }
        val nameHeight = names.maxOfOrNull { it.height } ?: 0
        names.forEachIndexed { index, name ->
            ctx.drawLayout(name, ctx.colLeft(index) + CELL_PADDING_H, y + (nameHeight - name.height) / 2f)
        }
        y += nameHeight + 6f

        if (!isRepeated) {
            val pillHeight = 26f
            val pillWidth = innerWidth.coerceAtMost(140f)
            state.columns.forEachIndexed { index, col ->
                val cx = ctx.colCenter(index)
                val pill = RectF(cx - pillWidth / 2f, y, cx + pillWidth / 2f, y + pillHeight)
                ctx.canvas.drawRoundRect(pill, pillHeight / 2f, pillHeight / 2f, p.pill)
                val baseline = pill.centerY() - (p.premium.ascent() + p.premium.descent()) / 2f
                ctx.canvas.drawText(col.formattedFinalPremium, cx, baseline, p.premium)
            }
            y += pillHeight + 6f

            val idvs = state.columns.map {
                layout("IDV\n${it.formattedIdv}", p.idv, innerWidth, Layout.Alignment.ALIGN_CENTER)
            }
            idvs.forEachIndexed { index, idv -> ctx.drawLayout(idv, ctx.colLeft(index) + CELL_PADDING_H, y) }
            y += (idvs.maxOfOrNull { it.height } ?: 0) + 8f
        }

        ctx.drawColumnLines(top, y)
        ctx.drawHorizontalLine(y)
        ctx.cursorY = y
    }

    /** Balanced horizontal header for a single insurer: logo + name on the left, premium pill + IDV on the right. */
    private fun drawSingleInsurerHeader(
        ctx: PdfCanvasContext,
        state: CompareQuotesUiState,
        logo: Bitmap?,
        isRepeated: Boolean
    ) {
        val col = state.columns.firstOrNull() ?: return
        val p = ctx.palette
        val top = ctx.cursorY
        ctx.drawHorizontalLine(top)

        val padH = CELL_PADDING_H
        val padV = if (isRepeated) 7f else 10f
        val leftX = MARGIN_H + padH
        val rightX = PAGE_WIDTH - MARGIN_H - padH

        val logoMaxH = if (isRepeated) 28f else 38f
        val logoMaxW = 86f
        val logoBoxW: Float
        val logoBoxH: Float
        if (logo != null) {
            val scale = minOf(logoMaxW / logo.width, logoMaxH / logo.height)
            logoBoxW = logo.width * scale
            logoBoxH = logo.height * scale
        } else {
            logoBoxW = logoMaxH * 1.4f
            logoBoxH = logoMaxH * 0.8f
        }

        val rightBlockW = if (isRepeated) 0f else 142f
        val nameX = leftX + logoBoxW + 12f
        val nameW = (rightX - rightBlockW - nameX - 10f).coerceAtLeast(100f)
        val cleanPlanName = col.quote.planName?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(col.insurerName.trim(), ignoreCase = true)
        }
        val nameDisplay = if (cleanPlanName != null) "${col.insurerName}\n$cleanPlanName" else col.insurerName
        val nameLayout = layout(nameDisplay, p.singleInsurerName, nameW, maxLines = 3)

        val pillHeight = 28f
        val idvLayout = if (isRepeated) {
            null
        } else {
            layout("IDV : ${col.formattedIdv}", p.singleIdv, rightBlockW, Layout.Alignment.ALIGN_OPPOSITE)
        }
        val rightHeight = if (isRepeated) 0f else pillHeight + 5f + (idvLayout?.height ?: 0)
        val leftHeight = maxOf(logoBoxH, nameLayout.height.toFloat())
        val contentHeight = maxOf(leftHeight, rightHeight)

        val contentTop = top + padV
        val logoTop = contentTop + (contentHeight - logoBoxH) / 2f
        if (logo != null) {
            ctx.canvas.drawBitmap(
                logo,
                null,
                RectF(leftX, logoTop, leftX + logoBoxW, logoTop + logoBoxH),
                p.bitmap
            )
        } else {
            ctx.canvas.drawRoundRect(
                RectF(leftX, logoTop, leftX + logoBoxW, logoTop + logoBoxH),
                8f,
                8f,
                p.logoPlaceholder
            )
        }

        ctx.drawLayout(nameLayout, nameX, contentTop + (contentHeight - nameLayout.height) / 2f)

        if (!isRepeated) {
            val pillWidth = 122f
            val pillTop = contentTop + (contentHeight - rightHeight) / 2f
            val pill = RectF(rightX - pillWidth, pillTop, rightX, pillTop + pillHeight)
            ctx.canvas.drawRoundRect(pill, pillHeight / 2f, pillHeight / 2f, p.pill)
            val baseline = pill.centerY() - (p.singlePremium.ascent() + p.singlePremium.descent()) / 2f
            ctx.canvas.drawText(col.formattedFinalPremium, pill.centerX(), baseline, p.singlePremium)

            idvLayout?.let {
                ctx.drawLayout(it, rightX - rightBlockW, pillTop + pillHeight + 5f)
            }
        }

        val bottom = top + padV * 2 + contentHeight
        ctx.drawOuterBorders(top, bottom)
        ctx.drawHorizontalLine(bottom)
        ctx.cursorY = bottom
    }

    private fun drawSection(ctx: PdfCanvasContext, section: CompareAccordionSectionModel) {
        val band = bandLayouts(ctx, section.title, section.totals)
        val rows = section.rows.map { rowLayouts(ctx, it) }

        // The band always keeps its first row with it
        ctx.ensureSpace(band.height + (rows.firstOrNull()?.height ?: 0f))
        drawBand(ctx, band, isFilled = true)
        rows.forEach { row ->
            ctx.ensureSpace(row.height)
            drawRow(ctx, row)
        }
    }

    /** A section title or row: either horizontal key-value (single insurer) or stacked per column (2–3 insurers). */
    private class LabelledValues(
        val label: StaticLayout,
        val values: List<StaticLayout>,
        val paddingV: Float,
        val gap: Float,
        val isSingleLine: Boolean = false,
        val singleValueWidth: Float = 0f
    ) {
        private val valuesHeight = values.maxOfOrNull { it.height } ?: 0
        val height: Float = if (isSingleLine) {
            paddingV * 2 + maxOf(label.height, valuesHeight)
        } else {
            paddingV * 2 + label.height + if (values.isEmpty()) 0f else gap + valuesHeight
        }
    }

    private fun bandLayouts(ctx: PdfCanvasContext, title: String, totals: List<String>): LabelledValues {
        if (ctx.isSingleColumn) {
            val valueW = 136f
            val labelW = (CONTENT_WIDTH - CELL_PADDING_H * 2 - valueW - 8f).coerceAtLeast(120f)
            val total = totals.firstOrNull()
            return LabelledValues(
                label = layout(title, ctx.palette.singleSection, labelW),
                values = if (total != null) {
                    listOf(layout(total, ctx.palette.singleSection, valueW, Layout.Alignment.ALIGN_OPPOSITE))
                } else {
                    emptyList()
                },
                paddingV = 7.5f,
                gap = 0f,
                isSingleLine = true,
                singleValueWidth = valueW
            )
        }
        return LabelledValues(
            label = layout(title, ctx.palette.section, CONTENT_WIDTH - CELL_PADDING_H * 2),
            values = totals.map { layout(it, ctx.palette.section, ctx.colWidth - CELL_PADDING_H * 2) },
            paddingV = 4f,
            gap = 3f
        )
    }

    private fun rowLayouts(ctx: PdfCanvasContext, row: CompareGridRowModel): LabelledValues {
        val labelText = if (row.inlineLabel.isNullOrBlank()) row.label else "${row.label} (${row.inlineLabel})"
        if (ctx.isSingleColumn) {
            val valueW = 136f
            val labelW = (CONTENT_WIDTH - CELL_PADDING_H * 2 - valueW - 8f).coerceAtLeast(120f)
            val value = row.values.firstOrNull().orEmpty()
            val paint = if (value.equals("N/A", ignoreCase = true)) {
                ctx.palette.singleNaValue
            } else {
                ctx.palette.singleRowValue
            }
            return LabelledValues(
                label = layout(labelText, ctx.palette.singleRowLabel, labelW),
                values = if (value.isNotEmpty()) {
                    listOf(layout(value, paint, valueW, Layout.Alignment.ALIGN_OPPOSITE))
                } else {
                    emptyList()
                },
                paddingV = 6.5f,
                gap = 0f,
                isSingleLine = true,
                singleValueWidth = valueW
            )
        }
        val width = ctx.colWidth - CELL_PADDING_H * 2
        return LabelledValues(
            label = layout(labelText, ctx.palette.muted, width),
            values = row.values.map { value ->
                val paint = if (value.equals("N/A", ignoreCase = true)) {
                    ctx.palette.naValue
                } else {
                    ctx.palette.rowValue
                }
                layout(value, paint, width)
            },
            paddingV = ROW_PADDING_V,
            gap = 2f
        )
    }

    private fun drawBand(ctx: PdfCanvasContext, band: LabelledValues, isFilled: Boolean) {
        val top = ctx.cursorY
        val bottom = top + band.height
        if (isFilled) {
            ctx.canvas.drawRect(MARGIN_H, top, PAGE_WIDTH - MARGIN_H, bottom, ctx.palette.sectionFill)
        }
        if (band.isSingleLine) {
            ctx.drawLayout(band.label, MARGIN_H + CELL_PADDING_H, top + (band.height - band.label.height) / 2f)
            band.values.firstOrNull()?.let { value ->
                val vx = PAGE_WIDTH - MARGIN_H - CELL_PADDING_H - band.singleValueWidth
                ctx.drawLayout(value, vx, top + (band.height - value.height) / 2f)
            }
        } else {
            ctx.drawLayout(band.label, MARGIN_H + CELL_PADDING_H, top + band.paddingV)
            drawValues(ctx, band)
        }
        ctx.drawOuterBorders(top, bottom)
        ctx.drawHorizontalLine(bottom)
        ctx.cursorY = bottom
    }

    private fun drawRow(ctx: PdfCanvasContext, row: LabelledValues) {
        val top = ctx.cursorY
        val bottom = top + row.height
        if (row.isSingleLine) {
            ctx.drawLayout(row.label, MARGIN_H + CELL_PADDING_H, top + (row.height - row.label.height) / 2f)
            row.values.firstOrNull()?.let { value ->
                val vx = PAGE_WIDTH - MARGIN_H - CELL_PADDING_H - row.singleValueWidth
                ctx.drawLayout(value, vx, top + (row.height - value.height) / 2f)
            }
            ctx.drawOuterBorders(top, bottom)
        } else {
            row.values.indices.forEach { index ->
                ctx.drawLayout(row.label, ctx.colLeft(index) + CELL_PADDING_H, top + row.paddingV)
            }
            drawValues(ctx, row)
            ctx.drawColumnLines(top, bottom)
        }
        ctx.drawHorizontalLine(bottom)
        ctx.cursorY = bottom
    }

    private fun drawValues(ctx: PdfCanvasContext, item: LabelledValues) {
        val y = ctx.cursorY + item.paddingV + item.label.height + item.gap
        item.values.forEachIndexed { index, value ->
            ctx.drawLayout(value, ctx.colLeft(index) + CELL_PADDING_H, y)
        }
    }

    private fun footerLayouts(ctx: PdfCanvasContext, state: CompareQuotesUiState): List<StaticLayout> {
        val posp = state.pospInfo
        val pospParts = listOfNotNull(
            posp.name.takeIf { it.isNotBlank() }?.let { "Prepared by: $it" },
            posp.mobile.takeIf { it.isNotBlank() }?.let { "Mobile: $it" },
            posp.email.takeIf { it.isNotBlank() }?.let { "Email: $it" }
        )
        val lines = buildList {
            add("PS: The above Quotations are subject to verification by respective insurance companies." to false)
            if (pospParts.isNotEmpty()) add(pospParts.joinToString("  |  ") to true)
            add("LANDMARK INSURANCE BROKERS PRIVATE LIMITED" to true)
            add("Regd. Off: 1187/22, 4th Floor (above ICICI Bank ATM), Venkatesh Meher, Ghole Road, Shivaji Nagar, Pune\u00A0(Maharashtra)\u00A0-\u00A0411005." to false)
            add("IRDAI COR No: 216 | Broker Code: DB 089/03" to false)
            add("Website: www.policyboss.com | Toll Free: 1800-419-419-9" to false)
        }
        return lines.map { (text, isBold) ->
            val paint = if (isBold) ctx.palette.footerBold else ctx.palette.muted
            layout(text, paint, CONTENT_WIDTH, Layout.Alignment.ALIGN_CENTER)
        }
    }

    private const val FOOTER_TOP_GAP = 12f
    private const val FOOTER_LINE_GAP = 3f

    private fun footerHeight(lines: List<StaticLayout>): Float =
        FOOTER_TOP_GAP + lines.sumOf { it.height } + FOOTER_LINE_GAP * lines.size

    private fun drawFooter(ctx: PdfCanvasContext, lines: List<StaticLayout>) {
        ctx.cursorY += FOOTER_TOP_GAP
        lines.forEach { line ->
            ctx.drawLayout(line, MARGIN_H, ctx.cursorY)
            ctx.cursorY += line.height + FOOTER_LINE_GAP
        }
    }

    /** The trimmed logo, or null when it is missing, fails or takes too long. */
    private suspend fun loadLogo(context: Context, rawUrl: String?, backupUrl: String?): Bitmap? {
        val url = rawUrl?.trim()?.replace(" ", "%20")?.takeIf { it.startsWith("http", ignoreCase = true) }
            ?: return null
        return withTimeoutOrNull(LOGO_TIMEOUT_MS) {
            val result = SingletonImageLoader.get(context)
                .execute(buildTrimmedLogoRequest(context, url, backupUrl))
            (result as? SuccessResult)?.image?.toBitmap()
        }
    }

    private fun layout(
        text: String,
        paint: TextPaint,
        width: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        maxLines: Int = Int.MAX_VALUE
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
        .setAlignment(alignment)
        .setLineSpacing(0f, 1.12f)
        .setIncludePad(false)
        .setMaxLines(maxLines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()

    private class PdfCanvasContext(
        private val document: PdfDocument,
        val palette: PdfPalette,
        colCount: Int,
        private val pageCount: Int
    ) {
        val isSingleColumn: Boolean = colCount == 1
        val colWidth: Float = CONTENT_WIDTH / colCount
        private val columnEdges = (0..colCount).map { MARGIN_H + it * colWidth }

        var pageNumber = 0
            private set
        private var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas
            private set
        var cursorY: Float = MARGIN_TOP

        /** Draws the top of every page that [ensureSpace] starts. */
        var onContinuationPage: () -> Unit = {}

        fun startNewPage() {
            finishCurrentPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(info)
            currentPage = page
            canvas = page.canvas
            cursorY = MARGIN_TOP
            if (pageCount > 1) {
                canvas.drawText(
                    "Page $pageNumber of $pageCount",
                    PAGE_WIDTH - MARGIN_H,
                    PAGE_HEIGHT - 14f,
                    palette.pageNumber
                )
            }
        }

        fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
                onContinuationPage()
            }
        }

        fun colLeft(index: Int): Float = MARGIN_H + index * colWidth

        fun colCenter(index: Int): Float = colLeft(index) + colWidth / 2f

        fun drawLayout(layout: StaticLayout, x: Float, y: Float) {
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
        }

        fun drawHorizontalLine(y: Float) {
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, palette.border)
        }

        fun drawColumnLines(top: Float, bottom: Float) {
            columnEdges.forEach { x -> canvas.drawLine(x, top, x, bottom, palette.border) }
        }

        fun drawOuterBorders(top: Float, bottom: Float) {
            canvas.drawLine(MARGIN_H, top, MARGIN_H, bottom, palette.border)
            canvas.drawLine(PAGE_WIDTH - MARGIN_H, top, PAGE_WIDTH - MARGIN_H, bottom, palette.border)
        }

        fun finishCurrentPage() {
            currentPage?.let {
                document.finishPage(it)
                currentPage = null
            }
        }
    }

    private class PdfPalette(context: Context) {
        private val regular = font(context, R.font.geist_regular, Typeface.DEFAULT)
        private val medium = font(context, R.font.geist_medium, regular)
        private val bold = font(context, R.font.geist_bold, Typeface.DEFAULT_BOLD)

        private val textDark = Color.parseColor("#101828")
        private val textMuted = Color.parseColor("#475569")
        private val textNa = Color.parseColor("#94A3B8")

        val bitmap = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }
        val borderStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }
        val summaryFill = fill("#F8FAFC")
        val sectionFill = fill("#F1F5F9")
        val pill = fill("#4B9DF9")
        val logoPlaceholder = fill("#E0EAFF")

        val crn = text(14f, bold, textDark)
        val premium = text(13f, bold, Color.WHITE, Paint.Align.CENTER)
        val section = text(12f, bold, textDark)
        val idv = text(11f, bold, textDark)
        val insurerName = text(11f, medium, textDark)
        val singleInsurerName = text(14f, bold, textDark)
        val singlePremium = text(14f, bold, Color.WHITE, Paint.Align.CENTER)
        val singleIdv = text(12f, bold, textDark)
        val singleSection = text(13.5f, bold, textDark)
        val singleRowLabel = text(12.5f, regular, textMuted)
        val singleRowValue = text(13f, medium, textDark)
        val singleNaValue = text(13f, regular, textNa)
        val rowValue = text(11f, medium, textDark)
        val naValue = text(11f, regular, textNa)
        val summary = text(10f, medium, textDark)
        val footerBold = text(10f, bold, textDark)
        val muted = text(10f, regular, textMuted)
        val pageNumber = text(10f, regular, textMuted, Paint.Align.RIGHT)

        private fun font(context: Context, id: Int, fallback: Typeface): Typeface =
            runCatching { ResourcesCompat.getFont(context, id) }.getOrNull() ?: fallback

        private fun fill(hex: String) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(hex) }

        /** Subpixel positioning keeps letter spacing even at PDF point sizes. */
        private fun text(
            size: Float,
            font: Typeface,
            textColor: Int,
            align: Paint.Align = Paint.Align.LEFT
        ) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            color = textColor
            textSize = size
            typeface = font
            textAlign = align
        }
    }
}
