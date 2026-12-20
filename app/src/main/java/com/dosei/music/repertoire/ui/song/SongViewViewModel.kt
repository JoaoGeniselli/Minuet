package com.dosei.music.repertoire.ui.song

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.di.ApplicationScope
import com.dosei.music.repertoire.domain.model.CHART_ZOOM_STEP
import com.dosei.music.repertoire.domain.model.ChordChart
import com.dosei.music.repertoire.domain.model.MAX_CHART_ZOOM
import com.dosei.music.repertoire.domain.model.MAX_TONAL_ADJUSTMENT
import com.dosei.music.repertoire.domain.model.MIN_CHART_ZOOM
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.settings.GetChartZoomUseCase
import com.dosei.music.repertoire.domain.usecase.settings.SetChartZoomUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import com.dosei.music.repertoire.domain.usecase.song.UpdateTonalAdjustmentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val SAVE_DELAY_MILLIS = 1_000L

sealed interface SongViewUiState {
    data object Loading : SongViewUiState
    data object NotFound : SongViewUiState
    data class Success(
        val title: String,
        val chart: ChordChart,
        val tonalAdjustment: Int,
        val zoomPercent: Int,
    ) : SongViewUiState
}

sealed interface SongViewUiEvent {
    data object TransposeUp : SongViewUiEvent
    data object TransposeDown : SongViewUiEvent
    data object ZoomIn : SongViewUiEvent
    data object ZoomOut : SongViewUiEvent

    /** Saves a pending key change right away, before leaving the screen. */
    data object Flush : SongViewUiEvent
}

@HiltViewModel
class SongViewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getSongUseCase: GetSongUseCase,
    getChartZoomUseCase: GetChartZoomUseCase,
    private val setChartZoomUseCase: SetChartZoomUseCase,
    private val transposeChordChartUseCase: TransposeChordChartUseCase,
    private val updateTonalAdjustmentUseCase: UpdateTonalAdjustmentUseCase,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val songId: String = checkNotNull(savedStateHandle["id"])

    private var song: Song? = null
    private var isSongLoaded = false
    private var zoomPercent: Int? = null

    // Shown instead of the stored value while the user's change is not saved yet.
    private var localAdjustment: Int? = null
    private var unsavedAdjustment: Int? = null
    private var saveJob: Job? = null

    private val _uiState = MutableStateFlow<SongViewUiState>(SongViewUiState.Loading)
    val uiState: StateFlow<SongViewUiState> = _uiState.asStateFlow()

    init {
        getSongUseCase(songId)
            .catch { emit(null) }
            .onEach {
                song = it
                isSongLoaded = true
                if (unsavedAdjustment == null) localAdjustment = null
                render()
            }
            .launchIn(viewModelScope)
        getChartZoomUseCase()
            .onEach {
                zoomPercent = it
                render()
            }
            .launchIn(viewModelScope)
    }

    fun onEvent(event: SongViewUiEvent) {
        when (event) {
            SongViewUiEvent.TransposeUp -> transpose(1)
            SongViewUiEvent.TransposeDown -> transpose(-1)
            SongViewUiEvent.ZoomIn -> zoom(CHART_ZOOM_STEP)
            SongViewUiEvent.ZoomOut -> zoom(-CHART_ZOOM_STEP)
            SongViewUiEvent.Flush -> flush()
        }
    }

    override fun onCleared() {
        flush()
    }

    private fun transpose(step: Int) {
        val current = localAdjustment ?: song?.tonalAdjustment ?: return
        val next = (current + step).coerceIn(-MAX_TONAL_ADJUSTMENT, MAX_TONAL_ADJUSTMENT)
        if (next == current) return
        localAdjustment = next
        unsavedAdjustment = next
        render()

        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DELAY_MILLIS)
            updateTonalAdjustmentUseCase(songId, next)
            unsavedAdjustment = null
        }
    }

    private fun flush() {
        val adjustment = unsavedAdjustment ?: return
        saveJob?.cancel()
        unsavedAdjustment = null
        applicationScope.launch { updateTonalAdjustmentUseCase(songId, adjustment) }
    }

    private fun zoom(step: Int) {
        val current = zoomPercent ?: return
        val next = (current + step).coerceIn(MIN_CHART_ZOOM, MAX_CHART_ZOOM)
        if (next == current) return
        zoomPercent = next
        render()
        viewModelScope.launch { setChartZoomUseCase(next) }
    }

    private fun render() {
        val zoom = zoomPercent ?: return
        if (!isSongLoaded) return
        val current = song
        _uiState.value = if (current == null) {
            SongViewUiState.NotFound
        } else {
            val adjustment = localAdjustment ?: current.tonalAdjustment
            SongViewUiState.Success(
                title = current.title,
                chart = transposeChordChartUseCase(current.content, current.key, adjustment),
                tonalAdjustment = adjustment,
                zoomPercent = zoom,
            )
        }
    }
}
