package com.dosei.music.repertoire.domain.usecase.setlist

import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.domain.model.Songbook
import com.dosei.music.repertoire.domain.model.SongbookSong
import com.dosei.music.repertoire.domain.repository.SongbookRepository
import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import com.dosei.music.repertoire.domain.usecase.song.cleanChartText
import javax.inject.Inject
import kotlinx.coroutines.flow.first

private val KEY_ONLY_LINE = Regex("""^\s*(?i:tom)\s*:\s*\S+\s*$""")
private const val MAX_HEADER_LINES = 2

class ExportSetListPdfUseCase @Inject constructor(
    private val getSetListSongsUseCase: GetSetListSongsUseCase,
    private val transposeChordChartUseCase: TransposeChordChartUseCase,
    private val songbookRepository: SongbookRepository,
) {
    suspend operator fun invoke(setListId: String, destination: String) {
        val result = checkNotNull(getSetListSongsUseCase(setListId).first()) { "Set-list not found" }
        val songs = result.songs.map { song ->
            SongbookSong(
                title = song.title,
                artist = song.artist,
                label = result.setList.songLabels[song.id],
                chart = transposeChordChartUseCase(withoutHeader(song), song.key, song.tonalAdjustment),
            )
        }
        songbookRepository.savePdf(Songbook(result.setList.title, songs), destination)
    }

    /** The document prints its own title, artist and key, so the pasted ones are dropped. */
    private fun withoutHeader(song: Song): String {
        val lines = song.content.cleanChartText().lines()
        val keyIndex = lines.indexOfFirst { KEY_ONLY_LINE.matches(it) }
        if (keyIndex < 0) return song.content
        val header = lines.take(keyIndex).map { it.trim() }.filter { it.isNotEmpty() }
        val isHeader = header.isEmpty() ||
            (header.size <= MAX_HEADER_LINES && header.first().equals(song.title.trim(), ignoreCase = true))
        return if (isHeader) lines.drop(keyIndex + 1).joinToString("\n") else song.content
    }
}
