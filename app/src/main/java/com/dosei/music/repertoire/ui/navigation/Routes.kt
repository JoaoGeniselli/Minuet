package com.dosei.music.repertoire.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Routes {
    @Serializable
    data object Songs : Routes

    @Serializable
    data object SetLists : Routes

    @Serializable
    data class ViewSong(val id: String) : Routes

    @Serializable
    data class EditSong(val id: String) : Routes

    @Serializable
    data object AddSong : Routes

    @Serializable
    data class EditSetList(val id: String) : Routes

    @Serializable
    data object AddSetList : Routes

    @Serializable
    data class ConcertCover(val setListId: String) : Routes

    @Serializable
    data class ConcertSong(val setListId: String, val id: String) : Routes

    @Serializable
    data object ConcertFinished : Routes
}
