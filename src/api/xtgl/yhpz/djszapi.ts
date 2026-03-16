import request from '@/utils/http'

export interface DjszLevelItem {
  id: number
  sortOrder: number
  levelName: string
  levelRate: string
  openPrice: string
  addAgentFeeEnabled: number
  priceChangeFeeEnabled: number
  enabled: number
  createdAt: string
}

interface DjszLevelPageResponse {
  total: number
  page: number
  size: number
  list: DjszLevelItem[]
}

type RequestError = {
  code?: number
  message?: string
  data?: {
    msg?: string
    message?: string
  }
}

export interface DjszLevelListParams {
  page: number
  size: number
  keyword?: string
  enabled?: 0 | 1
}

export interface DjszLevelSavePayload {
  sortOrder: number
  levelName: string
  levelRate: number
  openPrice: number
  addAgentFeeEnabled: 0 | 1
  priceChangeFeeEnabled: 0 | 1
  enabled?: 0 | 1
}

export interface DjszLevelUpdatePayload {
  sortOrder?: number
  levelName?: string
  levelRate?: number
  openPrice?: number
  addAgentFeeEnabled?: 0 | 1
  priceChangeFeeEnabled?: 0 | 1
  enabled?: 0 | 1
}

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

async function requestWithFallback<T>(
  urls: string[],
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>
) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null

  for (let index = 0; index < uniqueUrls.length; index += 1) {
    const url = uniqueUrls[index]
    try {
      return await requestByMethod<T>(url, method, data)
    } catch (error) {
      lastError = error
      if (!shouldFallback(error) || index === uniqueUrls.length - 1) {
        throw error
      }
    }
  }

  throw lastError
}

const DJSZ_LEVEL_PATHS = [
  '/api/xtgl/yhpz/djsz',
  '/api/system/user-levels',
  '/api/system/legacy-user-levels',
  '/api/user-levels',
  '/system/user-levels'
]

export async function fetchDjszLevelList(params: DjszLevelListParams) {
  const pageData = await requestWithFallback<DjszLevelPageResponse>(
    DJSZ_LEVEL_PATHS,
    'get',
    params as unknown as Record<string, unknown>
  )

  return {
    records: Array.isArray(pageData.list) ? pageData.list : [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 25)
  }
}

export function createDjszLevel(payload: DjszLevelSavePayload) {
  return requestWithFallback<number>(
    DJSZ_LEVEL_PATHS,
    'post',
    payload as unknown as Record<string, unknown>
  )
}

export function fetchDjszLevelDetail(id: number) {
  const urls = DJSZ_LEVEL_PATHS.flatMap((basePath) => [`${basePath}/detail/${id}`, `${basePath}/${id}`])
  return requestWithFallback<DjszLevelItem>(urls, 'get')
}

export function updateDjszLevel(id: number, payload: DjszLevelUpdatePayload) {
  const urls = DJSZ_LEVEL_PATHS.map((basePath) => `${basePath}/${id}`)
  return requestWithFallback<boolean>(urls, 'put', payload as unknown as Record<string, unknown>)
}

export function deleteDjszLevel(id: number) {
  const urls = DJSZ_LEVEL_PATHS.map((basePath) => `${basePath}/${id}`)
  return requestWithFallback<boolean>(urls, 'delete')
}

export const fetch_djszapi_list = fetchDjszLevelList
export const fetch_djszapi_detail = fetchDjszLevelDetail
export const save_djszapi = createDjszLevel
export const remove_djszapi = deleteDjszLevel
