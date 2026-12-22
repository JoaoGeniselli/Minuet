import { useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { useRepertoire } from '../data/RepertoireContext'
import { deleteSetList, saveSetList } from '../data/writes'
import type { SetList, Song } from '../domain'

export function SetListFormPage() {
  const { id } = useParams()
  const { setLists, songs } = useRepertoire()

  if (setLists.status === 'loading' || songs.status === 'loading') return <p>Carregando…</p>
  if (setLists.status === 'error') return <p role="alert" className="error">{setLists.message}</p>
  if (songs.status === 'error') return <p role="alert" className="error">{songs.message}</p>
  if (id === undefined) return <SetListForm setList={null} songs={songs.data} suggestions={suggestionsFrom(setLists.data)} />
  const setList = setLists.data.find((candidate) => candidate.id === id)
  if (!setList) return <p>Setlist não encontrado. <Link to="/setlists">Voltar</Link></p>
  return <SetListForm setList={setList} songs={songs.data} suggestions={suggestionsFrom(setLists.data)} />
}

/** Labels already used in any set-list, to be reused. */
const suggestionsFrom = (setLists: SetList[]): string[] =>
  [...new Map(setLists.flatMap((s) => Object.values(s.songLabels)).map((label) => [label.toLowerCase(), label]))]
    .map(([, label]) => label)
    .sort((a, b) => a.localeCompare(b, 'pt-BR', { sensitivity: 'base' }))

function move(ids: string[], fromId: string, toId: string): string[] {
  const from = ids.indexOf(fromId)
  const to = ids.indexOf(toId)
  if (from === -1 || to === -1 || from === to) return ids
  const next = [...ids]
  next.splice(to, 0, next.splice(from, 1)[0])
  return next
}

interface FormProps {
  setList: SetList | null
  songs: Song[]
  suggestions: string[]
}

function SetListForm({ setList, songs, suggestions }: FormProps) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [title, setTitle] = useState(setList?.title ?? '')
  const [tagsText, setTagsText] = useState(setList?.tags.join(', ') ?? '')
  const [orderedIds, setOrderedIds] = useState(setList?.orderedSongIds ?? [])
  const [labels, setLabels] = useState(setList?.songLabels ?? {})
  const [titleError, setTitleError] = useState(false)
  const [pickerOpen, setPickerOpen] = useState(false)
  const [picked, setPicked] = useState<Set<string>>(new Set())
  const [search, setSearch] = useState('')
  const [dragging, setDragging] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState<string | null>(null)

  const byId = useMemo(() => new Map(songs.map((song) => [song.id, song])), [songs])
  const candidates = useMemo(() => {
    const term = search.trim().toLocaleLowerCase('pt-BR')
    return songs.filter(
      (song) =>
        !orderedIds.includes(song.id) &&
        (!term || `${song.title} ${song.artist}`.toLocaleLowerCase('pt-BR').includes(term)),
    )
  }, [songs, orderedIds, search])

  const setLabel = (songId: string, value: string) =>
    setLabels((current) => {
      const { [songId]: _removed, ...rest } = current
      void _removed
      return value.trim() ? { ...rest, [songId]: value } : rest
    })

  const remove = (songId: string) => {
    setOrderedIds((ids) => ids.filter((id) => id !== songId))
    setLabel(songId, '')
  }

  const togglePicked = (songId: string) =>
    setPicked((current) => {
      const next = new Set(current)
      if (!next.delete(songId)) next.add(songId)
      return next
    })

  const confirmPicker = () => {
    // Songs are added in the order of the repertoire list, not in the order they were ticked.
    const added = songs.filter((song) => picked.has(song.id) && !orderedIds.includes(song.id)).map((s) => s.id)
    setOrderedIds((ids) => [...ids, ...added])
    closePicker()
  }

  const closePicker = () => {
    setPickerOpen(false)
    setPicked(new Set())
    setSearch('')
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!user) return
    if (!title.trim()) {
      setTitleError(true)
      return
    }
    setBusy(true)
    setFailure(null)
    try {
      const savedId = await saveSetList(user.uid, setList?.id ?? null, {
        title: title.trim(),
        tags: tagsText.split(',').map((tag) => tag.trim()).filter(Boolean),
        orderedSongIds: orderedIds,
        songLabels: Object.fromEntries(
          Object.entries(labels).filter(([songId]) => orderedIds.includes(songId)).map(([k, v]) => [k, v.trim()]),
        ),
      })
      navigate(`/setlists/${savedId}`)
    } catch {
      setFailure('Não foi possível salvar o setlist. Tente novamente.')
      setBusy(false)
    }
  }

  const removeSetList = async () => {
    if (!setList || !window.confirm(`Excluir "${setList.title}"?`)) return
    setBusy(true)
    try {
      await deleteSetList(setList.id)
      navigate('/setlists')
    } catch {
      setFailure('Não foi possível excluir o setlist. Tente novamente.')
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} className="stack">
      <h2>{setList ? 'Editar setlist' : 'Novo setlist'}</h2>
      <div className="fields two">
        <label>
          Título
          <input value={title} aria-invalid={titleError} onChange={(e) => { setTitle(e.target.value); setTitleError(false) }} />
          {titleError && <span className="error">Informe o título.</span>}
        </label>
        <label>
          Tags (separadas por vírgula)
          <input value={tagsText} onChange={(e) => setTagsText(e.target.value)} />
        </label>
      </div>

      <datalist id="label-suggestions">
        {suggestions.map((label) => <option key={label} value={label} />)}
      </datalist>

      <div className="toolbar">
        <h3>Músicas ({orderedIds.length})</h3>
        <button type="button" className="secondary push" onClick={() => setPickerOpen(true)}>Adicionar músicas</button>
      </div>

      {orderedIds.length === 0 ? (
        <p className="muted">Nenhuma música ainda.</p>
      ) : (
        <ol className="list numbered">
          {orderedIds.map((songId, index) => {
            const song = byId.get(songId)
            return (
              <li
                key={songId}
                draggable
                className={dragging === songId ? 'dragging' : undefined}
                onDragStart={() => setDragging(songId)}
                onDragEnd={() => setDragging(null)}
                onDragOver={(e) => e.preventDefault()}
                onDrop={() => { if (dragging) setOrderedIds((ids) => move(ids, dragging, songId)); setDragging(null) }}
              >
                <span className="grip" aria-hidden="true">⠿</span>
                <span className="grow">
                  {song ? song.title : <span className="muted">Música removida</span>}
                  {song && <span className="muted"> — {song.artist}</span>}
                </span>
                <input
                  className="label-input"
                  list="label-suggestions"
                  placeholder="Marcação (ex.: Entrada)"
                  aria-label={`Marcação de ${song?.title ?? 'música removida'}`}
                  value={labels[songId] ?? ''}
                  onChange={(e) => setLabel(songId, e.target.value)}
                />
                <button type="button" className="secondary" aria-label="Mover para cima" disabled={index === 0}
                  onClick={() => setOrderedIds((ids) => move(ids, songId, ids[index - 1]))}>↑</button>
                <button type="button" className="secondary" aria-label="Mover para baixo" disabled={index === orderedIds.length - 1}
                  onClick={() => setOrderedIds((ids) => move(ids, songId, ids[index + 1]))}>↓</button>
                <button type="button" className="secondary" aria-label="Remover do setlist" onClick={() => remove(songId)}>✕</button>
              </li>
            )
          })}
        </ol>
      )}

      {pickerOpen && (
        <div className="picker card-box">
          <input type="search" placeholder="Buscar música" autoFocus value={search} onChange={(e) => setSearch(e.target.value)} />
          <ul className="list picker-list">
            {candidates.length === 0 && <li className="muted">Nenhuma música disponível.</li>}
            {candidates.map((song) => (
              <li key={song.id}>
                <label className="inline">
                  <input type="checkbox" checked={picked.has(song.id)} onChange={() => togglePicked(song.id)} />
                  {song.title} <span className="muted">{song.artist}</span>
                </label>
              </li>
            ))}
          </ul>
          <div className="toolbar">
            <button type="button" disabled={picked.size === 0} onClick={confirmPicker}>Adicionar ({picked.size})</button>
            <button type="button" className="secondary" onClick={closePicker}>Cancelar</button>
          </div>
        </div>
      )}

      {failure && <p role="alert" className="error">{failure}</p>}
      <div className="toolbar">
        <button type="submit" disabled={busy}>Salvar</button>
        <Link to={setList ? `/setlists/${setList.id}` : '/setlists'} className="button secondary">Cancelar</Link>
        {setList && <button type="button" className="danger" disabled={busy} onClick={removeSetList}>Excluir</button>}
      </div>
    </form>
  )
}
