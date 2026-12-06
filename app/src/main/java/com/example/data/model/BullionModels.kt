package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType(val label: String, val shortLabel: String) {
    SALE("Bullion / Jewellery Sale", "Sale"),
    BUYBACK("Old Gold / URD Buyback", "Buyback"),
    BULLION_ORDER("Bullion Booking Order", "Order");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "My Gold & Bullion House",
    val tagline: String = "Gold | Silver",
    val founderName: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val gstin: String = "",
    val hallmarkRegNo: String = "",
    val invoicePrefix: String = "SB-",
    val nextInvoiceNumber: Long = 1001L,
    val defaultCgstRate: Double = 1.5,
    val defaultSgstRate: Double = 1.5,
    val defaultIgstRate: Double = 0.0,
    val defaultGold24kRate: Double = 8200.0,
    val defaultGold22kRate: Double = 7550.0,
    val defaultSilverRate: Double = 96.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "shopName" to shopName.trim().ifBlank { "My Gold & Bullion House" }.take(120),
        "tagline" to tagline.trim().take(80),
        "founderName" to founderName.trim().take(100),
        "address" to address.trim().take(300),
        "phone" to phone.trim().take(30),
        "email" to email.trim().take(120),
        "gstin" to gstin.trim().uppercase().take(30),
        "hallmarkRegNo" to hallmarkRegNo.trim().uppercase().take(60),
        "invoicePrefix" to invoicePrefix.trim().ifBlank { "SB-" }.take(16),
        "nextInvoiceNumber" to nextInvoiceNumber.coerceIn(1L, 9999999L),
        "defaultCgstRate" to defaultCgstRate.coerceIn(0.0, 50.0),
        "defaultSgstRate" to defaultSgstRate.coerceIn(0.0, 50.0),
        "defaultIgstRate" to defaultIgstRate.coerceIn(0.0, 50.0),
        "defaultGold24kRate" to defaultGold24kRate.coerceIn(0.0, 1000000.0),
        "defaultGold22kRate" to defaultGold22kRate.coerceIn(0.0, 1000000.0),
        "defaultSilverRate" to defaultSilverRate.coerceIn(0.0, 1000000.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "shopName" to shopName.trim().ifBlank { "My Gold & Bullion House" }.take(120),
        "tagline" to tagline.trim().take(80),
        "founderName" to founderName.trim().take(100),
        "address" to address.trim().take(300),
        "phone" to phone.trim().take(30),
        "email" to email.trim().take(120),
        "gstin" to gstin.trim().uppercase().take(30),
        "hallmarkRegNo" to hallmarkRegNo.trim().uppercase().take(60),
        "invoicePrefix" to invoicePrefix.trim().ifBlank { "SB-" }.take(16),
        "nextInvoiceNumber" to nextInvoiceNumber.coerceIn(1L, 9999999L),
        "defaultCgstRate" to defaultCgstRate.coerceIn(0.0, 50.0),
        "defaultSgstRate" to defaultSgstRate.coerceIn(0.0, 50.0),
        "defaultIgstRate" to defaultIgstRate.coerceIn(0.0, 50.0),
        "defaultGold24kRate" to defaultGold24kRate.coerceIn(0.0, 1000000.0),
        "defaultGold22kRate" to defaultGold22kRate.coerceIn(0.0, 1000000.0),
        "defaultSilverRate" to defaultSilverRate.coerceIn(0.0, 1000000.0),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toInvoiceShop(): InvoiceShop = InvoiceShop(
        name = shopName,
        tagline = tagline,
        founder = founderName,
        address = address,
        phone = phone,
        email = email,
        gstin = gstin,
        hallmarkRegNo = hallmarkRegNo,
    )
}

@Keep
@IgnoreExtraProperties
data class ClientProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val cityPin: String = "",
    val gstin: String = "",
    val pan: String = "",
    val aadhar: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(30),
        "email" to email.trim().take(120),
        "address" to address.trim().take(300),
        "cityPin" to cityPin.trim().take(100),
        "gstin" to gstin.trim().uppercase().take(30),
        "pan" to pan.trim().uppercase().take(20),
        "aadhar" to aadhar.trim().take(20),
        "notes" to notes.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(30),
        "email" to email.trim().take(120),
        "address" to address.trim().take(300),
        "cityPin" to cityPin.trim().take(100),
        "gstin" to gstin.trim().uppercase().take(30),
        "pan" to pan.trim().uppercase().take(20),
        "aadhar" to aadhar.trim().take(20),
        "notes" to notes.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toInvoiceClient(): InvoiceClient = InvoiceClient(
        clientId = id,
        name = name,
        phone = phone,
        email = email,
        address = address,
        cityPin = cityPin,
        gstin = gstin,
        pan = pan,
        aadhar = aadhar,
    )
}

