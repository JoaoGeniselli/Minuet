import { createUserWithEmailAndPassword } from 'firebase/auth'
import { doc, getDoc } from 'firebase/firestore'
import { describe, expect, it } from 'vitest'
import { auth, db } from '../firebase'
import { deleteSetList, deleteSong, saveSetList, saveSong, setTonalAdjustment } from './writes'

async function newUser(): Promise<string> {
  const email = `${crypto.randomUUID()}@test.dev`
  return (await createUserWithEmailAndPassword(auth, email, '123456')).user.uid
}

describe('writes against the Firestore rules', () => {
  it('creates, updates and deletes a song, keeping owner and members', async () => {
    const uid = await newUser()
    const id = await saveSong(uid, null, { title: 'Teste', artist: 'X', key: 'C', content: 'C G' })

    await saveSong(uid, id, { title: 'Teste 2', artist: 'X', key: 'D', content: 'D A' })
    const data = (await getDoc(doc(db, 'songs', id))).data()
    expect(data).toMatchObject({ title: 'Teste 2', key: 'D', ownerId: uid, memberIds: [uid] })
    expect(typeof data?.createdAt).toBe('number')

    await setTonalAdjustment(uid, id, 2)
    expect((await getDoc(doc(db, 'users', uid, 'songPrefs', id))).data()).toEqual({ tonalAdjustment: 2 })

    await deleteSong(uid, id)
    expect((await getDoc(doc(db, 'users', uid, 'songPrefs', id))).exists()).toBe(false)
  })

  it('creates, updates and deletes a set-list, dropping removed labels', async () => {
    const uid = await newUser()
    const id = await saveSetList(uid, null, {
      title: 'Missa',
      tags: ['domingo'],
      orderedSongIds: ['a', 'b'],
      songLabels: { a: 'Entrada', b: 'Final' },
    })

    await saveSetList(uid, id, { title: 'Missa', tags: [], orderedSongIds: ['a'], songLabels: { a: 'Entrada' } })
    expect((await getDoc(doc(db, 'setlists', id))).data()).toMatchObject({
      orderedSongIds: ['a'],
      songLabels: { a: 'Entrada' },
      ownerId: uid,
      memberIds: [uid],
    })

    // Reading a deleted document is denied by the rules, so success of the delete itself is the check.
    await expect(deleteSetList(id)).resolves.toBeUndefined()
  })

  it("cannot change someone else's song", async () => {
    const owner = await newUser()
    const id = await saveSong(owner, null, { title: 'Dele', artist: '', key: 'C', content: '' })
    const other = await newUser()

    await expect(saveSong(other, id, { title: 'Meu', artist: '', key: 'C', content: '' })).rejects.toThrow()
  })
})
