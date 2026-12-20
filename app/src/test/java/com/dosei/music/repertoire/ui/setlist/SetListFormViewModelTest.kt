package com.dosei.music.repertoire.ui.setlist

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.setlist.DeleteSetListUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListsUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.SaveSetListUseCase
import com.dosei.music.repertoire.domain.usecase.song.GetSongsUseCase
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetListFormViewModelTest {

    private val getSetListUseCase: GetSetListUseCase = mockk()
    private val saveSetListUseCase: SaveSetListUseCase = mockk(relaxed = true)
    private val deleteSetListUseCase: DeleteSetListUseCase = mockk(relaxed = true)
    private val getSongsUseCase: GetSongsUseCase = mockk()

    private val song1 = Song(
        id = "1",
        createdAt = 0L,
        title = "Águas de Março",
        artist = "Elis Regina",
        key = null,
        tonalAdjustment = 0,
        content = "",
    )
    private val song2 = Song(
        id = "2",
        createdAt = 0L,
        title = "Garota de Ipanema",
        artist = "Tom Jobim",
        key = null,
        tonalAdjustment = 0,
        content = "",
    )

    private val getSetListsUseCase: GetSetListsUseCase = mockk()

    private val existingSetList = SetList(
        id = "1",
        title = "Show de sábado",
        tags = listOf("acústico"),
        createdAt = 100L,
        orderedSongIds = listOf("1"),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { getSongsUseCase() } returns flowOf(listOf(song1, song2))
        every { getSetListsUseCase() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(id: String? = null): SetListFormViewModel {
        val savedStateHandle = if (id == null) SavedStateHandle() else SavedStateHandle(mapOf("id" to id))
        return SetListFormViewModel(
            savedStateHandle,
            getSetListUseCase,
            saveSetListUseCase,
            deleteSetListUseCase,
            getSongsUseCase,
            getSetListsUseCase,
        )
    }

    @Test
    fun `create mode starts with empty editable form`() = runTest {
        val viewModel = createViewModel(id = null)

        val state = viewModel.uiState.value as SetListFormUiState.Editing
        assertEquals("", state.form.title)
        assertFalse(state.form.isEditing)
        assertEquals(listOf(song1, song2), state.form.availableSongs)
    }

    @Test
    fun `edit mode loads existing set list into form`() = runTest {
        every { getSetListUseCase("1") } returns flowOf(existingSetList)

        val viewModel = createViewModel(id = "1")

        val state = viewModel.uiState.value as SetListFormUiState.Editing
        assertEquals("Show de sábado", state.form.title)
        assertEquals("acústico", state.form.tagsText)
        assertEquals(listOf("1"), state.form.orderedSongIds)
        assertTrue(state.form.isEditing)
    }

    @Test
    fun `edit mode with unknown id results in not found`() = runTest {
        every { getSetListUseCase("missing") } returns flowOf(null)

        val viewModel = createViewModel(id = "missing")

        assertEquals(SetListFormUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `save with blank title sets error and does not persist`() = runTest {
        val viewModel = createViewModel(id = null)

        viewModel.onEvent(SetListFormUiEvent.Save)

        val state = viewModel.uiState.value as SetListFormUiState.Editing
        assertTrue(state.form.titleError)
        coVerify(exactly = 0) { saveSetListUseCase(any()) }
    }

    @Test
    fun `save in create mode persists a new set list and navigates back`() = runTest {
        val viewModel = createViewModel(id = null)
        val saved = slot<SetList>()
        coEvery { saveSetListUseCase(capture(saved)) } returns Unit

        viewModel.onEvent(SetListFormUiEvent.TitleChanged("New Setlist"))
        viewModel.onEvent(SetListFormUiEvent.TagsChanged("rock, live"))

        viewModel.effects.test {
            viewModel.onEvent(SetListFormUiEvent.Save)
            assertEquals(SetListFormUiEffect.NavigateBack, awaitItem())
        }

        assertEquals("New Setlist", saved.captured.title)
        assertEquals(listOf("rock", "live"), saved.captured.tags)
        assertEquals(emptyList<String>(), saved.captured.orderedSongIds)
        assertTrue(saved.captured.id.isNotBlank())
    }

    @Test
    fun `save in edit mode preserves id and createdAt`() = runTest {
        every { getSetListUseCase("1") } returns flowOf(existingSetList)
        val viewModel = createViewModel(id = "1")
        val saved = slot<SetList>()
        coEvery { saveSetListUseCase(capture(saved)) } returns Unit

        viewModel.onEvent(SetListFormUiEvent.TitleChanged("Show de sábado (remarcado)"))

        viewModel.effects.test {
            viewModel.onEvent(SetListFormUiEvent.Save)
            assertEquals(SetListFormUiEffect.NavigateBack, awaitItem())
        }

        assertEquals("1", saved.captured.id)
        assertEquals(100L, saved.captured.createdAt)
        assertEquals("Show de sábado (remarcado)", saved.captured.title)
    }

    @Test
    fun `delete removes set list and navigates back`() = runTest {
        every { getSetListUseCase("1") } returns flowOf(existingSetList)
        val viewModel = createViewModel(id = "1")

        viewModel.effects.test {
            viewModel.onEvent(SetListFormUiEvent.Delete)
            assertEquals(SetListFormUiEffect.NavigateBack, awaitItem())
        }

        coVerify { deleteSetListUseCase("1") }
    }

    @Test
    fun `confirming song picker appends selected songs`() = runTest {
        val viewModel = createViewModel(id = null)

        viewModel.onEvent(SetListFormUiEvent.ShowSongPicker)
        viewModel.onEvent(SetListFormUiEvent.TogglePickerSong("2"))
        viewModel.onEvent(SetListFormUiEvent.ConfirmSongPicker)

        val state = viewModel.uiState.value as SetListFormUiState.Editing
        assertEquals(listOf("2"), state.form.orderedSongIds)
        assertFalse(state.form.isSongPickerVisible)
        assertTrue(state.form.pickerSelectedIds.isEmpty())
    }

    @Test
    fun `remove song removes it from the ordered list`() = runTest {
        val viewModel = createViewModel(id = null)
        viewModel.onEvent(SetListFormUiEvent.ShowSongPicker)
        viewModel.onEvent(SetListFormUiEvent.TogglePickerSong("1"))
        viewModel.onEvent(SetListFormUiEvent.TogglePickerSong("2"))
        viewModel.onEvent(SetListFormUiEvent.ConfirmSongPicker)

        viewModel.onEvent(SetListFormUiEvent.RemoveSong("1"))

        val state = viewModel.uiState.value as SetListFormUiState.Editing
        assertEquals(listOf("2"), state.form.orderedSongIds)
    }

    @Test
    fun `move song reorders the ordered list`() = runTest {
        val viewModel = createViewModel(id = null)
        viewModel.onEvent(SetListFormUiEvent.ShowSongPicker)
        viewModel.onEvent(SetListFormUiEvent.TogglePickerSong("1"))
        viewModel.onEvent(SetListFormUiEvent.TogglePickerSong("2"))
        viewModel.onEvent(SetListFormUiEvent.ConfirmSongPicker)

        viewModel.onEvent(SetListFormUiEvent.MoveSong(fromSongId = "1", toSongId = "2"))

        val state = viewModel.uiState.value as SetListFormUiState.Editing
        assertEquals(listOf("2", "1"), state.form.orderedSongIds)
    }

    @Test
    fun `move song with an id outside the set list keeps the order`() = runTest {
        every { getSetListUseCase("1") } returns flowOf(existingSetList.copy(orderedSongIds = listOf("1", "2")))
        val viewModel = createViewModel(id = "1")

        viewModel.onEvent(SetListFormUiEvent.MoveSong(fromSongId = "2", toSongId = "missing"))

        assertEquals(listOf("1", "2"), viewModel.form().orderedSongIds)
    }

    private fun SetListFormViewModel.form() = (uiState.value as SetListFormUiState.Editing).form

    @Test
    fun `setting a label trims it and closes the editor`() = runTest {
        val viewModel = createViewModel()

        viewModel.onEvent(SetListFormUiEvent.ShowLabelEditor("1"))
        assertEquals("1", viewModel.form().labelEditorSongId)
        viewModel.onEvent(SetListFormUiEvent.SetLabel("1", "  Entrada "))

        assertEquals(mapOf("1" to "Entrada"), viewModel.form().songLabels)
        assertNull(viewModel.form().labelEditorSongId)
    }

    @Test
    fun `blank label and removed song discard the label`() = runTest {
        val viewModel = createViewModel()
        viewModel.onEvent(SetListFormUiEvent.SetLabel("1", "Entrada"))
        viewModel.onEvent(SetListFormUiEvent.SetLabel("2", "Salmo"))

        viewModel.onEvent(SetListFormUiEvent.SetLabel("1", " "))
        viewModel.onEvent(SetListFormUiEvent.RemoveSong("2"))

        assertTrue(viewModel.form().songLabels.isEmpty())
    }

    @Test
    fun `suggestions are the distinct labels of the set lists in order`() = runTest {
        every { getSetListsUseCase() } returns flowOf(
            listOf(
                existingSetList.copy(songLabels = mapOf("1" to "Salmo", "2" to "Entrada")),
                existingSetList.copy(id = "2", songLabels = mapOf("1" to "entrada", "2" to "Comunhão")),
            ),
        )

        val viewModel = createViewModel()

        assertEquals(listOf("Comunhão", "Entrada", "Salmo"), viewModel.form().labelSuggestions)
    }

    @Test
    fun `labels are loaded and saved with the set list`() = runTest {
        every { getSetListUseCase("1") } returns flowOf(existingSetList.copy(songLabels = mapOf("1" to "Entrada")))
        val viewModel = createViewModel(id = "1")
        val saved = slot<SetList>()
        coEvery { saveSetListUseCase(capture(saved)) } returns Unit
        assertEquals(mapOf("1" to "Entrada"), viewModel.form().songLabels)

        viewModel.onEvent(SetListFormUiEvent.SetLabel("2", "not in the set list"))
        viewModel.onEvent(SetListFormUiEvent.Save)

        assertEquals(mapOf("1" to "Entrada"), saved.captured.songLabels)
    }
}
