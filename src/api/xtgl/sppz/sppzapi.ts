import request from '@/utils/http'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

const base = '/api/xtgl/sppz/yjdj'

const asNum = (val: unknown, def = 0): number => {
  const num = Number(val)
  return Number.isFinite(num) ? num : def
}

const asStr = (val: unknown): string =>
  val === undefined || val === null ? '' : String(val).trim()

const asBool = (val: unknown): boolean => {
  if (typeof val === 'boolean') return val
  if (val === 1 || val === '1') return true
  if (val === 0 || val === '0') return false
  if (typeof val === 'string') {
    const text = val.trim().toLowerCase()
    return text === 'true' || text === 'yes'
  }
  return false
}

export interface SppzHuoyuanItem {
  hid: number
  name: string
  [key: string]: any
}

export interface SppzFenleiItem {
  id: string
  name: string
  [key: string]: any
}

export interface SppzGoodsItem {
  cid: string
  name: string
  price: number | string
  fenlei?: string | number
  fenleiname?: string
  category_name?: string
  has?: boolean | number | string
  localPrice?: number | string | null
  [key: string]: any
}

export interface SppzGoodsResponse {
  data: SppzGoodsItem[]
  remoteCate: Array<Record<string, any>>
  lastCacheAt: string
  fromCache?: number
}

export interface SppzPreviewAddClassResponse {
  selectedCount: number
  willAddCount: number
  existsCount: number
  missingCount: number
  missingSample: string[]
  existsSample?: string[]
  previewRows?: Array<Record<string, any>>
}

export interface SppzAddClassResponse {
  okNum: number
  errorNum: number
  msg?: string
  errorMsg?: string
}

export interface SppzTaskItem {
  id: string
  action: string
  status: string
  message?: string
  total?: number
  processed?: number
  successCount?: number
  failCount?: number
  progress?: number
  retryable?: boolean
  [key: string]: any
}

export interface SppzCreateTaskResponse {
  taskId: string
  status?: string
  action?: string
  createdAt?: string
}

export interface SppzTaskRetryResponse {
  taskId: string
  status?: string
  action?: string
  createdAt?: string
}

export interface SppzRefreshRemoteResponse {
  msg?: string
  lastCacheAt?: string
  [key: string]: any
}

export interface SppzCheckBalanceResponse {
  name?: string
  balance?: number | string
  [key: string]: any
}

export interface SppzUpdateNameResponse {
  updatedCount?: number
  [key: string]: any
}

export interface SppzSimplePayload {
  [key: string]: any
}

const normalizeHuoyuan = (row: Record<string, any>): SppzHuoyuanItem => ({
  ...row,
  hid: asNum(row.hid),
  name: asStr(row.name || row.hid)
})

const normalizeFenlei = (row: Record<string, any>): SppzFenleiItem => ({
  ...row,
  id: asStr(row.id),
  name: asStr(row.name || row.id)
})

const normalizeGoods = (row: Record<string, any>): SppzGoodsItem => ({
  ...row,
  cid: asStr(row.cid),
  name: asStr(row.name),
  price: row.price,
  fenlei: row.fenlei,
  fenleiname: asStr(row.fenleiname),
  category_name: asStr(row.category_name),
  has: asBool(row.has),
  localPrice: row.localPrice ?? null
})

export async function fetchSppzHuoyuanList(
  options: ApiRequestOptions = {}
): Promise<SppzHuoyuanItem[]> {
  const data = await request.get<any>({
    url: `${base}/huoyuan`,
    showErrorMessage: options.showErrorMessage
  })
  return Array.isArray(data) ? data.map((item) => normalizeHuoyuan(item)) : []
}

export async function fetchSppzFenleiList(
  options: ApiRequestOptions = {}
): Promise<SppzFenleiItem[]> {
  const data = await request.get<any>({
    url: `${base}/fenlei`,
    showErrorMessage: options.showErrorMessage
  })
  return Array.isArray(data) ? data.map((item) => normalizeFenlei(item)) : []
}

