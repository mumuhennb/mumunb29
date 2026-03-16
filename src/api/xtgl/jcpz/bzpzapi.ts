import request from '@/utils/http'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

export interface BzpzHelpDocItem {
  id: number
  title: string
  content: string
  status: string
  readCount: number
  addTime: string
  upTime: string
  sort: number
}

export interface BzpzListParams {
  current: number
  size: number
  status?: '0' | '1'
}

export interface BzpzSavePayload {
  title: string
  content: string
  status: number
}

export interface BzpzUpdatePayload {
  title?: string
  content?: string
  status?: number
}

interface BzpzPage<T> {
  records: T[]
  total: number
  current: number
  size: number
}

const base = '/api/xtgl/jcpz/bzpz'

const asNum = (val: unknown, def = 0): number => {
  const num = Number(val)
  return Number.isFinite(num) ? num : def
}

const asStr = (val: unknown): string => (val === undefined || val === null ? '' : String(val))

const normalizePage = <T>(raw: any, params: BzpzListParams): BzpzPage<T> => {
  const records = Array.isArray(raw?.records)
    ? raw.records
    : Array.isArray(raw?.list)
      ? raw.list
      : Array.isArray(raw)
        ? raw
        : []

  return {
    records,
    total: asNum(raw?.total, records.length),
    current: asNum(raw?.current ?? raw?.page, params.current),
    size: asNum(raw?.size ?? raw?.limit, params.size)
  }
}

const normalizeItem = (raw: Record<string, any>): BzpzHelpDocItem => ({
  id: asNum(raw.id ?? raw.helpId ?? raw.docId),
  title: asStr(raw.title ?? raw.name),
  content: asStr(raw.content ?? raw.body),
  status: asStr(raw.status ?? raw.showStatus ?? raw.state ?? '0'),
  readCount: asNum(raw.readCount ?? raw.read_count ?? raw.hits),
  addTime: asStr(raw.addTime ?? raw.add_time ?? raw.createTime ?? raw.create_time),
  upTime: asStr(raw.upTime ?? raw.updateTime ?? raw.update_time),
  sort: asNum(raw.sort ?? raw.rank)
})

export async function fetchBzpzList(
  params: BzpzListParams,
  options: ApiRequestOptions = {}
): Promise<BzpzPage<BzpzHelpDocItem>> {
  const showErrorMessage = options.showErrorMessage ?? false
  const data = await request.get<any>({
    url: `${base}/lb`,
    params,
    showErrorMessage
  })

  const page = normalizePage<Record<string, any>>(data, params)
  return {
    records: page.records.map((item) => normalizeItem(item)),
    total: page.total,
    current: page.current,
    size: page.size
  }
}

export async function createBzpzDoc(
  data: BzpzSavePayload,
  options: ApiRequestOptions = {}
): Promise<number> {
  const showErrorMessage = options.showErrorMessage ?? false
  const res = await request.post<{ id?: number }>({
    url: `${base}/xz`,
    data,
    showErrorMessage
  })
  return asNum(res?.id)
}

export function updateBzpzDoc(
  id: number,
  data: BzpzUpdatePayload,
  options: ApiRequestOptions = {}
): Promise<boolean> {
  const showErrorMessage = options.showErrorMessage ?? false
  return request.post<boolean>({
    url: `${base}/xg/${id}`,
    data,
    showErrorMessage
  })
}

export function sortBzpzDoc(
  id: number,
  direction: 'up' | 'down',
  options: ApiRequestOptions = {}
): Promise<boolean> {
  const showErrorMessage = options.showErrorMessage ?? false
  return request.post<boolean>({
    url: `${base}/px/${id}`,
    data: { type: direction },
    showErrorMessage
  })
}

export function deleteBzpzDocs(ids: number[], options: ApiRequestOptions = {}): Promise<boolean> {
  const showErrorMessage = options.showErrorMessage ?? false
  return request.post<boolean>({
    url: `${base}/sc`,
    data: { ids },
    showErrorMessage
  })
}
