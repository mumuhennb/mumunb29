import request from '@/utils/http'

type RequestError = {
  code?: number
  message?: string
}

export interface SpszRow {
  cid: number
  sort: number
  name: string
  price: string
  price_view: string
  getnoun: string
  noun: string
  content: string
  queryplat: number | string
  docking: number | string
  yunsuan: '*' | '+'
  status: number
  fenlei: string
  addtime: string
  cx_name?: string
  add_name?: string
  newSort?: number
  newPrice?: string
}

export interface SpszListParams {
  page: number
  pagesize: number
  keyword?: string
  fenlei?: string
  huoyuan?: string
  shangjiastatus?: '' | '0' | '1'
}

export interface SpszListResponse {
  code: number
  msg: string
  data: SpszRow[]
  count: number
  pagesize: number
  current_page: number
  last_page: number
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

async function requestWithFallback<T>(
  primaryUrl: string,
  fallbackUrl: string,
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>
) {
  try {
    if (method === 'get') {
      return await request.get<T>({ url: primaryUrl, params: data, showErrorMessage: false })
    }
    if (method === 'post') {
      return await request.post<T>({ url: primaryUrl, data, showErrorMessage: false })
    }
    if (method === 'put') {
      return await request.put<T>({ url: primaryUrl, data, showErrorMessage: false })
    }
    return await request.del<T>({ url: primaryUrl, data, showErrorMessage: false })
  } catch (error) {
    if (!shouldFallback(error)) {
      throw error
    }
    if (method === 'get') {
      return request.get<T>({ url: fallbackUrl, params: data, showErrorMessage: false })
    }
    if (method === 'post') {
      return request.post<T>({ url: fallbackUrl, data, showErrorMessage: false })
    }
    if (method === 'put') {
      return request.put<T>({ url: fallbackUrl, data, showErrorMessage: false })
    }
    return request.del<T>({ url: fallbackUrl, data, showErrorMessage: false })
  }
}

const API = {
  primary: '/api/xtgl/sppz/spsz',
  fallback: '/api/system/shangpin'
}

export function fetchSpszFenleiOptions() {
  return requestWithFallback<Array<{ id: number; name: string }>>(
    `${API.primary}/fenlei-options`,
    `${API.fallback}/fenlei-options`,
    'get'
  )
}

export function fetchSpszHuoyuanOptions() {
  return requestWithFallback<Array<{ hid: number; name: string }>>(
    `${API.primary}/huoyuan-options`,
    `${API.fallback}/huoyuan-options`,
    'get'
  )
}

export function fetchSpszList(params: SpszListParams) {
  return requestWithFallback<SpszListResponse>(
    `${API.primary}/classlist`,
    `${API.fallback}/classlist`,
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchSpszUpclass(payload: Record<string, unknown>) {
  return requestWithFallback<boolean>(
    `${API.primary}/upclass`,
    `${API.fallback}/upclass`,
    'post',
    payload
  )
}

export function fetchSpszDelete(cid: number) {
  return requestWithFallback<boolean>(
    `${API.primary}/deleteclass`,
    `${API.fallback}/deleteclass`,
    'post',
    { cid }
  )
}

export function fetchSpszBatchDelete(cids: number[]) {
  return requestWithFallback<boolean>(
    `${API.primary}/batchdeleteclass`,
    `${API.fallback}/batchdeleteclass`,
    'post',
    { cids }
  )
}

export function fetchSpszBatchStatus(cids: number[], status: 0 | 1) {
  return requestWithFallback<boolean>(
    `${API.primary}/batchupdatestatus`,
    `${API.fallback}/batchupdatestatus`,
    'post',
    { cids, status }
  )
}

export function fetchSpszBatchPriceSort(
  updates: Array<{ cid: number; newPrice: string; newSort: number }>
) {
  return requestWithFallback<boolean>(
    `${API.primary}/batchupdatepricesort`,
    `${API.fallback}/batchupdatepricesort`,
    'post',
    { updates }
  )
}

export function fetchSpszBatchMore(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/upclass-pl`,
    `${API.fallback}/upclass-pl`,
    'post',
    payload
  )
}

export function fetchSpszSecret(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/batchaddsecretprice2`,
    `${API.fallback}/batchaddsecretprice2`,
    'post',
    payload
  )
}

export function fetchSpszKeyword(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/keyword-update`,
    `${API.fallback}/keyword-update`,
    'post',
    payload
  )
}

export function fetchSpszSmartSort(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/smart-sort`,
    `${API.fallback}/smart-sort`,
    'post',
    payload
  )
}
