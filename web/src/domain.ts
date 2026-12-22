export interface Song {
  id: string
  title: string
  artist: string
  key: string | null
  content: string
  createdAt: number
}

export interface SetList {
  id: string
  title: string
  tags: string[]
  createdAt: number
  orderedSongIds: string[]
  songLabels: Record<string, string>
}
