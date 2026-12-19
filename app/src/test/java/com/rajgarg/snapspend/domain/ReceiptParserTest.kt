package com.rajgarg.snapspend.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptParserTest {

    private val parser = ReceiptParser()

    private fun parse(text: String): Long? = parser.parseTotal(text)?.amountMinor

    @Test
    fun totalLine_isPicked() {
        assertEquals(25000L, parse("Pizza 200.00\nCoke 50.00\nTotal 250.00"))
    }

    @Test
    fun upperCaseWithColon_isPicked() {
        assertEquals(32000L, parse("TOTAL: 320.00"))
    }

    @Test
    fun grandTotal_isPreferredOverTotal() {
        assertEquals(47200L, parse("Total 400.00\nGrand Total 472.00"))
    }

    @Test
    fun subTotalAndQuantityLines_areIgnored() {
        assertEquals(45000L, parse("Total Qty 3\nSub Total 400.00\nTotal 450.00"))
    }

    @Test
    fun discountLine_isIgnored() {
        assertEquals(45000L, parse("Total Discount 50.00\nTotal 450.00"))
    }

    @Test
    fun lastTotalWins_whenTwoTotalLines() {
        assertEquals(25000L, parse("Total 100.00\nTotal 250.00"))
    }

    @Test
    fun amountPayable_withRsAndCommas() {
        assertEquals(125050L, parse("Items 3\nAmount Payable Rs. 1,250.50"))
    }

    @Test
    fun rupeeSymbol_withoutDecimals() {
        assertEquals(9900L, parse("Total ₹ 99"))
    }

    @Test
    fun indianGrouping_isUnderstood() {
        assertEquals(12500000L, parse("Grand Total ₹1,25,000.00"))
    }

    @Test
    fun inrMarker_isUnderstood() {
        assertEquals(230000L, parse("Net Amount INR 2,300"))
    }

    @Test
    fun singleDecimalDigit_meansTens() {
        assertEquals(4550L, parse("Total 45.5"))
    }

    @Test
    fun amountOnNextLine_isFound() {
        assertEquals(64000L, parse("Grand Total\n₹ 640.00"))
    }

    @Test
    fun keywordLine_ignoresDateAfterAmount() {
        assertEquals(45000L, parse("Grand Total 450.00 Date 17/12/2026"))
    }

    @Test
    fun noKeyword_largestMoneyLikeAmountWins_ignoringDatesAndPhone() {
        val text = "Cafe Roma\nDate 17/12/2026 12:30\nPh 9876543210\nTea 20.00\nSandwich 120.50"
        assertEquals(12050L, parse(text))
    }

    @Test
    fun noKeyword_onlySubTotalAndTax_fallsBackToLargest() {
        assertEquals(40000L, parse("Sub Total 400.00\nCGST 36.00"))
    }

    @Test
    fun upiStyleText_usesMarkedAmount() {
        assertEquals(25000L, parse("Paid to Raj\n₹250"))
    }

    @Test
    fun keywordWithoutAmount_returnsNull() {
        assertNull(parse("Total\nThank you for shopping"))
    }

    @Test
    fun emptyAndNoNumbers_returnNull() {
        assertNull(parse(""))
        assertNull(parse("Thank you visit again"))
    }

    @Test
    fun zeroAndTooLargeAmounts_returnNull() {
        assertNull(parse("Total 0.00"))
        assertNull(parse("Total 99999999.00"))
    }
}