package com.rajgarg.snapspend.ui.components

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

const val MAX_AMOUNT_MINOR = 100_000_000L

private val AMOUNT_REGEX = Regex("""^\d+(\.\d{1,2})?$""")

fun formatMoney(amountMinor: Long, currencyCode: String): String {
    val format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
    format.currency = Currency.getInstance(currencyCode)
    return format.format(BigDecimal(amountMinor).movePointLeft(2))
}

/** "250.50" -> 25050. Returns null if the text is not a valid amount. */
fun parseAmountMinor(input: String): Long? {
    val cleaned = input.trim().replace(",", "")
    if (!AMOUNT_REGEX.matches(cleaned)) return null
    val minor = BigDecimal(cleaned).movePointRight(2)
    return if (minor > BigDecimal(Long.MAX_VALUE)) null else minor.toLong()
}

/** 25050 -> "250.50" (for filling the edit form). */
fun minorToPlainText(amountMinor: Long): String =
    BigDecimal(amountMinor).movePointLeft(2).toPlainString()