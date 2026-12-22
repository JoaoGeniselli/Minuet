import type { ChordChart } from './transpose'

/** The chart in monospace, with each chord highlighted so it can be told apart from the lyrics. */
export function ChartView({ chart, fontSize }: { chart: ChordChart; fontSize?: string }) {
  const parts: React.ReactNode[] = []
  let cursor = 0
  chart.chordRanges.forEach((range, index) => {
    if (range.start > cursor) parts.push(chart.text.slice(cursor, range.start))
    parts.push(
      <span key={index} className="chord">
        {chart.text.slice(range.start, range.end)}
      </span>,
    )
    cursor = range.end
  })
  parts.push(chart.text.slice(cursor))
  return (
    <pre className="chart" style={fontSize ? { fontSize } : undefined}>
      {parts}
    </pre>
  )
}
