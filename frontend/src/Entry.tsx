import { ArrowLeft, ArrowRight, Link2, UserRound, UsersRound } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { api, errorMessage, isUserId, type Account } from './api'
import { Avatar, Brand } from './ui'

export function Entry({ accounts, inviteCode, onSelect, onBack }: {
  accounts: Account[]
  inviteCode: string
  onSelect: (account: Account) => void
  onBack?: () => void
}) {
  const [mode, setMode] = useState<'register' | 'existing'>('register')
  const [login, setLogin] = useState('')
  const [userId, setUserId] = useState('')
  const [code, setCode] = useState(inviteCode)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  function changeMode(value: typeof mode) {
    setMode(value)
    setError('')
  }

  async function enter(task: () => Promise<Account>) {
    setError('')
    setBusy(true)
    try {
      onSelect(await task())
    } catch (problem) {
      setError(errorMessage(problem))
    } finally {
      setBusy(false)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (mode === 'existing') {
      const id = userId.trim()
      if (!isUserId(id)) {
        setError('Введите ID пользователя в формате UUID.')
        return
      }
      void enter(() => api.me(id))
      return
    }

    const normalizedLogin = login.trim()
    const normalizedCode = code.trim().toUpperCase()
    if (!normalizedLogin) {
      setError('Введите логин.')
      return
    }
    if (normalizedCode && !/^[A-Z0-9]{8}$/.test(normalizedCode)) {
      setError('Код приглашения должен содержать 8 латинских букв или цифр.')
      return
    }
    void enter(async () => {
      const user = await api.register(normalizedLogin, normalizedCode)
      return { id: user.id, login: normalizedLogin }
    })
  }

  return <main className="entry">
    <div className="entry-main">
      <header className="entry-header">
        <Brand />
        {onBack && <button className="text-link" type="button" onClick={onBack} disabled={busy}>
          <ArrowLeft size={16} />Вернуться
        </button>}
      </header>
      <div className="entry-content">
        <div className="entry-heading">
          <h1>{mode === 'existing' ? 'Вход в профиль'
            : inviteCode ? 'Регистрация по приглашению' : 'Друзья и приглашения'}</h1>
          <p>{mode === 'register'
            ? 'Создайте профиль, чтобы приглашать знакомых и добавлять их в друзья.'
            : accounts.length ? 'Введите свой ID или выберите один из сохранённых профилей.'
              : 'Введите ID своего профиля.'}</p>
        </div>
        <div className="segmented" aria-label="Способ входа">
          <button type="button" aria-pressed={mode === 'register'} disabled={busy}
            onClick={() => changeMode('register')}>Регистрация</button>
          <button type="button" aria-pressed={mode === 'existing'} disabled={busy}
            onClick={() => changeMode('existing')}>Вход по ID</button>
        </div>
        <form className="stack-form" onSubmit={submit}>
          {mode === 'register' ? <>
            <label>Логин
              <input required name="login" autoComplete="username" placeholder="Например, Рома"
                value={login} onChange={(event) => setLogin(event.target.value)} />
            </label>
            <label>Код приглашения <small>необязательно</small>
              <input name="referralCode" autoComplete="off" autoCapitalize="characters"
                spellCheck={false} placeholder="8 символов" value={code}
                onChange={(event) => setCode(event.target.value.toUpperCase())} />
            </label>
          </> : <label>ID пользователя
            <input required name="userId" autoComplete="off" spellCheck={false} placeholder="UUID пользователя"
              value={userId} onChange={(event) => setUserId(event.target.value)} />
          </label>}
          {error && <p className="inline-error" role="alert">{error}</p>}
          <button className="button button-primary" disabled={busy}>
            <span>{busy ? 'Подождите…' : mode === 'register' ? 'Создать профиль' : 'Открыть профиль'}</span>
          </button>
        </form>

        {accounts.length > 0 && <section className="saved-accounts">
          <h2>Профили на этом устройстве</h2>
          {accounts.map((account) => <button key={account.id} className="saved-account"
            disabled={busy} onClick={() => void enter(() => api.me(account.id))}>
            <Avatar login={account.login} id={account.id} /><span>{account.login}</span>
            <ArrowRight size={17} />
          </button>)}
        </section>}
      </div>
    </div>
    <aside className="entry-visual" aria-hidden="true">
      <div className="entry-orbit orbit-outer" />
      <div className="entry-orbit orbit-inner" />
      <div className="orbit-item orbit-people"><UsersRound size={44} strokeWidth={1.6} /></div>
      <div className="orbit-item orbit-link"><Link2 size={26} /></div>
      <div className="orbit-item orbit-person"><UserRound size={27} /></div>
    </aside>
  </main>
}
