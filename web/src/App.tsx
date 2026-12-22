import { BrowserRouter, Navigate, NavLink, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import { useEmulators } from './firebase'
import { RepertoireProvider } from './data/RepertoireContext'
import { LoginPage } from './pages/LoginPage'
import { SetListFormPage } from './pages/SetListFormPage'
import { SetListPrintPage } from './pages/SetListPrintPage'
import { SetListsPage } from './pages/SetListsPage'
import { SetListViewPage } from './pages/SetListViewPage'
import { SongFormPage } from './pages/SongFormPage'
import { SongViewPage } from './pages/SongViewPage'
import { SongsPage } from './pages/SongsPage'

function EmulatorNotice() {
  return useEmulators ? (
    <p className="emulator-notice no-print">
      Modo emulador: os dados e usuários são locais, não os do projeto real.
    </p>
  ) : null
}

function Shell() {
  const { user, signOut } = useAuth()

  if (user === undefined) return <p className="center">Carregando…</p>
  if (user === null) {
    return (
      <>
        <EmulatorNotice />
        <LoginPage />
      </>
    )
  }

  return (
    <div className="shell">
      <EmulatorNotice />
      <header className="no-print">
        <h1>Minuet</h1>
        <nav>
          <NavLink to="/songs">Músicas</NavLink>
          <NavLink to="/setlists">Setlists</NavLink>
        </nav>
        <button type="button" className="link" onClick={signOut}>Sair</button>
      </header>
      <RepertoireProvider key={user.uid} uid={user.uid}>
        <main>
          <Routes>
            <Route path="/songs" element={<SongsPage />} />
            <Route path="/songs/new" element={<SongFormPage />} />
            <Route path="/songs/:id" element={<SongViewPage />} />
            <Route path="/songs/:id/edit" element={<SongFormPage />} />
            <Route path="/setlists" element={<SetListsPage />} />
            <Route path="/setlists/new" element={<SetListFormPage />} />
            <Route path="/setlists/:id" element={<SetListViewPage />} />
            <Route path="/setlists/:id/edit" element={<SetListFormPage />} />
            <Route path="/setlists/:id/print" element={<SetListPrintPage />} />
            <Route path="*" element={<Navigate to="/songs" replace />} />
          </Routes>
        </main>
      </RepertoireProvider>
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
