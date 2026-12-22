import type { DocumentData } from 'firebase/firestore'
import type { SetList, Song } from '../domain'

export const Collections = {
  songs: 'songs',
  setLists: 'setlists',
  users: 'users',
  songPrefs: 'songPrefs',
} as const

const str = (value: unknown): string => (typeof value === 'string' ? value : '')

const strings = (value: unknown): string[] =>
  Array.isArray(value) ? value.filter((item): item is string => typeof item === 'string') : []

export function songFromDoc(id: string, data: DocumentData): Song {
  return {
    id,
    title: str(data.title),
    artist: str(data.artist),
    key: typeof data.key === 'string' ? data.key : null,
    content: str(data.content),
    createdAt: typeof data.createdAt === 'number' ? data.createdAt : 0,
  }
}

export function setListFromDoc(id: string, data: DocumentData): SetList {
  const labels: Record<string, string> = {}
  if (data.songLabels && typeof data.songLabels === 'object') {
    for (const [songId, label] of Object.entries(data.songLabels)) {
      if (typeof label === 'string') labels[songId] = label
    }
  }
  return {
    id,
    title: str(data.title),
    tags: strings(data.tags),
    createdAt: typeof data.createdAt === 'number' ? data.createdAt : 0,
    orderedSongIds: strings(data.orderedSongIds),
    songLabels: labels,
  }
}
