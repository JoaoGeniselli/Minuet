package com.dosei.music.repertoire.ui.concert

import androidx.lifecycle.SavedStateHandle
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.SetListSongs
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListSongsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConcertViewModelTest {

    private val useCase: GetSetListSongsUseCase = mockk()
    private val setList = SetList("s", "Show", emptyList(), 0L, listOf("1", "2"))
    private val songs = listOf("1", "2").map { Song(it, 0L, "Song $it", "", "C", 0, "") }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun state(result: SetListSongs?): ConcertUiState {
        every { useCase("s") } returns flowOf(result)
        return ConcertViewModel(SavedStateHandle(mapOf("setListId" to "s")), useCase).uiState.value
    }

    @Test
    fun `goes from the cover through the songs to the end`() {
        val state = state(SetListSongs(setList, songs)) as ConcertUiState.Success

        assertEquals("Show", state.title)
        assertEquals("1", state.nextSongId(null))
        assertEquals("2", state.nextSongId("1"))
        assertNull(state.nextSongId("2"))
    }

    @Test
    fun `empty set-list ends right after the cover`() {
        val state = state(SetListSongs(setList, emptyList())) as ConcertUiState.Success

        assertNull(state.nextSongId(null))
    }

    @Test
    fun `exposes the song labels of the set-list`() {
        val labels = mapOf("1" to "Entrada")

        val state = state(SetListSongs(setList.copy(songLabels = labels), songs)) as ConcertUiState.Success

        assertEquals(labels, state.songLabels)
    }

    @Test
    fun `missing set-list is not found`() {
        assertEquals(ConcertUiState.NotFound, state(null))
    }
}
