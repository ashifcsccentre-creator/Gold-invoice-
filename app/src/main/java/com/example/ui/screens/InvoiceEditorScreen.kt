package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ClientProfile
import com.example.data.model.InvoiceCalculator
import com.example.data.model.InvoiceLineItem
import com.example.data.model.ShopProfile
import com.example.data.model.TaxPreset
import com.example.data.model.TransactionType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.InvoiceDraft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceEditorScreen(
    draft: InvoiceDraft,
    shopProfile: ShopProfile?,
    clients: List<ClientProfile>,
    taxPresets: List<TaxPreset>,
    isSaving: Boolean,
    onUpdateDraft: ((InvoiceDraft) -> InvoiceDraft) -> Unit,
    onSelectClient: (ClientProfile) -> Unit,
    onApplyTaxPreset: (TaxPreset) -> Unit,
    onSaveInvoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showClientPicker by remember { mutableStateOf(false) }
    var showExtendedClientFields by remember { mutableStateOf(false) }

    val totals = draft.totals

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = if (draft.editingInvoiceId.isBlank()) "Create A4 GST Invoice" else "Edit Invoice ${draft.invoiceNumber}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // 1. Invoice Metadata
            item {
                EditorSectionCard(title = "Invoice Details") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = draft.invoiceNumber,
                            onValueChange = { v -> onUpdateDraft { it.copy(invoiceNumber = v) } },
                            label = { Text("Invoice No.*") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("invoice_number_input"),
                        )
                        AssistChip(
                            onClick = { showDatePicker = true },
                            label = { Text(InvoiceCalculator.formatDateDisplay(draft.invoiceDateEpochMs)) },
                            leadingIcon = {
                                Icon(Icons.Filled.CalendarToday, contentDescription = "Invoice Date", modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.height(52.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TransactionType.entries.forEach { type ->
                            FilterChip(
                                selected = draft.transactionType == type,
                                onClick = { onUpdateDraft { it.copy(transactionType = type) } },
                                label = { Text(type.shortLabel) },
                            )
                        }
                    }
                }
            }

            // 2. Client Profile & Details
            item {
                EditorSectionCard(
                    title = "Client Details",
                    headerAction = {
                        TextButton(
                            onClick = { showClientPicker = true },
                            modifier = Modifier.testTag("pick_client_button"),
                        ) {
                            Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Saved (${clients.size})")
                        }
                    },
                ) {
                    OutlinedTextField(
                        value = draft.clientName,
                        onValueChange = { v -> onUpdateDraft { it.copy(clientName = v, clientId = "") } },
                        label = { Text("Client Name*") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_name_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = draft.clientPhone,
                            onValueChange = { v -> onUpdateDraft { it.copy(clientPhone = v) } },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("client_phone_input"),
                        )
                        OutlinedTextField(
                            value = draft.clientEmail,
                            onValueChange = { v -> onUpdateDraft { it.copy(clientEmail = v) } },
                            label = { Text("Email (for PDF)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("client_email_input"),
                        )
                    }
                    OutlinedTextField(
                        value = draft.clientAddress,
                        onValueChange = { v -> onUpdateDraft { it.copy(clientAddress = v) } },
                        label = { Text("Address") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("client_address_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = draft.clientCityPin,
                            onValueChange = { v -> onUpdateDraft { it.copy(clientCityPin = v) } },
                            label = { Text("City & PIN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = draft.clientGstin,
                            onValueChange = { v -> onUpdateDraft { it.copy(clientGstin = v) } },
                            label = { Text("Client GSTIN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    TextButton(onClick = { showExtendedClientFields = !showExtendedClientFields }) {
                        Text(if (showExtendedClientFields) "Hide PAN / Aadhaar" else "Add PAN / Aadhaar")
                    }
                    if (showExtendedClientFields) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = draft.clientPan,
                                onValueChange = { v -> onUpdateDraft { it.copy(clientPan = v) } },
                                label = { Text("PAN No.") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = draft.clientAadhar,
                                onValueChange = { v -> onUpdateDraft { it.copy(clientAadhar = v) } },
                                label = { Text("Aadhaar No.") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (draft.clientId.isBlank() && draft.editingInvoiceId.isBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                onUpdateDraft { it.copy(saveNewClientProfile = !it.saveNewClientProfile) }
                            },
                        ) {
                            Checkbox(
                                checked = draft.saveNewClientProfile,
                                onCheckedChange = { checked ->
                                    onUpdateDraft { it.copy(saveNewClientProfile = checked) }
                                },
                            )
                            Text(
                                text = "Save to Client Profiles for future billing",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            // 3. Bullion & Jewellery Items (Weight in grams + Rate per gram)
            item {
                EditorSectionCard(
                    title = "Bullion & Jewellery Items",
                    headerAction = {
                        TextButton(
                            onClick = {
                                if (draft.items.size < 30) {
                                    val defaultRate = shopProfile?.defaultGold22kRate ?: 7550.0
                                    val newItem = InvoiceLineItem(
                                        pcs = 1L,
                                        particulars = "",
                                        purity = "22K",
                                        grossWeightGrams = 0.0,
                                        netWeightGrams = 0.0,
                                        ratePerGram = defaultRate,
                                        makingCharges = 0.0,
                                        lineTotal = 0.0,
                                    )
                                    onUpdateDraft { it.copy(items = it.items + newItem) }
                                }
                            },
                            modifier = Modifier.testTag("add_line_item_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Row")
                        }
                    },
                ) {
                    draft.items.forEachIndexed { index, item ->
                        LineItemEditorBlock(
                            index = index,
                            item = item,
                            shopProfile = shopProfile,
                            canDelete = draft.items.size > 1,
                            onChange = { updated ->
                                onUpdateDraft { current ->
                                    val nextList = current.items.toMutableList()
                                    nextList[index] = updated
                                    current.copy(items = nextList)
                                }
                            },
                            onRemove = {
                                onUpdateDraft { current ->
                                    val nextList = current.items.toMutableList().apply { removeAt(index) }
                                    current.copy(items = nextList)
                                }
                            },
                        )
                        if (index < draft.items.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        }
                    }
                }
            }

            // 4. Customizable GST Tax Rates
            item {
                EditorSectionCard(title = "GST Tax Rates (Customizable)") {
                    if (taxPresets.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            taxPresets.forEach { preset ->
                                val selected = draft.cgstRate == preset.cgstRate &&
                                    draft.sgstRate == preset.sgstRate &&
                                    draft.igstRate == preset.igstRate
                                FilterChip(
                                    selected = selected,
                                    onClick = { onApplyTaxPreset(preset) },
                                    label = { Text(preset.name) },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DecimalField(
                            label = "CGST %",
                            value = draft.cgstRate,
                            onValueChange = { v -> onUpdateDraft { it.copy(cgstRate = v.coerceIn(0.0, 50.0)) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cgst_rate_input"),
                        )
                        DecimalField(
                            label = "SGST %",
                            value = draft.sgstRate,
                            onValueChange = { v -> onUpdateDraft { it.copy(sgstRate = v.coerceIn(0.0, 50.0)) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sgst_rate_input"),
                        )
                        DecimalField(
                            label = "IGST %",
                            value = draft.igstRate,
                            onValueChange = { v -> onUpdateDraft { it.copy(igstRate = v.coerceIn(0.0, 50.0)) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("igst_rate_input"),
                        )
                    }

                    Text(
                        text = "CGST ${InvoiceCalculator.formatMoney(totals.cgstAmount)}  +  SGST ${InvoiceCalculator.formatMoney(totals.sgstAmount)}  +  IGST ${InvoiceCalculator.formatMoney(totals.igstAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // 5. Deductions, Payment & Notes
            item {
                EditorSectionCard(title = "Deductions & Payment") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DecimalField(
                            label = "Less URD (₹)",
                            value = draft.lessUrd,
                            onValueChange = { v -> onUpdateDraft { it.copy(lessUrd = v.coerceAtLeast(0.0)) } },
                            modifier = Modifier.weight(1f),
                        )
                        DecimalField(
                            label = "Discount (₹)",
                            value = draft.lessDiscount,
                            onValueChange = { v -> onUpdateDraft { it.copy(lessDiscount = v.coerceAtLeast(0.0)) } },
                            modifier = Modifier.weight(1f),
                        )
                        DecimalField(
                            label = "Advance (₹)",
                            value = draft.lessAdvance,
                            onValueChange = { v -> onUpdateDraft { it.copy(lessAdvance = v.coerceAtLeast(0.0)) } },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Auto Round-Off (Net: ${InvoiceCalculator.formatPlainAmount(totals.roundOff)})",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = draft.autoRoundOff,
                            onCheckedChange = { checked -> onUpdateDraft { it.copy(autoRoundOff = checked) } },
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("By Cash/Online", "Cash", "UPI / Online", "Bank Transfer", "Card").forEach { mode ->
                            FilterChip(
                                selected = draft.paymentMode == mode,
                                onClick = { onUpdateDraft { it.copy(paymentMode = mode) } },
                                label = { Text(mode) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DecimalField(
                            label = "Amount Received (₹)",
                            value = draft.amountReceived,
                            onValueChange = { v -> onUpdateDraft { it.copy(amountReceived = v.coerceAtLeast(0.0)) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("amount_received_input"),
                        )
                        OutlinedButton(
                            onClick = { onUpdateDraft { it.copy(amountReceived = totals.netPayable) } },
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Full Paid")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = draft.urdDocNo,
                            onValueChange = { v -> onUpdateDraft { it.copy(urdDocNo = v) } },
                            label = { Text("URD Doc No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = draft.electronicRefNo,
                            onValueChange = { v -> onUpdateDraft { it.copy(electronicRefNo = v) } },
                            label = { Text("Electronic Ref No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedTextField(
                        value = draft.narration,
                        onValueChange = { v -> onUpdateDraft { it.copy(narration = v) } },
                        label = { Text("Narration / Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        // Sticky Totals & Save Footer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "${InvoiceCalculator.formatWeight(totals.totalNetWeightGrams)} g  •  GST ${InvoiceCalculator.formatMoney(totals.totalGstAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Net Payable: ${InvoiceCalculator.formatMoney(totals.netPayable)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (totals.amountDue > 0.0) {
                        Text(
                            text = "Due ${InvoiceCalculator.formatMoney(totals.amountDue)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Button(
                    onClick = onSaveInvoice,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_invoice_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving Invoice...")
                    } else {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Open A4 Invoice")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = draft.invoiceDateEpochMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            onUpdateDraft { it.copy(invoiceDateEpochMs = ms) }
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) { DatePicker(state = pickerState) }
    }

    if (showClientPicker) {
        ClientPickerDialog(
            clients = clients,
            onDismiss = { showClientPicker = false },
            onSelect = { client ->
                onSelectClient(client)
                showClientPicker = false
            },
        )
    }
}

@Composable
private fun LineItemEditorBlock(
    index: Int,
    item: InvoiceLineItem,
    shopProfile: ShopProfile?,
    canDelete: Boolean,
    onChange: (InvoiceLineItem) -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Item #${index + 1}  •  Amount: ${InvoiceCalculator.formatMoney(item.lineTotal)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (canDelete) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove row ${index + 1}",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        OutlinedTextField(
            value = item.particulars,
            onValueChange = { v -> onChange(item.copy(particulars = v)) },
            label = { Text("Particulars (e.g. 24K Gold Bar / Ring)*") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("item_particulars_$index"),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("24K", "22K", "18K", "999 Silver", "925 Silver").forEach { purity ->
                FilterChip(
                    selected = item.purity == purity,
                    onClick = {
                        val suggestedRate = when (purity) {
                            "24K" -> shopProfile?.defaultGold24kRate ?: item.ratePerGram
                            "22K" -> shopProfile?.defaultGold22kRate ?: item.ratePerGram
                            "999 Silver", "925 Silver" -> shopProfile?.defaultSilverRate ?: item.ratePerGram
                            else -> item.ratePerGram
                        }
                        val nextTotal = InvoiceCalculator.computeLineTotal(item.netWeightGrams, suggestedRate, item.makingCharges)
                        onChange(item.copy(purity = purity, ratePerGram = suggestedRate, lineTotal = nextTotal))
                    },
                    label = { Text(purity) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = if (item.pcs == 0L) "" else item.pcs.toString(),
                onValueChange = { v ->
                    val pcsVal = v.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    onChange(item.copy(pcs = pcsVal))
                },
                label = { Text("Pcs") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.7f),
            )
            OutlinedTextField(
                value = item.huid,
                onValueChange = { v -> onChange(item.copy(huid = v.uppercase())) },
                label = { Text("HUID") },
                singleLine = true,
                modifier = Modifier.weight(1.3f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DecimalField(
                label = "Gross Wt (g)",
                value = item.grossWeightGrams,
                onValueChange = { gw ->
                    val nextNet = if (item.netWeightGrams == 0.0 || item.netWeightGrams == item.grossWeightGrams) gw else item.netWeightGrams
                    val nextTotal = InvoiceCalculator.computeLineTotal(nextNet, item.ratePerGram, item.makingCharges)
                    onChange(item.copy(grossWeightGrams = gw, netWeightGrams = nextNet, lineTotal = nextTotal))
                },
                decimals = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("item_gross_wt_$index"),
            )
            DecimalField(
                label = "Net Wt (g)*",
                value = item.netWeightGrams,
                onValueChange = { nw ->
                    val nextGross = if (item.grossWeightGrams < nw) nw else item.grossWeightGrams
                    val nextTotal = InvoiceCalculator.computeLineTotal(nw, item.ratePerGram, item.makingCharges)
                    onChange(item.copy(grossWeightGrams = nextGross, netWeightGrams = nw, lineTotal = nextTotal))
                },
                decimals = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("item_net_wt_$index"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DecimalField(
                label = "Rate / Gm (₹)*",
                value = item.ratePerGram,
                onValueChange = { rate ->
                    val nextTotal = InvoiceCalculator.computeLineTotal(item.netWeightGrams, rate, item.makingCharges)
                    onChange(item.copy(ratePerGram = rate, lineTotal = nextTotal))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("item_rate_$index"),
            )
            DecimalField(
                label = "Making (₹)",
                value = item.makingCharges,
                onValueChange = { making ->
                    val nextTotal = InvoiceCalculator.computeLineTotal(item.netWeightGrams, item.ratePerGram, making)
                    onChange(item.copy(makingCharges = making, lineTotal = nextTotal))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("item_making_$index"),
            )
        }
    }
}

@Composable
fun DecimalField(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
    decimals: Int = 2,
    modifier: Modifier = Modifier,
) {
    var text by remember(label) {
        mutableStateOf(
            if (value == 0.0) "" else if (decimals == 3) InvoiceCalculator.formatWeight(value) else {
                if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
            }
        )
    }
    // Keep external programmatic resets (e.g., Full Paid or purity preset) in sync when unfocused/changed externally
    val parsed = text.toDoubleOrNull() ?: 0.0
    if (kotlin.math.abs(parsed - value) > 0.0005) {
        text = if (value == 0.0) "" else if (decimals == 3) InvoiceCalculator.formatWeight(value) else {
            if (value % 1.0 == 0.0) value.toLong().toString() else InvoiceCalculator.formatPlainAmount(value)
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' }
            if (filtered.count { it == '.' } <= 1) {
                text = filtered
                onValueChange(filtered.toDoubleOrNull() ?: 0.0)
            }
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun EditorSectionCard(
    title: String,
    headerAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                headerAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun ClientPickerDialog(
    clients: List<ClientProfile>,
    onDismiss: () -> Unit,
    onSelect: (ClientProfile) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Client Profile") },
        text = {
            if (clients.isEmpty()) {
                Text("No saved clients yet. Enter client details directly or add clients in the Clients tab.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(300.dp),
                ) {
                    items(clients, key = { it.id }) { client ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(client) },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(client.name, style = MaterialTheme.typography.titleSmall)
                                    val sub = listOf(client.phone, client.cityPin).filter { it.isNotBlank() }.joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
