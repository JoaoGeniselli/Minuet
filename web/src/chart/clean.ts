const INVISIBLE_CHARS = /[\u200B-\u200D\u2060\uFEFF]/g
const NON_BREAKING_SPACE = /\u00A0/g

/**
 * Cleans characters that come along with charts copied from web pages and would hide chords from the parser.
 * Columns are preserved: zero-width characters take no space and non-breaking spaces become plain ones.
 */
export const cleanChartText = (text: string): string =>
  text.replace(INVISIBLE_CHARS, '').replace(NON_BREAKING_SPACE, ' ')

export const splitLines = (text: string): string[] => text.split(/\r\n|\r|\n/)
