import request from '@/utils/http'

export interface SsggNoticeItem {
  id: number
  sort: number
  status: number
  title: string
  content: string
  author: string
  top: number
  addTime: string
  updateTime: string
  readCount: number
}

export interface SsggListParams {
  page: number
  size: number
  type?: '0' | '1'
}

export interface SsggNoticeSavePayload {
  title: string
  content: string
  author: string
  status: number
  top: number
}

export interface SsggNoticeUpdatePayload {
  title?: string
  content?: string
  author?: string
  status?: number
  top?: number
}

const toNum = (value: unknown, fallback = 0) => {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

const toStr = (value: unknown, fallback = '') => {
  if (value === null || value === undefined) return fallback
  return String(value)
}

const toIntFlag = (value: unknown) => (String(value) === '1' ? 1 : toNum(value, 0))

const normalizeNotice = (item: Record<string, unknown>, index: number): SsggNoticeItem => ({
  id: toNum(item.id ?? item.notice_id ?? index + 1),
  sort: toNum(item.sort ?? item.order ?? 0),
  status: toNum(item.status ?? 1),
  title: toStr(item.title, '未命名公告'),
  content: toStr(item.content ?? item.desc ?? ''),
  author: toStr(item.author ?? item.user ?? ''),
  top: toIntFlag(item.top ?? item.isTop ?? 0),
  addTime: toStr(item.addtime ?? item.addTime ?? item.created_at ?? ''),
  updateTime: toStr(item.uptime ?? item.updateTime ?? item.updated_at ?? ''),
  readCount: toNum(item.readCount ?? item.read_count ?? 0)
})

const normalizeList = (raw: unknown): SsggNoticeItem[] => {
  if (!Array.isArray(raw)) return []
  return raw.map((item, index) => normalizeNotice((item || {}) as Record<string, unknown>, index))
}

export async function getSsggList(params: SsggListParams) {
  const pageData = await request.get<Record<string, any>>({
    url: '/api/ybp/ssgg/lb',
    params
  })

  const rawList = pageData?.records ?? pageData?.list ?? pageData?.data?.records ?? pageData?.data ?? pageData

  return {
    records: normalizeList(rawList),
    total: toNum(pageData?.total),
    current: toNum(pageData?.current ?? params.page ?? 1),
    size: toNum(pageData?.size ?? params.size ?? 25)
  }
}

export async function getSsggLatest(limit = 10): Promise<SsggNoticeItem[]> {
  const list = await request.get<SsggNoticeItem[]>({
    url: '/api/ybp/ssgg/lt',
    params: { limit }
  })

  return normalizeList(list)
}

export async function createSsggNotice(data: SsggNoticeSavePayload) {
  const res = await request.post<{ id?: number }>({
    url: '/api/ybp/ssgg/xz',
    data
  })
  return toNum(res?.id)
}

export function updateSsggNotice(id: number, data: SsggNoticeUpdatePayload) {
  return request.post<boolean>({
    url: `/api/ybp/ssgg/xg/${id}`,
    data
  })
}

export function sortSsggNotice(id: number, type: 'up' | 'down') {
  return request.post<boolean>({
    url: `/api/ybp/ssgg/px/${id}`,
    data: { type }
  })
}

export function removeSsggNotices(ids: number[]) {
  return request.post<boolean>({
    url: '/api/ybp/ssgg/sc',
    data: {
      ids
    }
  })
}
