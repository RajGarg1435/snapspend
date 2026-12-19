package com.rajgarg.snapspend.domain

import javax.inject.Inject

/**
 * Result of parsing a receipt.
 * isGuess = true means no "total" keyword was found and the largest amount was used.
 */
data class ParsedTotal(val amountMinor: Long, val isGuess: Boolean)

/**
 * Finds the total amount in text read from a receipt (OCR output).
 * Pure Kotlin: no Android classes, so it can be unit tested on the JVM.
 */
class ReceiptParser @Inject constructor() {

    private data class Candidate(
        val minor: Long,
        val hasMarker: Boolean,   // had Rs / INR / ₹ next to it
        val hasDecimals: Boolean  // looked like 450.00
    )

    fun parseTotal(rawText: String): ParsedTotal? {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        // Step 1: look for lines with a "total"-like keyword.
        var best: Long? = null
        var bestPriority = 0
        for ((index, line) in lines.withIndex()) {
            val priority = keywordPriority(line.lowercase())
            if (priority == 0 || priority < bestPriority) continue
            val amount = amountForKeywordLine(lines, index) ?: continue
            // On equal priority the later line wins (totals are at the bottom).
            best = amount
            bestPriority = priority
        }
        if (best != null) return ParsedTotal(amountMinor = best, isGuess = false)

        // Step 2: no keyword found -> largest amount that looks like money (a guess).
        val largest = lines
            .flatMap { amountsIn(it) }
            .filter { it.hasMarker || it.hasDecimals }
            .maxOfOrNull { it.minor }
            ?: return null
        return ParsedTotal(amountMinor = largest, isGuess = true)
    }

    /** 3 = strong keyword, 2 = plain "total", 0 = not a total line. */
    private fun keywordPriority(lower: String): Int {
        if (IGNORED_WORDS.any { it in lower }) return 0
        if (STRONG_KEYWORDS.any { it in lower }) return 3
        if (TOTAL_WORD.containsMatchIn(lower)) {
            return if (TOTAL_EXCLUDED_WORDS.any { it in lower }) 0 else 2
        }
        return 0
    }

    private fun amountForKeywordLine(lines: List<String>, index: Int): Long? {
        val onSameLine = amountsIn(lines[index])
        if (onSameLine.isNotEmpty()) {
            // Prefer money-looking numbers (450.00, ₹450) over plain ones (a date, a count).
            val moneyLike = onSameLine.filter { it.hasMarker || it.hasDecimals }
            return (moneyLike.lastOrNull() ?: onSameLine.last()).minor
        }
        // OCR often puts the amount on the next line.
        val next = lines.getOrNull(index + 1) ?: return null
        val nextAmounts = amountsIn(next)
        val onlyAnAmount = next.replace(AMOUNT_REGEX, "").none { it.isLetterOrDigit() }
        return if (nextAmounts.size == 1 && onlyAnAmount) nextAmounts.first().minor else null
    }

    private fun amountsIn(line: String): List<Candidate> =
        AMOUNT_REGEX.findAll(line).mapNotNull { match ->
            val hasMarker = match.groupValues[1].isNotEmpty()
            val digits = match.groupValues[2].replace(",", "")
            val fraction = match.groupValues[3]

            val whole = digits.toLongOrNull() ?: return@mapNotNull null
            if (whole > MAX_PLAUSIBLE_MINOR / 100) return@mapNotNull null

            val fractionMinor = when (fraction.length) {
                0 -> 0L
                1 -> fraction.toLong() * 10
                else -> fraction.toLong()
            }
            val minor = whole * 100 + fractionMinor
            if (minor <= 0L || minor > MAX_PLAUSIBLE_MINOR) {
                null
            } else {
                Candidate(minor, hasMarker, fraction.isNotEmpty())
            }
        }.toList()

    private companion object {
        // Same limit as the app: Rs 10,00,000 in paise.
        const val MAX_PLAUSIBLE_MINOR = 100_000_000L

        val STRONG_KEYWORDS = listOf(
            "grand total", "amount payable", "net payable", "net amount", "net total",
            "amount due", "bill amount", "total payable", "total amount"
        )
        val TOTAL_WORD = Regex("""\btotal\b""")
        val TOTAL_EXCLUDED_WORDS = listOf(
            "sub total", "subtotal", "sub-total", "qty", "quantity", "item",
            "tax", "gst", "round", "points"
        )
        val IGNORED_WORDS = listOf("saving", "saved", "discount")

        // [1] optional currency marker, [2] number (1,25,000 or 450), [3] optional paise.
        // The last part rejects dates (17/12/2026, 17.12.2026) and digit tails.
        val AMOUNT_REGEX = Regex(
            """(₹|\b(?:rs\.?|inr)(?![a-z]))?\s*(\d{1,3}(?:,\d{2,3})+|\d+)(?:\.(\d{1,2}))?(?!\d|[/-]\d|\.\d)""",
            RegexOption.IGNORE_CASE
        )
    }
}