package com.dosei.music.repertoire.data.repository

import com.dosei.music.repertoire.data.remote.SongRemoteDataSource
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SongRepositoryImpl @Inject constructor(
    private val remote: SongRemoteDataSource,
) : SongRepository {

    override fun getSongs(): Flow<List<Song>> =
        combine(remote.songs(), remote.tonalAdjustments()) { songs, adjustments ->
            songs
                .map { it.copy(tonalAdjustment = adjustments[it.id] ?: 0) }
                .sortedByDescending { it.createdAt }
        }

    override fun getSong(id: String): Flow<Song?> =
        getSongs().map { songs -> songs.find { it.id == id } }.distinctUntilChanged()

    override suspend fun saveSong(song: Song) = remote.save(song)

    override suspend fun updateTonalAdjustment(id: String, tonalAdjustment: Int) =
        remote.setTonalAdjustment(id, tonalAdjustment)

    override suspend fun deleteSong(id: String) = remote.delete(id)
}
