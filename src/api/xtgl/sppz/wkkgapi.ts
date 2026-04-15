import request from '@/utils/http'

type RequestError = {
  code?: number
  message?: string
}

export interface WkkgItem {
  cid: number
  name: string
  status: 0 | 1
  fenlei: string
  docking: string
  fenlei_name?: string
  docking_name?: string
  gaimi: 0 | 1
  zanting: 0 | 1
  rizhi: 0 | 1
  fankui: 0 | 1
  youxian: 0 | 1
  qiehuanxiangmu: 0 | 1
  zdyfskg: 0 | 1
  zdysckg: 0 | 1
  kjxxkg: 0 | 1
  shoudongjiaojuankg: 0 | 1
  anquanmoshikg: 0 | 1
  zhsrzkg: 0 | 1
  kechengzhuanhuankg: 0 | 1
  shichangxiugaikg: 0 | 1
  zhouqixiugaikg: 0 | 1
  yjyxuexijilukg: 0 | 1
}

export interface WkkgListParams {
  page: number
  size: number
  keyword?: string
  fenlei?: number
  docking?: number
  status?: number
}

export interface WkkgListResponse {
  list: WkkgItem[]
  total: number
  page: number
  size: number
  stats?: {
    total?: number
    enabled?: number
  }
}

export interface WkkgOption {
  id?: number
  hid?: number
  name: string
}

const API = {
  primary: '/api/xtgl/sppz/wkkg',
  fallback: '/api/system/classkaiguan',
  fallbackLegacy: '/api/system/legacy-classkaiguan'
}

function shouldFallback(error: unknown) {
  const err = error as RequestError | undefined
  const code = Number(err?.code)
  const message = String(err?.message || '').toLowerCase()
  if (message.includes('no static resource')) {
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
  primaryUrl: string,
  fallbackUrl: string,
  fallbackLegacyUrl: string,
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>
) {
  try {
    return await requestByMethod<T>(primaryUrl, method, data)
  } catch (error) {
    if (!shouldFallback(error)) {
      throw error
    }
  }

  try {
    return await requestByMethod<T>(fallbackUrl, method, data)
  } catch (error) {
    if (!shouldFallback(error)) {
      throw error
    }
  }

  return requestByMethod<T>(fallbackLegacyUrl, method, data)
}

export function fetchWkkgList(params: WkkgListParams) {
  return requestWithFallback<WkkgListResponse>(
    `${API.primary}/list`,
    `${API.fallback}/list`,
    `${API.fallbackLegacy}/list`,
    'get',
    params as unknown as Record<string, unknown>
  )
}

export function fetchWkkgFenleiOptions() {
  return requestWithFallback<WkkgOption[]>(
    `${API.primary}/fenlei-options`,
    `${API.fallback}/fenlei-options`,
    `${API.fallbackLegacy}/fenlei-options`,
    'get'
  )
}

export function fetchWkkgHuoyuanOptions() {
  return requestWithFallback<WkkgOption[]>(
    `${API.primary}/huoyuan-options`,
    `${API.fallback}/huoyuan-options`,
    `${API.fallbackLegacy}/huoyuan-options`,
    'get'
  )
}

export function fetchWkkgUpdate(cid: number, updates: Record<string, number>) {
  return requestWithFallback<boolean>(
    `${API.primary}/update`,
    `${API.fallback}/update`,
    `${API.fallbackLegacy}/update`,
    'post',
    { cid, updates }
  )
}

export function fetchWkkgBatchUpdate(cids: number[], updates: Record<string, number>) {
  return requestWithFallback<boolean>(
    `${API.primary}/batch-update`,
    `${API.fallback}/batch-update`,
    `${API.fallbackLegacy}/batch-update`,
    'post',
    { cids, updates }
  )
}
