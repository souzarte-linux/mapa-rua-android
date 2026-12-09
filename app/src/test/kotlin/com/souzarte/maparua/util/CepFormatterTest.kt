package com.souzarte.maparua.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CepFormatterTest {

    @Test
    fun `typing CEP digits sequentially keeps cursor at the end`() {
        var text = ""
        var cursor = 0
        val digits = "01310100"
        val expectedStates = listOf(
            MaskedInputResult("0", 1),
            MaskedInputResult("01", 2),
            MaskedInputResult("013", 3),
            MaskedInputResult("0131", 4),
            MaskedInputResult("01310", 5),
            MaskedInputResult("01310-1", 7),
            MaskedInputResult("01310-10", 8),
            MaskedInputResult("01310-100", 9)
        )

        digits.forEachIndexed { index, ch ->
            val raw = text.substring(0, cursor) + ch + text.substring(cursor)
            val result = formatCepWithCursor(raw, cursor + 1)
            assertEquals("Step $index failed", expectedStates[index], result)
            text = result.text
            cursor = result.cursor
        }
    }

    @Test
    fun `deleting digit after hyphen removes hyphen and places cursor at end`() {
        val result = formatCepWithCursor("01310-", 6)
        assertEquals(MaskedInputResult("01310", 5), result)
    }

    @Test
    fun `inserting digit before hyphen keeps cursor after inserted digit`() {
        val result = formatCepWithCursor("019310-10", 3)
        assertEquals(MaskedInputResult("01931-010", 3), result)
    }

    @Test
    fun `pasting unformatted 8-digit CEP places cursor at end`() {
        val result = formatCepWithCursor("01310100", 8)
        assertEquals(MaskedInputResult("01310-100", 9), result)
    }

    @Test
    fun `typing beyond 8 digits clamps length and cursor`() {
        val result = formatCepWithCursor("01310-1009", 10)
        assertEquals(MaskedInputResult("01310-100", 9), result)
    }

    @Test
    fun `smart search mask preserves cursor for CEP and street name`() {
        assertEquals(
            MaskedInputResult("01310-1", 7),
            applySmartSearchMaskWithCursor("013101", 6)
        )
        assertEquals(
            MaskedInputResult("Rua 7 de Setembro", 17),
            applySmartSearchMaskWithCursor("Rua 7 de Setembro", 17)
        )
    }
}
