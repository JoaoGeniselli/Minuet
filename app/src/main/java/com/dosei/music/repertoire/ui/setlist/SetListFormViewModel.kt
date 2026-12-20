package com.dosei.music.repertoire.ui.setlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.setlist.DeleteSetListUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListsUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.SaveSetListUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class SetListFormState(
    val title: String = "",
    val tagsText: String = "",
    val orderedSongIds: List<String> = emptyList(),
    val availableSongs: List<Song> = emptyList(),
    val songLabels: Map<String, String> = emptyMap(),
    val labelSuggestions: List<String> = emptyList(),
    val labelEditorSongId: String? = null,
    val isSongPickerVisible: Boolean = false,
    val pickerSelectedIds: Set<String> = emptySet(),
    val titleError: Boolean = false,
    val isSaving: Boolean = false,
    val isEditing: Boolean = false,
)

sealed interface SetListFormUiState {
    data object Loading : SetListFormUiState
    data class Editing(val form: SetListFormState) : SetListFormUiState
    data object NotFound : SetListFormUiState
}

sealed interface SetListFormUiEvent {
    data class TitleChanged(val value: String) : SetListFormUiEvent
    data class TagsChanged(val value: String) : SetListFormUiEvent
    data object ShowSongPicker : SetListFormUiEvent
    data object DismissSongPicker : SetListFormUiEvent
    data class TogglePickerSong(val songId: String) : SetListFormUiEvent
    data object ConfirmSongPicker : SetListFormUiEvent
    data class RemoveSong(val songId: String) : SetListFormUiEvent
    data class MoveSong(val fromSongId: String, val toSongId: String) : SetListFormUiEvent
    data class ShowLabelEditor(val songId: String) : SetListFormUiEvent
    data object DismissLabelEditor : SetListFormUiEvent
    data class SetLabel(val songId: String, val label: String) : SetListFormUiEvent
    data object Save : SetListFormUiEvent
    data object Delete : SetListFormUiEvent
}

sealed interface SetListFormUiEffect {
    data object NavigateBack : SetListFormUiEffect
}

