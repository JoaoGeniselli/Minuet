package com.dosei.music.repertoire.ui.setlist

import app.cash.turbine.test
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.usecase.setlist.ExportSetListPdfUseCase
import com.dosei.music.repertoire.domain.usecase.setlist.GetSetListsUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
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

    private val exportSetListPdfUseCase: ExportSetListPdfUseCase = mockk(relaxed = true)

    private fun createViewModel() = SetListListViewModel(getSetListsUseCase, exportSetListPdfUseCase)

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

        val viewModel = createViewModel()

        assertEquals(SetListListUiState.Success(listOf(setList)), viewModel.uiState.value)
    }

    @Test
    fun `emits error state when use case throws`() = runTest {
        every { getSetListsUseCase() } returns flow { throw RuntimeException("boom") }

        val viewModel = createViewModel()

        val state = viewModel.uiState.value as SetListListUiState.Error
        assertEquals("boom", state.message)
    }

    @Test
    fun `retry reloads setlists`() = runTest {
        every { getSetListsUseCase() } returns flowOf(listOf(setList))
        val viewModel = createViewModel()

        viewModel.onEvent(SetListListUiEvent.Retry)

        assertEquals(SetListListUiState.Success(listOf(setList)), viewModel.uiState.value)
    }

    @Test
    fun `export shows progress and reports success`() = runTest {
        every { getSetListsUseCase() } returns flowOf(listOf(setList))
        val gate = CompletableDeferred<Unit>()
        coEvery { exportSetListPdfUseCase("1", "content://pdf") } coAnswers { gate.await() }
        val viewModel = createViewModel()

        viewModel.effects.test {
            viewModel.onEvent(SetListListUiEvent.ExportPdf("1", "content://pdf"))
            assertEquals(SetListListUiState.Success(listOf(setList), "1"), viewModel.uiState.value)

            gate.complete(Unit)

            assertEquals(SetListListUiEffect.PdfSaved, awaitItem())
            assertEquals(SetListListUiState.Success(listOf(setList)), viewModel.uiState.value)
        }
    }

    @Test
    fun `export failure is reported`() = runTest {
        every { getSetListsUseCase() } returns flowOf(listOf(setList))
        coEvery { exportSetListPdfUseCase(any(), any()) } throws IOException("disk full")
        val viewModel = createViewModel()

        viewModel.effects.test {
            viewModel.onEvent(SetListListUiEvent.ExportPdf("1", "content://pdf"))
            assertEquals(SetListListUiEffect.PdfFailed, awaitItem())
        }
    }
}
