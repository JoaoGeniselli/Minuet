import { Link } from 'react-router-dom'
import { useRepertoire } from '../data/RepertoireContext'

export function SetListsPage() {
  const { setLists } = useRepertoire()

  if (setLists.status === 'loading') return <p>Carregando…</p>
  if (setLists.status === 'error') return <p role="alert" className="error">{setLists.message}</p>

  return (
    <section className="stack">
      <div className="toolbar">
        <Link to="/setlists/new" className="button push">Novo setlist</Link>
      </div>
      {setLists.data.length === 0 ? (
        <p className="muted">Nenhum setlist ainda.</p>
      ) : (
        <ul className="list">
          {setLists.data.map((setList) => (
            <li key={setList.id}>
              <Link to={`/setlists/${setList.id}`}>{setList.title}</Link>
              <span className="muted">{setList.orderedSongIds.length} músicas</span>
              {setList.tags.map((tag) => (
                <span key={tag} className="badge">{tag}</span>
              ))}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
