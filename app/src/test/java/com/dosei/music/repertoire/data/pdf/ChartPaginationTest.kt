package com.dosei.music.repertoire.data.pdf

import com.dosei.music.repertoire.domain.model.ChordChart
import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartPaginationTest {

    private fun chart(text: String): ChordChart = TransposeChordChartUseCase()(text, "C", 0)

    private fun pages(text: String, columns: Int = 80, first: Int = 50, next: Int = 50) =
        paginate(chart(text), columns, first, next).map { page -> page.map { it.text } }

    @Test
    fun `a chart that fits stays in one page with its blank lines`() {
        assertEquals(listOf(listOf("C", "one", "", "G", "two")), pages("C\none\n\n\nG\ntwo"))
    }

    @Test
    fun `a stanza that does not fit moves whole to the next page`() {
        val result = pages("C\none\n\nG\ntwo\nF\nthree", first = 5, next = 5)

        assertEquals(listOf(listOf("C", "one"), listOf("G", "two", "F", "three")), result)
    }

    @Test
    fun `a stanza longer than a page is divided without separating chord and lyric`() {
        val result = pages("C\none\nG\ntwo\nF\nthree", first = 3, next = 3)

        assertEquals(listOf(listOf("C", "one"), listOf("G", "two"), listOf("F", "three")), result)
    }

    @Test
    fun `a section label stays with the following line`() {
        val result = pages("C\none\n[Refrão]\nG\ntwo", first = 4, next = 4)

        assertEquals(listOf(listOf("C", "one"), listOf("[Refrão]", "G", "two")), result)
    }

    @Test
    fun `long chord and lyric lines are wrapped at the same column`() {
        val page = paginate(chart("C         G\nabcd efgh ijkl"), 10, 50, 50).single()

        assertEquals(listOf("C", "abcd efgh", "G", "ijkl"), page.map { it.text })
        assertEquals(listOf(listOf(0..0), emptyList(), listOf(0..0), emptyList()), page.map { it.chordRanges })
    }
}
