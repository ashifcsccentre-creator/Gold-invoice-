package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.model.BullionInvoice
import com.example.data.model.InvoiceCalculator
import java.io.File
import java.io.FileOutputStream

object A4InvoicePdfGenerator {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842
    private const val MARGIN = 22f
    private const val CONTENT_WIDTH = A4_WIDTH - (MARGIN * 2f) // 551f

    fun generatePdf(context: Context, invoice: BullionInvoice): File {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeNumber = invoice.invoiceNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(dir, "TaxInvoice_$safeNumber.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        drawInvoiceOnCanvas(page.canvas, invoice)
        document.finishPage(page)

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun renderPreviewBitmap(pdfFile: File): Bitmap? {
        if (!pdfFile.exists()) return null
        return ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount == 0) return null
                renderer.openPage(0).use { page ->
                    val width = page.width * 2
                    val height = page.height * 2
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
        }
    }

    private fun drawInvoiceOnCanvas(canvas: Canvas, invoice: BullionInvoice) {
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2118")
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A3B2C")
            style = Paint.Style.STROKE
            strokeWidth = 0.55f
        }
        val warmHeaderFill = Paint().apply {
            color = Color.parseColor("#F7D4AF")
            style = Paint.Style.FILL
        }
        val softSubHeaderFill = Paint().apply {
            color = Color.parseColor("#F3E7D8")
            style = Paint.Style.FILL
        }
        val subTotalFill = Paint().apply {
            color = Color.parseColor("#E8D6C3")
            style = Paint.Style.FILL
        }
        val payModeFill = Paint().apply {
            color = Color.parseColor("#F3DFC6")
            style = Paint.Style.FILL
        }
        val dueRoseFill = Paint().apply {
            color = Color.parseColor("#F2CDD2")
            style = Paint.Style.FILL
        }
        val dueClearedFill = Paint().apply {
            color = Color.parseColor("#D5EEDB")
            style = Paint.Style.FILL
        }

        val sansNormal = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val sansItalic = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        val sansBoldItalic = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1713")
            textSize = 8.2f
            typeface = sansNormal
        }
        val boldTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1713")
            textSize = 8.2f
            typeface = sansBold
        }
        val navyTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A355B")
            textSize = 17.5f
            typeface = sansBold
            textAlign = Paint.Align.CENTER
        }
        val smallNavyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A355B")
            textSize = 8.5f
            typeface = sansBold
        }

        val left = MARGIN
        val right = MARGIN + CONTENT_WIDTH
        var y = MARGIN

        // 1. TOP SHOP HEADER BAND (height = 84)
        val headerHeight = 84f
        canvas.drawRect(left, y, right, y + headerHeight, warmHeaderFill)
        canvas.drawRect(left, y, right, y + headerHeight, borderPaint)

        smallNavyPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(invoice.shop.tagline.ifBlank { "Gold | Silver" }, left + 8f, y + 13f, smallNavyPaint)

        if (invoice.shop.phone.isNotBlank()) {
            smallNavyPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Mob.: ${invoice.shop.phone}", right - 8f, y + 13f, smallNavyPaint)
        }

        val centerX = left + CONTENT_WIDTH / 2f
        canvas.drawText(invoice.shop.name.uppercase(), centerX, y + 36f, navyTitlePaint)

        if (invoice.shop.founder.isNotBlank()) {
            val founderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A355B")
                textSize = 8.2f
                typeface = sansItalic
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Founder : ${invoice.shop.founder}", centerX, y + 51f, founderPaint)
        }

        if (invoice.shop.address.isNotBlank()) {
            val addrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A355B")
                textSize = 8.5f
                typeface = sansBold
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(truncateText(invoice.shop.address, addrPaint, CONTENT_WIDTH - 24f), centerX, y + 66f, addrPaint)
        }

        y += headerHeight

        // 2. TAX INVOICE SUB-HEADER ROW (height = 18)
        val subHeaderH = 18f
        canvas.drawRect(left, y, right, y + subHeaderH, borderPaint)
        boldTextPaint.textAlign = Paint.Align.CENTER
        boldTextPaint.textSize = 9.2f
        canvas.drawText("TAX INVOICE", centerX, y + 12.5f, boldTextPaint)

        if (invoice.shop.hallmarkRegNo.isNotBlank()) {
            boldTextPaint.textAlign = Paint.Align.RIGHT
            boldTextPaint.textSize = 7.2f
            canvas.drawText("HALL MARK REG. NO-${invoice.shop.hallmarkRegNo}", right - 6f, y + 12f, boldTextPaint)
        }
        y += subHeaderH

        // 3. CLIENT & INVOICE METADATA BLOCK (height = 104)
        val metaH = 104f
        val splitX = left + 330f
        canvas.drawRect(left, y, right, y + metaH, borderPaint)
        canvas.drawLine(splitX, y, splitX, y + metaH, borderPaint)

        val clientRows = listOf(
            "Name" to invoice.client.name,
            "Address" to invoice.client.address,
            "Mobile" to invoice.client.phone,
            "City & Pin No." to invoice.client.cityPin,
            "PAN No." to invoice.client.pan,
            "GSTN No." to invoice.client.gstin.ifBlank { "NA" },
            "Adhar No." to invoice.client.aadhar,
        )
        var metaY = y + 13f
        val rowStep = 14f
        clientRows.forEach { (label, value) ->
            boldTextPaint.textAlign = Paint.Align.LEFT
            boldTextPaint.textSize = 7.8f
            canvas.drawText(label, left + 6f, metaY, boldTextPaint)
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 7.8f
            val valStr = ": ${value.ifBlank { "" }}"
            canvas.drawText(truncateText(valStr, textPaint, splitX - (left + 78f)), left + 74f, metaY, textPaint)
            metaY += rowStep
        }

        val shopRows = listOf(
            "Invoice No." to invoice.invoiceNumber,
            "Date" to invoice.invoiceDateDisplay,
            "GSTN No." to invoice.shop.gstin,
            "Txn Type" to invoice.parsedTransactionType.shortLabel.uppercase(),
        )
        var rightMetaY = y + 13f
        shopRows.forEach { (label, value) ->
            boldTextPaint.textAlign = Paint.Align.LEFT
            boldTextPaint.textSize = 7.8f
            canvas.drawText(label, splitX + 6f, rightMetaY, boldTextPaint)
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 7.8f
            val valStr = ": $value"
            canvas.drawText(truncateText(valStr, textPaint, right - (splitX + 76f)), splitX + 72f, rightMetaY, textPaint)
            rightMetaY += 16f
        }
        y += metaH

        // 4. ITEMS TABLE HEADER & ROWS
        val colWidths = floatArrayOf(34f, 134f, 42f, 58f, 52f, 52f, 62f, 52f, 65f) // sum = 551
        val colTitles = arrayOf("Pcs", "Particulars", "Purity", "HUID", "Gross Wt.", "Net Wt.", "Rate\n(Per Gm)", "Making", "Amount")

        val tableHeaderH = 26f
        canvas.drawRect(left, y, right, y + tableHeaderH, softSubHeaderFill)
        canvas.drawRect(left, y, right, y + tableHeaderH, borderPaint)

        var colX = left
        boldTextPaint.textAlign = Paint.Align.CENTER
        boldTextPaint.textSize = 7.8f
        for (i in colWidths.indices) {
            val w = colWidths[i]
            if (i > 0) canvas.drawLine(colX, y, colX, y + tableHeaderH, thinBorderPaint)
            val cx = colX + w / 2f
            val titleLines = colTitles[i].split("\n")
            if (titleLines.size == 1) {
                canvas.drawText(titleLines[0], cx, y + 16f, boldTextPaint)
            } else {
                canvas.drawText(titleLines[0], cx, y + 11f, boldTextPaint)
                canvas.drawText(titleLines[1], cx, y + 21f, boldTextPaint)
            }
            colX += w
        }
        y += tableHeaderH

        val items = invoice.items
        val displayRows = maxOf(12, items.size)
        val tableBodyMaxH = 252f
        val itemRowH = (tableBodyMaxH / displayRows).coerceAtMost(21f)
        val actualTableH = itemRowH * displayRows

        for (r in 0 until displayRows) {
            val rowTop = y + r * itemRowH
            val rowBottom = rowTop + itemRowH
            canvas.drawLine(left, rowBottom, right, rowBottom, thinBorderPaint)

            if (r < items.size) {
                val item = items[r]
                val baseline = rowTop + (itemRowH * 0.68f)
                var cx = left
                val values = arrayOf(
                    item.pcs.toString(),
                    item.particulars,
                    item.purity,
                    item.huid,
                    InvoiceCalculator.formatWeight(item.grossWeightGrams),
                    InvoiceCalculator.formatWeight(item.netWeightGrams),
                    InvoiceCalculator.formatRate(item.ratePerGram),
                    InvoiceCalculator.formatPlainAmount(item.makingCharges),
                    InvoiceCalculator.formatPlainAmount(item.lineTotal),
                )
                for (c in colWidths.indices) {
                    val w = colWidths[c]
                    textPaint.textSize = if (itemRowH < 16f) 7.0f else 7.8f
                    if (c <= 3) {
                        textPaint.textAlign = Paint.Align.CENTER
                        canvas.drawText(truncateText(values[c], textPaint, w - 6f), cx + w / 2f, baseline, textPaint)
                    } else {
                        textPaint.textAlign = Paint.Align.RIGHT
                        canvas.drawText(truncateText(values[c], textPaint, w - 6f), cx + w - 4f, baseline, textPaint)
                    }
                    cx += w
                }
            }
        }

        // Draw vertical column lines across entire items body
        colX = left
        for (i in colWidths.indices) {
            if (i > 0) canvas.drawLine(colX, y, colX, y + actualTableH, thinBorderPaint)
            colX += colWidths[i]
        }
        canvas.drawRect(left, y, right, y + actualTableH, borderPaint)
        y += actualTableH

        // 5. TOTAL WEIGHT & ITEM VALUE ROW (height = 19)
        val totalRowH = 19f
        canvas.drawRect(left, y, right, y + totalRowH, softSubHeaderFill)
        canvas.drawRect(left, y, right, y + totalRowH, borderPaint)

        colX = left
        boldTextPaint.textSize = 7.8f
        val totalRowValues = arrayOf(
            invoice.totals.totalPieces.toString(),
            "Total Weight & Item Value",
            "",
            "",
            InvoiceCalculator.formatWeight(invoice.totals.totalGrossWeightGrams),
            InvoiceCalculator.formatWeight(invoice.totals.totalNetWeightGrams),
            "",
            InvoiceCalculator.formatPlainAmount(invoice.totals.totalMakingCharges),
            InvoiceCalculator.formatPlainAmount(invoice.totals.grossAmount),
        )
        for (c in colWidths.indices) {
            val w = colWidths[c]
            if (c > 0) canvas.drawLine(colX, y, colX, y + totalRowH, thinBorderPaint)
            if (c <= 1) {
                boldTextPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(totalRowValues[c], colX + w / 2f, y + 12.5f, boldTextPaint)
            } else if (totalRowValues[c].isNotEmpty()) {
                boldTextPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(totalRowValues[c], colX + w - 4f, y + 12.5f, boldTextPaint)
            }
            colX += w
        }
        y += totalRowH

        // 6. BOTTOM TWO-PANEL TAX & PAYMENT SECTION (height = 180)
        val bottomPanelH = 180f
        val rightPanelW = 186f
        val panelSplitX = right - rightPanelW

        canvas.drawRect(left, y, right, y + bottomPanelH, borderPaint)
        canvas.drawLine(panelSplitX, y, panelSplitX, y + bottomPanelH, borderPaint)

        // Left side: Words, Narration, Payment Mini-Box, URD/Ref
        boldTextPaint.textAlign = Paint.Align.LEFT
        boldTextPaint.textSize = 7.8f
        canvas.drawText("Invoice Value ( In Words ) :", left + 6f, y + 14f, boldTextPaint)

        val wordsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B1713")
            textSize = 8.0f
            typeface = sansBoldItalic
        }
        drawWrappedText(
            canvas = canvas,
            text = invoice.amountInWords,
            x = left + 8f,
            startY = y + 29f,
            maxWidth = panelSplitX - left - 16f,
            lineHeight = 11.5f,
            paint = wordsPaint,
            maxLines = 2,
        )

        val narrationY = y + 58f
        canvas.drawLine(left, narrationY - 10f, panelSplitX, narrationY - 10f, thinBorderPaint)
        boldTextPaint.textAlign = Paint.Align.LEFT
        boldTextPaint.textSize = 7.8f
        canvas.drawText(
            "Narration : ${truncateText(invoice.narration, boldTextPaint, panelSplitX - left - 64f)}",
            left + 6f,
            narrationY + 2f,
            boldTextPaint,
        )

        // Payment breakdown mini-box
        val payLabelX = left + 6f
        val payBoxX = left + 106f
        val payBoxW = 148f
        val payRowH = 17f
        val payStartY = narrationY + 14f

        val payRows = listOf(
            Triple("Payment Mode:", invoice.paymentMode.ifBlank { "Cash" }, payModeFill),
            Triple("Amount Received:", InvoiceCalculator.formatPlainAmount(invoice.totals.amountReceived), warmHeaderFill),
            Triple(
                "Amount Due:",
                InvoiceCalculator.formatPlainAmount(invoice.totals.amountDue),
                if (invoice.totals.amountDue > 0.0) dueRoseFill else dueClearedFill
            ),
        )

        payRows.forEachIndexed { idx, (lbl, valStr, fillPaint) ->
            val rTop = payStartY + idx * payRowH
            val rBot = rTop + payRowH
            boldTextPaint.textAlign = Paint.Align.LEFT
            boldTextPaint.textSize = 7.8f
            canvas.drawText(lbl, payLabelX, rTop + 11.5f, boldTextPaint)

            canvas.drawRect(payBoxX, rTop, payBoxX + payBoxW, rBot, fillPaint)
            canvas.drawRect(payBoxX, rTop, payBoxX + payBoxW, rBot, thinBorderPaint)
            boldTextPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(truncateText(valStr, boldTextPaint, payBoxW - 10f), payBoxX + payBoxW / 2f, rTop + 11.5f, boldTextPaint)
        }

        val refY = payStartY + 3 * payRowH + 18f
        boldTextPaint.textAlign = Paint.Align.LEFT
        boldTextPaint.textSize = 7.5f
        canvas.drawText("URD Doc No. : ${invoice.urdDocNo}", left + 6f, refY, boldTextPaint)
        canvas.drawText("ELECTRONIC REF No. : ${truncateText(invoice.electronicRefNo, boldTextPaint, 110f)}", left + 140f, refY, boldTextPaint)

        // Right side: 10 Tax & Payable rows (each 18f tall = 180f)
        val taxRowH = bottomPanelH / 10f
        val valueSplitX = right - 72f
        val taxRows = listOf(
            Triple("Gross Amt.", InvoiceCalculator.formatPlainAmount(invoice.totals.grossAmount), 0),
            Triple("ADD CGST ${formatPct(invoice.totals.cgstRate)} %", InvoiceCalculator.formatPlainAmount(invoice.totals.cgstAmount), 0),
            Triple("ADD SGST ${formatPct(invoice.totals.sgstRate)} %", InvoiceCalculator.formatPlainAmount(invoice.totals.sgstAmount), 0),
            Triple("ADD IGST ${formatPct(invoice.totals.igstRate)} %", InvoiceCalculator.formatPlainAmount(invoice.totals.igstAmount), 0),
            Triple("Sub Total", InvoiceCalculator.formatPlainAmount(invoice.totals.subTotal), 1),
            Triple("Less URD", InvoiceCalculator.formatPlainAmount(invoice.totals.lessUrd), 0),
            Triple("Less Disc.", InvoiceCalculator.formatPlainAmount(invoice.totals.lessDiscount), 0),
            Triple("Less Advance", InvoiceCalculator.formatPlainAmount(invoice.totals.lessAdvance), 0),
            Triple("Round Off", InvoiceCalculator.formatPlainAmount(invoice.totals.roundOff), 0),
            Triple("Net Payable", InvoiceCalculator.formatPlainAmount(invoice.totals.netPayable), 2),
        )

        taxRows.forEachIndexed { idx, (label, amountStr, styleType) ->
            val rTop = y + idx * taxRowH
            val rBot = rTop + taxRowH
            if (styleType == 1) canvas.drawRect(panelSplitX, rTop, right, rBot, subTotalFill)
            if (styleType == 2) canvas.drawRect(panelSplitX, rTop, right, rBot, warmHeaderFill)
            canvas.drawLine(panelSplitX, rBot, right, rBot, thinBorderPaint)

            val p = if (styleType > 0) boldTextPaint else textPaint
            p.textSize = 7.8f
            p.textAlign = Paint.Align.LEFT
            canvas.drawText(label, panelSplitX + 5f, rTop + 12f, p)

            p.textAlign = Paint.Align.RIGHT
            canvas.drawText(amountStr, right - 5f, rTop + 12f, p)
        }
        canvas.drawLine(valueSplitX, y, valueSplitX, y + bottomPanelH, thinBorderPaint)
        y += bottomPanelH

        // 7. SIGNATURE FOOTER BAND (fills remaining space up to 74f)
        val sigH = 68f
        canvas.drawRect(left, y, right, y + sigH, warmHeaderFill)
        canvas.drawRect(left, y, right, y + sigH, borderPaint)

        boldTextPaint.textAlign = Paint.Align.RIGHT
        boldTextPaint.textSize = 8.2f
        canvas.drawText("For ${invoice.shop.name.uppercase()}", right - 18f, y + 15f, boldTextPaint)

        boldTextPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Customer Signature", left + 56f, y + sigH - 12f, boldTextPaint)

        boldTextPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Authorised Signature", right - 26f, y + sigH - 12f, boldTextPaint)
    }

    private fun formatPct(rate: Double): String {
        return if (rate % 1.0 == 0.0) rate.toInt().toString() else rate.toString()
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var truncated = text
        while (truncated.isNotEmpty() && paint.measureText("$truncated…") > maxWidth) {
            truncated = truncated.dropLast(1)
        }
        return if (truncated.isEmpty()) "" else "$truncated…"
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
        maxLines: Int,
    ) {
        val words = text.split(Regex("\\s+"))
        var line = ""
        var currentY = startY
        var linesDrawn = 0
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = candidate
            } else {
                if (linesDrawn < maxLines - 1) {
                    canvas.drawText(line, x, currentY, paint)
                    currentY += lineHeight
                    linesDrawn++
                    line = word
                } else {
                    line = truncateText(candidate, paint, maxWidth)
                    break
                }
            }
        }
        if (line.isNotEmpty() && linesDrawn < maxLines) {
            canvas.drawText(line, x, currentY, paint)
        }
    }
}
