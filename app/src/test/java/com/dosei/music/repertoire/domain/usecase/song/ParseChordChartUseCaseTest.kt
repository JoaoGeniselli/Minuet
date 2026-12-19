package com.dosei.music.repertoire.domain.usecase.song

import com.dosei.music.repertoire.domain.model.ChordChartHeader
import org.junit.Assert.assertEquals
import org.junit.Test

class ParseChordChartUseCaseTest {

    private val parse = ParseChordChartUseCase()

    @Test
    fun `reads title, artist and key`() {
        val header = parse("Por Que Ele Vive\nPadre Reginaldo Manzotti\n\nTom: C\n\n     D7  G")

        assertEquals(ChordChartHeader("Por Que Ele Vive", "Padre Reginaldo Manzotti", "C"), header)
    }

    @Test
    fun `reads minor, sharp and flat keys`() {
        listOf("Bm", "F#", "Bb", "C#m").forEach { key ->
            assertEquals(key, parse("Tom: $key").key)
        }
    }

    @Test
    fun `ignores text after the key`() {
        assertEquals("G", parse("tom: G (forma dos acordes no tom de E)").key)
    }

    @Test
    fun `ignores unsupported key`() {
        assertEquals(ChordChartHeader(), parse("Tom: Cm7"))
    }

    @Test
    fun `finds nothing without a key line`() {
        assertEquals(ChordChartHeader(), parse("Título\nArtista\n\nC  G"))
    }

    @Test
    fun `does not guess title from an unknown header`() {
        assertEquals(ChordChartHeader(key = "C"), parse("a\nb\nc\nTom: C"))
    }

    @Test
    fun `handles title only and windows line breaks`() {
        assertEquals(ChordChartHeader(title = "Título", key = "Am"), parse("Título\r\n\r\nTom: Am\r\n"))
    }

    @Test
    fun `ignores invisible characters`() {
        assertEquals(ChordChartHeader(title = "Título", key = "C"), parse("\u200BTítulo\n\u200B\n\u200BTom:\u00A0C"))
    }
}
