package com.dosei.music.repertoire.data.repository

import app.cash.turbine.test
import com.dosei.music.repertoire.data.local.dao.SetListDao
import com.dosei.music.repertoire.data.local.entity.SetListEntity
import com.dosei.music.repertoire.domain.model.SetList
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SetListRepositoryImplTest {

    private val dao: SetListDao = mockk(relaxed = true)
    private val repository = SetListRepositoryImpl(dao)

    private val entity = SetListEntity(
        id = "1",
        title = "Show de sábado",
        tags = listOf("acústico"),
        createdAt = 100L,
        orderedSongIds = listOf("1", "2"),
    )

    @Test
    fun `getSetLists maps entities to domain`() = runTest {
        every { dao.getAll() } returns flowOf(listOf(entity))

        repository.getSetLists().test {
            val setLists = awaitItem()
            assertEquals(1, setLists.size)
            assertEquals("Show de sábado", setLists.first().title)
            assertEquals(listOf("1", "2"), setLists.first().orderedSongIds)
            awaitComplete()
        }
    }

    @Test
    fun `getSetList maps null entity to null`() = runTest {
        every { dao.getById("1") } returns flowOf(null)

        repository.getSetList("1").test {
            assertEquals(null, awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `saveSetList upserts mapped entity`() = runTest {
        val setList = SetList(
            id = "2",
            title = "Ensaio",
            tags = emptyList(),
            createdAt = 200L,
            orderedSongIds = listOf("3"),
            songLabels = mapOf("3" to "Entrada"),
        )
        coEvery { dao.upsert(any()) } returns Unit

        repository.saveSetList(setList)

        coVerify { dao.upsert(match { it.id == "2" && it.title == "Ensaio" && it.songLabels == setList.songLabels }) }
    }

    @Test
    fun `deleteSetList delegates to dao`() = runTest {
        repository.deleteSetList("1")
        coVerify { dao.deleteById("1") }
    }
}
