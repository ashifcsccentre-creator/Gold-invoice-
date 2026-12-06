package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ShopProfile
import com.example.data.model.TaxPreset
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.UiState

@Composable
fun SettingsScreen(
    userEmail: String?,
    shopProfileState: UiState<ShopProfile?>,
    taxPresetsState: UiState<List<TaxPreset>>,
    isSaving: Boolean,
    onSaveShopProfile: (ShopProfile) -> Unit,
    onSaveTaxPreset: (TaxPreset) -> Unit,
    onDeleteTaxPreset: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadedShop = (shopProfileState as? UiState.Success)?.data ?: ShopProfile()
    var shopName by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.shopName) }
    var tagline by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.tagline) }
    var founderName by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.founderName) }
    var address by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.address) }
    var phone by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.phone) }
    var email by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.email) }
    var gstin by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.gstin) }
    var hallmarkRegNo by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.hallmarkRegNo) }
    var invoicePrefix by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.invoicePrefix) }
    var nextInvoiceNumber by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.nextInvoiceNumber.toString()) }
    var gold24k by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.defaultGold24kRate) }
    var gold22k by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.defaultGold22kRate) }
    var silverRate by remember(loadedShop.id, loadedShop.updatedAt) { mutableStateOf(loadedShop.defaultSilverRate) }

    LaunchedEffect(loadedShop) {
        shopName = loadedShop.shopName
        tagline = loadedShop.tagline
        founderName = loadedShop.founderName
        address = loadedShop.address
        phone = loadedShop.phone
        email = loadedShop.email
        gstin = loadedShop.gstin
        hallmarkRegNo = loadedShop.hallmarkRegNo
        invoicePrefix = loadedShop.invoicePrefix
        nextInvoiceNumber = loadedShop.nextInvoiceNumber.toString()
        gold24k = loadedShop.defaultGold24kRate
        gold22k = loadedShop.defaultGold22kRate
        silverRate = loadedShop.defaultSilverRate
    }

    var editingPreset by remember { mutableStateOf<TaxPreset?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Shop & Tax Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // 1. Gold Shop Profile & A4 Invoice Header
        item {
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
                    Text("Gold Shop & A4 Header", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text("Shop Name*") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shop_name_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tagline,
                            onValueChange = { tagline = it },
                            label = { Text("Tagline") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = founderName,
                            onValueChange = { founderName = it },
                            label = { Text("Founder") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Shop Address") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Shop Mobile") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Shop Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gstin,
                            onValueChange = { gstin = it },
                            label = { Text("Shop GSTIN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = hallmarkRegNo,
                            onValueChange = { hallmarkRegNo = it },
                            label = { Text("Hallmark Reg. No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = invoicePrefix,
                            onValueChange = { invoicePrefix = it },
                            label = { Text("Invoice Prefix") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = nextInvoiceNumber,
                            onValueChange = { nextInvoiceNumber = it.filter { c -> c.isDigit() } },
                            label = { Text("Next Serial #") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Daily Bullion Reference Rates (₹ / gram)", style = MaterialTheme.typography.titleSmall)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(
                            label = "24K / g",
                            value = gold24k,
                            onValueChange = { gold24k = it },
                            modifier = Modifier.weight(1f),
                        )
                        DecimalField(
                            label = "22K / g",
                            value = gold22k,
                            onValueChange = { gold22k = it },
                            modifier = Modifier.weight(1f),
                        )
                        DecimalField(
                            label = "Silver / g",
                            value = silverRate,
                            onValueChange = { silverRate = it },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Button(
                        onClick = {
                            onSaveShopProfile(
                                loadedShop.copy(
                                    shopName = shopName,
                                    tagline = tagline,
                                    founderName = founderName,
                                    address = address,
                                    phone = phone,
                                    email = email,
                                    gstin = gstin,
                                    hallmarkRegNo = hallmarkRegNo,
                                    invoicePrefix = invoicePrefix,
                                    nextInvoiceNumber = nextInvoiceNumber.toLongOrNull() ?: loadedShop.nextInvoiceNumber,
                                    defaultGold24kRate = gold24k,
                                    defaultGold22kRate = gold22k,
                                    defaultSilverRate = silverRate,
                                )
                            )
                        },
                        enabled = !isSaving && shopName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_shop_profile_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Shop & Bullion Rates")
                    }
                }
            }
        }

        // 2. Customizable Tax Rate Presets
        item {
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
                        Text("Custom GST Tax Rate Presets", style = MaterialTheme.typography.titleMedium)
                        TextButton(
                            onClick = { editingPreset = TaxPreset() },
                            modifier = Modifier.testTag("add_tax_preset_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Preset")
                        }
                    }

                    val presets = (taxPresetsState as? UiState.Success)?.data ?: emptyList()
                    if (presets.isEmpty()) {
                        Text(
                            text = "No custom GST presets yet. Tap Add Preset to create CGST/SGST/IGST rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        presets.forEach { preset ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                            if (preset.defaultPreset) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = "DEFAULT",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "CGST ${preset.cgstRate}% • SGST ${preset.sgstRate}% • IGST ${preset.igstRate}%",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingPreset = preset }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit preset")
                                        }
                                        IconButton(onClick = { onDeleteTaxPreset(preset.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete preset",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Signed-in Account
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Signed in account", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(userEmail ?: "Google Account", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }

    editingPreset?.let { preset ->
        TaxPresetEditorDialog(
            initial = preset,
            onDismiss = { editingPreset = null },
            onSave = { updated ->
                editingPreset = null
                onSaveTaxPreset(updated)
            },
        )
    }
}

@Composable
private fun TaxPresetEditorDialog(
    initial: TaxPreset,
    onDismiss: () -> Unit,
    onSave: (TaxPreset) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var cgst by remember { mutableStateOf(initial.cgstRate) }
    var sgst by remember { mutableStateOf(initial.sgstRate) }
    var igst by remember { mutableStateOf(initial.igstRate) }
    var isDefault by remember { mutableStateOf(initial.defaultPreset) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Tax Rate Preset" else "Edit Tax Rate Preset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset Name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(
                        label = "CGST %",
                        value = cgst,
                        onValueChange = { cgst = it.coerceIn(0.0, 50.0) },
                        modifier = Modifier.weight(1f),
                    )
                    DecimalField(
                        label = "SGST %",
                        value = sgst,
                        onValueChange = { sgst = it.coerceIn(0.0, 50.0) },
                        modifier = Modifier.weight(1f),
                    )
                    DecimalField(
                        label = "IGST %",
                        value = igst,
                        onValueChange = { igst = it.coerceIn(0.0, 50.0) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Set as default GST preset for new invoices", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            cgstRate = cgst,
                            sgstRate = sgst,
                            igstRate = igst,
                            defaultPreset = isDefault,
                        )
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
