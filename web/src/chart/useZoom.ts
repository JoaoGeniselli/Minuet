import { useState } from 'react'

const STORAGE_KEY = 'chartZoom'
export const DEFAULT_ZOOM = 100
const MIN_ZOOM = 60
const MAX_ZOOM = 200
const STEP = 10

function stored(): number {
  const value = Number(localStorage.getItem(STORAGE_KEY))
  return value >= MIN_ZOOM && value <= MAX_ZOOM ? value : DEFAULT_ZOOM
}

/** Chart zoom in percent, kept in this browser. */
export function useZoom() {
  const [zoom, setZoom] = useState(stored)
  const change = (delta: number) => {
    const next = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, zoom + delta))
    localStorage.setItem(STORAGE_KEY, String(next))
    setZoom(next)
  }
  return { zoom, zoomIn: () => change(STEP), zoomOut: () => change(-STEP) }
}
