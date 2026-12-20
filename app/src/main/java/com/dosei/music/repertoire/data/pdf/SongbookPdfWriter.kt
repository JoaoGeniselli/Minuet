package com.dosei.music.repertoire.data.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.dosei.music.repertoire.domain.model.Songbook
import com.dosei.music.repertoire.domain.model.SongbookSong
import java.io.OutputStream

// A4 in PostScript points.
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 40f
private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2
private const val CONTENT_BOTTOM = PAGE_HEIGHT - MARGIN
private const val LINE_HEIGHT_RATIO = 1.35f
private const val CHART_SIZE = 10.5f
private const val CHART_LINE_HEIGHT = CHART_SIZE * LINE_HEIGHT_RATIO
private val CHORD_COLOR = Color.rgb(0x1A, 0x3D, 0x8F)

/**
 * Draws a [Songbook] as a PDF: a cover with the index, then each song starting on its own page.
 *
 * @param continuationTitle names the following pages of a long song.
 */
internal class SongbookPdfWriter(private val continuationTitle: (String) -> String) {

    private val coverTitle = paint(28f, Typeface.DEFAULT_BOLD)
    private val coverEntry = paint(14f)
    private val songTitle = paint(18f, Typeface.DEFAULT_BOLD)
    private val songDetail = paint(12f)
    private val chartText = paint(CHART_SIZE, Typeface.MONOSPACE)
    private val chordText = paint(CHART_SIZE, Typeface.create(Typeface.MONOSPACE, Typeface.BOLD))
        .apply { color = CHORD_COLOR }

    fun write(songbook: Songbook, out: OutputStream) {
        val document = PdfDocument()
        try {
            val pages = Pages(document)
            drawCover(pages, songbook)
            songbook.songs.forEach { drawSong(pages, it) }
            pages.finish()
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    private fun drawCover(pages: Pages, songbook: Songbook) {
        pages.start()
        wrapWords(songbook.title, coverTitle).forEach { line ->
            val x = (PAGE_WIDTH - coverTitle.measureText(line)) / 2
            pages.text(line, x, coverTitle)
        }
        pages.skip(32f)
        songbook.songs.forEachIndexed { index, song ->
            val name = song.label?.let { "[$it] ${song.title}" } ?: song.title
            val lines = wrapWords("${index + 1}. $name", coverEntry)
            if (!pages.fits(lines.size * coverEntry.lineHeight)) pages.start()
            lines.forEach { pages.text(it, MARGIN, coverEntry) }
            pages.skip(6f)
        }
    }

    private fun drawSong(pages: Pages, song: SongbookSong) {
        pages.start()
        wrapWords(song.title, songTitle).forEach { pages.text(it, MARGIN, songTitle) }
        song.label?.let { pages.text("[$it]", MARGIN, songDetail) }
        val details = listOfNotNull(
            song.artist.takeIf { it.isNotBlank() },
            song.chart.currentKey?.takeIf { it.isNotBlank() }?.let { "Tom: $it" },
        ).joinToString("  •  ")
        wrapWords(details, songDetail).forEach { pages.text(it, MARGIN, songDetail) }
        pages.skip(16f)

        val characterWidth = chartText.measureText("M")
        val continuationHeight = songDetail.lineHeight + CHART_LINE_HEIGHT
        val chartPages = paginate(
            chart = song.chart,
            columns = (CONTENT_WIDTH / characterWidth).toInt(),
            firstPageLines = ((CONTENT_BOTTOM - pages.y) / CHART_LINE_HEIGHT).toInt(),
            pageLines = ((CONTENT_BOTTOM - MARGIN - continuationHeight) / CHART_LINE_HEIGHT).toInt(),
        )
        chartPages.forEachIndexed { index, lines ->
            if (index > 0) {
                pages.start()
                pages.text(continuationTitle(song.title), MARGIN, songDetail)
                pages.skip(CHART_LINE_HEIGHT)
            }
            lines.forEach { pages.chartLine(it, characterWidth) }
        }
    }

    private fun wrapWords(text: String, paint: Paint): List<String> {
        val lines = mutableListOf<String>()
        var rest = text.trim()
        while (rest.isNotEmpty()) {
            var count = paint.breakText(rest, true, CONTENT_WIDTH, null).coerceAtLeast(1)
            if (count < rest.length) {
                val space = rest.lastIndexOf(' ', count)
                if (space > 0) count = space
            }
            lines += rest.take(count).trim()
            rest = rest.drop(count).trim()
        }
        return lines
    }

    private val Paint.lineHeight get() = textSize * LINE_HEIGHT_RATIO

    private fun paint(size: Float, face: Typeface = Typeface.DEFAULT) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        typeface = face
        color = Color.BLACK
    }

    /** Keeps the page being drawn and the vertical position in it. */
    private inner class Pages(private val document: PdfDocument) {
        private var page: PdfDocument.Page? = null
        private var number = 0
        var y = MARGIN
            private set

        private val canvas: Canvas get() = checkNotNull(page).canvas

        fun start() {
            finish()
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, ++number).create()
            page = document.startPage(info)
            y = MARGIN
        }

        fun finish() {
            page?.let(document::finishPage)
            page = null
        }

        fun fits(height: Float) = y + height <= CONTENT_BOTTOM

        fun skip(height: Float) {
            y += height
        }

        fun text(text: String, x: Float, paint: Paint) {
            canvas.drawText(text, x, y - paint.ascent(), paint)
            y += paint.lineHeight
        }

        /** Every character has the same width, which keeps the chords above their syllables. */
        fun chartLine(line: ChartLine, characterWidth: Float) {
            val baseline = y - chartText.ascent()
            var drawn = 0
            fun draw(until: Int, paint: Paint) {
                if (until > drawn) {
                    canvas.drawText(line.text, drawn, until, MARGIN + drawn * characterWidth, baseline, paint)
                }
                drawn = until
            }
            line.chordRanges.forEach {
                draw(it.first, chartText)
                draw(it.last + 1, chordText)
            }
            draw(line.text.length, chartText)
            y += CHART_LINE_HEIGHT
        }
    }
}
