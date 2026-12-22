import { BrowserRouter, Navigate, NavLink, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import { LoginPage } from './pages/LoginPage'
import { SetListsPage } from './pages/SetListsPage'
import { SongsPage } from './pages/SongsPage'

function Shell() {
  const { user, signOut } = useAuth()

  if (user === undefined) return <p className="center">Carregando…</p>
  if (user === null) return <LoginPage />

  return (
    <div className="shell">
      <header>
        <h1>Minuet</h1>
        <nav>
          <NavLink to="/songs">Músicas</NavLink>
          <NavLink to="/setlists">Setlists</NavLink>
        </nav>
        <button type="button" className="link" onClick={signOut}>Sair</button>
      </header>
      <main>
        <Routes>
          <Route path="/songs" element={<SongsPage key={user.uid} uid={user.uid} />} />
          <Route path="/setlists" element={<SetListsPage key={user.uid} uid={user.uid} />} />
          <Route path="*" element={<Navigate to="/songs" replace />} />
        </Routes>
      </main>
    </div>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Shell />
      </AuthProvider>
    </BrowserRouter>
  )
}
