import request from '@/utils/http'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

export interface SsggNoticeItem {
  id: number
  sort: string
  status: string
  title: string
  content: string
  author: string
  top: string
  addTime: string
  updateTime: string
  readCount: number
}

export interface SsggListParams {
  current: number
  size: number
  status?: '0' | '1'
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

interface SsggPage<T> {
  records: T[]
  total: number
  current: number
  size: number
}

const base = '/api/xtgl/jcpz/ssgg'

const asNum = (val: unknown, def = 0): number => {
  const num = Number(val)
  return Number.isFinite(num) ? num : def
}

const asStr = (val: unknown, def = ''): string => (val === undefined || val === null ? def : String(val))

const normalizeItem = (raw: Record<string, any>): SsggNoticeItem => ({
  id: asNum(raw.id ?? raw.notice_id ?? 0),
  sort: asStr(raw.sort ?? raw.order ?? ''),
  status: asStr(raw.status ?? raw.state ?? '0'),
  title: asStr(raw.title ?? raw.name ?? '未命名公告'),
  content: asStr(raw.content ?? raw.desc ?? raw.body ?? ''),
  author: asStr(raw.author ?? raw.user ?? ''),
  top: asStr(raw.top ?? raw.isTop ?? '0'),
  addTime: asStr(raw.addTime ?? raw.addtime ?? raw.createTime ?? raw.create_time ?? ''),
  updateTime: asStr(raw.updateTime ?? raw.uptime ?? raw.update_time ?? ''),
  readCount: asNum(raw.readCount ?? raw.read_count ?? 0)
})

const normalizePage = (raw: any, params: SsggListParams): SsggPage<SsggNoticeItem> => {
  const records = Array.isArray(raw?.records)
    ? raw.records
    : Array.isArray(raw?.list)
      ? raw.list
      : Array.isArray(raw)
        ? raw
        : []

  return {
    records: records.map((item: Record<string, any>) => normalizeItem(item || {})),
    total: asNum(raw?.total, records.length),
    current: asNum(raw?.current ?? raw?.page ?? params.current, params.current),
    size: asNum(raw?.size ?? params.size, params.size)
  }
}

export async function fetchSsggList(params: SsggListParams, options: ApiRequestOptions = {}) {
  const showErrorMessage = options.showErrorMessage ?? false
  const requestParams = {
    current: params.current,
    page: params.current,
    size: params.size,
    status: params.status,
    type: params.status
  }
  const data = await request.get<any>({
    url: `${base}/lb`,
    params: requestParams,
    showErrorMessage
  })
  return normalizePage(data, params)
}

export async function createSsggNotice(
  data: SsggNoticeSavePayload,
  options: ApiRequestOptions = {}
) {
  const showErrorMessage = options.showErrorMessage ?? false
  const res = await request.post<{ id?: number }>({
    url: `${base}/xz`,
    data,
    showErrorMessage
  })
  return asNum(res?.id)
}

export function updateSsggNotice(
  id: number,
  data: SsggNoticeUpdatePayload,
  options: ApiRequestOptions = {}
) {
  const showErrorMessage = options.showErrorMessage ?? false
  return request.post<boolean>({
    url: `${base}/xg/${id}`,
    data,
    showErrorMessage
  })
}

export function sortSsggNotice(id: number, type: 'up' | 'down', options: ApiRequestOptions = {}) {
  const showErrorMessage = options.showErrorMessage ?? false
  return request.post<boolean>({
    url: `${base}/px/${id}`,
    data: { type },
    showErrorMessage
  })
}

export function removeSsggNotices(ids: number[], options: ApiRequestOptions = {}) {
  const showErrorMessage = options.showErrorMessage ?? false
  return request.post<boolean>({
    url: `${base}/sc`,
    data: {
      ids
    },
    showErrorMessage
  })
}
