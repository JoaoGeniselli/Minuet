package com.dosei.music.repertoire.ui.setlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

sealed interface SetListListUiState {
    data object Loading : SetListListUiState
    data class Success(val setLists: List<SetList>) : SetListListUiState
    data class Error(val message: String) : SetListListUiState
}

sealed interface SetListListUiEvent {
    data object Retry : SetListListUiEvent
}

@HiltViewModel
class SetListListViewModel @Inject constructor(
    private val getSetListsUseCase: GetSetListsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SetListListUiState>(SetListListUiState.Loading)
    val uiState: StateFlow<SetListListUiState> = _uiState.asStateFlow()

    init {
        loadSetLists()
    }

    fun onEvent(event: SetListListUiEvent) {
        when (event) {
            SetListListUiEvent.Retry -> loadSetLists()
        }
    }

    private fun loadSetLists() {
        _uiState.value = SetListListUiState.Loading
        getSetListsUseCase()
            .onEach { setLists -> _uiState.value = SetListListUiState.Success(setLists) }
            .catch { throwable -> _uiState.value = SetListListUiState.Error(throwable.message.orEmpty()) }
            .launchIn(viewModelScope)
    }
}
