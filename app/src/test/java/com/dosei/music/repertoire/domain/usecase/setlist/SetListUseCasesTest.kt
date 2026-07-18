package com.dosei.music.repertoire.domain.usecase.setlist

import app.cash.turbine.test
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.repository.SetListRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SetListUseCasesTest {

    private val repository: SetListRepository = mockk(relaxed = true)

    private val setList = SetList(
        id = "1",
        title = "Setlist",
        tags = emptyList(),
        createdAt = 1L,
        orderedSongIds = emptyList(),
    )

    @Test
    fun `GetSetListsUseCase returns repository flow`() = runTest {
        every { repository.getSetLists() } returns flowOf(listOf(setList))

        GetSetListsUseCase(repository).invoke().test {
            assertEquals(listOf(setList), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `GetSetListUseCase returns repository flow`() = runTest {
        every { repository.getSetList("1") } returns flowOf(setList)

        GetSetListUseCase(repository).invoke("1").test {
            assertEquals(setList, awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `SaveSetListUseCase delegates to repository`() = runTest {
        SaveSetListUseCase(repository).invoke(setList)
        coVerify { repository.saveSetList(setList) }
    }

    @Test
    fun `DeleteSetListUseCase delegates to repository`() = runTest {
        DeleteSetListUseCase(repository).invoke("1")
        coVerify { repository.deleteSetList("1") }
    }
}
