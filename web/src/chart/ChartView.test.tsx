import { renderToStaticMarkup } from 'react-dom/server'
import { describe, expect, it } from 'vitest'
import { ChartView } from './ChartView'
import { transposeChordChart } from './transpose'

describe('ChartView', () => {
  it('highlights only the chords, in their columns', () => {
    const html = renderToStaticMarkup(<ChartView chart={transposeChordChart('  C    G\nE o céu', 'C', 2)} />)

    expect(html).toBe('<pre class="chart">  <span class="chord">D</span>    <span class="chord">A</span>\nE o céu</pre>')
  })
})
