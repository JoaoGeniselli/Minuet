import { useState, type FormEvent } from 'react'
import { useAuth } from '../auth/AuthContext'

export function LoginPage() {
  const { signIn, sendPasswordReset } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setInfo(null)
    setError(await signIn(email.trim(), password))
    setBusy(false)
  }

  const resetPassword = async () => {
    if (!email.trim()) {
      setError('Informe seu e-mail para redefinir a senha.')
      return
    }
    setBusy(true)
    const failure = await sendPasswordReset(email.trim())
    setError(failure)
    setInfo(failure ? null : 'Enviamos um e-mail para redefinir sua senha.')
    setBusy(false)
  }

  return (
    <main className="login">
      <form onSubmit={submit} className="card">
        <h1>Minuet</h1>
        <label>
          E-mail
          <input type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Senha
          <input
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        {error && <p role="alert" className="error">{error}</p>}
        {info && <p role="status">{info}</p>}
        <button type="submit" disabled={busy}>Entrar</button>
        <button type="button" className="link" disabled={busy} onClick={resetPassword}>
          Esqueci a senha
        </button>
      </form>
    </main>
  )
}