@Keep
@IgnoreExtraProperties
data class TaxPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val cgstRate: Double = 1.5,
    val sgstRate: Double = 1.5,
    val igstRate: Double = 0.0,
    val defaultPreset: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val totalRate: Double get() = cgstRate + sgstRate + igstRate

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "name" to name.trim().take(80),
        "cgstRate" to cgstRate.coerceIn(0.0, 50.0),
        "sgstRate" to sgstRate.coerceIn(0.0, 50.0),
        "igstRate" to igstRate.coerceIn(0.0, 50.0),
        "defaultPreset" to defaultPreset,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(80),
        "cgstRate" to cgstRate.coerceIn(0.0, 50.0),
        "sgstRate" to sgstRate.coerceIn(0.0, 50.0),
        "igstRate" to igstRate.coerceIn(0.0, 50.0),
        "defaultPreset" to defaultPreset,
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class InvoiceLineItem(
    val pcs: Long = 1L,
    val particulars: String = "",
    val purity: String = "22K",
    val huid: String = "",
    val grossWeightGrams: Double = 0.0,
    val netWeightGrams: Double = 0.0,
    val ratePerGram: Double = 0.0,
    val makingCharges: Double = 0.0,
    val lineTotal: Double = 0.0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "pcs" to pcs.coerceAtLeast(0L),
        "particulars" to particulars.trim().take(120),
        "purity" to purity.trim().take(20),
        "huid" to huid.trim().uppercase().take(30),
        "grossWeightGrams" to grossWeightGrams.coerceAtLeast(0.0),
        "netWeightGrams" to netWeightGrams.coerceAtLeast(0.0),
        "ratePerGram" to ratePerGram.coerceAtLeast(0.0),
        "makingCharges" to makingCharges.coerceAtLeast(0.0),
        "lineTotal" to lineTotal.coerceAtLeast(0.0),
    )
}

@Keep
@IgnoreExtraProperties
data class InvoiceClient(
    val clientId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val cityPin: String = "",
    val gstin: String = "",
    val pan: String = "",
    val aadhar: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "clientId" to clientId.take(128),
        "name" to name.trim().take(120),
        "phone" to phone.trim().take(30),
        "email" to email.trim().take(120),
        "address" to address.trim().take(300),
        "cityPin" to cityPin.trim().take(100),
        "gstin" to gstin.trim().uppercase().take(30),
        "pan" to pan.trim().uppercase().take(20),
        "aadhar" to aadhar.trim().take(20),
    )
}

@Keep
@IgnoreExtraProperties
data class InvoiceShop(
    val name: String = "",
    val tagline: String = "Gold | Silver",
    val founder: String = "",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val gstin: String = "",
    val hallmarkRegNo: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim().ifBlank { "My Gold & Bullion House" }.take(120),
        "tagline" to tagline.trim().take(80),
        "founder" to founder.trim().take(100),
        "address" to address.trim().take(300),
        "phone" to phone.trim().take(30),
        "email" to email.trim().take(120),
        "gstin" to gstin.trim().uppercase().take(30),
        "hallmarkRegNo" to hallmarkRegNo.trim().uppercase().take(60),
    )
}

