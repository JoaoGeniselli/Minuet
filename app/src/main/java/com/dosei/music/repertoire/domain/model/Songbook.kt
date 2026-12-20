package com.dosei.music.repertoire.domain.model

/** A set-list ready to be written as a document: a cover followed by one chart per song. */
data class Songbook(
    val title: String,
    val songs: List<SongbookSong>,
)

/**
 * @property label marker of the song within the set-list, such as "Entrada".
 * @property chart already transposed, without the title and key lines of its header.
 */
data class SongbookSong(
    val title: String,
    val artist: String,
    val label: String?,
    val chart: ChordChart,
)
