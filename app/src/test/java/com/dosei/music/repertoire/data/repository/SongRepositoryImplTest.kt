package com.dosei.music.repertoire.data.repository

import app.cash.turbine.test
import com.dosei.music.repertoire.data.remote.SongRemoteDataSource
import com.dosei.music.repertoire.domain.model.Song
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SongRepositoryImplTest {

    private val remote: SongRemoteDataSource = mockk(relaxed = true)
    private val repository = SongRepositoryImpl(remote)

    private val older = Song("1", 100L, "Older", "", "C", 0, "")
    private val newer = Song("2", 200L, "Newer", "", "G", 0, "")

    @Before
    fun setUp() {
        every { remote.songs() } returns flowOf(listOf(older, newer))
        every { remote.tonalAdjustments() } returns flowOf(mapOf("1" to 2))
    }

    @Test
    fun `getSongs applies the user's tonal adjustment, newest first`() = runTest {
        repository.getSongs().test {
            assertEquals(listOf(newer, older.copy(tonalAdjustment = 2)), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `getSong picks the song by id`() = runTest {
        repository.getSong("1").test {
            assertEquals(older.copy(tonalAdjustment = 2), awaitItem())
            awaitComplete()
        }
        repository.getSong("missing").test {
            assertNull(awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `writes are delegated to the data source`() = runTest {
        repository.saveSong(older)
        repository.updateTonalAdjustment("1", 4)
        repository.deleteSong("1")

        verify {
            remote.save(older)
            remote.setTonalAdjustment("1", 4)
            remote.delete("1")
        }
    }
}
