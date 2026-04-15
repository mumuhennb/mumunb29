import request from '@/utils/http'

export interface HypzItem {
  hid: number
  pt: string
  biz_category?: string
  name: string
  url: string
  user: string
  pass: string
  token: string
  ip: string
  cookie: string
  money: string
  moneyyz: string
  order_sync_kg?: number
  status: string
  addtime: string
  endtime: string

  rzfs?: number
  gonggong_cs?: unknown
  gonggong_tou?: unknown
  chake_kg?: number
  chake_pz?: unknown
  xiadan_kg?: number
  xiadan_pz?: unknown
  jindu_kg?: number
  jindu_pz?: unknown
  bushua_kg?: number
  bushua_pz?: unknown
  gaimi_kg?: number
  gaimi_pz?: unknown
  zanting_kg?: number
  zanting_pz?: unknown
  rizhi_kg?: number
  rizhi_pz?: unknown
  fankui_kg?: number
  fankui_pz?: unknown
  yue_kg?: number
  yue_pz?: unknown
  youxian_kg?: number
  youxian_pz?: unknown
  qiehuanxiangmu_kg?: number
  qiehuanxiangmu_pz?: unknown
  goods_pz?: unknown
  zt?: number
  beizhu?: string
}

interface HypzPageResponse {
  total?: number
  page?: number
  size?: number
  current?: number
  list?: HypzItem[]
  rows?: HypzItem[]
  records?: HypzItem[]
}

type RequestError = {
  code?: number
  message?: string
  data?: {
    msg?: string
    message?: string
  }
}

export interface HypzListParams {
  page: number
  size: number
  keyword?: string
  pt?: string
  biz_category?: string
  status?: '0' | '1'
}

export interface HypzTypeOption {
  value: string
  label: string
}

export interface HypzMeta {
  typeOptions: HypzTypeOption[]
  bizCategoryOptions?: HypzTypeOption[]
  bizCategoryStats?: Record<string, number>
  typeAuthModes?: Record<string, number>
}

export interface HypzSyncBalanceResult {
  total: number
  success: number
  failed: number
  skipped: number
  updatedAt: string
  details?: Array<Record<string, unknown>>
}

export interface HypzYylwServiceConfig {
  id?: number
  serviceKey:
    | 'paper'
    | 'rewrite_text'
    | 'rewrite_document'
    | 'polish_text'
    | 'polish_document'
    | 'taskbook'
    | 'proposal'
    | 'reduce_aigc'
    | string
  serviceName: string
  price: number
  status: 0 | 1
}

type HypzPaperServiceType = 'yylw' | 'zwlw' | 'adzs'

export type HypzSavePayload = Record<string, unknown>
export type HypzUpdatePayload = Record<string, unknown>

function shouldFallback(error: unknown) {
  const err = error as RequestError | undefined
  const code = Number(err?.code)
  const message = String(err?.message || '').toLowerCase()
  const dataMessage = String(err?.data?.msg || err?.data?.message || '').toLowerCase()
  const joined = `${message} ${dataMessage}`.trim()
  if (joined.includes('no static resource')) {
    return true
  }
  if (!Number.isFinite(code)) {
    return true
  }
  return code === 404 || code === 405
}

async function requestWithFallback<T>(
  primaryUrl: string,
  fallbackUrl: string,
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>
) {
  return requestWithUrls<T>([primaryUrl, fallbackUrl], method, data)
}

async function requestByMethod<T>(
  url: string,
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>
) {
  if (method === 'get') {
    return request.get<T>({ url, params: data, showErrorMessage: false })
  }
  if (method === 'post') {
    return request.post<T>({ url, data, showErrorMessage: false })
  }
  if (method === 'put') {
    return request.put<T>({ url, data, showErrorMessage: false })
  }
  return request.del<T>({ url, data, showErrorMessage: false })
}

async function requestWithUrls<T>(
  urls: string[],
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>
) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null
  for (let i = 0; i < uniqueUrls.length; i++) {
    const url = uniqueUrls[i]
    try {
      return await requestByMethod<T>(url, method, data)
    } catch (error) {
      lastError = error
      if (!shouldFallback(error) || i === uniqueUrls.length - 1) {
        throw error
      }
    }
  }
  throw lastError
}

