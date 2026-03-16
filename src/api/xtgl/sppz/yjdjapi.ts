import request from '@/utils/http'

type RequestError = {
  code?: number
  message?: string
  data?: {
    msg?: string
    message?: string
  }
}

export interface YjdjHuoyuanItem {
  hid: number | string
  name: string
  url?: string
  status?: string
  token?: string
  cookie?: string
  user?: string
  pass?: string
  money?: string | number | null
  endtime?: string | null
}

export interface YjdjFenleiItem {
  id: number | string
  name: string
}

export interface YjdjGoodsItem {
  cid: string | number
  name?: string
  fenlei?: string | number
  fenleiname?: string
  category_name?: string
  price?: string | number
  content?: string
  has?: boolean
  localPrice?: string | number | null
  [key: string]: any
}

export interface YjdjGoodsResponse {
  data: YjdjGoodsItem[]
  remoteCate: Array<Record<string, any>>
  lastCacheAt: string
  fromCache: number
}

export interface YjdjCreateFenleiResponse {
  id: number | string
  name: string
  sort: number | string
  status?: string
  topSort?: number | string
}

export interface YjdjAddPreviewResponse {
  selectedCount: number
  willAddCount: number
  existsCount: number
  missingCount: number
  existsSample: string[]
  missingSample: string[]
  previewRows: Array<{
    cid: string
    name: string
    price: number
    newPrice: number
  }>
}

export interface YjdjTaskItem {
  id: string
  action: 'addClass' | 'updatePrice' | 'updateContent' | string
  status: 'pending' | 'running' | 'success' | 'failed' | string
  message: string
  total: number
  processed: number
  successCount: number
  failCount: number
  progress: number
  retryable: boolean
  createdAt: string
  updatedAt: string
  finishedAt: string
  failedItems: Array<{ cid?: string; reason?: string }>
}

const YJDJ_PREFIXES = ['/api/xtgl/sppz/yjdj', '/api/system/yjdj', '/api/system/legacy-yjdj']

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

function withYjdjPaths(paths: string[]) {
  const urls: string[] = []
  YJDJ_PREFIXES.forEach((prefix) => {
    paths.forEach((path) => {
      urls.push(`${prefix}${path}`)
    })
  })
  return urls
}

async function requestWithFallback<T>(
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

export function fetchYjdjHuoyuanList() {
  return requestWithFallback<YjdjHuoyuanItem[]>(withYjdjPaths(['/huoyuan', '/huoyuan-list']), 'get')
}

export function fetchYjdjFenleiList() {
  return requestWithFallback<YjdjFenleiItem[]>(withYjdjPaths(['/fenlei', '/fenlei-list']), 'get')
}

export function fetchYjdjCreateFenlei(params: { name: string }) {
  return requestWithFallback<YjdjCreateFenleiResponse | number | string>(
    [
      ...withYjdjPaths(['/fenlei-create', '/fenleiCreate']),
      '/api/system/fenlei',
      '/api/system/legacy-fenlei'
    ],
    'post',
    params as unknown as Record<string, unknown>
  ).then((ret) => {
    if (ret && typeof ret === 'object' && 'id' in ret) {
      return ret as YjdjCreateFenleiResponse
    }
    const id = Number(ret)
    if (Number.isFinite(id) && id > 0) {
      return {
        id,
        name: params.name,
        sort: 0,
        status: '1',
        topSort: 0
      } satisfies YjdjCreateFenleiResponse
    }
    throw new Error('create fenlei response invalid')
  })
}

export function fetchYjdjGoods(params: { hid: number | string; interfaceType: number | string }) {
  return requestWithFallback<YjdjGoodsResponse>(
    withYjdjPaths(['/goods', '/api-class-get', '/apiClassGet']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjRefreshRemote(params: {
  hid: number | string
  interfaceType: number | string
}) {
  return requestWithFallback<{ msg: string; lastCacheAt: string }>(
    withYjdjPaths(['/refresh-remote', '/refreshRemote']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjAddClass(params: {
  hid: number | string
  cateId: number | string
  addMode: string
  addCode: number | string
  addPlus?: number | string
  interfaceType: number | string
  list: Array<number | string>
}) {
  return requestWithFallback<{ msg: string; okNum: number; errorNum: number }>(
    withYjdjPaths(['/add-class', '/addClass']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjUpdatePrice(params: {
  hid: number | string
  addMode: string
  addCode: number | string
  addPlus?: number | string
  interfaceType: number | string
}) {
  return requestWithFallback<{ msg: string; okNum: number; errorNum: number }>(
    withYjdjPaths(['/update-price', '/updatePrice']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjUpdateContent(params: {
  hid: number | string
  interfaceType: number | string
}) {
  return requestWithFallback<{ msg: string; updatedCount: number }>(
    withYjdjPaths(['/update-content', '/updateContent']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjUpdateName(params: {
  hid: number | string
  interfaceType: number | string
}) {
  return requestWithFallback<{ msg: string; updatedCount: number }>(
    withYjdjPaths(['/update-name', '/updateName']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjCheckBalance(params: { hid: number | string }) {
  return requestWithFallback<{ msg: string; balance: string | number; name: string }>(
    withYjdjPaths(['/check-balance', '/checkBalance']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjReplaceKeyword(params: {
  hid: number | string
  oldKeyword: string
  newKeyword: string
}) {
  return requestWithFallback<{ msg: string; updatedCount: number }>(
    withYjdjPaths(['/replace-keyword', '/ghgjc']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjPreviewAddClass(params: {
  hid: number | string
  cateId: number | string
  addMode: string
  addCode: number | string
  addPlus?: number | string
  interfaceType: number | string
  list: Array<number | string>
}) {
  return requestWithFallback<YjdjAddPreviewResponse>(
    withYjdjPaths(['/preview-add-class', '/previewAddClass']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjCreateTask(params: {
  action: 'addClass' | 'updatePrice' | 'updateContent' | string
  payload: Record<string, unknown>
}) {
  return requestWithFallback<{ taskId: string; status: string; action: string; createdAt: string }>(
    withYjdjPaths(['/task-create', '/taskCreate']),
    'post',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjTaskList(params?: { limit?: number }) {
  return requestWithFallback<YjdjTaskItem[]>(
    withYjdjPaths(['/task-list', '/tasks']),
    'get',
    (params || {}) as unknown as Record<string, unknown>
  )
}

export function fetchYjdjTaskDetail(params: { taskId: string }) {
  return requestWithFallback<YjdjTaskItem>(
    withYjdjPaths(['/task', '/task-detail']),
    'get',
    params as unknown as Record<string, unknown>
  )
}

export function fetchYjdjTaskRetry(params: { taskId: string }) {
  return requestWithFallback<{ taskId: string; status: string; action: string; createdAt: string }>(
    withYjdjPaths(['/task-retry', '/taskRetry']),
    'post',
    params as unknown as Record<string, unknown>
  )
}
