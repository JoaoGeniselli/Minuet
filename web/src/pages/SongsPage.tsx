import { useMemo, useState } from 'react'
import { observeSongs } from '../data/subscriptions'
import { useObserved } from '../data/useObserved'
import type { Song } from '../domain'

export function SongsPage({ uid }: { uid: string }) {
  const songs = useObserved<Song[]>(uid, observeSongs)
  const [search, setSearch] = useState('')

  const visible = useMemo(() => {
    if (songs.status !== 'success') return []
    const term = search.trim().toLocaleLowerCase('pt-BR')
    return songs.data.filter(
      (song) => !term || `${song.title} ${song.artist}`.toLocaleLowerCase('pt-BR').includes(term),
    )
  }, [songs, search])

  if (songs.status === 'loading') return <p>Carregando…</p>
  if (songs.status === 'error') return <p role="alert" className="error">{songs.message}</p>

  return (
    <section>
      <input
        type="search"
        placeholder="Buscar por título ou artista"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
      />
      {visible.length === 0 ? (
        <p className="muted">{songs.data.length === 0 ? 'Nenhuma música ainda.' : 'Nenhum resultado.'}</p>
      ) : (
        <ul className="list">
          {visible.map((song) => (
            <li key={song.id}>
              <strong>{song.title}</strong>
              <span className="muted">{song.artist}</span>
              {song.key && <span className="badge">{song.key}</span>}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
