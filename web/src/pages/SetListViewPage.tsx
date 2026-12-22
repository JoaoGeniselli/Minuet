import { Link, useParams } from 'react-router-dom'
import { useRepertoire } from '../data/RepertoireContext'

export function SetListViewPage() {
  const { id } = useParams()
  const { setLists, songs } = useRepertoire()

  if (setLists.status === 'loading' || songs.status === 'loading') return <p>Carregando…</p>
  if (setLists.status === 'error') return <p role="alert" className="error">{setLists.message}</p>
  if (songs.status === 'error') return <p role="alert" className="error">{songs.message}</p>
  const setList = setLists.data.find((candidate) => candidate.id === id)
  if (!setList) return <p>Setlist não encontrado. <Link to="/setlists">Voltar</Link></p>

  const byId = new Map(songs.data.map((song) => [song.id, song]))

  return (
    <article className="stack">
      <div className="toolbar">
        <div>
          <h2>{setList.title}</h2>
          {setList.tags.map((tag) => (
            <span key={tag} className="badge">{tag}</span>
          ))}
        </div>
        <span className="push" />
        <Link to={`/setlists/${setList.id}/print`} className="button secondary">Imprimir / PDF</Link>
        <Link to={`/setlists/${setList.id}/edit`} className="button secondary">Editar</Link>
      </div>
      {setList.orderedSongIds.length === 0 ? (
        <p className="muted">Nenhuma música neste setlist.</p>
      ) : (
        <ol className="list numbered">
          {setList.orderedSongIds.map((songId) => {
            const song = byId.get(songId)
            const label = setList.songLabels[songId]
            return (
              <li key={songId}>
                {song ? <Link to={`/songs/${songId}`}>{song.title}</Link> : <span className="muted">Música removida</span>}
                {song && <span className="muted">{song.artist}</span>}
                {label && <span className="badge">{label}</span>}
              </li>
            )
          })}
        </ol>
      )}
    </article>
  )
}
