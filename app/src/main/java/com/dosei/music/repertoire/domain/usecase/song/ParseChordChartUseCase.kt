package com.dosei.music.repertoire.domain.usecase.song

import com.dosei.music.repertoire.domain.model.ChordChartHeader
import com.dosei.music.repertoire.domain.model.SONG_KEY_PATTERN
import javax.inject.Inject

/**
 * Reads the header of a chord chart in the Cifra Club layout: title, artist and a `Tom: C` line.
 */
class ParseChordChartUseCase @Inject constructor() {

    operator fun invoke(content: String): ChordChartHeader {
        val lines = content.cleanChartText().lines()
        val keyLineIndex = lines.indexOfFirst { KEY_LINE.containsMatchIn(it) }
        if (keyLineIndex < 0) return ChordChartHeader()

        val headerLines = lines.take(keyLineIndex).map { it.trim() }.filter { it.isNotEmpty() }
        // More lines than title and artist means an unknown layout, so nothing is guessed.
        val isKnownHeader = headerLines.size <= MAX_HEADER_LINES
        return ChordChartHeader(
            title = headerLines.getOrNull(0).takeIf { isKnownHeader },
            artist = headerLines.getOrNull(1).takeIf { isKnownHeader },
            key = KEY_LINE.find(lines[keyLineIndex])?.groupValues?.get(1),
        )
    }

    private companion object {
        const val MAX_HEADER_LINES = 2
        val KEY_LINE = Regex("""^\s*(?i:tom)\s*:\s*($SONG_KEY_PATTERN)(?=$|[\s(])""")
    }
}
