package com.rajgarg.snapspend.ui.components

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

fun formatMoney(amountMinor: Long, currencyCode: String): String {
    val format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
    format.currency = Currency.getInstance(currencyCode)
    return format.format(BigDecimal(amountMinor).movePointLeft(2))
}