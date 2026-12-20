package com.dosei.music.repertoire.ui.song

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.SONG_KEY_PATTERN
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.song.DeleteSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.ParseChordChartUseCase
import com.dosei.music.repertoire.domain.usecase.song.SaveSongUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SongFormState(
    val title: String = "",
    val artist: String = "",
    val key: String = "",
    val tonalAdjustment: Int = 0,
    val content: String = "",
    val titleError: Boolean = false,
    val keyError: Boolean = false,
    val isSaving: Boolean = false,
    val isEditing: Boolean = false,
)

private const val MIN_TITLE_LENGTH = 3

// A change that adds this many line breaks at once is treated as a paste, not as typing.
private const val PASTE_MIN_NEW_LINES = 2

sealed interface SongFormUiState {
    data object Loading : SongFormUiState
    data class Editing(val form: SongFormState) : SongFormUiState
    data object NotFound : SongFormUiState
}

sealed interface SongFormUiEvent {
    data class TitleChanged(val value: String) : SongFormUiEvent
    data class ArtistChanged(val value: String) : SongFormUiEvent
    data class KeyChanged(val value: String) : SongFormUiEvent
    data class TonalAdjustmentChanged(val value: Int) : SongFormUiEvent
    data class ContentChanged(val value: String) : SongFormUiEvent
    data class ContentPasted(val value: String) : SongFormUiEvent
    data object Save : SongFormUiEvent
    data object Delete : SongFormUiEvent
}

sealed interface SongFormUiEffect {
    data object NavigateBack : SongFormUiEffect
    data object Deleted : SongFormUiEffect
}

@HiltViewModel
class SongFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getSongUseCase: GetSongUseCase,
    private val saveSongUseCase: SaveSongUseCase,
    private val deleteSongUseCase: DeleteSongUseCase,
    private val parseChordChartUseCase: ParseChordChartUseCase,
) : ViewModel() {

    private val songId: String? = savedStateHandle["id"]
    private var loadedSong: Song? = null
    private var detectedKey: String? = null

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
            is SongFormUiEvent.KeyChanged -> changeKey(form, event.value)
            is SongFormUiEvent.TonalAdjustmentChanged -> updateForm(form.copy(tonalAdjustment = event.value))
            is SongFormUiEvent.ContentChanged -> changeContent(
                form = form,
                content = event.value,
                isPaste = event.value.count { it == '\n' } - form.content.count { it == '\n' } >= PASTE_MIN_NEW_LINES,
            )
            is SongFormUiEvent.ContentPasted -> changeContent(form, event.value, isPaste = true)
            SongFormUiEvent.Save -> save(form)
            SongFormUiEvent.Delete -> delete()
        }
    }

    private fun changeKey(form: SongFormState, key: String) {
        detectedKey = null
        updateForm(form.copy(key = key, keyError = false))
    }

    private fun changeContent(form: SongFormState, content: String, isPaste: Boolean) {
        val header = parseChordChartUseCase(content)
        var updated = form.copy(content = content)

        // A key typed by the user is never overwritten, only an empty or previously detected one.
        if (header.key != null && (form.key.isBlank() || form.key == detectedKey)) {
            detectedKey = header.key
            updated = updated.copy(key = header.key, keyError = false)
        }
        // Title and artist only on paste, so a half-typed header is not copied.
        if (isPaste && form.title.isBlank() && header.title != null) {
            updated = updated.copy(title = header.title, titleError = false)
        }
        if (isPaste && form.artist.isBlank() && header.artist != null) {
            updated = updated.copy(artist = header.artist)
        }
        updateForm(updated)
    }

    private fun loadSong(id: String) {
        viewModelScope.launch {
            val song = getSongUseCase(id).catch { emit(null) }.firstOrNull()
            if (song == null) {
                _uiState.value = SongFormUiState.NotFound
            } else {
                loadedSong = song
                updateForm(
                    SongFormState(
                        title = song.title,
                        artist = song.artist,
                        key = song.key.orEmpty(),
                        tonalAdjustment = song.tonalAdjustment,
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
        val titleError = form.title.trim().length < MIN_TITLE_LENGTH
        val keyError = !Regex(SONG_KEY_PATTERN).matches(form.key.trim())
        if (titleError || keyError) {
            updateForm(form.copy(titleError = titleError, keyError = keyError))
            return
        }
        updateForm(form.copy(isSaving = true))
        viewModelScope.launch {
            val song = Song(
                id = songId ?: UUID.randomUUID().toString(),
                createdAt = loadedSong?.createdAt ?: System.currentTimeMillis(),
                title = form.title.trim(),
                artist = form.artist.trim(),
                key = form.key.trim(),
                tonalAdjustment = form.tonalAdjustment,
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
            _effects.send(SongFormUiEffect.Deleted)
        }
    }
}
