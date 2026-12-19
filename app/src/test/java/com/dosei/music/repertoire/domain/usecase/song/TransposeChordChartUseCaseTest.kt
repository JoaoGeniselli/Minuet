package com.dosei.music.repertoire.domain.usecase.song

import org.junit.Assert.assertEquals
import org.junit.Test

class TransposeChordChartUseCaseTest {

    private val transpose = TransposeChordChartUseCase()

    private fun chords(content: String): List<String> {
        val chart = transpose(content, "C", 0)
        return chart.chordRanges.map { chart.text.substring(it) }
    }

    @Test
    fun `finds chords only in chord lines`() {
        val content = "     D7  G  G7           C   C#º\nE verei então    um céu de luz\n      G    Em     Am  "

        assertEquals(listOf("D7", "G", "G7", "C", "C#º", "G", "Em", "Am"), chords(content))
    }

    @Test
    fun `finds complex chords, labels and repeat marks`() {
        val content = "[Intro] C7M  G/B  A4/7  Cm7(b5)  D7/9\nRefrão: ( F#m  Bb  Eº ) 2x\nTom: C"

        assertEquals(listOf("C7M", "G/B", "A4/7", "Cm7(b5)", "D7/9", "F#m", "Bb", "Eº", "C"), chords(content))
    }

    @Test
    fun `zero semitones keeps the text`() {
        val content = "A#  Db\nletra"

        assertEquals(content, transpose(content, "C", 0).text)
    }

    @Test
    fun `keeps chords in their columns when names grow or shrink`() {
        assertEquals("C#  F#  C#", transpose("C   F   C", "C", 1).text)
        assertEquals("C   F   C", transpose("C#  F#  C#", "C#", -1).text)
    }

    @Test
    fun `keeps at least one space between chords`() {
        assertEquals("C# F#", transpose("C F", "C", 1).text)
    }

    @Test
    fun `spells with flats or sharps according to the target key`() {
        val flat = transpose("C  G/B  F", "C", 3)
        val sharp = transpose("C  G/B  F", "C", 2)

        assertEquals("Eb Bb/D Ab", flat.text)
        assertEquals("Eb", flat.currentKey)
        assertEquals("D  A/C# G", sharp.text)
    }

    @Test
    fun `spells a minor key like its relative major`() {
        val chart = transpose("Am  E7", "Am", -2)

        assertEquals("Gm  D7", chart.text)
        assertEquals("Gm", chart.currentKey)
        assertEquals("Dm", transpose("Am", "Am", 5).currentKey)
    }

    @Test
    fun `leaves lyrics untouched and ranges follow the new text`() {
        val chart = transpose("Tom: C\n\n  C    G\nE o céu", "C", 1)

        assertEquals("Tom: C#\n\n  C#   G#\nE o céu", chart.text)
        assertEquals(listOf("C#", "C#", "G#"), chart.chordRanges.map { chart.text.substring(it) })
    }

    @Test
    fun `transposes charts copied with invisible characters`() {
        val content = "\u200B     D7  G\n\u200BDeus enviou\n\u200B\u00A0\u00A0C\u00A0\u00A0Am"

        val chart = transpose(content, "C", 2)

        assertEquals("     E7  A\nDeus enviou\n  D  Bm", chart.text)
    }
}
