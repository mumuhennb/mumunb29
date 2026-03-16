import request from '@/utils/http'

export interface DdfkListParams {
  current?: number
  page?: number
  offset?: number
  size?: number
  keyword?: string
  state?: string
  region?: string
  uid?: number
}

export interface DdfkTicketItem {
  gid: number
  uid: number
  userName: string
  userAvatar: string
  title: string
  region: string
  state: string
  priority: string
  addTime: string
  lastMessageAt: string
  lastSnippet: string
  unreadCount: number
  oid: string
}

export interface DdfkTicketMessage {
  fromUid: string
  fromName: string
  avatar: string
  message: string
  addTime: string
  isRead: number
  mine: boolean
}

export interface DdfkTicketDetail {
  gid: number
  uid: number
  assignee: number | null
  title: string
  region: string
  state: string
  priority: string
  content: string
  oid: string
  tags: string
  addTime: string
  createdAt: string
  updatedAt: string
  closedAt: string
  closeReason: string
  unreadUser: number
  unreadAgent: number
  lastMessageAt: string
  lastSnippet: string
  currentUid: number
  admin: boolean
  messages: DdfkTicketMessage[]
}

export interface DdfkPage {
  records: DdfkTicketItem[]
  total: number
  current: number
  size: number
  currentUid: number
  admin: boolean
}

export interface DdfkCreatePayload {
  title: string
  region: string
  content: string
  oid?: string
  priority?: '低' | '中' | '普通' | '高' | '紧急'
}

const base = '/api/djbz/ddfk'

const asNum = (value: unknown, fallback = 0): number => {
  const out = Number(value)
  return Number.isFinite(out) ? out : fallback
}

const asStr = (value: unknown): string =>
  value === undefined || value === null ? '' : String(value)

const asBool = (value: unknown): boolean => {
  if (typeof value === 'boolean') return value
  if (typeof value === 'number') return value === 1
  return String(value || '').toLowerCase() === 'true'
}

const normalizeItem = (raw: Record<string, unknown>): DdfkTicketItem => ({
  gid: asNum(raw.gid),
  uid: asNum(raw.uid),
  userName: asStr(raw.userName),
  userAvatar: asStr(raw.userAvatar),
  title: asStr(raw.title),
  region: asStr(raw.region),
  state: asStr(raw.state),
  priority: asStr(raw.priority || '普通'),
  addTime: asStr(raw.addTime),
  lastMessageAt: asStr(raw.lastMessageAt),
  lastSnippet: asStr(raw.lastSnippet),
  unreadCount: asNum(raw.unreadCount),
  oid: asStr(raw.oid)
})

const normalizeMsg = (raw: Record<string, unknown>): DdfkTicketMessage => ({
  fromUid: asStr(raw.fromUid),
  fromName: asStr(raw.fromName),
  avatar: asStr(raw.avatar),
  message: asStr(raw.message),
  addTime: asStr(raw.addTime),
  isRead: asNum(raw.isRead),
  mine: asBool(raw.mine)
})

const normalizeDetail = (raw: Record<string, unknown>): DdfkTicketDetail => ({
  gid: asNum(raw.gid),
  uid: asNum(raw.uid),
  assignee: raw.assignee === null || raw.assignee === undefined ? null : asNum(raw.assignee),
  title: asStr(raw.title),
  region: asStr(raw.region),
  state: asStr(raw.state),
  priority: asStr(raw.priority || '普通'),
  content: asStr(raw.content),
  oid: asStr(raw.oid),
  tags: asStr(raw.tags),
  addTime: asStr(raw.addTime),
  createdAt: asStr(raw.createdAt),
  updatedAt: asStr(raw.updatedAt),
  closedAt: asStr(raw.closedAt),
  closeReason: asStr(raw.closeReason),
  unreadUser: asNum(raw.unreadUser),
  unreadAgent: asNum(raw.unreadAgent),
  lastMessageAt: asStr(raw.lastMessageAt),
  lastSnippet: asStr(raw.lastSnippet),
  currentUid: asNum(raw.currentUid),
  admin: asBool(raw.admin),
  messages: Array.isArray(raw.messages)
    ? raw.messages.map((item) => normalizeMsg((item || {}) as Record<string, unknown>))
    : []
})

