import { useState } from 'react'
import { isUserId, type Account } from './api'
import { Dashboard } from './Dashboard'
import { Entry } from './Entry'

const accountsKey = 'svyazi:accounts'
const activeAccountKey = 'svyazi:active-account'

function readAccounts(): Account[] {
  try {
    const stored = JSON.parse(localStorage.getItem(accountsKey) ?? '[]')
    return Array.isArray(stored) ? stored.filter((account): account is Account =>
      typeof account?.id === 'string' && isUserId(account.id) && typeof account.login === 'string',
    ) : []
  } catch {
    return []
  }
}

function readInvite() {
  return new URLSearchParams(location.search).get('ref') ?? ''
}

export function App() {
  const [accounts, setAccounts] = useState(readAccounts)
  const [activeId, setActiveId] = useState(() => sessionStorage.getItem(activeAccountKey))
  const [inviteCode, setInviteCode] = useState(readInvite)
  const [showEntry, setShowEntry] = useState(() => !activeId || Boolean(inviteCode))

  function closeEntry() {
    setShowEntry(false)
    if (inviteCode) {
      const currentUrl = new URL(location.href)
      currentUrl.searchParams.delete('ref')
      history.replaceState(null, '', currentUrl)
      setInviteCode('')
    }
  }

  function selectAccount(account: Account) {
    const updatedAccounts = [{ id: account.id, login: account.login }, ...readAccounts().filter(({ id }) => id !== account.id)]
    localStorage.setItem(accountsKey, JSON.stringify(updatedAccounts))
    sessionStorage.setItem(activeAccountKey, account.id)
    setAccounts(updatedAccounts)
    setActiveId(account.id)
    closeEntry()
  }

  if (showEntry || !activeId) {
    return <Entry accounts={accounts} inviteCode={inviteCode}
      onSelect={selectAccount} onBack={activeId ? closeEntry : undefined} />
  }

  return <Dashboard key={activeId} userId={activeId} accounts={accounts}
    onSwitch={() => { setAccounts(readAccounts()); setShowEntry(true) }} />
}
