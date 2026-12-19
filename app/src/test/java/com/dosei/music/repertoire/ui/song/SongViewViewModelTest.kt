package com.dosei.music.repertoire.ui.song

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.settings.GetChartZoomUseCase
import com.dosei.music.repertoire.domain.usecase.settings.SetChartZoomUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import com.dosei.music.repertoire.domain.usecase.song.UpdateTonalAdjustmentUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SongViewViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val song = Song("1", 100L, "Título", "", "C", 0, "C  G\nletra")
    private val songFlow = MutableStateFlow<Song?>(song)
    private val zoomFlow = MutableStateFlow(100)
    private val getSong: GetSongUseCase = mockk()
    private val getZoom: GetChartZoomUseCase = mockk()
    private val setZoom: SetChartZoomUseCase = mockk(relaxed = true)
    private val update: UpdateTonalAdjustmentUseCase = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { getSong("1") } returns songFlow
        every { getZoom() } returns zoomFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): SongViewViewModel {
        val viewModel = SongViewViewModel(
            SavedStateHandle(mapOf("id" to "1")),
            getSong,
            getZoom,
            setZoom,
            TransposeChordChartUseCase(),
            update,
            this,
        )
        runCurrent()
        return viewModel
    }

    private fun SongViewViewModel.state() = uiState.value as SongViewUiState.Success

    @Test
    fun `text changes at once and is saved one second after the last tap`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onEvent(SongViewUiEvent.TransposeUp)
        advanceTimeBy(900)
        viewModel.onEvent(SongViewUiEvent.TransposeUp)

        assertEquals("D  A\nletra", viewModel.state().chart.text)
        advanceTimeBy(999)
        coVerify(exactly = 0) { update(any(), any()) }
        advanceTimeBy(2)
        coVerify(exactly = 1) { update("1", 2) }
    }

    @Test
    fun `leaving the screen saves the pending change once`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val store = ViewModelStore().apply { put("view", viewModel) }
        viewModel.onEvent(SongViewUiEvent.TransposeDown)

        store.clear()
        advanceTimeBy(2_000)

        coVerify(exactly = 1) { update("1", -1) }
    }

    @Test
    fun `stored value wins after the change is saved`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onEvent(SongViewUiEvent.TransposeUp)
        advanceTimeBy(1_001)

        songFlow.value = song.copy(tonalAdjustment = 5)
        runCurrent()

        assertEquals(5, viewModel.state().tonalAdjustment)
    }

    @Test
    fun `adjustment stops at the limit`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        repeat(20) { viewModel.onEvent(SongViewUiEvent.TransposeUp) }

        assertEquals(11, viewModel.state().tonalAdjustment)
    }

    @Test
    fun `zoom is applied, limited and saved`() = runTest(dispatcher) {
        zoomFlow.value = 190
        val viewModel = createViewModel()

        viewModel.onEvent(SongViewUiEvent.ZoomIn)
        viewModel.onEvent(SongViewUiEvent.ZoomIn)
        runCurrent()

        assertEquals(200, viewModel.state().zoomPercent)
        coVerify(exactly = 1) { setZoom(200) }
    }

    @Test
    fun `missing song results in not found`() = runTest(dispatcher) {
        songFlow.value = null
        every { getSong("1") } returns songFlow
        val viewModel = createViewModel()

        assertEquals(SongViewUiState.NotFound, viewModel.uiState.value)
    }
}
