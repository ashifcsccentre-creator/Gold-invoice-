package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BullionInvoice
import com.example.data.model.InvoiceCalculator
import com.example.pdf.A4InvoicePdfGenerator
import com.example.pdf.InvoiceShareHelper
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailScreen(
    invoice: BullionInvoice?,
    onBack: () -> Unit,
    onEdit: (BullionInvoice) -> Unit,
    onUpdatePayment: (BullionInvoice, Double, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destinationUri ->
        val source = pdfFile
        if (destinationUri != null && source != null) {
            InvoiceShareHelper.copyPdfToDestination(context, source, destinationUri)
                .onSuccess { onShowMessage("A4 PDF exported successfully") }
                .onFailure { onShowMessage(it.localizedMessage ?: "PDF export failed") }
        }
    }

    LaunchedEffect(invoice) {
        if (invoice != null) {
            withContext(Dispatchers.IO) {
                val file = A4InvoicePdfGenerator.generatePdf(context, invoice)
                val bmp = A4InvoicePdfGenerator.renderPreviewBitmap(file)
                pdfFile = file
                previewBitmap = bmp
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(invoice?.invoiceNumber ?: "A4 Tax Invoice") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (invoice != null) {
                        IconButton(onClick = { onEdit(invoice) }, modifier = Modifier.testTag("edit_invoice_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit invoice")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("delete_invoice_button")) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete invoice")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (invoice == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Invoice not found.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Quick Payment & Due Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = invoice.client.name,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Net: ${InvoiceCalculator.formatMoney(invoice.totals.netPayable)}  •  Due: ${InvoiceCalculator.formatMoney(invoice.totals.amountDue)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (invoice.totals.amountDue > 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (invoice.totals.amountDue > 0.0) {
                        FilledTonalButton(onClick = { showPaymentDialog = true }) {
                            Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Settle Due")
                        }
                    }
                }
            }

            // Export, Email, Share, Print Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val file = pdfFile ?: A4InvoicePdfGenerator.generatePdf(context, invoice).also { pdfFile = it }
                        if (!InvoiceShareHelper.emailInvoicePdf(context, file, invoice)) {
                            onShowMessage("No email or sharing app found on device")
                        }
                    },
                    modifier = Modifier.testTag("email_invoice_button"),
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Email PDF")
                }

                FilledTonalButton(
                    onClick = {
                        val safeNo = invoice.invoiceNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                        savePdfLauncher.launch("TaxInvoice_$safeNo.pdf")
                    },
                    modifier = Modifier.testTag("export_pdf_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save A4 PDF")
                }

                OutlinedButton(
                    onClick = {
                        val file = pdfFile ?: A4InvoicePdfGenerator.generatePdf(context, invoice).also { pdfFile = it }
                        if (!InvoiceShareHelper.sharePdf(context, file, invoice)) {
                            onShowMessage("No app available to share PDF")
                        }
                    },
                    modifier = Modifier.testTag("share_pdf_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }

                OutlinedButton(
                    onClick = {
                        val file = pdfFile ?: A4InvoicePdfGenerator.generatePdf(context, invoice).also { pdfFile = it }
                        InvoiceShareHelper.printA4Invoice(context, file, invoice.invoiceNumber)
                    },
                    modifier = Modifier.testTag("print_a4_button"),
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Print A4")
                }
            }

            // A4 Sheet Live Preview
            Text(
                text = "A4 Sheet Preview (210 × 297 mm)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val bmp = previewBitmap
            if (bmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .padding(4.dp)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "A4 GST Tax Invoice preview",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(595f / 842f),
                    )
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Rendering A4 PDF sheet...")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && invoice != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Invoice ${invoice.invoiceNumber}?") },
            text = { Text("This will permanently remove the transaction from your daily bullion ledger.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(invoice.id)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showPaymentDialog && invoice != null) {
        PaymentSettlementDialog(
            invoice = invoice,
            onDismiss = { showPaymentDialog = false },
            onSave = { received, mode, ref ->
                showPaymentDialog = false
                onUpdatePayment(invoice, received, mode, ref)
            },
        )
    }
}

@Composable
private fun PaymentSettlementDialog(
    invoice: BullionInvoice,
    onDismiss: () -> Unit,
    onSave: (Double, String, String) -> Unit,
) {
    var received by remember { mutableStateOf(invoice.totals.netPayable) }
    var mode by remember { mutableStateOf(invoice.paymentMode.ifBlank { "By Cash/Online" }) }
    var refNo by remember { mutableStateOf(invoice.electronicRefNo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Net Payable: ${InvoiceCalculator.formatMoney(invoice.totals.netPayable)}",
                    style = MaterialTheme.typography.titleSmall,
                )
                DecimalField(
                    label = "Total Received (₹)",
                    value = received,
                    onValueChange = { received = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("By Cash/Online", "Cash", "UPI / Online", "Bank Transfer").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(
                    value = refNo,
                    onValueChange = { refNo = it },
                    label = { Text("Electronic Ref No.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(received, mode, refNo) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
