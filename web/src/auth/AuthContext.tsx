import {
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut as firebaseSignOut,
  type User,
} from 'firebase/auth'
import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { auth } from '../firebase'
import { toAuthMessage } from './authErrors'

interface AuthValue {
  /** `undefined` while the initial state is being resolved. */
  user: User | null | undefined
  signIn: (email: string, password: string) => Promise<string | null>
  sendPasswordReset: (email: string) => Promise<string | null>
  signOut: () => Promise<void>
}

const AuthContext = createContext<AuthValue | null>(null)

async function attempt(block: () => Promise<unknown>): Promise<string | null> {
  try {
    await block()
    return null
  } catch (error) {
    return toAuthMessage(error)
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null | undefined>(undefined)

  useEffect(() => onAuthStateChanged(auth, setUser), [])

  const value = useMemo<AuthValue>(
    () => ({
      user,
      signIn: (email, password) => attempt(() => signInWithEmailAndPassword(auth, email, password)),
      sendPasswordReset: (email) => attempt(() => sendPasswordResetEmail(auth, email)),
      signOut: () => firebaseSignOut(auth),
    }),
    [user],
  )

  return <AuthContext value={value}>{children}</AuthContext>
}

export function useAuth(): AuthValue {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used inside AuthProvider')
  return value
}