export async function fetchSppzCreateFenlei(
  payload: { name: string },
  options: ApiRequestOptions = {}
): Promise<Record<string, any>> {
  return request.post<Record<string, any>>({
    url: `${base}/fenlei-create`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
}

export async function fetchSppzGoods(
  payload: { hid: number; interfaceType: string | number },
  options: ApiRequestOptions = {}
): Promise<SppzGoodsResponse> {
  const data = await request.post<any>({
    url: `${base}/goods`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })

  const list = Array.isArray(data?.data)
    ? data.data.map((item: Record<string, any>) => normalizeGoods(item))
    : []
  return {
    data: list,
    remoteCate: Array.isArray(data?.remoteCate) ? data.remoteCate : [],
    lastCacheAt: asStr(data?.lastCacheAt),
    fromCache: asNum(data?.fromCache)
  }
}

export async function fetchSppzRefreshRemote(
  payload: { hid: number; interfaceType: string | number },
  options: ApiRequestOptions = {}
): Promise<SppzRefreshRemoteResponse> {
  const data = await request.post<SppzRefreshRemoteResponse>({
    url: `${base}/refresh-remote`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
  return data || {}
}

export async function fetchSppzPreviewAddClass(
  payload: SppzSimplePayload,
  options: ApiRequestOptions = {}
): Promise<SppzPreviewAddClassResponse> {
  const data = await request.post<any>({
    url: `${base}/preview-add-class`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })

  return {
    selectedCount: asNum(data?.selectedCount),
    willAddCount: asNum(data?.willAddCount),
    existsCount: asNum(data?.existsCount),
    missingCount: asNum(data?.missingCount),
    missingSample: Array.isArray(data?.missingSample)
      ? data.missingSample.map((item: unknown) => asStr(item)).filter(Boolean)
      : [],
    existsSample: Array.isArray(data?.existsSample)
      ? data.existsSample.map((item: unknown) => asStr(item)).filter(Boolean)
      : [],
    previewRows: Array.isArray(data?.previewRows) ? data.previewRows : []
  }
}

export async function fetchSppzAddClass(
  payload: SppzSimplePayload,
  options: ApiRequestOptions = {}
): Promise<SppzAddClassResponse> {
  const data = await request.post<any>({
    url: `${base}/add-class`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
  return {
    okNum: asNum(data?.okNum),
    errorNum: asNum(data?.errorNum),
    msg: asStr(data?.msg),
    errorMsg: asStr(data?.errorMsg)
  }
}

export async function fetchSppzCreateTask(
  payload: { action: string; payload: Record<string, any> },
  options: ApiRequestOptions = {}
): Promise<SppzCreateTaskResponse> {
  const data = await request.post<any>({
    url: `${base}/task-create`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
  return {
    taskId: asStr(data?.taskId),
    status: asStr(data?.status),
    action: asStr(data?.action),
    createdAt: asStr(data?.createdAt)
  }
}

export async function fetchSppzTaskList(
  params: { limit?: number } = {},
  options: ApiRequestOptions = {}
): Promise<SppzTaskItem[]> {
  const data = await request.get<any>({
    url: `${base}/task-list`,
    params,
    showErrorMessage: options.showErrorMessage
  })
  return Array.isArray(data) ? (data as SppzTaskItem[]) : []
}

export async function fetchSppzTaskRetry(
  payload: { taskId: string },
  options: ApiRequestOptions = {}
): Promise<SppzTaskRetryResponse> {
  const data = await request.post<any>({
    url: `${base}/task-retry`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
  return {
    taskId: asStr(data?.taskId),
    status: asStr(data?.status),
    action: asStr(data?.action),
    createdAt: asStr(data?.createdAt)
  }
}

export async function fetchSppzUpdateName(
  payload: { hid: number; interfaceType: string | number },
  options: ApiRequestOptions = {}
): Promise<SppzUpdateNameResponse> {
  const data = await request.post<any>({
    url: `${base}/update-name`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
  return {
    ...data,
    updatedCount: asNum(data?.updatedCount)
  }
}

export async function fetchSppzCheckBalance(
  payload: { hid: number },
  options: ApiRequestOptions = {}
): Promise<SppzCheckBalanceResponse> {
  const data = await request.post<any>({
    url: `${base}/check-balance`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
  return {
    ...data,
    name: asStr(data?.name),
    balance: data?.balance
  }
}

export async function fetchSppzReplaceKeyword(
  payload: { hid: number; oldKeyword: string; newKeyword?: string },
  options: ApiRequestOptions = {}
): Promise<Record<string, any>> {
  return request.post<Record<string, any>>({
    url: `${base}/replace-keyword`,
    data: payload,
    showErrorMessage: options.showErrorMessage
  })
}

// legacy aliases
export const fetch_sppzapi_list = fetchSppzGoods
export const fetch_sppzapi_detail = fetchSppzGoods
export const save_sppzapi = fetchSppzAddClass
export const remove_sppzapi = fetchSppzTaskRetry
