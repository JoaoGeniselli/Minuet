package com.dosei.music.repertoire.data.pdf

import com.dosei.music.repertoire.domain.model.ChordChart

/** A printed line, with the positions of its chords. */
internal data class ChartLine(val text: String, val chordRanges: List<IntRange> = emptyList()) {
    val isBlank get() = text.isBlank()
    val hasChords get() = chordRanges.isNotEmpty()
}

private val SECTION_LABEL = Regex("""^\s*\[[^\]]*]\s*$""")

/**
 * Splits [chart] into pages of lines no longer than [columns].
 *
 * A chord line stays with its lyric, also when both are wrapped. A stanza is only divided
 * between pages when it is longer than a whole page.
 */
internal fun paginate(chart: ChordChart, columns: Int, firstPageLines: Int, pageLines: Int): List<List<ChartLine>> {
    val pages = mutableListOf(mutableListOf<ChartLine>())
    var capacity = firstPageLines
    var pendingBlank = false

    fun newPage() {
        pages += mutableListOf<ChartLine>()
        capacity = pageLines
    }

    stanzas(chart.lines(), columns).forEach { stanza ->
        val page = pages.last()
        val gap = if (pendingBlank && page.isNotEmpty()) 1 else 0
        val height = stanza.sumOf { it.size }
        if (page.size + gap + height <= capacity) {
            if (gap == 1) page += ChartLine("")
            stanza.forEach { page += it }
        } else {
            if (height <= pageLines && page.isNotEmpty()) {
                newPage()
            } else if (gap == 1 && page.size + 1 < capacity) {
                page += ChartLine("")
            }
            stanza.forEach { block ->
                if (pages.last().isNotEmpty() && pages.last().size + block.size > capacity) newPage()
                pages.last() += block
            }
        }
        pendingBlank = true
    }
    return pages
}

private fun ChordChart.lines(): List<ChartLine> {
    var start = 0
    return text.split('\n').map { line ->
        val end = start + line.length
        val ranges = chordRanges
            .filter { it.first >= start && it.last < end }
            .map { it.first - start..it.last - start }
        start = end + 1
        ChartLine(line.trimEnd(), ranges)
    }
}

/** Groups the lines into stanzas made of blocks that must not be separated. */
private fun stanzas(lines: List<ChartLine>, columns: Int): List<List<List<ChartLine>>> {
    val stanzas = mutableListOf<MutableList<List<ChartLine>>>(mutableListOf())
    var label = emptyList<ChartLine>()
    var index = 0
    while (index < lines.size) {
        val line = lines[index]
        if (line.isBlank) {
            if (stanzas.last().isNotEmpty()) stanzas += mutableListOf<List<ChartLine>>()
            index++
            continue
        }
        if (SECTION_LABEL.matches(line.text)) {
            label = label + wrap(listOf(line), columns).flatten()
            index++
            continue
        }
        val lyric = lines.getOrNull(index + 1)
            ?.takeIf { line.hasChords && !it.hasChords && !it.isBlank && !SECTION_LABEL.matches(it.text) }
        val pieces = wrap(listOfNotNull(line, lyric), columns)
        pieces.forEachIndexed { piece, block -> stanzas.last() += if (piece == 0) label + block else block }
        label = emptyList()
        index += if (lyric == null) 1 else 2
    }
    if (label.isNotEmpty()) stanzas.last() += label
    return stanzas.filter { it.isNotEmpty() }
}

/** Breaks lines that are read together at the same column, preferably between words and chords. */
private fun wrap(lines: List<ChartLine>, columns: Int): List<List<ChartLine>> {
    val pieces = mutableListOf<List<ChartLine>>()
    var rest = lines
    while (rest.any { it.text.length > columns }) {
        val cut = (columns downTo columns / 2).firstOrNull { column ->
            rest.none { column < it.text.length && it.text[column - 1] != ' ' && it.text[column] != ' ' }
        } ?: columns
        pieces += rest.map { it.slice(0, cut) }.filterNot { it.isBlank }
        rest = rest.map { it.slice(cut, it.text.length) }
        val indent = rest.filterNot { it.isBlank }.minOfOrNull { line -> line.text.indexOfFirst { it != ' ' } } ?: 0
        rest = rest.map { it.slice(indent, it.text.length) }
    }
    pieces += rest.filterNot { it.isBlank }
    return pieces.filter { it.isNotEmpty() }
}

private fun ChartLine.slice(from: Int, to: Int): ChartLine {
    val start = from.coerceAtMost(text.length)
    val end = to.coerceAtMost(text.length)
    val ranges = chordRanges
        .filter { it.first < end && it.last >= start }
        .map { maxOf(it.first, start) - start..minOf(it.last, end - 1) - start }
    return ChartLine(text.substring(start, end).trimEnd(), ranges)
}
