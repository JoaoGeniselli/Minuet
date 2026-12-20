package com.dosei.music.repertoire.domain.repository

import com.dosei.music.repertoire.domain.model.Songbook

interface SongbookRepository {
    /** Writes [songbook] as a PDF into the document identified by the [destination] URI. */
    suspend fun savePdf(songbook: Songbook, destination: String)
}
