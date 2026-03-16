import request from '@/utils/http'

type RequestError = {
  code?: number
}

function shouldFallback(error: unknown) {
  const code = Number((error as RequestError | undefined)?.code)
  if (!Number.isFinite(code)) {
    return true
  }
  return code === 404 || code === 405
}

async function requestByMethod<T>(
  url: string,
  method: 'get' | 'post' | 'delete',
  data?: Record<string, unknown>
) {
  if (method === 'get') {
    return request.get<T>({ url, params: data, showErrorMessage: false })
  }
  if (method === 'post') {
    return request.post<T>({ url, data, showErrorMessage: false })
  }
  return request.del<T>({ url, data, showErrorMessage: false })
}

async function requestWithUrls<T>(
  urls: string[],
  method: 'get' | 'post' | 'delete',
  data?: Record<string, unknown>
) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null
  for (let index = 0; index < uniqueUrls.length; index++) {
    try {
      return await requestByMethod<T>(uniqueUrls[index], method, data)
    } catch (error) {
      lastError = error
      if (!shouldFallback(error) || index === uniqueUrls.length - 1) {
        throw error
      }
    }
  }
  throw lastError
}

function tdzhBaseUrls() {
  return ['/api/xtgl/tzpz/tdzh', '/api/system/tz', '/api/system/legacy-tz']
}

interface TdzhPageResponse<T> {
  total: number
  page: number
  size: number
  list: T[]
}

export interface TdzhAccountItem {
  id: number
  account_name: string
  smtp_host: string
  smtp_port: number
  smtp_secure: string
  smtp_user: string
  smtp_pass: string
  from_name: string
  from_email: string
  weight: number
  sort: number
  daily_limit: number
  daily_sent: number
  status: number
  fail_streak: number
  cooldown_until?: string
  last_error?: string
  remark?: string
}

export interface TdzhTemplateItem {
  id: number
  mb_code: string
  mb_name: string
  event_key?: string
  title_tpl: string
  content_tpl: string
  channel_default: string
  variables_demo?: string
  enabled: number
  is_system: number
  sort: number
  remark?: string
}

export function fetchTdzhAccountList(params: {
  page: number
  size: number
  keyword?: string
  status?: number
}) {
  return requestWithUrls<TdzhPageResponse<TdzhAccountItem>>(
    tdzhBaseUrls().map((item) => `${item}/account/list`),
    'get',
    params as unknown as Record<string, unknown>
  ).then((pageData) => ({
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 20)
  }))
}

export function saveTdzhAccount(data: Record<string, unknown>) {
  return requestWithUrls<number>(tdzhBaseUrls().map((item) => `${item}/account/save`), 'post', data)
}

export function removeTdzhAccounts(ids: number[]) {
  return requestWithUrls<boolean>(tdzhBaseUrls().map((item) => `${item}/account/delete`), 'delete', { ids })
}

export function testTdzhAccount(data: Record<string, unknown>) {
  return requestWithUrls<Record<string, unknown>>(tdzhBaseUrls().map((item) => `${item}/account/test`), 'post', data)
}

export function fetchTdzhTemplateList(params: {
  page: number
  size: number
  keyword?: string
  enabled?: number
}) {
  return requestWithUrls<TdzhPageResponse<TdzhTemplateItem>>(
    tdzhBaseUrls().map((item) => `${item}/template/list`),
    'get',
    params as unknown as Record<string, unknown>
  ).then((pageData) => ({
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 20)
  }))
}

export function saveTdzhTemplate(data: Record<string, unknown>) {
  return requestWithUrls<number>(tdzhBaseUrls().map((item) => `${item}/template/save`), 'post', data)
}

export function removeTdzhTemplates(ids: number[]) {
  return requestWithUrls<boolean>(tdzhBaseUrls().map((item) => `${item}/template/delete`), 'delete', { ids })
}

export function testTdzhTemplate(data: Record<string, unknown>) {
  return requestWithUrls<Record<string, unknown>>(tdzhBaseUrls().map((item) => `${item}/template/test`), 'post', data)
}

