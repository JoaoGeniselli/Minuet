package com.dosei.music.repertoire.domain.model

/**
 * A chord chart ready to be displayed.
 *
 * @property chordRanges positions of the chords inside [text], in order.
 */
data class ChordChart(
    val text: String,
    val chordRanges: List<IntRange>,
    val currentKey: String?,
)
