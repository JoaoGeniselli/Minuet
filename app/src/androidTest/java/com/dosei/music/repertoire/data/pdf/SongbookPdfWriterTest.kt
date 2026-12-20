package com.dosei.music.repertoire.data.pdf

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dosei.music.repertoire.domain.model.Songbook
import com.dosei.music.repertoire.domain.model.SongbookSong
import com.dosei.music.repertoire.domain.usecase.song.TransposeChordChartUseCase
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SongbookPdfWriterTest {

    @Test
    fun writesCoverAndSongPages() {
        val stanza = "C              G              Am\nPorque Ele vive, posso crer no amanhã"
        val transpose = TransposeChordChartUseCase()
        val songs = listOf(
            SongbookSong("Por Que Ele Vive", "Harpa Cristã", "Entrada", transpose("[Intro] C G\n\n$stanza", "C", 0)),
            SongbookSong("Música longa", "", null, transpose(List(30) { stanza }.joinToString("\n\n"), "C", 0)),
        )
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "songbook.pdf")

        file.outputStream().use {
            SongbookPdfWriter { title -> "$title (continuação)" }.write(Songbook("Missa de domingo", songs), it)
        }

        PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use {
            assertEquals(4, it.pageCount)
        }
    }
}