function normalizeIds(ids?: number[]) {
  return Array.from(
    new Set(
      (ids || []).map((item) => Number(item)).filter((item) => Number.isFinite(item) && item > 0)
    )
  )
}

async function fallbackSyncBalanceByHypz(ids: number[]): Promise<HypzSyncBalanceResult> {
  if (!ids.length) {
    return {
      total: 0,
      success: 0,
      failed: 0,
      skipped: 0,
      updatedAt: new Date().toISOString(),
      details: [{ message: '\u65e0\u53ef\u540c\u6b65\u7684\u8d27\u6e90ID' }]
    }
  }

  let success = 0
  let failed = 0
  const details: Array<Record<string, unknown>> = []

  for (const hid of ids) {
    try {
      await requestWithUrls<{ msg: string; balance?: string | number; name?: string }>(
        [
          '/api/system/yjdj/check-balance',
          '/api/system/yjdj/checkBalance',
          '/api/system/legacy-yjdj/check-balance',
          '/api/system/legacy-yjdj/checkBalance'
        ],
        'post',
        { hid }
      )
      success++
    } catch (error) {
      failed++
      const err = error as RequestError | undefined
      if (details.length < 20) {
        details.push({
          hid,
          message:
            err?.message || err?.data?.msg || err?.data?.message || '\u540c\u6b65\u5931\u8d25'
        })
      }
    }
  }

  return {
    total: ids.length,
    success,
    failed,
    skipped: 0,
    updatedAt: new Date().toISOString(),
    details
  }
}

function resolveList(payload: unknown): HypzItem[] {
  if (Array.isArray(payload)) return payload as HypzItem[]
  if (!payload || typeof payload !== 'object') return []
  const source = payload as HypzPageResponse
  if (Array.isArray(source.list)) return source.list
  if (Array.isArray(source.rows)) return source.rows
  if (Array.isArray(source.records)) return source.records
  return []
}

export async function fetchHypzList(params: HypzListParams) {
  const pageData = await requestWithFallback<HypzPageResponse>(
    '/api/xtgl/sppz/hypz',
    '/api/system/legacy-huoyuan',
    'get',
    params as unknown as Record<string, unknown>
  )

  return {
    records: resolveList(pageData),
    total: Number(pageData.total || 0),
    current: Number(pageData.page || pageData.current || params.page || 1),
    size: Number(pageData.size || params.size || 25)
  }
}

export function fetchHypzMeta() {
  return requestWithFallback<HypzMeta>(
    '/api/xtgl/sppz/hypz/meta',
    '/api/system/legacy-huoyuan/meta',
    'get'
  )
}

export function fetchCreateHypz(data: HypzSavePayload) {
  return requestWithFallback<number>(
    '/api/xtgl/sppz/hypz',
    '/api/system/legacy-huoyuan',
    'post',
    data
  )
}

export function fetchUpdateHypz(hid: number, data: HypzUpdatePayload) {
  return requestWithFallback<boolean>(
    `/api/xtgl/sppz/hypz/${hid}`,
    `/api/system/legacy-huoyuan/${hid}`,
    'put',
    data
  )
}

export function fetchDeleteHypzs(ids: number[]) {
  return requestWithFallback<boolean>(
    '/api/xtgl/sppz/hypz',
    '/api/system/legacy-huoyuan',
    'delete',
    { ids }
  )
}

export function fetchDeleteHypz(hid: number) {
  return requestWithFallback<boolean>(
    `/api/xtgl/sppz/hypz/${hid}`,
    `/api/system/legacy-huoyuan/${hid}`,
    'delete'
  )
}

export async function fetchSyncHypzBalance(ids?: number[]) {
  const safeIds = normalizeIds(ids)
  const payload = safeIds.length > 0 ? { ids: safeIds } : {}
  try {
    return await requestWithUrls<HypzSyncBalanceResult>(
      [
        '/api/xtgl/sppz/hypz/sync-balance',
        '/api/system/huoyuan/sync-balance',
        '/api/system/legacy-huoyuan/sync-balance'
      ],
      'post',
      payload
    )
  } catch (error) {
    const err = error as RequestError | undefined
    const code = Number(err?.code)
    if (code === 401 || code === 403) {
      throw error
    }
    return fallbackSyncBalanceByHypz(safeIds)
  }
}

