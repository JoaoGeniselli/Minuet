package com.dosei.music.repertoire.domain.model

/**
 * An ordered collection of songs to be performed, referenced by their ids.
 */
data class SetList(
    val id: String,
    val title: String,
    val tags: List<String>,
    val createdAt: Long,
    val orderedSongIds: List<String>,
    /** Optional marker of each song within this set-list (e.g. "Entrada"), keyed by song id. */
    val songLabels: Map<String, String> = emptyMap(),
)
