import request from '@/utils/http'

type RequestError = {
  code?: number
}

export interface HyjkFenleiItem {
  id: string
  name: string
}

export interface HyjkHuoyuanItem {
  hid: number | string
  name: string
  huoyuan_listen?: number
  price_rate?: number
  category_price?: Record<string, number>
  price_add?: number
  category_add?: Record<string, number>
  skip_rule?: Record<string, any>
  replace_rule?: Array<{ from: string; to: string }>
  klsj_on?: number
  fenlei_list?: Array<{ fenlei_id: string; fenlei_name: string }>
  [key: string]: any
}

export interface HyjkHuoyuanResponse {
  data: HyjkHuoyuanItem[]
  all_fenlei?: Array<{ id?: string; name?: string; fenlei_id?: string; fenlei_name?: string }>
  klsjkg: number
  qzkg: number
  tgkg: number
  flyskg: number
  price_mode: number
}

export interface HyjkLogsParams {
  page: number
  page_size: number
  field?: string
  kw?: string
}

export interface HyjkLogItem {
  id: number
  product_id: number
  huoyuan_id: number
  huoyuan_name: string
  platform_name: string
  fenlei_id: number
  fenlei_name: string
  action: string
  data_before: string
  data_after: string
  operator: string
  op_time: string
  remark: string
  push_status: number
}

export interface HyjkLogsResponse {
  data: HyjkLogItem[]
  total: number
  page: number
  page_size: number
}

function shouldFallback(error: unknown) {
  const code = Number((error as RequestError | undefined)?.code)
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

export function fetchHyjkAllFenlei() {
  return requestWithFallback<HyjkFenleiItem[]>(
    '/api/xtgl/sppz/hyjk/all-fenlei',
    '/api/system/jkhy/all-fenlei',
    'get'
  )
}

export function fetchHyjkHuoyuanWithFenlei() {
  return requestWithFallback<HyjkHuoyuanResponse>(
    '/api/xtgl/sppz/hyjk/huoyuan-with-fenlei',
    '/api/system/jkhy/huoyuan-with-fenlei',
    'get'
  )
}

export function fetchHyjkConfig() {
  return requestWithFallback<Record<string, any>>(
    '/api/xtgl/sppz/hyjk/config',
    '/api/system/jkhy/config',
    'get'
  )
}

export function fetchHyjkSaveConfig(payload: Record<string, unknown>) {
  return requestWithFallback<boolean>(
    '/api/xtgl/sppz/hyjk/config',
    '/api/system/jkhy/config',
    'post',
    payload
  )
}

export function fetchHyjkSaveBaseConfig(payload: Record<string, unknown>) {
  return requestWithFallback<boolean>(
    '/api/xtgl/sppz/hyjk/config/base',
    '/api/system/jkhy/config/base',
    'post',
    payload
  )
}

export function fetchHyjkSaveSourcesConfig(payload: Record<string, unknown>) {
  return requestWithFallback<boolean>(
    '/api/xtgl/sppz/hyjk/config/sources',
    '/api/system/jkhy/config/sources',
    'post',
    payload
  )
}

export function fetchHyjkSaveRulesConfig(payload: Record<string, unknown>) {
  return requestWithFallback<boolean>(
    '/api/xtgl/sppz/hyjk/config/rules',
    '/api/system/jkhy/config/rules',
    'post',
    payload
  )
}

export function fetchHyjkClearConfig() {
  return requestWithFallback<boolean>(
    '/api/xtgl/sppz/hyjk/config',
    '/api/system/jkhy/config',
    'delete'
  )
}

export function fetchHyjkLogs(params: HyjkLogsParams) {
  return requestWithFallback<HyjkLogsResponse>(
    '/api/xtgl/sppz/hyjk/logs',
    '/api/system/jkhy/logs',
    'get',
    params as unknown as Record<string, unknown>
  )
}

export function fetchHyjkShowdocTest(url: string) {
  return requestWithFallback<{ success: boolean; msg: string; raw?: string }>(
    '/api/xtgl/sppz/hyjk/showdoc/test',
    '/api/system/jkhy/showdoc/test',
    'post',
    { url }
  )
}

export function fetchHyjkShowdocQrcode() {
  return requestWithFallback<{ url: string; qrscene: string }>(
    '/api/xtgl/sppz/hyjk/showdoc/qrcode',
    '/api/system/jkhy/showdoc/qrcode',
    'get'
  )
}

export function fetchHyjkShowdocScanStatus(qrscene: string) {
  return requestWithFallback<{
    status: string
    msg?: string
    token?: string
    url?: string
    raw?: any
  }>('/api/xtgl/sppz/hyjk/showdoc/scan-status', '/api/system/jkhy/showdoc/scan-status', 'post', {
    qrscene
  })
}

export function fetchHyjkPrefixExecute() {
  return requestWithFallback<{ all: number; succ: number; fail: number; logs: any[]; msg: string }>(
    '/api/xtgl/sppz/hyjk/prefix/execute',
    '/api/system/jkhy/prefix/execute',
    'post',
    {}
  )
}

export function fetchHyjkPrefixImpactPreview() {
  return requestWithFallback<{ all: number; succ: number; fail: number; logs: any[]; msg: string }>(
    '/api/xtgl/sppz/hyjk/prefix/impact-preview',
    '/api/system/jkhy/prefix/impact-preview',
    'post',
    {}
  )
}

export function fetchHyjkPrefixPreview(name: string, fenleiId: string) {
  return requestWithFallback<{ before: string; after: string; rule: any }>(
    '/api/xtgl/sppz/hyjk/prefix/preview',
    '/api/system/jkhy/prefix/preview',
    'post',
    { name, fenlei_id: fenleiId }
  )
}
