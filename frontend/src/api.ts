export type User = {
  id: string
  login: string
  referralCode: string
  invitedById: string | null
}

export type Account = Pick<User, 'id' | 'login'>
export type Referral = Account
export type Friend = { userId: string; login: string }
type RequestStatus = 'pending' | 'accepted' | 'rejected' | 'cancelled'
type FriendRequest = { id: string; status: RequestStatus }
export type IncomingRequest = FriendRequest & { senderId: string }
export type OutgoingRequest = FriendRequest & { recipientId: string }
export type RequestAction = 'accept' | 'reject' | 'cancel'

export const isUserId = (value: string) =>
  /^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(value)

async function request<T>(path: string, options: RequestInit = {}, userId?: string): Promise<T> {
  const headers = new Headers(options.headers)
  headers.set('Accept', 'application/json')
  if (options.body) headers.set('Content-Type', 'application/json')
  if (userId) headers.set('X-User-Id', userId)

  const response = await fetch(path, { ...options, headers }).catch((error: unknown) => {
    if (options.signal?.aborted) throw error
    throw new Error('Сервис недоступен. Проверьте, запущен ли бэкенд.')
  })

  if (response.status === 204) return undefined as T
  const payload = await response.json().catch(() => null)

  if (!response.ok || payload === null) {
    const message = payload?.message
    if (typeof message === 'string') throw new Error(message)
    if (response.status === 502 || response.status === 503 || response.status === 504) {
      throw new Error('Сервис недоступен. Проверьте, запущен ли бэкенд.')
    }
    throw new Error(`Не удалось выполнить запрос (HTTP ${response.status}).`)
  }

  return payload as T
}

export const api = {
  me(userId: string, signal?: AbortSignal) {
    return request<User>('/me', { signal }, userId)
  },

  register(login: string, referralCode: string) {
    const path = referralCode ? '/api/register/join' : '/api/register'
    return request<Omit<User, 'login'>>(path, {
      method: 'POST',
      body: JSON.stringify(referralCode ? { login, referralCode } : { login }),
    })
  },

  referrals(userId: string, signal?: AbortSignal) {
    return request<{ items: Referral[]; total: number }>('/api/me/referrals', { signal }, userId)
  },

  friends(userId: string, signal?: AbortSignal) {
    return request<Friend[]>('/api/me/friends', { signal }, userId)
  },

  incoming(userId: string, signal?: AbortSignal) {
    return request<IncomingRequest[]>('/api/me/friend-requests/incoming', { signal }, userId)
  },

  outgoing(userId: string, signal?: AbortSignal) {
    return request<OutgoingRequest[]>('/api/me/friend-requests/outgoing', { signal }, userId)
  },

  sendRequest(userId: string, recipientId: string) {
    return request<FriendRequest>('/api/friend-requests', {
      method: 'POST',
      body: JSON.stringify({ recipientId }),
    }, userId)
  },

  updateRequest(userId: string, requestId: string, action: RequestAction) {
    return request<FriendRequest>(
      `/api/friend-requests/${encodeURIComponent(requestId)}/${action}`, { method: 'POST' }, userId,
    )
  },

  removeFriend(userId: string, friendId: string) {
    return request<void>(
      `/api/me/friends/${encodeURIComponent(friendId)}`, { method: 'DELETE' }, userId,
    )
  },
}

export async function getDashboard(userId: string, signal?: AbortSignal) {
  const [user, referrals, friends, incoming, outgoing] = await Promise.all([
    api.me(userId, signal),
    api.referrals(userId, signal),
    api.friends(userId, signal),
    api.incoming(userId, signal),
    api.outgoing(userId, signal),
  ])
  return { user, referrals, friends, incoming, outgoing }
}

export function errorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Произошла ошибка. Попробуйте ещё раз.'
}
