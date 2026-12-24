package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeCompare.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesUiState
import java.io.File
import java.io.FileOutputStream

object BikeCompareQuotePdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 32f
    private const val MARGIN_TOP = 32f
    private const val MARGIN_BOTTOM = 48f

    fun generateToCacheFile(context: Context, state: BikeCompareQuotesUiState): File {
        val safeCrn = state.crnNumber.filter { it.isLetterOrDigit() }.ifBlank { "Quotes" }
        val dir = File(context.cacheDir, "compare_pdfs").apply { mkdirs() }
        val outFile = File(dir, "Compare_Bike_Quote_$safeCrn.pdf")
        FileOutputStream(outFile).use { stream ->
            buildDocument(state).useAndWriteTo(stream)
        }
        return outFile
    }

    fun saveToDownloads(context: Context, state: BikeCompareQuotesUiState): Pair<Uri, String> {
        val safeCrn = state.crnNumber.filter { it.isLetterOrDigit() }.ifBlank { "Quotes" }
        val fileName = "Compare_Bike_Quote_$safeCrn.pdf"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/PolicyBossPro")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create Downloads entry")
            resolver.openOutputStream(uri)?.use { stream ->
                buildDocument(state).useAndWriteTo(stream)
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri to fileName
        }

        @Suppress("DEPRECATION")
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "PolicyBossPro"
        ).apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { stream ->
            buildDocument(state).useAndWriteTo(stream)
        }
        return Uri.fromFile(outFile) to fileName
    }

    private fun PdfDocument.useAndWriteTo(stream: java.io.OutputStream) {
        try {
            writeTo(stream)
        } finally {
            close()
        }
    }

    private fun buildDocument(state: BikeCompareQuotesUiState): PdfDocument {
        val doc = PdfDocument()
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val sectionBgPaint = Paint().apply {
            color = Color.parseColor("#EFF6FF")
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN_BOTTOM) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = MARGIN_TOP
            }
        }

        // Header
        canvas.drawText("PolicyBoss.com - Bike Quote Comparison", MARGIN_X, y + 12f, titlePaint)
        canvas.drawText("CRN: ${state.crnNumber.ifBlank { "N/A" }}   |   Quote Date: ${state.vehicleInfo.quoteDate}", MARGIN_X, y + 26f, smallPaint)
        y += 36f
        val v = state.vehicleInfo
        canvas.drawText("Bike: ${v.makeModel} | Fuel: ${v.fuel} | Variant: ${v.variant}", MARGIN_X, y, labelPaint)
        y += 14f
        canvas.drawText("RTO: ${v.rto} | Reg: ${v.regDate} | Exp: ${v.expiryDate} | Claim: ${v.lastClaimStatus} | Last NCB: ${v.lastYearNcb} | New NCB: ${v.newNcb}", MARGIN_X, y, smallPaint)
        y += 12f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        y += 12f

        val cols = state.columns
        val colCount = cols.size.coerceAtLeast(1)
        val tableWidth = PAGE_WIDTH - 2 * MARGIN_X
        val labelWidth = 170f
        val colWidth = (tableWidth - labelWidth) / colCount

        fun drawTableRow(label: String, values: List<String>, isBold: Boolean = false, isHeaderBg: Boolean = false) {
            ensureSpace(22f)
            if (isHeaderBg) {
                canvas.drawRect(MARGIN_X, y - 2f, PAGE_WIDTH - MARGIN_X, y + 16f, sectionBgPaint)
            }
            val p = if (isBold) boldPaint else labelPaint
            canvas.drawText(label.take(32), MARGIN_X + 4f, y + 10f, p)
            values.forEachIndexed { idx, value ->
                val x = MARGIN_X + labelWidth + idx * colWidth + 4f
                canvas.drawText(value.take(20), x, y + 10f, p)
            }
            y += 18f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        }

        drawTableRow("Insurer", cols.map { it.insurerName }, isBold = true, isHeaderBg = true)
        drawTableRow("Final Premium", cols.map { it.formattedFinalPremium }, isBold = true)
        drawTableRow("Bike Value (IDV)", cols.map { it.formattedIdv })

        listOfNotNull(state.odSection, state.tpSection, state.bundleSection, state.addonSection).forEach { section ->
            drawTableRow(section.title, section.totals, isBold = true, isHeaderBg = true)
            section.rows.forEach { row ->
                drawTableRow("  ${row.label}", row.values)
            }
        }
        drawTableRow(state.gstRow.label, state.gstRow.values, isBold = true)

        // Footer & POSP details
        ensureSpace(78f)
        y += 14f
        canvas.drawText("PS: The above Quotations are subject to verification by respective insurance companies.", MARGIN_X, y, smallPaint)
        y += 14f
        if (state.pospInfo.name.isNotBlank() || state.pospInfo.mobile.isNotBlank()) {
            canvas.drawText("Agent: ${state.pospInfo.name} | ${state.pospInfo.email} | ${state.pospInfo.mobile}", MARGIN_X, y, smallPaint)
            y += 14f
        }
        canvas.drawText("LANDMARK INSURANCE BROKERS PRIVATE LIMITED", MARGIN_X, y, boldPaint)
        y += 11f
        canvas.drawText("Regd. Off: 1187/22, 4th Floor (above ICICI Bank ATM), Venkatesh Meher, Ghole Road, Shivaji Nagar, Pune - 411005.", MARGIN_X, y, smallPaint)
        y += 10f
        canvas.drawText("IRDAI COR No: 216 | Broker Code: DB 089/03 | Website: www.policyboss.com | Toll Free: 1800-419-419-9", MARGIN_X, y, smallPaint)

        doc.finishPage(page)
        return doc
    }
}
