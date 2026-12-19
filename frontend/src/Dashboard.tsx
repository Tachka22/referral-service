import {
  ArrowUpRight, CircleAlert, Inbox, LayoutGrid, Link2, LoaderCircle, RefreshCw,
  Repeat2, Send, UserPlus, UsersRound, X,
} from 'lucide-react'
import { useEffect, useState, type FormEvent } from 'react'
import { api, errorMessage, getDashboard, isUserId, type Account, type Friend, type RequestAction } from './api'
import { FriendList, IncomingList, OutgoingList, PersonRow, ReferralList } from './Connections'
import { Avatar, Brand, CopyButton, Dialog, Panel, TextLink } from './ui'

type DashboardData = Awaited<ReturnType<typeof getDashboard>>
type Page = 'overview' | 'referrals' | 'friends' | 'requests'
const pages = [
  { id: 'overview', name: 'Обзор', icon: LayoutGrid },
  { id: 'referrals', name: 'Приглашения', icon: Link2 },
  { id: 'friends', name: 'Друзья', icon: UsersRound },
  { id: 'requests', name: 'Заявки', icon: Inbox },
] as const

const actionMessages: Record<RequestAction, string> = {
  accept: 'Заявка принята',
  reject: 'Заявка отклонена',
  cancel: 'Заявка отменена',
}

function InviteCard({ code }: { code: string }) {
  const inviteUrl = new URL(location.pathname, location.origin)
  inviteUrl.searchParams.set('ref', code)
  return <section className="invite-card">
    <div className="invite-art" aria-hidden="true">
      <div className="invite-orbit invite-orbit-outer" />
      <div className="invite-orbit invite-orbit-inner" />
      <div className="invite-orbit-icon"><Link2 size={54} strokeWidth={1.5} /></div>
    </div>
    <div className="invite-content">
      <div className="invite-caption"><Link2 size={16} /> Ваш реферальный код</div>
      <h2 className="invite-code">{code}</h2>
      <p>Поделитесь кодом или ссылкой, чтобы пригласить знакомых.</p>
      <div className="invite-actions">
        <CopyButton value={inviteUrl.toString()} label="Скопировать ссылку" />
        <CopyButton value={code} label="Скопировать код" />
      </div>
    </div>
  </section>
}

