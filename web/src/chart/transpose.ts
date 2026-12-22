import { cleanChartText, splitLines } from './clean'

/** Half-open range of characters inside [ChordChart.text]. */
export interface Range {
  start: number
  end: number
}

export interface ChordChart {
  text: string
  chordRanges: Range[]
  currentKey: string | null
}

const NOTE = '[A-G][#b]?'
const SUFFIX = '(?:maj|min|sus|add|dim|aug|M|m|º|°|ø|\\+|-|#|b|\\d)*'
const EXTENSION = '(?:\\((?:maj|add|M|[#b+\\-º°/, ]|\\d)+\\))?'
const BASS = `(?:/(?:${NOTE}|[#b]?\\d+[+\\-M]?))*`

const SHARP_NAMES = ['C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B']
const FLAT_NAMES = ['C', 'Db', 'D', 'Eb', 'E', 'F', 'Gb', 'G', 'Ab', 'A', 'Bb', 'B']
const MINOR_TO_RELATIVE_MAJOR = 3
// Eb, F, Ab and Bb.
const FLAT_MAJOR_KEYS = new Set([3, 5, 8, 10])

const KEY = new RegExp(`^(${NOTE})(m?)$`)
const CHORD = new RegExp(`^${NOTE}${SUFFIX}${EXTENSION}${SUFFIX}${BASS}${EXTENSION}$`)
const ROOT_OR_BASS = new RegExp(`(^|/)(${NOTE})`, 'g')
const LABEL = /\[[^\]]*\]|^\s*\p{L}[\p{L} ]{0,20}\d?:/gu
const TOKEN = /\S+/g
const MARK = /^(?:[|:\-/%().,]+|\(?(?:[xX]\d+|\d+[xX])\)?)$/

const mod12 = (value: number): number => ((value % 12) + 12) % 12

function pitchOf(note: string): number {
  const natural = SHARP_NAMES.indexOf(note.charAt(0))
  const accidental = note.slice(1)
  return natural + (accidental === '#' ? 1 : accidental === 'b' ? -1 : 0)
}

const noteName = (pitch: number, useFlats: boolean): string => (useFlats ? FLAT_NAMES : SHARP_NAMES)[mod12(pitch)]

function usesFlats(root: number | null, isMinor: boolean, semitones: number): boolean {
  if (root === null) return false
  // A minor key is spelled like its relative major.
  return FLAT_MAJOR_KEYS.has(mod12(root + semitones + (isMinor ? MINOR_TO_RELATIVE_MAJOR : 0)))
}

interface ChordMatch {
  value: string
  start: number
  end: number
}

/** The chord inside [token], without surrounding bars, commas or unbalanced parentheses. */
function chordIn(token: string): ChordMatch | null {
  const start = [...token].findIndex((char) => !'(|:'.includes(char))
  if (start < 0) return null
  let core = token.slice(start).replace(/[|,:.]+$/, '')
  const count = (char: string) => core.split(char).length - 1
  while (core.endsWith(')') && count(')') > count('(')) core = core.slice(0, -1)
  return CHORD.test(core) ? { value: core, start, end: start + core.length } : null
}

const transposeChord = (chord: string, semitones: number, useFlats: boolean): string =>
  chord.replace(ROOT_OR_BASS, (_, prefix: string, note: string) => prefix + noteName(pitchOf(note) + semitones, useFlats))

/**
 * Finds the chords of a plain-text chart and transposes them, keeping each chord in its column.
 *
 * Only chord lines are touched, that is, lines made of chords, section labels and repeat marks,
 * so that lyric words such as "E" are left alone.
 */
export function transposeChordChart(content: string, originalKey: string | null, semitones: number): ChordChart {
  const key = originalKey ? KEY.exec(originalKey.trim()) : null
  const root = key ? pitchOf(key[1]) : null
  const isMinor = key?.[2] === 'm'
  const flats = usesFlats(root, isMinor, semitones)

  let text = ''
  const chordRanges: Range[] = []

  const appendLine = (line: string) => {
    // Labels are blanked, not removed, so that token positions still match the original line.
    const masked = line.replace(LABEL, (label) => ' '.repeat(label.length))
    const tokens = [...masked.matchAll(TOKEN)].map((match) => ({ value: match[0], start: match.index }))
    const chords = tokens.map((token) => chordIn(token.value))
    const isChordLine =
      chords.some((chord) => chord !== null) &&
      tokens.every((token, index) => chords[index] !== null || MARK.test(token.value))
    if (!isChordLine) {
      text += line
      return
    }

    let copiedUntil = 0
    let drift = 0
    tokens.forEach((token, index) => {
      let gap = line.substring(copiedUntil, token.start)
      if (drift > 0) {
        // Absorb the extra characters with the following spaces, leaving at least one.
        const spaces = gap.length - gap.replace(/ +$/, '').length
        const removed = Math.min(drift, Math.max(spaces - 1, 0))
        gap = gap.slice(0, gap.length - removed)
        drift -= removed
      } else if (drift < 0 && gap.length > 0) {
        gap += ' '.repeat(-drift)
        drift = 0
      }
      text += gap

      const chord = chords[index]
      if (chord === null) {
        text += token.value
      } else {
        const name = semitones === 0 ? chord.value : transposeChord(chord.value, semitones, flats)
        text += token.value.slice(0, chord.start)
        chordRanges.push({ start: text.length, end: text.length + name.length })
        text += name
        text += token.value.slice(chord.end)
        drift += name.length - chord.value.length
      }
      copiedUntil = token.start + token.value.length
    })
    text += line.slice(copiedUntil)
  }

  splitLines(cleanChartText(content)).forEach((line, index) => {
    if (index > 0) text += '\n'
    appendLine(line)
  })

  const currentKey =
    root === null || semitones === 0 ? originalKey : noteName(root + semitones, flats) + (isMinor ? 'm' : '')
  return { text, chordRanges, currentKey }
}
