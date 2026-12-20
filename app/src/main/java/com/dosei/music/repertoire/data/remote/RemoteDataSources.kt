package com.dosei.music.repertoire.data.remote

import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song
import kotlinx.coroutines.flow.Flow

/*
 * Data of the signed-in user. Writes are applied to the local cache at once and reach the server
 * when there is a connection, so none of them waits for it.
 */

interface SongRemoteDataSource {
    /** Every song the user has access to, without tonal adjustments. */
    fun songs(): Flow<List<Song>>

    /** The user's own tonal adjustment of each song, keyed by song id. */
    fun tonalAdjustments(): Flow<Map<String, Int>>

    fun save(song: Song)
    fun setTonalAdjustment(songId: String, tonalAdjustment: Int)
    fun delete(songId: String)
}

interface SetListRemoteDataSource {
    fun setLists(): Flow<List<SetList>>
    fun save(setList: SetList)
    fun delete(setListId: String)
}
