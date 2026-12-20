package com.dosei.music.repertoire.ui.concert

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListSongsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface ConcertUiState {
    data object Loading : ConcertUiState
    data object NotFound : ConcertUiState
    data class Success(
        val title: String,
        val songs: List<Song>,
        val songLabels: Map<String, String> = emptyMap(),
    ) : ConcertUiState {

        /**
         * The song that follows [currentSongId], or the first one when it is `null` (the cover).
         * Returns `null` when the presentation is over.
         */
        fun nextSongId(currentSongId: String?): String? {
            if (currentSongId == null) return songs.firstOrNull()?.id
            val index = songs.indexOfFirst { it.id == currentSongId }
            return if (index < 0) null else songs.getOrNull(index + 1)?.id
        }
    }
}

@HiltViewModel
class ConcertViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getSetListSongsUseCase: GetSetListSongsUseCase,
) : ViewModel() {

    val uiState: StateFlow<ConcertUiState> =
        getSetListSongsUseCase(checkNotNull(savedStateHandle["setListId"]))
            .map { result ->
                if (result == null) {
                    ConcertUiState.NotFound
                } else {
                    ConcertUiState.Success(result.setList.title, result.songs, result.setList.songLabels)
                }
            }
            .catch { emit(ConcertUiState.NotFound) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, ConcertUiState.Loading)
}
