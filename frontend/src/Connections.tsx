import { Check, Inbox, Send, UserPlus, UserRound, UsersRound, X } from 'lucide-react'
import type { ReactNode } from 'react'
import type { Friend, IncomingRequest, OutgoingRequest, Referral, RequestAction } from './api'
import { Avatar, CopyButton, Empty } from './ui'

export function PersonRow({ id, login, children }: { id: string; login?: string; children?: ReactNode }) {
  return <li className="person-row">
    <Avatar id={id} login={login} />
    <div className="person-info">
      <strong>{login ?? 'Пользователь'}</strong>
      <span className="person-id" title={id}>{id}</span>
    </div>
    <div className="row-actions">{children}</div>
  </li>
}

export function ReferralList({ referrals, canInvite, onInvite }: {
  referrals: Referral[]
  canInvite?: (id: string) => boolean
  onInvite?: (id: string) => void
}) {
  if (!referrals.length) {
    return <Empty icon={<UserRound size={23} />} title="Приглашённых пока нет">
      Поделитесь ссылкой или кодом.
    </Empty>
  }

  return <ul className="person-list">
    {referrals.map(({ id, login }) => <PersonRow key={id} id={id} login={login}>
      {onInvite && canInvite?.(id) && <button className="button button-icon"
        title="Добавить в друзья" aria-label={`Добавить в друзья: ${login}`} onClick={() => onInvite(id)}>
        <UserPlus size={17} />
      </button>}
      <CopyButton value={id} label="Скопировать ID" iconOnly />
    </PersonRow>)}
  </ul>
}

export function FriendList({ friends, busy, onRemove }: {
  friends: Friend[]
  busy: boolean
  onRemove: (friend: Friend) => void
}) {
  if (!friends.length) {
    return <Empty icon={<UsersRound size={23} />} title="В списке пока нет друзей">
      Отправьте заявку или примите входящую.
    </Empty>
  }
  return <ul className="person-list">
    {friends.map((friend) => <PersonRow key={friend.userId} id={friend.userId} login={friend.login}>
      <CopyButton value={friend.userId} label="Скопировать ID" iconOnly />
      <button className="button button-quiet-danger" disabled={busy}
        onClick={() => onRemove(friend)}>Удалить</button>
    </PersonRow>)}
  </ul>
}

const statusNames = {
  pending: 'Ожидает ответа',
  accepted: 'Принята',
  rejected: 'Отклонена',
  cancelled: 'Отменена',
}

export function IncomingList({ requests, displayName, busy, onAction }: {
  requests: IncomingRequest[]
  displayName: (id: string) => string | undefined
  busy: boolean
  onAction: (requestId: string, action: RequestAction) => void
}) {
  if (!requests.length) {
    return <Empty icon={<Inbox size={23} />} title="Новых заявок нет">
      Здесь появятся входящие заявки.
    </Empty>
  }
  return <ul className="person-list">
    {requests.map(({ id, senderId }) => <PersonRow key={id} id={senderId} login={displayName(senderId)}>
      <button className="button button-success" disabled={busy} onClick={() => onAction(id, 'accept')}>
        <Check size={16} /> Принять
      </button>
      <button className="button button-icon decline" title="Отклонить заявку" aria-label="Отклонить заявку"
        disabled={busy} onClick={() => onAction(id, 'reject')}>
        <X size={16} /><span>Отклонить</span>
      </button>
    </PersonRow>)}
  </ul>
}

export function OutgoingList({ requests, displayName, busy, onAction }: {
  requests: OutgoingRequest[]
  displayName: (id: string) => string | undefined
  busy: boolean
  onAction: (requestId: string, action: RequestAction) => void
}) {
  if (!requests.length) {
    return <Empty icon={<Send size={23} />} title="Исходящих заявок пока нет">
      Отправьте заявку, указав ID получателя.
    </Empty>
  }
  return <ul className="person-list">
    {requests.map(({ id, recipientId, status }) => <PersonRow key={id} id={recipientId} login={displayName(recipientId)}>
      <span className={`status status-${status}`}>{statusNames[status]}</span>
      {status === 'pending' && <button className="button button-quiet-danger"
        disabled={busy} onClick={() => onAction(id, 'cancel')}>Отменить</button>}
    </PersonRow>)}
  </ul>
}
