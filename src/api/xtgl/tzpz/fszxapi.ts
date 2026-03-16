import request from '@/utils/http'

type RequestError = {
  code?: number
}

interface FszxPageResponse<T> {
  total: number
  page: number
  size: number
  list: T[]
}

export interface FszxTemplateItem {
  id: number
  mb_code: string
  mb_name: string
  title_tpl: string
  content_tpl: string
  channel_default: string
  enabled: number
}

export interface FszxUserItem {
  uid: number
  user: string
  name: string
  active: string
  email?: string
  wxshowdoc?: string
}

export interface FszxTaskItem {
  id: number
  rw_no: string
  mb_snapshot_title: string
  target_type: string
  channel_list: string
  status: string
  sent_success: number
  sent_fail: number
  sent_skip: number
  schedule_time?: string
  created_name?: string
}

export interface FszxLogItem {
  id: number
  rw_id: number
  rw_no: string
  uid: number
  user: string
  channel: string
  receiver: string
  status: string
  error_message?: string
  send_time?: string
}

export interface FszxChannelStatsItem {
  channel: 'showdoc' | 'email' | 'tg' | string
  total: number
  success: number
  failed: number
  skipped: number
}

function shouldFallback(error: unknown) {
  const code = Number((error as RequestError | undefined)?.code)
  if (!Number.isFinite(code)) return true
  return code === 404 || code === 405
}

async function requestByMethod<T>(
  url: string,
  method: 'get' | 'post',
  payload?: Record<string, unknown>
) {
  if (method === 'get') {
    return request.get<T>({ url, params: payload, showErrorMessage: false })
  }
  return request.post<T>({ url, data: payload, showErrorMessage: false })
}

async function requestWithFallback<T>(
  urls: string[],
  method: 'get' | 'post',
  payload?: Record<string, unknown>
) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null
  for (let index = 0; index < uniqueUrls.length; index++) {
    try {
      return await requestByMethod<T>(uniqueUrls[index], method, payload)
    } catch (error) {
      lastError = error
      if (!shouldFallback(error) || index === uniqueUrls.length - 1) {
        throw error
      }
    }
  }
  throw lastError
}

function fszxBaseUrls() {
  return ['/api/xtgl/tzpz/fszx', '/api/xtgl/tzpz/tdzh', '/api/system/tz', '/api/system/legacy-tz']
}

export async function fetchFszxTemplateOptions(params: {
  page: number
  size: number
  keyword?: string
  enabled?: number
}) {
  const pageData = await requestWithFallback<FszxPageResponse<FszxTemplateItem>>(
    fszxBaseUrls().map((item) => `${item}/template/list`),
    'get',
    params as unknown as Record<string, unknown>
  )
  return {
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 20)
  }
}

export function fetchFszxUsers(params?: { keyword?: string; limit?: number }) {
  return requestWithFallback<FszxUserItem[]>(
    fszxBaseUrls().map((item) => `${item}/user/list`),
    'get',
    (params || {}) as unknown as Record<string, unknown>
  )
}

export function createFszxTask(data: Record<string, unknown>) {
  return requestWithFallback<number>(
    fszxBaseUrls().map((item) => `${item}/task/create`),
    'post',
    data
  )
}

export async function fetchFszxTaskPage(params: {
  page: number
  size: number
  keyword?: string
  status?: string
}) {
  const pageData = await requestWithFallback<FszxPageResponse<FszxTaskItem>>(
    fszxBaseUrls().map((item) => `${item}/task/list`),
    'get',
    params as unknown as Record<string, unknown>
  )
  return {
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 20)
  }
}

export function runFszxTask(id: number) {
  return requestWithFallback<Record<string, unknown>>(
    fszxBaseUrls().map((item) => `${item}/task/${id}/run`),
    'post',
    {}
  )
}

export function runFszxPendingTasks(limit = 20) {
  return requestWithFallback<Record<string, number>>(
    fszxBaseUrls().map((item) => `${item}/task/run-pending`),
    'post',
    { limit }
  )
}

export function cancelFszxTask(id: number) {
  return requestWithFallback<boolean>(
    fszxBaseUrls().map((item) => `${item}/task/${id}/cancel`),
    'post',
    {}
  )
}

export function retryFszxFailedTask(id: number) {
  return requestWithFallback<Record<string, unknown>>(
    fszxBaseUrls().map((item) => `${item}/task/${id}/retry-failed`),
    'post',
    {}
  )
}

export async function fetchFszxLogPage(params: {
  page: number
  size: number
  taskId?: number
  uid?: number
  channel?: string
  status?: string
  keyword?: string
}) {
  const pageData = await requestWithFallback<FszxPageResponse<FszxLogItem>>(
    fszxBaseUrls().map((item) => `${item}/log/list`),
    'get',
    {
      page: params.page,
      size: params.size,
      rwId: params.taskId,
      uid: params.uid,
      channel: params.channel,
      status: params.status,
      keyword: params.keyword
    }
  )
  return {
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 20)
  }
}

export function fetchFszxChannelStats() {
  return requestWithFallback<FszxChannelStatsItem[]>(
    fszxBaseUrls().map((item) => `${item}/log/channel-stats`),
    'get'
  )
}
