import { observeSetLists } from '../data/subscriptions'
import { useObserved } from '../data/useObserved'
import type { SetList } from '../domain'

export function SetListsPage({ uid }: { uid: string }) {
  const setLists = useObserved<SetList[]>(uid, observeSetLists)

  if (setLists.status === 'loading') return <p>Carregando…</p>
  if (setLists.status === 'error') return <p role="alert" className="error">{setLists.message}</p>
  if (setLists.data.length === 0) return <p className="muted">Nenhum setlist ainda.</p>

  return (
    <ul className="list">
      {setLists.data.map((setList) => (
        <li key={setList.id}>
          <strong>{setList.title}</strong>
          <span className="muted">{setList.orderedSongIds.length} músicas</span>
          {setList.tags.map((tag) => (
            <span key={tag} className="badge">{tag}</span>
          ))}
        </li>
      ))}
    </ul>
  )
}
