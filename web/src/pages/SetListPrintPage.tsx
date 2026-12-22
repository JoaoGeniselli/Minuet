import { useMemo } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ChartView } from '../chart/ChartView'
import { buildSongbook } from '../chart/songbook'
import { useRepertoire } from '../data/RepertoireContext'

/** The set-list as printable pages: a cover with the index, then each song on its own page. */
export function SetListPrintPage() {
  const { id } = useParams()
  const { setLists, songs, adjustments } = useRepertoire()

  const setList = setLists.status === 'success' ? setLists.data.find((candidate) => candidate.id === id) : undefined
  const entries = useMemo(
    () => (setList && songs.status === 'success' ? buildSongbook(setList, songs.data, adjustments) : []),
    [setList, songs, adjustments],
  )

  if (setLists.status === 'loading' || songs.status === 'loading') return <p>Carregando…</p>
  if (!setList) return <p>Setlist não encontrado. <Link to="/setlists">Voltar</Link></p>

  return (
    <div className="songbook">
      <div className="toolbar no-print">
        <Link to={`/setlists/${setList.id}`} className="button secondary">Voltar</Link>
        <button type="button" onClick={() => window.print()}>Imprimir / salvar como PDF</button>
        <span className="muted">Em "Destino", escolha "Salvar como PDF". As músicas saem no tom que você escolheu.</span>
      </div>

      <section className="songbook-cover">
        <h1>{setList.title}</h1>
        <ol>
          {entries.map((entry) => (
            <li key={entry.id}>{entry.label ? `[${entry.label}] ` : ''}{entry.title}</li>
          ))}
        </ol>
      </section>

      {entries.map((entry) => (
        <section key={entry.id} className="songbook-page">
          <h2>{entry.title}</h2>
          {entry.label && <p className="songbook-label">[{entry.label}]</p>}
          <p className="songbook-details">
            {[entry.artist, entry.chart.currentKey ? `Tom: ${entry.chart.currentKey}` : '']
              .filter(Boolean)
              .join('  •  ')}
          </p>
          <ChartView chart={entry.chart} />
        </section>
      ))}
    </div>
  )
}
