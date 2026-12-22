import { createContext, useContext, type ReactNode } from 'react'
import type { SetList, Song } from '../domain'
import { observeAdjustments, observeSetLists, observeSongs } from './subscriptions'
import { useObserved, type Observed } from './useObserved'

interface Repertoire {
  songs: Observed<Song[]>
  setLists: Observed<SetList[]>
  /** Tonal adjustment of each song for the signed-in user; songs without an entry are at 0. */
  adjustments: Record<string, number>
}

const RepertoireContext = createContext<Repertoire | null>(null)

/** Subscribes once per signed-in user, so every screen shares the same live data. */
export function RepertoireProvider({ uid, children }: { uid: string; children: ReactNode }) {
  const songs = useObserved<Song[]>(uid, observeSongs)
  const setLists = useObserved<SetList[]>(uid, observeSetLists)
  const adjustments = useObserved<Record<string, number>>(uid, observeAdjustments)

  const value: Repertoire = {
    songs,
    setLists,
    adjustments: adjustments.status === 'success' ? adjustments.data : {},
  }
  return <RepertoireContext value={value}>{children}</RepertoireContext>
}

export function useRepertoire(): Repertoire {
  const value = useContext(RepertoireContext)
  if (!value) throw new Error('useRepertoire must be used inside RepertoireProvider')
  return value
}
