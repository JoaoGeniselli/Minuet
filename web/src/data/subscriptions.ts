import { collection, onSnapshot, query, where } from 'firebase/firestore'
import { db } from '../firebase'
import type { SetList, Song } from '../domain'
import { Collections, setListFromDoc, songFromDoc } from './documents'

type Unsubscribe = () => void

function observe<T>(
  collectionName: string,
  uid: string,
  map: (id: string, data: Record<string, unknown>) => T,
  onData: (items: T[]) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  // Sorting happens on the client: ordering together with array-contains would need a composite index.
  const q = query(collection(db, collectionName), where('memberIds', 'array-contains', uid))
  return onSnapshot(
    q,
    (snapshot) => onData(snapshot.docs.map((doc) => map(doc.id, doc.data()))),
    onError,
  )
}

const byTitle = (a: { title: string }, b: { title: string }) =>
  a.title.localeCompare(b.title, 'pt-BR', { sensitivity: 'base' })

export const observeSongs = (
  uid: string,
  onData: (songs: Song[]) => void,
  onError: (error: Error) => void,
): Unsubscribe =>
  observe(Collections.songs, uid, songFromDoc, (songs) => onData(songs.sort(byTitle)), onError)

export const observeSetLists = (
  uid: string,
  onData: (setLists: SetList[]) => void,
  onError: (error: Error) => void,
): Unsubscribe =>
  observe(Collections.setLists, uid, setListFromDoc, (lists) => onData(lists.sort(byTitle)), onError)

/** The user's own tonal adjustment of each song, keyed by song id. */
export function observeAdjustments(
  uid: string,
  onData: (adjustments: Record<string, number>) => void,
  onError: (error: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, Collections.users, uid, Collections.songPrefs),
    (snapshot) => {
      const adjustments: Record<string, number> = {}
      snapshot.docs.forEach((doc) => {
        const value = doc.data().tonalAdjustment
        if (typeof value === 'number') adjustments[doc.id] = value
      })
      onData(adjustments)
    },
    onError,
  )
}
