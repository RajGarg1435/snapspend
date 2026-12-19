package com.rajgarg.snapspend.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptParserConfidenceTest {

    private val parser = ReceiptParser()

    @Test
    fun keywordTotal_isNotAGuess() {
        assertEquals(ParsedTotal(25000L, isGuess = false), parser.parseTotal("Tea 20.00\nTotal 250.00"))
    }

    @Test
    fun noKeyword_isMarkedAsGuess() {
        assertEquals(
            ParsedTotal(12050L, isGuess = true),
            parser.parseTotal("Tea 20.00\nSandwich 120.50")
        )
    }

    @Test
    fun stockAppScreenshot_isMarkedAsGuess() {
        val text = "NIFTY 50 22,557.30\nSENSEX 73,018.63\nJindal Poly Films 777.20"
        assertEquals(ParsedTotal(7301863L, isGuess = true), parser.parseTotal(text))
    }

    @Test
    fun nothingFound_returnsNull() {
        assertNull(parser.parseTotal("Thank you visit again"))
    }
}