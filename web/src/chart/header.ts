import { cleanChartText, splitLines } from './clean'

/** Accepted musical key notation, such as `C`, `F#`, `Bb` or `Bm`. */
export const SONG_KEY_PATTERN = '[A-G][#b]?m?'

export const isValidKey = (key: string): boolean => new RegExp(`^${SONG_KEY_PATTERN}$`).test(key.trim())

/** Information identified at the top of a pasted chart. A `null` field was not found. */
export interface ChordChartHeader {
  title: string | null
  artist: string | null
  key: string | null
}

const MAX_HEADER_LINES = 2
// The "Tom" word is case-insensitive but the key itself is not, so no `i` flag.
const KEY_LINE = new RegExp(`^\\s*[Tt][Oo][Mm]\\s*:\\s*(${SONG_KEY_PATTERN})(?=$|[\\s(])`)

/** Reads the header of a chord chart in the Cifra Club layout: title, artist and a `Tom: C` line. */
export function parseChordChartHeader(content: string): ChordChartHeader {
  const lines = splitLines(cleanChartText(content))
  const keyLineIndex = lines.findIndex((line) => KEY_LINE.test(line))
  if (keyLineIndex < 0) return { title: null, artist: null, key: null }

  const headerLines = lines
    .slice(0, keyLineIndex)
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
  // More lines than title and artist means an unknown layout, so nothing is guessed.
  const isKnownHeader = headerLines.length <= MAX_HEADER_LINES
  return {
    title: isKnownHeader ? (headerLines[0] ?? null) : null,
    artist: isKnownHeader ? (headerLines[1] ?? null) : null,
    key: KEY_LINE.exec(lines[keyLineIndex])?.[1] ?? null,
  }
}
