package com.dosei.music.repertoire.domain.usecase.song

import com.dosei.music.repertoire.domain.model.ChordChart
import javax.inject.Inject

/**
 * Finds the chords of a plain-text chart and transposes them, keeping each chord in its column.
 *
 * Only chord lines are touched, that is, lines made of chords, section labels and repeat marks,
 * so that lyric words such as "E" are left alone.
 */
class TransposeChordChartUseCase @Inject constructor() {

    operator fun invoke(content: String, originalKey: String?, semitones: Int): ChordChart {
        val key = originalKey?.let { KEY.matchEntire(it.trim()) }
        val root = key?.let { pitchOf(it.groupValues[1]) }
        val isMinor = key?.groupValues?.get(2) == "m"
        val useFlats = usesFlats(root, isMinor, semitones)

        val text = StringBuilder()
        val ranges = mutableListOf<IntRange>()
        content.cleanChartText().lines().forEachIndexed { index, line ->
            if (index > 0) text.append('\n')
            appendLine(text, ranges, line, semitones, useFlats)
        }

        val currentKey = if (root == null || semitones == 0) {
            originalKey
        } else {
            noteName(root + semitones, useFlats) + if (isMinor) "m" else ""
        }
        return ChordChart(text.toString(), ranges, currentKey)
    }

    private fun appendLine(
        out: StringBuilder,
        ranges: MutableList<IntRange>,
        line: String,
        semitones: Int,
        useFlats: Boolean,
    ) {
        // Labels are blanked, not removed, so that token positions still match the original line.
        val masked = LABEL.replace(line) { " ".repeat(it.value.length) }
        val tokens = TOKEN.findAll(masked).toList()
        val chords = tokens.map { chordIn(it.value) }
        val isChordLine = chords.any { it != null } &&
            tokens.indices.all { chords[it] != null || MARK.matches(tokens[it].value) }
        if (!isChordLine) {
            out.append(line)
            return
        }

        var copiedUntil = 0
        var drift = 0
        tokens.forEachIndexed { index, token ->
            var gap = line.substring(copiedUntil, token.range.first)
            if (drift > 0) {
                // Absorb the extra characters with the following spaces, leaving at least one.
                val spaces = gap.length - gap.trimEnd(' ').length
                val removed = minOf(drift, maxOf(spaces - 1, 0))
                gap = gap.dropLast(removed)
                drift -= removed
            } else if (drift < 0 && gap.isNotEmpty()) {
                gap += " ".repeat(-drift)
                drift = 0
            }
            out.append(gap)

            val chord = chords[index]
            if (chord == null) {
                out.append(token.value)
            } else {
                val name = if (semitones == 0) chord.value else transpose(chord.value, semitones, useFlats)
                out.append(token.value, 0, chord.range.first)
                ranges += out.length until out.length + name.length
                out.append(name)
                out.append(token.value.substring(chord.range.last + 1))
                drift += name.length - chord.value.length
            }
            copiedUntil = token.range.last + 1
        }
        out.append(line.substring(copiedUntil))
    }

    /** The chord inside [token], without surrounding bars, commas or unbalanced parentheses. */
    private fun chordIn(token: String): MatchGroup? {
        val start = token.indexOfFirst { it !in "(|:" }
        if (start < 0) return null
        var core = token.substring(start).trimEnd('|', ',', ':', '.')
        while (core.endsWith(')') && core.count { it == ')' } > core.count { it == '(' }) {
            core = core.dropLast(1)
        }
        return if (CHORD.matches(core)) MatchGroup(core, start until start + core.length) else null
    }

    private fun transpose(chord: String, semitones: Int, useFlats: Boolean): String =
        ROOT_OR_BASS.replace(chord) { match ->
            val (prefix, note) = match.destructured
            prefix + noteName(pitchOf(note) + semitones, useFlats)
        }

    private fun usesFlats(root: Int?, isMinor: Boolean, semitones: Int): Boolean {
        if (root == null) return false
        // A minor key is spelled like its relative major.
        val major = root + semitones + if (isMinor) MINOR_TO_RELATIVE_MAJOR else 0
        return major.mod(SHARP_NAMES.size) in FLAT_MAJOR_KEYS
    }

    private fun pitchOf(note: String): Int {
        val natural = SHARP_NAMES.indexOf(note.take(1))
        return natural + when (note.drop(1)) {
            "#" -> 1
            "b" -> -1
            else -> 0
        }
    }

    private fun noteName(pitch: Int, useFlats: Boolean): String =
        (if (useFlats) FLAT_NAMES else SHARP_NAMES)[pitch.mod(SHARP_NAMES.size)]

    private data class MatchGroup(val value: String, val range: IntRange)

    private companion object {
        const val MINOR_TO_RELATIVE_MAJOR = 3
        const val NOTE = "[A-G][#b]?"
        const val SUFFIX = """(?:maj|min|sus|add|dim|aug|M|m|º|°|ø|\+|-|#|b|\d)*"""
        const val EXTENSION = """(?:\((?:maj|add|M|[#b+\-º°/, ]|\d)+\))?"""
        const val BASS = """(?:/(?:$NOTE|[#b]?\d+[+\-M]?))*"""

        val SHARP_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        val FLAT_NAMES = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

        // Eb, F, Ab and Bb, as in ktransposer's MusicalScale.
        val FLAT_MAJOR_KEYS = setOf(3, 5, 8, 10)

        val KEY = Regex("($NOTE)(m?)")
        val CHORD = Regex("$NOTE$SUFFIX$EXTENSION$SUFFIX$BASS$EXTENSION")
        val ROOT_OR_BASS = Regex("(^|/)($NOTE)")
        val LABEL = Regex("""\[[^\]]*]|^\s*\p{L}[\p{L} ]{0,20}\d?:""")
        val TOKEN = Regex("""\S+""")
        val MARK = Regex("""[|:\-/%().,]+|\(?(?:[xX]\d+|\d+[xX])\)?""")
    }
}
