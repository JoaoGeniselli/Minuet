package com.dosei.music.repertoire.ui.song

import com.dosei.music.repertoire.domain.model.ChordChart

/** Two columns are used only when one does not fit the height and two fit the width. */
fun shouldUseTwoColumns(textWidth: Int, textHeight: Int, width: Int, height: Int, gap: Int): Boolean =
    textHeight > height && textWidth * 2 + gap <= width

/**
 * The position in [ChordChart.text] where the second column starts, or `null` if it cannot be split.
 *
 * Prefers a blank line near the middle and never separates a chord line from the lyric below it.
 */
fun secondColumnStart(chart: ChordChart): Int? {
    val lines = chart.text.split('\n')
    val starts = lines.runningFold(0) { start, line -> start + line.length + 1 }
    val chordLines = chart.chordRanges.map { range ->
        starts.binarySearch(range.first).let { if (it >= 0) it else -it - 2 }
    }.toSet()

    val candidates = (1 until lines.size).filter { it - 1 !in chordLines }
    val middleHalf = lines.size / 4..lines.size * 3 / 4
    val stanzaStarts = candidates.filter { it in middleHalf && lines[it - 1].isBlank() }
    val best = stanzaStarts.ifEmpty { candidates }.minByOrNull { kotlin.math.abs(it * 2 - lines.size) }
    return best?.let { starts[it] }
}