const normalizePage = (raw: Record<string, unknown>): DdfkPage => {
  const records = Array.isArray(raw.records) ? raw.records : []
  return {
    records: records.map((item) => normalizeItem((item || {}) as Record<string, unknown>)),
    total: asNum(raw.total, records.length),
    current: asNum(raw.current, 1),
    size: asNum(raw.size, 20),
    currentUid: asNum(raw.currentUid),
    admin: asBool(raw.admin)
  }
}

export async function fetchDdfkList(params: DdfkListParams = {}): Promise<DdfkPage> {
  const data = await request.get<any>({
    url: `${base}/list`,
    params
  })
  return normalizePage((data || {}) as Record<string, unknown>)
}

export async function fetchDdfkDetail(gid: number | string): Promise<DdfkTicketDetail> {
  const data = await request.get<any>({
    url: `${base}/detail/${gid}`
  })
  return normalizeDetail((data || {}) as Record<string, unknown>)
}

export function createDdfkTicket(data: DdfkCreatePayload): Promise<number> {
  return request.post<number>({
    url: `${base}/create`,
    data
  })
}

export function sendDdfkMessage(gid: number, message: string): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/message`,
    data: { gid, message }
  })
}

export interface DdfkUploadOptions {
  retries?: number
  retryDelayMs?: number
  onProgress?: (percent: number) => void
  onRetry?: (attempt: number, maxRetries: number, error: unknown) => void
}

const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms))

export async function uploadDdfkImage(
  gid: number,
  file: File,
  options: DdfkUploadOptions = {}
): Promise<string> {
  const maxRetries = Math.max(0, Number(options.retries ?? 2))
  const retryDelayMs = Math.max(0, Number(options.retryDelayMs ?? 900))

  let attempt = 0
  let lastError: unknown = null

  while (attempt <= maxRetries) {
    const formData = new FormData()
    formData.append('gid', String(gid))
    formData.append('file', file)
    try {
      return await request.request<string>({
        url: `${base}/upload`,
        method: 'POST',
        data: formData,
        onUploadProgress: (evt: any) => {
          const total = Number(evt?.total || 0)
          const loaded = Number(evt?.loaded || 0)
          if (!total || total <= 0) return
          const percent = Math.max(0, Math.min(100, Math.round((loaded / total) * 100)))
          options.onProgress?.(percent)
        }
      } as any)
    } catch (error: unknown) {
      lastError = error
      if (attempt >= maxRetries) break
      attempt += 1
      options.onRetry?.(attempt, maxRetries, error)
      await wait(retryDelayMs)
    }
  }

  throw lastError
}

export function markDdfkRead(gid: number): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/read`,
    data: { gid }
  })
}

export function finishDdfkTicket(gid: number, reason = ''): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/finish`,
    data: { gid, reason }
  })
}

export function closeDdfkTicket(gid: number, reason = ''): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/close`,
    data: { gid, reason }
  })
}

export function ignoreDdfkTicket(gid: number, reason = ''): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/ignore`,
    data: { gid, reason }
  })
}

export function removeDdfkTicket(gid: number): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/remove`,
    data: { gid }
  })
}

// backward compatible aliases
export function fetch_ddfkapi_list(params: Record<string, any> = {}) {
  return fetchDdfkList(params)
}

export function fetch_ddfkapi_detail(id: number | string) {
  return fetchDdfkDetail(id)
}

export function save_ddfkapi(data: Record<string, any>) {
  return createDdfkTicket(data as DdfkCreatePayload)
}

export function remove_ddfkapi(id: number | string) {
  return removeDdfkTicket(asNum(id))
}
