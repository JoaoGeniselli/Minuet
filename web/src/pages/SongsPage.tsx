import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useRepertoire } from '../data/RepertoireContext'

export function SongsPage() {
  const { songs } = useRepertoire()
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
    <section className="stack">
      <div className="toolbar">
        <input
          type="search"
          placeholder="Buscar por título ou artista"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <Link to="/songs/new" className="button">Nova música</Link>
      </div>
      {visible.length === 0 ? (
        <p className="muted">{songs.data.length === 0 ? 'Nenhuma música ainda.' : 'Nenhum resultado.'}</p>
      ) : (
        <ul className="list">
          {visible.map((song) => (
            <li key={song.id}>
              <Link to={`/songs/${song.id}/edit`}>{song.title}</Link>
              <span className="muted">{song.artist}</span>
              {song.key && <span className="badge">{song.key}</span>}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
