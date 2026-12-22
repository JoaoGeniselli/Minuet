import { useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { isValidKey, parseChordChartHeader } from '../chart/header'
import { useRepertoire } from '../data/RepertoireContext'
import { deleteSong, saveSong } from '../data/writes'
import { useAuth } from '../auth/AuthContext'
import type { Song } from '../domain'

const MIN_TITLE_LENGTH = 3

export function SongFormPage() {
  const { id } = useParams()
  const { songs } = useRepertoire()

  if (id === undefined) return <SongForm song={null} />
  if (songs.status === 'loading') return <p>Carregando…</p>
  if (songs.status === 'error') return <p role="alert" className="error">{songs.message}</p>
  const song = songs.data.find((candidate) => candidate.id === id)
  if (!song) return <p>Música não encontrada. <Link to="/songs">Voltar</Link></p>
  return <SongForm song={song} />
}

function SongForm({ song }: { song: Song | null }) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [content, setContent] = useState(song?.content ?? '')
  const [title, setTitle] = useState(song?.title ?? '')
  const [artist, setArtist] = useState(song?.artist ?? '')
  const [key, setKey] = useState(song?.key ?? '')
  const [titleError, setTitleError] = useState(false)
  const [keyError, setKeyError] = useState(false)
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState<string | null>(null)
  const detectedKey = useRef<string | null>(null)
  const pasted = useRef(false)

  const changeContent = (value: string) => {
    const isPaste = pasted.current
    pasted.current = false
    setContent(value)
    const header = parseChordChartHeader(value)

    // A key typed by the user is never overwritten, only an empty or previously detected one.
    if (header.key !== null && (key.trim() === '' || key === detectedKey.current)) {
      detectedKey.current = header.key
      setKey(header.key)
      setKeyError(false)
    }
    // Title and artist only on paste, so a half-typed header is not copied.
    if (isPaste && title.trim() === '' && header.title !== null) {
      setTitle(header.title)
      setTitleError(false)
    }
    if (isPaste && artist.trim() === '' && header.artist !== null) setArtist(header.artist)
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!user) return
    const invalidTitle = title.trim().length < MIN_TITLE_LENGTH
    const invalidKey = !isValidKey(key)
    setTitleError(invalidTitle)
    setKeyError(invalidKey)
    if (invalidTitle || invalidKey) return

    setBusy(true)
    setFailure(null)
    try {
      await saveSong(user.uid, song?.id ?? null, {
        title: title.trim(),
        artist: artist.trim(),
        key: key.trim(),
        content,
      })
      navigate(song ? `/songs/${song.id}` : '/songs')
    } catch {
      setFailure('Não foi possível salvar a música. Tente novamente.')
      setBusy(false)
    }
  }

  const remove = async () => {
    if (!user || !song || !window.confirm(`Excluir "${song.title}"?`)) return
    setBusy(true)
    try {
      await deleteSong(user.uid, song.id)
      navigate('/songs')
    } catch {
      setFailure('Não foi possível excluir a música. Tente novamente.')
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} className="stack">
      <h2>{song ? 'Editar música' : 'Nova música'}</h2>
      <label>
        Cifra
        <textarea
          className="chart-input"
          rows={20}
          wrap="off"
          spellCheck={false}
          placeholder="Cole aqui a cifra. Título, artista e tom são preenchidos automaticamente."
          value={content}
          onPaste={() => { pasted.current = true }}
          onChange={(e) => changeContent(e.target.value)}
        />
      </label>
      <div className="fields">
        <label>
          Título
          <input value={title} aria-invalid={titleError} onChange={(e) => { setTitle(e.target.value); setTitleError(false) }} />
          {titleError && <span className="error">Informe ao menos {MIN_TITLE_LENGTH} caracteres.</span>}
        </label>
        <label>
          Artista
          <input value={artist} onChange={(e) => setArtist(e.target.value)} />
        </label>
        <label>
          Tom
          <input
            value={key}
            aria-invalid={keyError}
            placeholder="C, F#, Bb, Am…"
            onChange={(e) => { detectedKey.current = null; setKey(e.target.value); setKeyError(false) }}
          />
          {keyError && <span className="error">Use uma nota de A a G, com # ou b e m para menor.</span>}
        </label>
      </div>
      {failure && <p role="alert" className="error">{failure}</p>}
      <div className="toolbar">
        <button type="submit" disabled={busy}>Salvar</button>
        <Link to={song ? `/songs/${song.id}` : '/songs'} className="button secondary">Cancelar</Link>
        {song && <button type="button" className="danger" disabled={busy} onClick={remove}>Excluir</button>}
      </div>
    </form>
  )
}
