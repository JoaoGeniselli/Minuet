import type { SetList, Song } from '../domain'
import { cleanChartText, splitLines } from './clean'
import { transposeChordChart, type ChordChart } from './transpose'

const KEY_ONLY_LINE = /^\s*[Tt][Oo][Mm]\s*:\s*\S+\s*$/
const MAX_HEADER_LINES = 2

/** The printed page shows its own title, artist and key, so the pasted ones are dropped. */
export function withoutHeader(song: Song): string {
  const lines = splitLines(cleanChartText(song.content))
  const keyIndex = lines.findIndex((line) => KEY_ONLY_LINE.test(line))
  if (keyIndex < 0) return song.content
  const header = lines
    .slice(0, keyIndex)
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
  const isHeader =
    header.length === 0 ||
    (header.length <= MAX_HEADER_LINES && header[0].toLowerCase() === song.title.trim().toLowerCase())
  return isHeader ? lines.slice(keyIndex + 1).join('\n') : song.content
}

export interface SongbookSong {
  id: string
  title: string
  artist: string
  label: string | null
  chart: ChordChart
}

/** The songs of a set-list in performance order, transposed to each user's own adjustment. */
export function buildSongbook(
  setList: SetList,
  songs: Song[],
  adjustments: Record<string, number>,
): SongbookSong[] {
  const byId = new Map(songs.map((song) => [song.id, song]))
  return setList.orderedSongIds.flatMap((id) => {
    const song = byId.get(id)
    if (!song) return []
    return [
      {
        id,
        title: song.title,
        artist: song.artist,
        label: setList.songLabels[id] ?? null,
        chart: transposeChordChart(withoutHeader(song), song.key, adjustments[id] ?? 0),
      },
    ]
  })
}
