import { describe, expect, it } from 'vitest'
import type { SetList, Song } from '../domain'
import { buildSongbook, withoutHeader } from './songbook'

const song = (id: string, title: string, content: string, key = 'C'): Song => ({
  id,
  title,
  artist: 'Artista',
  key,
  content,
  createdAt: 0,
})

const setList = (orderedSongIds: string[], songLabels: Record<string, string> = {}): SetList => ({
  id: 's',
  title: 'Missa',
  tags: [],
  createdAt: 0,
  orderedSongIds,
  songLabels,
})

describe('withoutHeader', () => {
  it('drops the pasted title, artist and key lines', () => {
    const s = song('a', 'Por Que Ele Vive', 'Por Que Ele Vive\nArtista\n\nTom: C\n\n  C  G\nLetra')
    expect(withoutHeader(s)).toBe('\n  C  G\nLetra')
  })

  it('keeps the content when the header is not the song title', () => {
    const s = song('a', 'Outro título', 'Algo\nTom: C\n  C')
    expect(withoutHeader(s)).toBe(s.content)
  })

  it('keeps the content without a key line', () => {
    const s = song('a', 'Título', '  C  G\nLetra')
    expect(withoutHeader(s)).toBe(s.content)
  })
})

describe('buildSongbook', () => {
  it('follows the set-list order, applies labels and per-song adjustments, and skips removed songs', () => {
    const songs = [song('a', 'A', '  C  G'), song('b', 'B', '  D  A', 'D')]

    const result = buildSongbook(setList(['b', 'gone', 'a'], { b: 'Entrada' }), songs, { a: 2 })

    expect(result.map((entry) => entry.title)).toEqual(['B', 'A'])
    expect(result[0].label).toBe('Entrada')
    expect(result[0].chart.text).toBe('  D  A')
    expect(result[1].chart.text).toBe('  D  A')
    expect(result[1].chart.currentKey).toBe('D')
  })
})
