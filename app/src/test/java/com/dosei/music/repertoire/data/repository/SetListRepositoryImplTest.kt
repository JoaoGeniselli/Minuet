package com.dosei.music.repertoire.data.repository

import app.cash.turbine.test
import com.dosei.music.repertoire.data.remote.SetListRemoteDataSource
import com.dosei.music.repertoire.domain.model.SetList
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SetListRepositoryImplTest {

    private val remote: SetListRemoteDataSource = mockk(relaxed = true)
    private val repository = SetListRepositoryImpl(remote)

    private val older = SetList("1", "Ensaio", emptyList(), 100L, emptyList())
    private val newer = SetList("2", "Missa", emptyList(), 200L, listOf("a"))

    @Before
    fun setUp() {
        every { remote.setLists() } returns flowOf(listOf(older, newer))
    }

    @Test
    fun `getSetLists sorts newest first`() = runTest {
        repository.getSetLists().test {
            assertEquals(listOf(newer, older), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `getSetList picks the set-list by id`() = runTest {
        repository.getSetList("1").test {
            assertEquals(older, awaitItem())
            awaitComplete()
        }
        repository.getSetList("missing").test {
            assertNull(awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `writes are delegated to the data source`() = runTest {
        repository.saveSetList(older)
        repository.deleteSetList("1")

        verify {
            remote.save(older)
            remote.delete("1")
        }
    }
}
