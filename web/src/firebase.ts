import { initializeApp } from 'firebase/app'
import { connectAuthEmulator, getAuth } from 'firebase/auth'
import {
  connectFirestoreEmulator,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
} from 'firebase/firestore'

const useEmulators = import.meta.env.VITE_USE_EMULATORS === 'true'

// These values identify the project and are not secrets; access is enforced by the Firestore rules.
const app = initializeApp(
  useEmulators
    ? { apiKey: 'demo-key', projectId: 'demo-minuet', authDomain: 'demo-minuet.firebaseapp.com' }
    : {
        apiKey: 'AIzaSyA8Smbur3o5Do7Y_S9KsEP1C-Cb1J1anUY',
        authDomain: 'minuet-1f639.firebaseapp.com',
        projectId: 'minuet-1f639',
        storageBucket: 'minuet-1f639.firebasestorage.app',
        messagingSenderId: '252908056595',
        appId: '1:252908056595:web:ba0bedf567ea95fcb04fe6',
      },
)

export const auth = getAuth(app)

export const db = initializeFirestore(app, {
  localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }),
})

if (useEmulators) {
  connectAuthEmulator(auth, 'http://localhost:9099', { disableWarnings: true })
  connectFirestoreEmulator(db, 'localhost', 8080)
}