@Keep
@IgnoreExtraProperties
data class InvoiceTotals(
    val totalPieces: Long = 0L,
    val totalGrossWeightGrams: Double = 0.0,
    val totalNetWeightGrams: Double = 0.0,
    val totalMakingCharges: Double = 0.0,
    val grossAmount: Double = 0.0,
    val cgstRate: Double = 1.5,
    val sgstRate: Double = 1.5,
    val igstRate: Double = 0.0,
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val igstAmount: Double = 0.0,
    val subTotal: Double = 0.0,
    val lessUrd: Double = 0.0,
    val lessDiscount: Double = 0.0,
    val lessAdvance: Double = 0.0,
    val roundOff: Double = 0.0,
    val netPayable: Double = 0.0,
    val amountReceived: Double = 0.0,
    val amountDue: Double = 0.0,
) {
    val totalGstAmount: Double get() = cgstAmount + sgstAmount + igstAmount

    fun toMap(): Map<String, Any> = mapOf(
        "totalPieces" to totalPieces.coerceIn(0L, 100000L),
        "totalGrossWeightGrams" to totalGrossWeightGrams.coerceAtLeast(0.0),
        "totalNetWeightGrams" to totalNetWeightGrams.coerceAtLeast(0.0),
        "totalMakingCharges" to totalMakingCharges.coerceAtLeast(0.0),
        "grossAmount" to grossAmount.coerceAtLeast(0.0),
        "cgstRate" to cgstRate.coerceIn(0.0, 50.0),
        "sgstRate" to sgstRate.coerceIn(0.0, 50.0),
        "igstRate" to igstRate.coerceIn(0.0, 50.0),
        "cgstAmount" to cgstAmount.coerceAtLeast(0.0),
        "sgstAmount" to sgstAmount.coerceAtLeast(0.0),
        "igstAmount" to igstAmount.coerceAtLeast(0.0),
        "subTotal" to subTotal.coerceAtLeast(0.0),
        "lessUrd" to lessUrd.coerceAtLeast(0.0),
        "lessDiscount" to lessDiscount.coerceAtLeast(0.0),
        "lessAdvance" to lessAdvance.coerceAtLeast(0.0),
        "roundOff" to roundOff.coerceIn(-10.0, 10.0),
        "netPayable" to netPayable.coerceAtLeast(0.0),
        "amountReceived" to amountReceived.coerceAtLeast(0.0),
        "amountDue" to amountDue.coerceAtLeast(0.0),
    )
}

@Keep
@IgnoreExtraProperties
data class BullionInvoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val invoiceDateEpochMs: Long = 0L,
    val invoiceDateDisplay: String = "",
    val transactionType: String = TransactionType.SALE.name,
    val client: InvoiceClient = InvoiceClient(),
    val shop: InvoiceShop = InvoiceShop(),
    val items: List<InvoiceLineItem> = emptyList(),
    val totals: InvoiceTotals = InvoiceTotals(),
    val paymentMode: String = "By Cash/Online",
    val narration: String = "",
    val urdDocNo: String = "",
    val electronicRefNo: String = "",
    val amountInWords: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedTransactionType: TransactionType
        get() = TransactionType.fromRaw(transactionType)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "invoiceNumber" to invoiceNumber.trim().take(40),
        "invoiceDateEpochMs" to invoiceDateEpochMs.coerceAtLeast(0L),
        "invoiceDateDisplay" to invoiceDateDisplay.trim().take(20),
        "transactionType" to TransactionType.fromRaw(transactionType).name,
        "client" to client.toMap(),
        "shop" to shop.toMap(),
        "items" to items.take(30).map { it.toMap() },
        "totals" to totals.toMap(),
        "paymentMode" to paymentMode.trim().take(60),
        "narration" to narration.trim().take(200),
        "urdDocNo" to urdDocNo.trim().take(60),
        "electronicRefNo" to electronicRefNo.trim().take(80),
        "amountInWords" to amountInWords.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "invoiceNumber" to invoiceNumber.trim().take(40),
        "invoiceDateEpochMs" to invoiceDateEpochMs.coerceAtLeast(0L),
        "invoiceDateDisplay" to invoiceDateDisplay.trim().take(20),
        "transactionType" to TransactionType.fromRaw(transactionType).name,
        "client" to client.toMap(),
        "shop" to shop.toMap(),
        "items" to items.take(30).map { it.toMap() },
        "totals" to totals.toMap(),
        "paymentMode" to paymentMode.trim().take(60),
        "narration" to narration.trim().take(200),
        "urdDocNo" to urdDocNo.trim().take(60),
        "electronicRefNo" to electronicRefNo.trim().take(80),
        "amountInWords" to amountInWords.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}
