package com.example.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.BullionInvoice
import com.example.data.model.InvoiceCalculator
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object InvoiceShareHelper {

    fun getPdfUri(context: Context, pdfFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile,
        )
    }

    fun emailInvoicePdf(context: Context, pdfFile: File, invoice: BullionInvoice): Boolean {
        val uri = getPdfUri(context, pdfFile)
        val subject = "GST Tax Invoice ${invoice.invoiceNumber} — ${invoice.shop.name}"
        val body = buildEmailSummary(invoice)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            if (invoice.client.email.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(invoice.client.email.trim()))
            }
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchChooser(context, intent, "Email GST Invoice PDF")
    }

    fun sharePdf(context: Context, pdfFile: File, invoice: BullionInvoice): Boolean {
        val uri = getPdfUri(context, pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "Invoice ${invoice.invoiceNumber} - ${invoice.shop.name}")
            putExtra(Intent.EXTRA_TEXT, buildEmailSummary(invoice))
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchChooser(context, intent, "Share A4 GST Invoice")
    }

    fun copyPdfToDestination(context: Context, sourcePdf: File, destinationUri: Uri): Result<Unit> {
        return try {
            val out = context.contentResolver.openOutputStream(destinationUri)
                ?: error("Unable to open destination file")
            FileInputStream(sourcePdf).use { input ->
                out.use { output ->
                    input.copyTo(output)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printA4Invoice(context: Context, pdfFile: File, invoiceNumber: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "GoldLedger_Invoice_$invoiceNumber"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("TaxInvoice_$invoiceNumber.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    private fun launchChooser(context: Context, intent: Intent, title: String): Boolean {
        return try {
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun buildEmailSummary(invoice: BullionInvoice): String = buildString {
        appendLine("Dear ${invoice.client.name},")
        appendLine()
        appendLine("Please find attached your A4 GST Tax Invoice from ${invoice.shop.name}.")
        appendLine("Invoice No.: ${invoice.invoiceNumber}")
        appendLine("Date: ${invoice.invoiceDateDisplay}")
        appendLine("Total Net Weight: ${InvoiceCalculator.formatWeight(invoice.totals.totalNetWeightGrams)} g")
        appendLine("Gross Amount: ${InvoiceCalculator.formatMoney(invoice.totals.grossAmount)}")
        appendLine("Total GST: ${InvoiceCalculator.formatMoney(invoice.totals.totalGstAmount)}")
        appendLine("Net Payable: ${InvoiceCalculator.formatMoney(invoice.totals.netPayable)}")
        appendLine("Amount Received: ${InvoiceCalculator.formatMoney(invoice.totals.amountReceived)}")
        if (invoice.totals.amountDue > 0.0) {
            appendLine("Balance Due: ${InvoiceCalculator.formatMoney(invoice.totals.amountDue)}")
        }
        appendLine()
        appendLine("Thank you for your business.")
        appendLine(invoice.shop.name)
        if (invoice.shop.phone.isNotBlank()) appendLine("Contact: ${invoice.shop.phone}")
    }
}
