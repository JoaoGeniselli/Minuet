package com.dosei.music.repertoire.ui.setlist

import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetListListViewModelTest {

    private val getSetListsUseCase: GetSetListsUseCase = mockk()

    private val setList = SetList(
        id = "1",
        title = "Show de sábado",
        tags = emptyList(),
        createdAt = 1L,
        orderedSongIds = emptyList(),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads setlists successfully`() = runTest {
        every { getSetListsUseCase() } returns flowOf(listOf(setList))

        val viewModel = SetListListViewModel(getSetListsUseCase)

        assertEquals(SetListListUiState.Success(listOf(setList)), viewModel.uiState.value)
    }

    @Test
    fun `emits error state when use case throws`() = runTest {
        every { getSetListsUseCase() } returns flow { throw RuntimeException("boom") }

        val viewModel = SetListListViewModel(getSetListsUseCase)

        val state = viewModel.uiState.value as SetListListUiState.Error
        assertEquals("boom", state.message)
    }

    @Test
    fun `retry reloads setlists`() = runTest {
        every { getSetListsUseCase() } returns flowOf(listOf(setList))
        val viewModel = SetListListViewModel(getSetListsUseCase)

        viewModel.onEvent(SetListListUiEvent.Retry)

        assertEquals(SetListListUiState.Success(listOf(setList)), viewModel.uiState.value)
    }
}
