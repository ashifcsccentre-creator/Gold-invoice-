package com.example

import com.example.data.model.InvoiceCalculator
import com.example.data.model.InvoiceLineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvoiceCalculatorTest {

    @Test
    fun `gram weight times rate plus making matches bullion invoice math`() {
        val lineTotal = InvoiceCalculator.computeLineTotal(
            netWeightGrams = 1.290,
            ratePerGram = 11500.0,
            makingCharges = 1300.0,
        )
        assertEquals(16135.0, lineTotal, 0.01)

        val item = InvoiceLineItem(
            pcs = 1L,
            particulars = "EARING",
            purity = "22K",
            huid = "5VNEEH",
            grossWeightGrams = 1.290,
            netWeightGrams = 1.290,
            ratePerGram = 11500.0,
            makingCharges = 1300.0,
            lineTotal = lineTotal,
        )

        val totals = InvoiceCalculator.computeTotals(
            items = listOf(item),
            cgstRate = 1.5,
            sgstRate = 1.5,
            igstRate = 0.0,
            lessUrd = 0.0,
            lessDiscount = 19.0,
            lessAdvance = 0.0,
            amountReceived = 10000.0,
            autoRoundOff = true,
        )

        assertEquals(16135.0, totals.grossAmount, 0.01)
        assertEquals(242.03, totals.cgstAmount, 0.01)
        assertEquals(242.03, totals.sgstAmount, 0.01)
        assertEquals(0.0, totals.igstAmount, 0.01)
        assertEquals(16619.06, totals.subTotal, 0.01)
        assertEquals(-0.06, totals.roundOff, 0.01)
        assertEquals(16600.0, totals.netPayable, 0.01)
        assertEquals(6600.0, totals.amountDue, 0.01)
    }

    @Test
    fun `customizable igst tax rate calculates accurately`() {
        val item = InvoiceLineItem(
            pcs = 1L,
            particulars = "24K Gold Biscuit",
            purity = "24K",
            grossWeightGrams = 10.0,
            netWeightGrams = 10.0,
            ratePerGram = 8500.0,
            makingCharges = 0.0,
            lineTotal = 85000.0,
        )
        val totals = InvoiceCalculator.computeTotals(
            items = listOf(item),
            cgstRate = 0.0,
            sgstRate = 0.0,
            igstRate = 3.0,
            lessUrd = 0.0,
            lessDiscount = 0.0,
            lessAdvance = 0.0,
            amountReceived = 87550.0,
            autoRoundOff = true,
        )

        assertEquals(2550.0, totals.igstAmount, 0.01)
        assertEquals(87550.0, totals.netPayable, 0.01)
        assertEquals(0.0, totals.amountDue, 0.01)
    }

    @Test
    fun `amount in Indian words formats lakhs and thousands`() {
        val words = InvoiceCalculator.amountToIndianWords(16600.0)
        assertEquals("Rs. Sixteen Thousand Six Hundred Only", words)

        val croreWords = InvoiceCalculator.amountToIndianWords(250500.0)
        assertTrue(croreWords.contains("Two Lakh Fifty Thousand Five Hundred"))
    }
}
