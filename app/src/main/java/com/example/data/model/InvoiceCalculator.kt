package com.example.data.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToLong

object InvoiceCalculator {

    private val indianCurrencyFormat: NumberFormat by lazy {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    private val plainDecimalFormat = DecimalFormat("0.00")
    private val weightFormat = DecimalFormat("0.000")
    private val dateDisplayFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US)

    fun round2(value: Double): Double =
        if (value.isNaN() || value.isInfinite()) 0.0
        else BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun round3(value: Double): Double =
        if (value.isNaN() || value.isInfinite()) 0.0
        else BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).toDouble()

    fun formatMoney(amount: Double): String = "₹${indianCurrencyFormat.format(amount)}"

    fun formatPlainAmount(amount: Double): String = plainDecimalFormat.format(amount)

    fun formatWeight(grams: Double): String = weightFormat.format(grams)

    fun formatRate(ratePerGram: Double): String = plainDecimalFormat.format(ratePerGram)

    fun formatDateDisplay(epochMs: Long): String = dateDisplayFormat.format(Date(epochMs))

    fun computeLineTotal(
        netWeightGrams: Double,
        ratePerGram: Double,
        makingCharges: Double,
    ): Double = round2((netWeightGrams.coerceAtLeast(0.0) * ratePerGram.coerceAtLeast(0.0)) + makingCharges.coerceAtLeast(0.0))

    fun computeTotals(
        items: List<InvoiceLineItem>,
        cgstRate: Double,
        sgstRate: Double,
        igstRate: Double,
        lessUrd: Double,
        lessDiscount: Double,
        lessAdvance: Double,
        amountReceived: Double,
        autoRoundOff: Boolean = true,
    ): InvoiceTotals {
        val totalPieces = items.sumOf { it.pcs.coerceAtLeast(0L) }
        val totalGross = round3(items.sumOf { it.grossWeightGrams.coerceAtLeast(0.0) })
        val totalNet = round3(items.sumOf { it.netWeightGrams.coerceAtLeast(0.0) })
        val totalMaking = round2(items.sumOf { it.makingCharges.coerceAtLeast(0.0) })
        val grossAmt = round2(items.sumOf { it.lineTotal.coerceAtLeast(0.0) })

        val safeCgstRate = cgstRate.coerceIn(0.0, 50.0)
        val safeSgstRate = sgstRate.coerceIn(0.0, 50.0)
        val safeIgstRate = igstRate.coerceIn(0.0, 50.0)

        val cgstAmt = round2(grossAmt * safeCgstRate / 100.0)
        val sgstAmt = round2(grossAmt * safeSgstRate / 100.0)
        val igstAmt = round2(grossAmt * safeIgstRate / 100.0)
        val subTotal = round2(grossAmt + cgstAmt + sgstAmt + igstAmt)

        val safeUrd = lessUrd.coerceAtLeast(0.0)
        val safeDisc = lessDiscount.coerceAtLeast(0.0)
        val safeAdv = lessAdvance.coerceAtLeast(0.0)

        val rawPayable = (subTotal - safeUrd - safeDisc - safeAdv).coerceAtLeast(0.0)
        val netPayable = if (autoRoundOff) {
            round(rawPayable).coerceAtLeast(0.0)
        } else {
            round2(rawPayable)
        }
        val roundOff = round2(netPayable - rawPayable).coerceIn(-10.0, 10.0)
        val safeReceived = amountReceived.coerceAtLeast(0.0)
        val amountDue = round2((netPayable - safeReceived).coerceAtLeast(0.0))

        return InvoiceTotals(
            totalPieces = totalPieces,
            totalGrossWeightGrams = totalGross,
            totalNetWeightGrams = totalNet,
            totalMakingCharges = totalMaking,
            grossAmount = grossAmt,
            cgstRate = safeCgstRate,
            sgstRate = safeSgstRate,
            igstRate = safeIgstRate,
            cgstAmount = cgstAmt,
            sgstAmount = sgstAmt,
            igstAmount = igstAmt,
            subTotal = subTotal,
            lessUrd = round2(safeUrd),
            lessDiscount = round2(safeDisc),
            lessAdvance = round2(safeAdv),
            roundOff = roundOff,
            netPayable = netPayable,
            amountReceived = round2(safeReceived),
            amountDue = amountDue,
        )
    }

    fun amountToIndianWords(amount: Double): String {
        val safeAmount = abs(amount)
        val rupees = safeAmount.toLong()
        val paise = ((safeAmount - rupees) * 100.0).roundToLong()
        val rupeeWords = if (rupees == 0L) "Zero" else numberToIndianWords(rupees)
        return if (paise > 0L) {
            "Rs. $rupeeWords and ${numberToIndianWords(paise)} Paise Only"
        } else {
            "Rs. $rupeeWords Only"
        }
    }

    private val units = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )

    private val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seven" + "ty", "Eighty", "Ninety"
    ).let {
        arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")
    }

    private fun twoDigits(n: Int): String = when {
        n < 20 -> units[n]
        else -> {
            val t = tens[n / 10]
            val u = units[n % 10]
            if (u.isEmpty()) t else "$t $u"
        }
    }

    private fun numberToIndianWords(n: Long): String {
        if (n == 0L) return "Zero"
        val sb = StringBuilder()
        val crore = (n / 10_000_000L).toInt()
        val lakh = ((n / 100_000L) % 100L).toInt()
        val thousand = ((n / 1_000L) % 100L).toInt()
        val hundred = ((n / 100L) % 10L).toInt()
        val remainder = (n % 100L).toInt()

        if (crore > 0) sb.append(numberToIndianWords(crore.toLong())).append(" Crore ")
        if (lakh > 0) sb.append(twoDigits(lakh)).append(" Lakh ")
        if (thousand > 0) sb.append(twoDigits(thousand)).append(" Thousand ")
        if (hundred > 0) sb.append(units[hundred]).append(" Hundred ")
        if (remainder > 0) sb.append(twoDigits(remainder))

        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }
}
