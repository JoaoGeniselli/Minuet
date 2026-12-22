import { describe, expect, it } from 'vitest'
import { parseChordChartHeader as parse } from './header'

const none = { title: null, artist: null, key: null }

describe('parseChordChartHeader', () => {
  it('reads title, artist and key', () => {
    expect(parse('Por Que Ele Vive\nPadre Reginaldo Manzotti\n\nTom: C\n\n     D7  G')).toEqual({
      title: 'Por Que Ele Vive',
      artist: 'Padre Reginaldo Manzotti',
      key: 'C',
    })
  })

  it('reads minor, sharp and flat keys', () => {
    for (const key of ['Bm', 'F#', 'Bb', 'C#m']) expect(parse(`Tom: ${key}`).key).toBe(key)
  })

  it('ignores text after the key', () => {
    expect(parse('tom: G (forma dos acordes no tom de E)').key).toBe('G')
  })

  it('keeps the key case-sensitive', () => {
    expect(parse('Tom: c').key).toBeNull()
  })

  it('ignores unsupported key', () => {
    expect(parse('Tom: Cm7')).toEqual(none)
  })

  it('finds nothing without a key line', () => {
    expect(parse('Título\nArtista\n\nC  G')).toEqual(none)
  })

  it('does not guess title from an unknown header', () => {
    expect(parse('a\nb\nc\nTom: C')).toEqual({ ...none, key: 'C' })
  })

  it('handles title only and windows line breaks', () => {
    expect(parse('Título\r\n\r\nTom: Am\r\n')).toEqual({ title: 'Título', artist: null, key: 'Am' })
  })

  it('ignores invisible characters', () => {
    expect(parse('\u200BTítulo\n\u200B\n\u200BTom:\u00A0C')).toEqual({ title: 'Título', artist: null, key: 'C' })
  })
})
