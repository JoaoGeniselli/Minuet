package com.dosei.music.repertoire.ui.song

import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartColumnsTest {

    private fun chart(content: String) = TransposeChordChartUseCase()(content, "C", 0)

    @Test
    fun `uses two columns only when too tall and narrow enough`() {
        assertTrue(shouldUseTwoColumns(textWidth = 40, textHeight = 200, width = 100, height = 100, gap = 10))
        assertFalse(shouldUseTwoColumns(textWidth = 40, textHeight = 90, width = 100, height = 100, gap = 10))
        assertFalse(shouldUseTwoColumns(textWidth = 60, textHeight = 200, width = 100, height = 100, gap = 10))
    }

    @Test
    fun `splits at a blank line near the middle`() {
        val content = "C\num\nG\ndois\n\nC\ntrês\nG\nquatro\ncinco\nseis"

        assertEquals(content.indexOf("C\ntrês"), secondColumnStart(chart(content)))
    }

    @Test
    fun `never separates a chord line from its lyric`() {
        val content = "um\nC\ndois\ntrês"

        assertEquals(content.indexOf("dois") - 2, secondColumnStart(chart(content)))
    }

    @Test
    fun `cannot split a single line`() {
        assertNull(secondColumnStart(chart("C G")))
    }
}
