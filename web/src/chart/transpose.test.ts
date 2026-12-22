import { describe, expect, it } from 'vitest'
import { transposeChordChart as transpose } from './transpose'

const chords = (content: string): string[] => {
  const chart = transpose(content, 'C', 0)
  return chart.chordRanges.map((range) => chart.text.slice(range.start, range.end))
}

describe('transposeChordChart', () => {
  it('finds chords only in chord lines', () => {
    const content = '     D7  G  G7           C   C#º\nE verei então    um céu de luz\n      G    Em     Am  '
    expect(chords(content)).toEqual(['D7', 'G', 'G7', 'C', 'C#º', 'G', 'Em', 'Am'])
  })

  it('finds complex chords, labels and repeat marks', () => {
    const content = '[Intro] C7M  G/B  A4/7  Cm7(b5)  D7/9\nRefrão: ( F#m  Bb  Eº ) 2x\nTom: C'
    expect(chords(content)).toEqual(['C7M', 'G/B', 'A4/7', 'Cm7(b5)', 'D7/9', 'F#m', 'Bb', 'Eº', 'C'])
  })

  it('keeps the text with zero semitones', () => {
    const content = 'A#  Db\nletra'
    expect(transpose(content, 'C', 0).text).toBe(content)
  })

  it('keeps chords in their columns when names grow or shrink', () => {
    expect(transpose('C   F   C', 'C', 1).text).toBe('C#  F#  C#')
    expect(transpose('C#  F#  C#', 'C#', -1).text).toBe('C   F   C')
  })

  it('keeps at least one space between chords', () => {
    expect(transpose('C F', 'C', 1).text).toBe('C# F#')
  })

  it('spells with flats or sharps according to the target key', () => {
    const flat = transpose('C  G/B  F', 'C', 3)
    const sharp = transpose('C  G/B  F', 'C', 2)
    expect(flat.text).toBe('Eb Bb/D Ab')
    expect(flat.currentKey).toBe('Eb')
    expect(sharp.text).toBe('D  A/C# G')
  })

  it('spells a minor key like its relative major', () => {
    const chart = transpose('Am  E7', 'Am', -2)
    expect(chart.text).toBe('Gm  D7')
    expect(chart.currentKey).toBe('Gm')
    expect(transpose('Am', 'Am', 5).currentKey).toBe('Dm')
  })

  it('leaves lyrics untouched and ranges follow the new text', () => {
    const chart = transpose('Tom: C\n\n  C    G\nE o céu', 'C', 1)
    expect(chart.text).toBe('Tom: C#\n\n  C#   G#\nE o céu')
    expect(chart.chordRanges.map((range) => chart.text.slice(range.start, range.end))).toEqual(['C#', 'C#', 'G#'])
  })

  it('transposes charts copied with invisible characters', () => {
    const content = '\u200B     D7  G\n\u200BDeus enviou\n\u200B\u00A0\u00A0C\u00A0\u00A0Am'
    expect(transpose(content, 'C', 2).text).toBe('     E7  A\nDeus enviou\n  D  Bm')
  })
})