export function Dashboard({ userId, accounts, onSwitch }: {
  userId: string
  accounts: Account[]
  onSwitch: () => void
}) {
  const [page, setPage] = useState<Page>('overview')
  const [requestTab, setRequestTab] = useState<'incoming' | 'outgoing'>('incoming')
  const [data, setData] = useState<DashboardData>()
  const [revision, setRevision] = useState(0)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [actionError, setActionError] = useState('')
  const [notice, setNotice] = useState('')
  const [dialog, setDialog] = useState<'send' | 'remove' | null>(null)
  const [recipientId, setRecipientId] = useState('')
  const [friendToRemove, setFriendToRemove] = useState<Friend>()

  useEffect(() => {
    const controller = new AbortController()
    getDashboard(userId, controller.signal).then((result) => {
      if (!controller.signal.aborted) setData(result)
    }).catch((problem: unknown) => {
      if (!controller.signal.aborted) setLoadError(errorMessage(problem))
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false)
    })
    return () => controller.abort()
  }, [revision, userId])

  useEffect(() => {
    if (!notice) return
    const timer = window.setTimeout(() => setNotice(''), 3500)
    return () => window.clearTimeout(timer)
  }, [notice])

  function refresh() {
    setLoadError('')
    setLoading(true)
    setRevision((value) => value + 1)
  }

  function goTo(next: Page) {
    setPage(next)
    setActionError('')
  }

  function openSend(id = '') {
    setActionError('')
    setRecipientId(id)
    setDialog('send')
  }

  function closeDialog() {
    if (busy) return
    setDialog(null)
    setActionError('')
  }

  async function mutate(operation: () => Promise<unknown>, message: string, targetPage?: Page) {
    setBusy(true)
    setActionError('')
    setNotice('')
    try {
      await operation()
      setDialog(null)
      if (targetPage) goTo(targetPage)
      setNotice(message)
      refresh()
    } catch (problem) {
      setActionError(errorMessage(problem))
    } finally {
      setBusy(false)
    }
  }

  function send(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const recipient = recipientId.trim().toLowerCase()
    if (!isUserId(recipient) || recipient === userId.toLowerCase()) {
      setActionError(recipient === userId.toLowerCase()
        ? 'Нельзя отправить заявку самому себе.'
        : 'Введите ID получателя в формате UUID.')
      return
    }
    setRequestTab('outgoing')
    void mutate(() => api.sendRequest(userId, recipient), 'Заявка отправлена', 'requests')
  }

  function onRequest(requestId: string, action: RequestAction) {
    void mutate(() => api.updateRequest(userId, requestId, action), actionMessages[action])
  }

  const displayName = (id: string) => data?.friends.find(({ userId }) => userId === id)?.login
    ?? data?.referrals.items.find((referral) => referral.id === id)?.login
    ?? accounts.find((account) => account.id === id)?.login
  const accountName = data?.user.login ?? displayName(userId) ?? 'Профиль'
  const isMutating = busy || loading
  const pendingIncoming = data?.incoming.length ?? 0
  const incomingActions = { displayName, busy: isMutating, onAction: onRequest }
  const activePage = pages.find(({ id }) => id === page)

  return <div className="workspace">
    <aside className="sidebar">
      <Brand />
      <nav className="main-nav" aria-label="Разделы">
        {pages.map(({ id, name, icon: Icon }) => <button key={id} type="button"
          aria-current={page === id ? 'page' : undefined} onClick={() => goTo(id)}>
          <Icon size={20} /><span>{name}</span>
          {id === 'requests' && pendingIncoming > 0 && <span className="nav-count">{pendingIncoming}</span>}
        </button>)}
      </nav>
      <button type="button" className="profile-switch" onClick={onSwitch} disabled={busy}
        title="Переключить профиль">
        <Avatar login={accountName} id={userId} />
        <span><strong>{accountName}</strong><small>Сменить профиль</small></span>
        <Repeat2 size={17} />
      </button>
    </aside>

    <main className="dashboard">
      <header className="topbar">
        <div className="topbar-page">{activePage?.name}</div>
        <div className="topbar-actions">
          <div className="profile-id">
            <span>Мой ID</span><code title={userId}>{userId}</code>
            <CopyButton value={userId} label="Скопировать мой ID" iconOnly />
          </div>
          <button type="button" className="button button-icon mobile-profile" onClick={onSwitch}
            disabled={busy} aria-label="Сменить профиль"><Repeat2 size={19} /></button>
          <button type="button" className="button button-icon refresh" title="Обновить"
            aria-label="Обновить данные" onClick={refresh} disabled={isMutating}>
            <RefreshCw size={17} className={loading ? 'spinning' : undefined} />
          </button>
        </div>
      </header>

      <div className="dashboard-content">
        <div className="page-heading">
          <div>
            <h1>{page === 'overview' ? `Привет, ${accountName}!` : activePage?.name}</h1>
            <p>{({
              overview: 'Ваши приглашения, друзья и заявки.',
              referrals: 'Управляйте ссылкой и смотрите, кто пришёл по приглашению.',
              friends: 'Здесь появляются друзья после принятия заявки.',
              requests: 'Принимайте входящие заявки и отслеживайте исходящие.',
            })[page]}</p>
          </div>
          <button type="button" className="button button-primary" disabled={!data || isMutating}
            onClick={() => openSend()}><UserPlus size={18} /> Добавить друга</button>
        </div>

        {loadError && <div className="error-banner" role="alert">
          <CircleAlert size={20} /> <span>{loadError}</span>
          <button type="button" className="text-link" onClick={refresh}>Повторить</button>
        </div>}
        {actionError && !dialog && <div className="error-banner" role="alert">
          <CircleAlert size={20} /> <span>{actionError}</span>
        </div>}
        {!data && loading && <div className="loading" role="status">
          <LoaderCircle size={23} className="spinning" /> Загружаем профиль…
        </div>}

        {data && page === 'overview' && <>
          <InviteCard code={data.user.referralCode} />
          <div className="stats">
            {([
              ['referrals', 'Приглашённые', data.referrals.total, Link2, 'indigo'],
              ['friends', 'Друзья', data.friends.length, UsersRound, 'mint'],
              ['requests', 'Входящие заявки', pendingIncoming, Inbox, 'violet'],
            ] as const).map(([id, name, value, Icon, tone]) => <button type="button"
              className="stat" key={id} onClick={() => { setRequestTab('incoming'); goTo(id) }}>
              <span className={`stat-icon ${tone}`}><Icon size={21} /></span>
              <span className="stat-label">{name}<strong>{value}</strong></span>
              <ArrowUpRight size={17} className="stat-arrow" />
            </button>)}
          </div>
          <div className="overview-lists">
            <Panel title="Приглашённые" action={<TextLink onClick={() => goTo('referrals')}>Все приглашения</TextLink>}>
              <ReferralList referrals={data.referrals.items.slice(0, 3)} />
            </Panel>
            <Panel title="Входящие заявки" action={<TextLink onClick={() => {
              setRequestTab('incoming')
              goTo('requests')
            }}>Все заявки</TextLink>}>
              <IncomingList requests={data.incoming.slice(0, 3)} {...incomingActions} />
            </Panel>
          </div>
        </>}

        {data && page === 'referrals' && <>
          <InviteCard code={data.user.referralCode} />
          {data.user.invitedById && <Panel title="Вас пригласил">
            <ul className="person-list">
              <PersonRow id={data.user.invitedById} login={displayName(data.user.invitedById)}>
                <CopyButton value={data.user.invitedById} label="Скопировать ID пригласившего" iconOnly />
              </PersonRow>
            </ul>
          </Panel>}
          <Panel title={`Приглашённые · ${data.referrals.total}`}>
            <ReferralList referrals={data.referrals.items} canInvite={(id) => !isMutating
              && !data.friends.some((friend) => friend.userId === id)
              && !data.incoming.some((request) => request.senderId === id)
              && !data.outgoing.some((request) => request.recipientId === id && request.status === 'pending')}
              onInvite={openSend} />
          </Panel>
        </>}

        {data && page === 'friends' && <Panel title={`Мои друзья · ${data.friends.length}`}>
          <FriendList friends={data.friends} busy={isMutating} onRemove={(friend) => {
            setFriendToRemove(friend)
            setActionError('')
            setDialog('remove')
          }} />
        </Panel>}

        {data && page === 'requests' && <Panel title="Заявки в друзья">
          <div className="segmented request-tabs" aria-label="Тип заявки">
            <button type="button" aria-pressed={requestTab === 'incoming'}
              onClick={() => setRequestTab('incoming')}>Входящие · {pendingIncoming}</button>
            <button type="button" aria-pressed={requestTab === 'outgoing'}
              onClick={() => setRequestTab('outgoing')}>Исходящие · {data.outgoing.length}</button>
          </div>
          {requestTab === 'incoming' ? <IncomingList requests={data.incoming} {...incomingActions} />
            : <OutgoingList requests={data.outgoing} {...incomingActions} />}
        </Panel>}
      </div>
    </main>

    {dialog === 'send' && <Dialog title="Добавить друга" onClose={closeDialog}>
      <p>Попросите знакомого скопировать свой ID из профиля.</p>
      <form className="stack-form" onSubmit={send}>
        <label>ID получателя
          <input required autoComplete="off" spellCheck={false} value={recipientId}
            placeholder="UUID пользователя" onChange={(event) => setRecipientId(event.target.value)} />
        </label>
        {actionError && <p className="inline-error" role="alert">{actionError}</p>}
        <div className="dialog-actions">
          <button type="button" className="button button-secondary" disabled={busy} onClick={closeDialog}>Отмена</button>
          <button className="button button-primary" disabled={busy}><Send size={16} />Отправить</button>
        </div>
      </form>
    </Dialog>}

    {dialog === 'remove' && friendToRemove && <Dialog title="Удалить из друзей?" onClose={closeDialog}>
      <p>Пользователь {friendToRemove.login} исчезнет из списка друзей.</p>
      {actionError && <p className="inline-error" role="alert">{actionError}</p>}
      <div className="dialog-actions">
        <button type="button" className="button button-secondary" disabled={busy} onClick={closeDialog}>Отмена</button>
        <button type="button" className="button button-danger" disabled={busy}
          onClick={() => void mutate(() => api.removeFriend(userId, friendToRemove.userId), 'Друг удалён')}>Удалить</button>
      </div>
    </Dialog>}

    {notice && <div className="toast"><span role="status">{notice}</span>
      <button type="button" className="button button-icon" aria-label="Закрыть уведомление"
        onClick={() => setNotice('')}><X size={16} /></button>
    </div>}
  </div>
}
