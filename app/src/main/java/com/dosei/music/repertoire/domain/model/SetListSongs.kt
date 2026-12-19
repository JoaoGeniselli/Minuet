package com.dosei.music.repertoire.domain.model

/** A set-list with its songs resolved, in performance order. */
data class SetListSongs(
    val setList: SetList,
    val songs: List<Song>,
)
