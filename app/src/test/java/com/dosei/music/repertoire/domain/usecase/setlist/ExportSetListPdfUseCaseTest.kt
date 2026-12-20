package com.dosei.music.repertoire.domain.usecase.setlist

import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.SetListSongs
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.model.Songbook
import com.dosei.music.repertoire.domain.repository.SongbookRepository
import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportSetListPdfUseCaseTest {

    private val getSetListSongsUseCase: GetSetListSongsUseCase = mockk()
    private val songbookRepository: SongbookRepository = mockk()
    private val useCase =
        ExportSetListPdfUseCase(getSetListSongsUseCase, TransposeChordChartUseCase(), songbookRepository)

    private val setList = SetList("s", "Missa", emptyList(), 0L, listOf("1"), mapOf("1" to "Entrada"))

    private suspend fun export(content: String): Songbook {
        val song = Song("1", 0L, "Por Que Ele Vive", "Harpa", "C", 2, content)
        every { getSetListSongsUseCase("s") } returns flowOf(SetListSongs(setList, listOf(song)))
        val saved = slot<Songbook>()
        coEvery { songbookRepository.savePdf(capture(saved), "uri") } returns Unit
        useCase("s", "uri")
        return saved.captured
    }

    @Test
    fun `songs are transposed, labelled and stripped of their pasted header`() = runTest {
        val book = export("Por Que Ele Vive\nHarpa\nTom: C\nC  G\nDeus")

        val song = book.songs.single()
        assertEquals("Missa", book.title)
        assertEquals("Entrada", song.label)
        assertEquals("D", song.chart.currentKey)
        assertEquals("D  A\nDeus", song.chart.text)
    }

    @Test
    fun `text before the key line that is not the header is kept`() = runTest {
        val book = export("Capo na 2\nTom: C\nDeus")

        assertEquals("Capo na 2\nTom: D\nDeus", book.songs.single().chart.text)
    }
}
