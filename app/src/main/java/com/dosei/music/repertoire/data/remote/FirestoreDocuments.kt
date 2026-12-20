package com.dosei.music.repertoire.data.remote

import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song

internal object Collections {
    const val SONGS = "songs"
    const val SET_LISTS = "setlists"
    const val USERS = "users"
    const val SONG_PREFS = "songPrefs"
}

internal object Fields {
    const val OWNER_ID = "ownerId"
    const val MEMBER_IDS = "memberIds"
    const val TONAL_ADJUSTMENT = "tonalAdjustment"
}

/** The tonal adjustment is left out: each user keeps their own. */
internal fun Song.toFields(): Map<String, Any?> = mapOf(
    "title" to title,
    "artist" to artist,
    "key" to key,
    "content" to content,
    "createdAt" to createdAt,
)

internal fun songFromFields(id: String, fields: Map<String, Any?>): Song = Song(
    id = id,
    createdAt = fields.long("createdAt"),
    title = fields.string("title"),
    artist = fields.string("artist"),
    key = fields["key"] as? String,
    tonalAdjustment = 0,
    content = fields.string("content"),
)

internal fun SetList.toFields(): Map<String, Any?> = mapOf(
    "title" to title,
    "tags" to tags,
    "createdAt" to createdAt,
    "orderedSongIds" to orderedSongIds,
    "songLabels" to songLabels,
)

internal fun setListFromFields(id: String, fields: Map<String, Any?>): SetList = SetList(
    id = id,
    title = fields.string("title"),
    tags = fields.strings("tags"),
    createdAt = fields.long("createdAt"),
    orderedSongIds = fields.strings("orderedSongIds"),
    songLabels = (fields["songLabels"] as? Map<*, *>).orEmpty()
        .entries
        .mapNotNull { (songId, label) -> if (songId is String && label is String) songId to label else null }
        .toMap(),
)

private fun Map<String, Any?>.string(name: String): String = this[name] as? String ?: ""

private fun Map<String, Any?>.long(name: String): Long = (this[name] as? Number)?.toLong() ?: 0L

private fun Map<String, Any?>.strings(name: String): List<String> =
    (this[name] as? List<*>)?.filterIsInstance<String>().orEmpty()
