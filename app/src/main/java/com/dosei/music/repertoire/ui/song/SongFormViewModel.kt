package com.dosei.music.repertoire.ui.song

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.song.DeleteSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.SaveSongUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SongFormState(
    val title: String = "",
    val artist: String = "",
    val tagsText: String = "",
    val key: String = "",
    val tonalAdjustment: Int = 0,
    val bpmText: String = "",
    val notes: String = "",
    val content: String = "",
    val titleError: Boolean = false,
    val isSaving: Boolean = false,
    val isEditing: Boolean = false,
)

sealed interface SongFormUiState {
    data object Loading : SongFormUiState
    data class Editing(val form: SongFormState) : SongFormUiState
    data object NotFound : SongFormUiState
}

sealed interface SongFormUiEvent {
    data class TitleChanged(val value: String) : SongFormUiEvent
    data class ArtistChanged(val value: String) : SongFormUiEvent
    data class TagsChanged(val value: String) : SongFormUiEvent
    data class KeyChanged(val value: String) : SongFormUiEvent
    data class TonalAdjustmentChanged(val value: Int) : SongFormUiEvent
    data class BpmChanged(val value: String) : SongFormUiEvent
    data class NotesChanged(val value: String) : SongFormUiEvent
    data class ContentChanged(val value: String) : SongFormUiEvent
    data object Save : SongFormUiEvent
    data object Delete : SongFormUiEvent
}

sealed interface SongFormUiEffect {
    data object NavigateBack : SongFormUiEffect
}

@HiltViewModel
class SongFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getSongUseCase: GetSongUseCase,
    private val saveSongUseCase: SaveSongUseCase,
    private val deleteSongUseCase: DeleteSongUseCase,
) : ViewModel() {

    private val songId: String? = savedStateHandle["id"]
    private var loadedSong: Song? = null

    private val _uiState = MutableStateFlow<SongFormUiState>(SongFormUiState.Loading)
    val uiState: StateFlow<SongFormUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SongFormUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        val id = songId
        if (id == null) {
            _uiState.value = SongFormUiState.Editing(SongFormState())
        } else {
            loadSong(id)
        }
    }

    fun onEvent(event: SongFormUiEvent) {
        val form = (_uiState.value as? SongFormUiState.Editing)?.form ?: return
        when (event) {
            is SongFormUiEvent.TitleChanged -> updateForm(form.copy(title = event.value, titleError = false))
            is SongFormUiEvent.ArtistChanged -> updateForm(form.copy(artist = event.value))
            is SongFormUiEvent.TagsChanged -> updateForm(form.copy(tagsText = event.value))
            is SongFormUiEvent.KeyChanged -> updateForm(form.copy(key = event.value))
            is SongFormUiEvent.TonalAdjustmentChanged -> updateForm(form.copy(tonalAdjustment = event.value))
            is SongFormUiEvent.BpmChanged -> updateForm(form.copy(bpmText = event.value))
            is SongFormUiEvent.NotesChanged -> updateForm(form.copy(notes = event.value))
            is SongFormUiEvent.ContentChanged -> updateForm(form.copy(content = event.value))
            SongFormUiEvent.Save -> save(form)
            SongFormUiEvent.Delete -> delete()
        }
    }

    private fun loadSong(id: String) {
        viewModelScope.launch {
            val song = getSongUseCase(id).firstOrNull()
            if (song == null) {
                _uiState.value = SongFormUiState.NotFound
            } else {
                loadedSong = song
                updateForm(
                    SongFormState(
                        title = song.title,
                        artist = song.artist,
                        tagsText = song.tags.joinToString(", "),
                        key = song.key.orEmpty(),
                        tonalAdjustment = song.tonalAdjustment,
                        bpmText = song.bpm?.toString().orEmpty(),
                        notes = song.notes.orEmpty(),
                        content = song.content,
                        isEditing = true,
                    ),
                )
            }
        }
    }

    private fun updateForm(form: SongFormState) {
        _uiState.value = SongFormUiState.Editing(form)
    }

    private fun save(form: SongFormState) {
        if (form.title.isBlank()) {
            updateForm(form.copy(titleError = true))
            return
        }
        updateForm(form.copy(isSaving = true))
        viewModelScope.launch {
            val song = Song(
                id = songId ?: UUID.randomUUID().toString(),
                createdAt = loadedSong?.createdAt ?: System.currentTimeMillis(),
                title = form.title.trim(),
                artist = form.artist.trim(),
                tags = form.tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                key = form.key.trim().ifBlank { null },
                tonalAdjustment = form.tonalAdjustment,
                bpm = form.bpmText.toIntOrNull(),
                notes = form.notes.trim().ifBlank { null },
                content = form.content,
            )
            saveSongUseCase(song)
            _effects.send(SongFormUiEffect.NavigateBack)
        }
    }

    private fun delete() {
        val id = songId ?: return
        viewModelScope.launch {
            deleteSongUseCase(id)
            _effects.send(SongFormUiEffect.NavigateBack)
        }
    }
}
