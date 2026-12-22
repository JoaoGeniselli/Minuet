import { collection, deleteDoc, doc, setDoc, updateDoc, writeBatch } from 'firebase/firestore'
import { db } from '../firebase'
import type { SetList, Song } from '../domain'
import { Collections } from './documents'

export type SongFields = Pick<Song, 'title' | 'artist' | 'key' | 'content'>
export type SetListFields = Pick<SetList, 'title' | 'tags' | 'orderedSongIds' | 'songLabels'>

/** A new document belongs to whoever creates it and is not shared with anyone (see firestore.rules). */
const ownership = (uid: string) => ({ ownerId: uid, memberIds: [uid] })

async function save(collectionName: string, uid: string, id: string | null, fields: object): Promise<string> {
  if (id === null) {
    const created = doc(collection(db, collectionName))
    await setDoc(created, { ...fields, createdAt: Date.now(), ...ownership(uid) })
    return created.id
  }
  // Only the given fields change: owner and members stay as they are.
  await updateDoc(doc(db, collectionName, id), { ...fields })
  return id
}

/** Creates the song when [id] is null; returns the song id. */
export const saveSong = (uid: string, id: string | null, fields: SongFields): Promise<string> =>
  save(Collections.songs, uid, id, fields)

export async function deleteSong(uid: string, id: string): Promise<void> {
  const batch = writeBatch(db)
  batch.delete(doc(db, Collections.songs, id))
  batch.delete(doc(db, Collections.users, uid, Collections.songPrefs, id))
  await batch.commit()
}

export const setTonalAdjustment = (uid: string, songId: string, tonalAdjustment: number): Promise<void> =>
  setDoc(doc(db, Collections.users, uid, Collections.songPrefs, songId), { tonalAdjustment })

/** Creates the set-list when [id] is null; returns the set-list id. */
export const saveSetList = (uid: string, id: string | null, fields: SetListFields): Promise<string> =>
  save(Collections.setLists, uid, id, fields)

export const deleteSetList = (id: string): Promise<void> => deleteDoc(doc(db, Collections.setLists, id))
