package com.dosei.music.repertoire.domain.model

/** Accepted musical key notation, such as `C`, `F#`, `Bb` or `Bm`. */
const val SONG_KEY_PATTERN = "[A-G][#b]?m?"

/**
 * Information identified at the top of a plain-text chord chart. A `null` field was not found.
 */
data class ChordChartHeader(
    val title: String? = null,
    val artist: String? = null,
    val key: String? = null,
)
