import { useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { ChartView } from '../chart/ChartView'
import { transposeChordChart } from '../chart/transpose'
import { useZoom } from '../chart/useZoom'
import { useRepertoire } from '../data/RepertoireContext'
import { setTonalAdjustment } from '../data/writes'

const MAX_TONAL_ADJUSTMENT = 11

export function SongViewPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const { songs, adjustments } = useRepertoire()
  const { zoom, zoomIn, zoomOut } = useZoom()
  const [failure, setFailure] = useState<string | null>(null)

  const song = songs.status === 'success' ? songs.data.find((candidate) => candidate.id === id) : undefined
  const adjustment = (id && adjustments[id]) || 0
  const chart = useMemo(
    () => (song ? transposeChordChart(song.content, song.key, adjustment) : null),
    [song, adjustment],
  )

  if (songs.status === 'loading') return <p>Carregando…</p>
  if (songs.status === 'error') return <p role="alert" className="error">{songs.message}</p>
  if (!song || !chart || !user) return <p>Música não encontrada. <Link to="/songs">Voltar</Link></p>

  // The adjustment shows up right away: Firestore reports local writes before the server confirms them.
  const change = async (next: number) => {
    const bounded = Math.min(MAX_TONAL_ADJUSTMENT, Math.max(-MAX_TONAL_ADJUSTMENT, next))
    if (bounded === adjustment) return
    setFailure(null)
    try {
      await setTonalAdjustment(user.uid, song.id, bounded)
    } catch {
      setFailure('Não foi possível salvar o tom.')
    }
  }

  return (
    <article className="stack">
      <div className="toolbar">
        <div>
          <h2>{song.title}</h2>
          <span className="muted">{song.artist}</span>
        </div>
        <Link to={`/songs/${song.id}/edit`} className="button secondary push">Editar</Link>
      </div>

      <div className="toolbar controls">
        <span>Tom: <strong>{chart.currentKey ?? '—'}</strong></span>
        <button type="button" className="secondary" aria-label="Baixar um semitom" onClick={() => change(adjustment - 1)}>−</button>
        <span className="muted">{adjustment > 0 ? `+${adjustment}` : adjustment}</span>
        <button type="button" className="secondary" aria-label="Subir um semitom" onClick={() => change(adjustment + 1)}>+</button>
        <button type="button" className="link" disabled={adjustment === 0} onClick={() => change(0)}>Tom original</button>
        <span className="push" />
        <button type="button" className="secondary" aria-label="Diminuir a letra" onClick={zoomOut}>A−</button>
        <span className="muted">{zoom}%</span>
        <button type="button" className="secondary" aria-label="Aumentar a letra" onClick={zoomIn}>A+</button>
      </div>
      {failure && <p role="alert" className="error">{failure}</p>}

      <ChartView chart={chart} fontSize={`${zoom / 100}rem`} />
    </article>
  )
}