export function fetchSyncDakaBalance(ids?: number[]) {
  return fallbackSyncBalanceByHypz(normalizeIds(ids))
}

export function fetchHypzYylwServiceConfigs() {
  return fetchHypzPaperServiceConfigs('yylw')
}

export function fetchSaveHypzYylwServiceConfig(data: Partial<HypzYylwServiceConfig>) {
  return fetchSaveHypzPaperServiceConfig('yylw', data)
}

export function fetchDeleteHypzYylwServiceConfig(serviceKey: string) {
  return fetchDeleteHypzPaperServiceConfig('yylw', serviceKey)
}

export function fetchInitHypzYylwServiceConfigs() {
  return fetchInitHypzPaperServiceConfigs('yylw')
}

export function fetchHypzZwlwServiceConfigs() {
  return fetchHypzPaperServiceConfigs('zwlw')
}

export function fetchSaveHypzZwlwServiceConfig(data: Partial<HypzYylwServiceConfig>) {
  return fetchSaveHypzPaperServiceConfig('zwlw', data)
}

export function fetchDeleteHypzZwlwServiceConfig(serviceKey: string) {
  return fetchDeleteHypzPaperServiceConfig('zwlw', serviceKey)
}

export function fetchInitHypzZwlwServiceConfigs() {
  return fetchInitHypzPaperServiceConfigs('zwlw')
}

export function fetchHypzAdzsServiceConfigs() {
  return fetchHypzPaperServiceConfigs('adzs')
}

export function fetchSaveHypzAdzsServiceConfig(data: Partial<HypzYylwServiceConfig>) {
  return fetchSaveHypzPaperServiceConfig('adzs', data)
}

export function fetchDeleteHypzAdzsServiceConfig(serviceKey: string) {
  return fetchDeleteHypzPaperServiceConfig('adzs', serviceKey)
}

export function fetchInitHypzAdzsServiceConfigs() {
  return fetchInitHypzPaperServiceConfigs('adzs')
}

function fetchHypzPaperServiceConfigs(type: HypzPaperServiceType) {
  const safeType = String(type || '')
    .trim()
    .toLowerCase()
  return requestWithUrls<HypzYylwServiceConfig[]>(
    [
      `/api/xtgl/sppz/hypz/${safeType}/services`,
      `/api/system/huoyuan/${safeType}/services`,
      `/api/system/legacy-huoyuan/${safeType}/services`
    ],
    'get'
  )
}

function fetchSaveHypzPaperServiceConfig(
  type: HypzPaperServiceType,
  data: Partial<HypzYylwServiceConfig>
) {
  const safeType = String(type || '')
    .trim()
    .toLowerCase()
  return requestWithUrls<boolean>(
    [
      `/api/xtgl/sppz/hypz/${safeType}/services`,
      `/api/system/huoyuan/${safeType}/services`,
      `/api/system/legacy-huoyuan/${safeType}/services`
    ],
    'post',
    data as unknown as Record<string, unknown>
  )
}

function fetchDeleteHypzPaperServiceConfig(type: HypzPaperServiceType, serviceKey: string) {
  const safeType = String(type || '')
    .trim()
    .toLowerCase()
  const encoded = encodeURIComponent(String(serviceKey || '').trim())
  return requestWithUrls<boolean>(
    [
      `/api/xtgl/sppz/hypz/${safeType}/services/${encoded}`,
      `/api/system/huoyuan/${safeType}/services/${encoded}`,
      `/api/system/legacy-huoyuan/${safeType}/services/${encoded}`
    ],
    'delete'
  )
}

function fetchInitHypzPaperServiceConfigs(type: HypzPaperServiceType) {
  const safeType = String(type || '')
    .trim()
    .toLowerCase()
  return requestWithUrls<{ total: number; success: number; updatedAt: string }>(
    [
      `/api/xtgl/sppz/hypz/${safeType}/services/init`,
      `/api/system/huoyuan/${safeType}/services/init`,
      `/api/system/legacy-huoyuan/${safeType}/services/init`
    ],
    'post'
  )
}
