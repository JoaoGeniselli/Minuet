package com.dosei.music.repertoire.ui.song

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.song.DeleteSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.ParseChordChartUseCase
import com.dosei.music.repertoire.domain.usecase.song.SaveSongUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SongFormViewModelTest {

    private val getSongUseCase: GetSongUseCase = mockk()
    private val saveSongUseCase: SaveSongUseCase = mockk(relaxed = true)
    private val deleteSongUseCase: DeleteSongUseCase = mockk(relaxed = true)

    private val existingSong = Song(
        id = "1",
        createdAt = 100L,
        title = "Wonderwall",
        artist = "Oasis",
        key = "F#m",
        tonalAdjustment = 0,
        content = "[Em7]Today is gonna be the day",
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(id: String? = null): SongFormViewModel {
        val savedStateHandle = if (id == null) SavedStateHandle() else SavedStateHandle(mapOf("id" to id))
        return SongFormViewModel(savedStateHandle, getSongUseCase, saveSongUseCase, deleteSongUseCase, ParseChordChartUseCase())
    }

    @Test
    fun `create mode starts with empty editable form`() = runTest {
        val viewModel = createViewModel(id = null)

        val state = viewModel.uiState.value as SongFormUiState.Editing
        assertEquals("", state.form.title)
        assertEquals(false, state.form.isEditing)
    }

    @Test
    fun `edit mode loads existing song into form`() = runTest {
        every { getSongUseCase("1") } returns flowOf(existingSong)

        val viewModel = createViewModel(id = "1")

        val state = viewModel.uiState.value as SongFormUiState.Editing
        assertEquals("Wonderwall", state.form.title)
        assertEquals("Oasis", state.form.artist)
        assertTrue(state.form.isEditing)
    }

    @Test
    fun `edit mode with unknown id results in not found`() = runTest {
        every { getSongUseCase("missing") } returns flowOf(null)

        val viewModel = createViewModel(id = "missing")

        assertEquals(SongFormUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `save with blank title and key sets errors and does not persist`() = runTest {
        val viewModel = createViewModel(id = null)

        viewModel.onEvent(SongFormUiEvent.Save)

        val state = viewModel.uiState.value as SongFormUiState.Editing
        assertTrue(state.form.titleError)
        assertTrue(state.form.keyError)
        coVerify(exactly = 0) { saveSongUseCase(any()) }
    }

    @Test
    fun `save in create mode persists a new song and navigates back`() = runTest {
        val viewModel = createViewModel(id = null)
        val savedSong = slot<Song>()
        coEvery { saveSongUseCase(capture(savedSong)) } returns Unit

        viewModel.onEvent(SongFormUiEvent.TitleChanged("New Song"))
        viewModel.onEvent(SongFormUiEvent.KeyChanged("Bm"))

        viewModel.effects.test {
            viewModel.onEvent(SongFormUiEvent.Save)
            assertEquals(SongFormUiEffect.NavigateBack, awaitItem())
        }

        assertEquals("New Song", savedSong.captured.title)
        assertTrue(savedSong.captured.id.isNotBlank())
        assertEquals(0, savedSong.captured.tonalAdjustment)
        assertTrue(savedSong.captured.createdAt > 0L)
    }

    @Test
    fun `save in edit mode preserves id and createdAt`() = runTest {
        every { getSongUseCase("1") } returns flowOf(existingSong)
        val viewModel = createViewModel(id = "1")
        val savedSong = slot<Song>()
        coEvery { saveSongUseCase(capture(savedSong)) } returns Unit

        viewModel.onEvent(SongFormUiEvent.ArtistChanged("Oasis (remaster)"))

        viewModel.effects.test {
            viewModel.onEvent(SongFormUiEvent.Save)
            assertEquals(SongFormUiEffect.NavigateBack, awaitItem())
        }

        assertEquals("1", savedSong.captured.id)
        assertEquals(100L, savedSong.captured.createdAt)
        assertEquals("Oasis (remaster)", savedSong.captured.artist)
    }

    @Test
    fun `delete removes song and navigates back`() = runTest {
        every { getSongUseCase("1") } returns flowOf(existingSong)
        val viewModel = createViewModel(id = "1")

        viewModel.effects.test {
            viewModel.onEvent(SongFormUiEvent.Delete)
            assertEquals(SongFormUiEffect.NavigateBack, awaitItem())
        }

        coVerify { deleteSongUseCase("1") }
    }

    private fun SongFormViewModel.form() = (uiState.value as SongFormUiState.Editing).form

    private val chart = "Por Que Ele Vive\nPadre Reginaldo Manzotti\n\nTom: C\n\n     D7  G\nDeus enviou\n"

    @Test
    fun `save with short title does not persist`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(SongFormUiEvent.TitleChanged(" Ab "))
        viewModel.onEvent(SongFormUiEvent.KeyChanged("C"))

        viewModel.onEvent(SongFormUiEvent.Save)

        assertTrue(viewModel.form().titleError)
        assertEquals(false, viewModel.form().keyError)
        coVerify(exactly = 0) { saveSongUseCase(any()) }
    }

    @Test
    fun `save with invalid key does not persist`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(SongFormUiEvent.TitleChanged("Abc"))
        viewModel.onEvent(SongFormUiEvent.KeyChanged("H"))

        viewModel.onEvent(SongFormUiEvent.Save)

        assertTrue(viewModel.form().keyError)
        coVerify(exactly = 0) { saveSongUseCase(any()) }
    }

    @Test
    fun `pasting a chart fills title, artist and key and saves content untouched`() = runTest {
        val viewModel = createViewModel()
        val savedSong = slot<Song>()
        coEvery { saveSongUseCase(capture(savedSong)) } returns Unit

        viewModel.onEvent(SongFormUiEvent.ContentPasted(chart))
        viewModel.onEvent(SongFormUiEvent.Save)

        assertEquals("Por Que Ele Vive", savedSong.captured.title)
        assertEquals("Padre Reginaldo Manzotti", savedSong.captured.artist)
        assertEquals("C", savedSong.captured.key)
        assertEquals(chart, savedSong.captured.content)
    }

    @Test
    fun `pasting through the text field also fills the header`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(SongFormUiEvent.ContentChanged(chart))

        assertEquals("Por Que Ele Vive", viewModel.form().title)
        assertEquals("C", viewModel.form().key)
    }

    @Test
    fun `pasting does not overwrite typed fields`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(SongFormUiEvent.TitleChanged("Meu título"))
        viewModel.onEvent(SongFormUiEvent.ArtistChanged("Meu artista"))
        viewModel.onEvent(SongFormUiEvent.KeyChanged("D"))

        viewModel.onEvent(SongFormUiEvent.ContentPasted(chart))

        assertEquals("Meu título", viewModel.form().title)
        assertEquals("Meu artista", viewModel.form().artist)
        assertEquals("D", viewModel.form().key)
    }

    @Test
    fun `detected key follows the key line while typing and does not fill the title`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(SongFormUiEvent.ContentChanged("Tom: B"))
        viewModel.onEvent(SongFormUiEvent.ContentChanged("Tom: Bm"))

        assertEquals("Bm", viewModel.form().key)
        assertEquals("", viewModel.form().title)
    }
}
