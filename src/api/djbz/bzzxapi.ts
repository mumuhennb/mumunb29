import request from '@/utils/http'

export interface BzzxItem {
  id: number
  title: string
  content: string
  status: string
  readCount: number
  addTime: string
  upTime: string
  sort: string
  ip: string
}

export interface BzzxListParams {
  current?: number
  page?: number
  size?: number
  status?: '0' | '1'
  type?: '0' | '1'
}

export interface BzzxPage {
  records: BzzxItem[]
  total: number
  current: number
  size: number
}

export interface BzzxSavePayload {
  id?: number
  title: string
  content: string
  status?: number
}

const base = '/api/djbz/bzzx'

const asNum = (value: unknown, fallback = 0): number => {
  const out = Number(value)
  return Number.isFinite(out) ? out : fallback
}

const asStr = (value: unknown): string => (value === undefined || value === null ? '' : String(value))

const normalizeItem = (raw: Record<string, unknown>): BzzxItem => ({
  id: asNum(raw.id),
  title: asStr(raw.title),
  content: asStr(raw.content),
  status: asStr(raw.status || '0'),
  readCount: asNum(raw.readCount),
  addTime: asStr(raw.addTime),
  upTime: asStr(raw.upTime),
  sort: asStr(raw.sort),
  ip: asStr(raw.ip)
})

export async function fetchBzzxList(params: BzzxListParams = {}): Promise<BzzxPage> {
  const data = await request.get<any>({
    url: `${base}/list`,
    params
  })

  const records = Array.isArray(data?.records) ? data.records : []
  return {
    records: records.map((item: Record<string, unknown>) => normalizeItem(item)),
    total: asNum(data?.total, records.length),
    current: asNum(data?.current ?? params.current ?? params.page ?? 1, 1),
    size: asNum(data?.size ?? params.size ?? 25, 25)
  }
}

export async function fetchBzzxDetail(id: number | string): Promise<BzzxItem> {
  const data = await request.get<Record<string, unknown>>({
    url: `${base}/detail/${id}`
  })
  return normalizeItem(data || {})
}

export function saveBzzx(data: BzzxSavePayload): Promise<number> {
  return request.post<number>({
    url: `${base}/save`,
    data
  })
}

export function removeBzzx(id: number | string): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/remove`,
    data: { id: asNum(id) }
  })
}

export function fetch_bzzxapi_list(params: Record<string, any> = {}) {
  return fetchBzzxList(params)
}

export function fetch_bzzxapi_detail(id: number | string) {
  return fetchBzzxDetail(id)
}

export function save_bzzxapi(data: Record<string, any>) {
  return saveBzzx(data as BzzxSavePayload)
}

export function remove_bzzxapi(id: number | string) {
  return removeBzzx(id)
}

