package com.dosei.music.repertoire.ui.song

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.song.DeleteSongUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongUseCase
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
        tags = listOf("rock"),
        key = "F#m",
        tonalAdjustment = 0,
        bpm = 87,
        notes = "capo 2",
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
        return SongFormViewModel(savedStateHandle, getSongUseCase, saveSongUseCase, deleteSongUseCase)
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
        assertEquals("rock", state.form.tagsText)
        assertEquals("87", state.form.bpmText)
        assertTrue(state.form.isEditing)
    }

    @Test
    fun `edit mode with unknown id results in not found`() = runTest {
        every { getSongUseCase("missing") } returns flowOf(null)

        val viewModel = createViewModel(id = "missing")

        assertEquals(SongFormUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `save with blank title sets error and does not persist`() = runTest {
        val viewModel = createViewModel(id = null)

        viewModel.onEvent(SongFormUiEvent.Save)

        val state = viewModel.uiState.value as SongFormUiState.Editing
        assertTrue(state.form.titleError)
        coVerify(exactly = 0) { saveSongUseCase(any()) }
    }

    @Test
    fun `save in create mode persists a new song and navigates back`() = runTest {
        val viewModel = createViewModel(id = null)
        val savedSong = slot<Song>()
        coEvery { saveSongUseCase(capture(savedSong)) } returns Unit

        viewModel.onEvent(SongFormUiEvent.TitleChanged("New Song"))
        viewModel.onEvent(SongFormUiEvent.TagsChanged("MPB, Bossa Nova"))
        viewModel.onEvent(SongFormUiEvent.BpmChanged("not-a-number"))

        viewModel.effects.test {
            viewModel.onEvent(SongFormUiEvent.Save)
            assertEquals(SongFormUiEffect.NavigateBack, awaitItem())
        }

        assertEquals("New Song", savedSong.captured.title)
        assertEquals(listOf("MPB", "Bossa Nova"), savedSong.captured.tags)
        assertEquals(null, savedSong.captured.bpm)
        assertTrue(savedSong.captured.id.isNotBlank())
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
}