@HiltViewModel
class SetListFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getSetListUseCase: GetSetListUseCase,
    private val saveSetListUseCase: SaveSetListUseCase,
    private val deleteSetListUseCase: DeleteSetListUseCase,
    private val getSongsUseCase: GetSongsUseCase,
    getSetListsUseCase: GetSetListsUseCase,
) : ViewModel() {

    private val setListId: String? = savedStateHandle["id"]
    private var loadedSetList: SetList? = null
    private var availableSongs: List<Song> = emptyList()
    private var labelSuggestions: List<String> = emptyList()

    private val _uiState = MutableStateFlow<SetListFormUiState>(SetListFormUiState.Loading)
    val uiState: StateFlow<SetListFormUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SetListFormUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        getSongsUseCase()
            .onEach { songs ->
                availableSongs = songs
                val current = _uiState.value
                if (current is SetListFormUiState.Editing) {
                    updateForm(current.form.copy(availableSongs = songs))
                }
            }
            .catch { }
            .launchIn(viewModelScope)

        getSetListsUseCase()
            .onEach { setLists ->
                labelSuggestions = suggestionsFrom(setLists)
                val current = _uiState.value
                if (current is SetListFormUiState.Editing) {
                    updateForm(current.form.copy(labelSuggestions = labelSuggestions))
                }
            }
            .catch { }
            .launchIn(viewModelScope)

        val id = setListId
        if (id == null) {
            _uiState.value = SetListFormUiState.Editing(
                SetListFormState(availableSongs = availableSongs, labelSuggestions = labelSuggestions),
            )
        } else {
            loadSetList(id)
        }
    }

    fun onEvent(event: SetListFormUiEvent) {
        val form = (_uiState.value as? SetListFormUiState.Editing)?.form ?: return
        when (event) {
            is SetListFormUiEvent.TitleChanged -> updateForm(form.copy(title = event.value, titleError = false))
            is SetListFormUiEvent.TagsChanged -> updateForm(form.copy(tagsText = event.value))
            SetListFormUiEvent.ShowSongPicker ->
                updateForm(form.copy(isSongPickerVisible = true, pickerSelectedIds = emptySet()))
            SetListFormUiEvent.DismissSongPicker ->
                updateForm(form.copy(isSongPickerVisible = false, pickerSelectedIds = emptySet()))
            is SetListFormUiEvent.TogglePickerSong -> updateForm(form.copy(pickerSelectedIds = togglePicked(form, event.songId)))
            SetListFormUiEvent.ConfirmSongPicker -> confirmSongPicker(form)
            is SetListFormUiEvent.RemoveSong -> updateForm(
                form.copy(
                    orderedSongIds = form.orderedSongIds - event.songId,
                    songLabels = form.songLabels - event.songId,
                ),
            )
            is SetListFormUiEvent.MoveSong ->
                updateForm(form.copy(orderedSongIds = moveSong(form.orderedSongIds, event.fromSongId, event.toSongId)))
            is SetListFormUiEvent.ShowLabelEditor -> updateForm(form.copy(labelEditorSongId = event.songId))
            SetListFormUiEvent.DismissLabelEditor -> updateForm(form.copy(labelEditorSongId = null))
            is SetListFormUiEvent.SetLabel -> setLabel(form, event.songId, event.label)
            SetListFormUiEvent.Save -> save(form)
            SetListFormUiEvent.Delete -> delete()
        }
    }

    private fun setLabel(form: SetListFormState, songId: String, label: String) {
        val trimmed = label.trim()
        val labels = if (trimmed.isEmpty()) form.songLabels - songId else form.songLabels + (songId to trimmed)
        updateForm(form.copy(songLabels = labels, labelEditorSongId = null))
    }

    private fun suggestionsFrom(setLists: List<SetList>): List<String> =
        setLists.flatMap { it.songLabels.values }
            .distinctBy { it.lowercase() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)

    private fun togglePicked(form: SetListFormState, songId: String): Set<String> =
        if (songId in form.pickerSelectedIds) form.pickerSelectedIds - songId else form.pickerSelectedIds + songId

    private fun moveSong(ids: List<String>, fromSongId: String, toSongId: String): List<String> {
        val fromIndex = ids.indexOf(fromSongId)
        val toIndex = ids.indexOf(toSongId)
        if (fromIndex == -1 || toIndex == -1) return ids
        return ids.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }

    private fun confirmSongPicker(form: SetListFormState) {
        val newIds = form.availableSongs
            .map { it.id }
            .filter { it in form.pickerSelectedIds && it !in form.orderedSongIds }
        updateForm(
            form.copy(
                orderedSongIds = form.orderedSongIds + newIds,
                isSongPickerVisible = false,
                pickerSelectedIds = emptySet(),
            ),
        )
    }

    private fun loadSetList(id: String) {
        viewModelScope.launch {
            val setList = getSetListUseCase(id).catch { emit(null) }.firstOrNull()
            if (setList == null) {
                _uiState.value = SetListFormUiState.NotFound
            } else {
                loadedSetList = setList
                updateForm(
                    SetListFormState(
                        title = setList.title,
                        tagsText = setList.tags.joinToString(", "),
                        orderedSongIds = setList.orderedSongIds,
                        availableSongs = availableSongs,
                        songLabels = setList.songLabels,
                        labelSuggestions = labelSuggestions,
                        isEditing = true,
                    ),
                )
            }
        }
    }

    private fun updateForm(form: SetListFormState) {
        _uiState.value = SetListFormUiState.Editing(form)
    }

    private fun save(form: SetListFormState) {
        if (form.title.isBlank()) {
            updateForm(form.copy(titleError = true))
            return
        }
        updateForm(form.copy(isSaving = true))
        viewModelScope.launch {
            val setList = SetList(
                id = setListId ?: UUID.randomUUID().toString(),
                title = form.title.trim(),
                tags = form.tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                createdAt = loadedSetList?.createdAt ?: System.currentTimeMillis(),
                orderedSongIds = form.orderedSongIds,
                songLabels = form.songLabels.filterKeys { it in form.orderedSongIds },
            )
            saveSetListUseCase(setList)
            _effects.send(SetListFormUiEffect.NavigateBack)
        }
    }

    private fun delete() {
        val id = setListId ?: return
        viewModelScope.launch {
            deleteSetListUseCase(id)
            _effects.send(SetListFormUiEffect.NavigateBack)
        }
    }
}
