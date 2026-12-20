package com.dosei.music.repertoire.ui.setlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.usecase.setlist.ExportSetListPdfUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SetListListUiState {
    data object Loading : SetListListUiState
    data class Success(
        val setLists: List<SetList>,
        val exportingSetListId: String? = null,
    ) : SetListListUiState
    data class Error(val message: String) : SetListListUiState
}

sealed interface SetListListUiEvent {
    data object Retry : SetListListUiEvent
    data class ExportPdf(val setListId: String, val destination: String) : SetListListUiEvent
}

sealed interface SetListListUiEffect {
    data object PdfSaved : SetListListUiEffect
    data object PdfFailed : SetListListUiEffect
}

@HiltViewModel
class SetListListViewModel @Inject constructor(
    private val getSetListsUseCase: GetSetListsUseCase,
    private val exportSetListPdfUseCase: ExportSetListPdfUseCase,
) : ViewModel() {

    private var exportingSetListId: String? = null

    private val _effects = Channel<SetListListUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val _uiState = MutableStateFlow<SetListListUiState>(SetListListUiState.Loading)
    val uiState: StateFlow<SetListListUiState> = _uiState.asStateFlow()

    init {
        loadSetLists()
    }

    fun onEvent(event: SetListListUiEvent) {
        when (event) {
            SetListListUiEvent.Retry -> loadSetLists()
            is SetListListUiEvent.ExportPdf -> exportPdf(event.setListId, event.destination)
        }
    }

    private fun exportPdf(setListId: String, destination: String) {
        if (exportingSetListId != null) return
        showExporting(setListId)
        viewModelScope.launch {
            val effect = try {
                exportSetListPdfUseCase(setListId, destination)
                SetListListUiEffect.PdfSaved
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                SetListListUiEffect.PdfFailed
            }
            showExporting(null)
            _effects.send(effect)
        }
    }

    private fun showExporting(setListId: String?) {
        exportingSetListId = setListId
        _uiState.update { state ->
            if (state is SetListListUiState.Success) state.copy(exportingSetListId = setListId) else state
        }
    }

    private fun loadSetLists() {
        _uiState.value = SetListListUiState.Loading
        getSetListsUseCase()
            .onEach { setLists -> _uiState.value = SetListListUiState.Success(setLists, exportingSetListId) }
            .catch { throwable -> _uiState.value = SetListListUiState.Error(throwable.message.orEmpty()) }
            .launchIn(viewModelScope)
    }
}
