package com.dosei.music.repertoire.domain.model

/**
 * A song in the repertoire, including its plain-text chord chart content and tonal metadata.
 */
data class Song(
    val id: String,
    val createdAt: Long,
    val title: String,
    val artist: String,
    val key: String?,
    val tonalAdjustment: Int,
    val content: String,
)
