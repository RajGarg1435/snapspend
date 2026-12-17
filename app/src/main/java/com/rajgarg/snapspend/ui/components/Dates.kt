package com.rajgarg.snapspend.ui.components

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

/** Today's date as UTC-midnight milliseconds (the format Material DatePicker uses). */
fun todayUtcMillis(): Long =
    LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun formatDate(utcMillis: Long): String =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate().format(dateFormatter)

fun currentYearMonth(): YearMonth = YearMonth.now()

/** First millisecond of the month (UTC). */
fun YearMonth.startMillisUtc(): Long =
    atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** Start of the NEXT month (UTC). Use it as an exclusive upper limit. */
fun YearMonth.endMillisUtc(): Long = plusMonths(1).startMillisUtc()

fun formatMonth(month: YearMonth): String = month.format(monthFormatter)