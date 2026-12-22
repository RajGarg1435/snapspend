package com.rajgarg.snapspend

import com.rajgarg.snapspend.ui.components.MAX_AMOUNT_MINOR
import com.rajgarg.snapspend.ui.components.formatMoney
import com.rajgarg.snapspend.ui.components.minorToPlainText
import com.rajgarg.snapspend.ui.components.parseAmountMinor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    // ---- parseAmountMinor ----

    @Test
    fun parse_decimalAmount_returnsPaise() {
        assertEquals(25050L, parseAmountMinor("250.50"))
    }

    @Test
    fun parse_wholeNumber_returnsPaise() {
        assertEquals(25000L, parseAmountMinor("250"))
    }

    @Test
    fun parse_oneDecimalDigit_isAccepted() {
        assertEquals(125050L, parseAmountMinor("1250.5"))
    }

    @Test
    fun parse_commasAndSpaces_areIgnored() {
        assertEquals(125050L, parseAmountMinor(" 1,250.50 "))
    }

    @Test
    fun parse_zero_returnsZero() {
        assertEquals(0L, parseAmountMinor("0"))
    }

    @Test
    fun parse_threeDecimalDigits_returnsNull() {
        assertNull(parseAmountMinor("12.345"))
    }

    @Test
    fun parse_negative_returnsNull() {
        assertNull(parseAmountMinor("-5"))
    }

    @Test
    fun parse_letters_returnsNull() {
        assertNull(parseAmountMinor("abc"))
    }

    @Test
    fun parse_emptyAndBlank_returnNull() {
        assertNull(parseAmountMinor(""))
        assertNull(parseAmountMinor("   "))
    }

    @Test
    fun parse_noLeadingDigit_returnsNull() {
        assertNull(parseAmountMinor(".5"))
    }

    @Test
    fun parse_hugeNumber_returnsNullInsteadOfOverflow() {
        assertNull(parseAmountMinor("99999999999999999999"))
    }

    @Test
    fun parse_maxAllowedAmount_roundTrips() {
        // ₹10,00,000.00 is the SRS limit
        assertEquals(MAX_AMOUNT_MINOR, parseAmountMinor("1000000"))
    }

    // ---- minorToPlainText ----

    @Test
    fun plainText_normalAmount() {
        assertEquals("250.50", minorToPlainText(25050L))
    }

    @Test
    fun plainText_lessThanOneRupee() {
        assertEquals("0.05", minorToPlainText(5L))
    }

    @Test
    fun plainText_zero() {
        assertEquals("0.00", minorToPlainText(0L))
    }

    @Test
    fun plainText_thenParse_returnsSameValue() {
        val original = 123456L
        assertEquals(original, parseAmountMinor(minorToPlainText(original)))
    }

    // ---- formatMoney ----

    @Test
    fun format_inr_hasRupeeSymbolAndTwoDecimals() {
        val text = formatMoney(1234567L, "INR")
        assertTrue(text, text.contains("12,345.67"))
        assertTrue(text, text.contains("₹"))
    }

    @Test
    fun format_inr_largeAmount_hasCorrectDigits() {
        // grouping style differs between JVM and Android, so compare digits only
        val digits = formatMoney(10_000_000L, "INR").filter { it.isDigit() }
        assertEquals("10000000", digits)
    }
}