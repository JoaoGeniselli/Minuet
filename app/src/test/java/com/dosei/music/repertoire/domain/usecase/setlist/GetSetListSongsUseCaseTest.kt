package com.dosei.music.repertoire.domain.usecase.setlist

import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.repository.SetListRepository
import com.dosei.music.repertoire.domain.repository.SongRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GetSetListSongsUseCaseTest {

    private val setLists: SetListRepository = mockk()
    private val songs: SongRepository = mockk()
    private val useCase = GetSetListSongsUseCase(setLists, songs)

    private fun song(id: String) = Song(id, 0L, "Song $id", "", "C", 0, "")

    @Test
    fun `follows the set-list order and skips deleted songs`() = runTest {
        val setList = SetList("s", "Show", emptyList(), 0L, listOf("3", "deleted", "1"))
        every { setLists.getSetList("s") } returns flowOf(setList)
        every { songs.getSongs() } returns flowOf(listOf(song("1"), song("2"), song("3")))

        val result = useCase("s").first()

        assertEquals(listOf("3", "1"), result?.songs?.map { it.id })
    }

    @Test
    fun `missing set-list is null`() = runTest {
        every { setLists.getSetList("s") } returns flowOf(null)
        every { songs.getSongs() } returns flowOf(emptyList())

        assertNull(useCase("s").first())
    }
}
