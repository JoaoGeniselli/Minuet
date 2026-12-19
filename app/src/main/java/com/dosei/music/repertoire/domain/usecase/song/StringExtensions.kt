package com.dosei.music.repertoire.domain.usecase.song

private val INVISIBLE_CHARS = Regex("[\\u200B-\\u200D\\u2060\\uFEFF]")
private const val NON_BREAKING_SPACE = '\u00A0'

/**
 * Cleans characters that come along with charts copied from web pages and would hide chords from the parser.
 * Columns are preserved: zero-width characters take no space and non-breaking spaces become plain ones.
 */
internal fun String.cleanChartText(): String =
    replace(INVISIBLE_CHARS, "").replace(NON_BREAKING_SPACE, ' ')
