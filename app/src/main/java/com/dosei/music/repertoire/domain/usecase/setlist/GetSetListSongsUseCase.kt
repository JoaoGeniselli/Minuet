package com.dosei.music.repertoire.domain.usecase.setlist

import com.dosei.music.repertoire.domain.model.SetListSongs
import com.dosei.music.repertoire.domain.repository.SetListRepository
import com.dosei.music.repertoire.domain.repository.SongRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class GetSetListSongsUseCase @Inject constructor(
    private val setListRepository: SetListRepository,
    private val songRepository: SongRepository,
) {
    /** Emits `null` when the set-list does not exist. Songs deleted from the repertoire are left out. */
    operator fun invoke(id: String): Flow<SetListSongs?> =
        combine(setListRepository.getSetList(id), songRepository.getSongs()) { setList, songs ->
            setList?.let {
                val songsById = songs.associateBy { song -> song.id }
                SetListSongs(it, it.orderedSongIds.mapNotNull(songsById::get))
            }
        }
}
