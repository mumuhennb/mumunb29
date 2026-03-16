import request from '@/utils/http'

export interface CzjlItem {
  oid: number
  payUser: string
  out_trade_no: string
  trade_no: string
  addtime: string
  type: string
  uid: number
  endtime: string
  name: string
  money: string
  money2: string
  status: string
  statusText: string
  ip: string
}

interface CzjlListResponse {
  total: number
  page: number
  size: number
  list: CzjlItem[]
}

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

async function requestWithUrls<T>(urls: string[], params: Record<string, unknown>) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null

  for (let index = 0; index < uniqueUrls.length; index++) {
    const url = uniqueUrls[index]
    try {
      return await request.get<T>({
        url,
        params,
        showErrorMessage: false
      })
    } catch (error: unknown) {
      lastError = error
      if (!shouldFallback(error) || index === uniqueUrls.length - 1) {
        throw error
      }
    }
  }

  throw lastError
}

export async function fetchCzjlList(params: {
  page: number
  size: number
  keyword?: string
  status?: string
  paytype?: string
}) {
  const pageData = await requestWithUrls<CzjlListResponse>(
    [
      '/api/xtgl/zjgl/czjl/list',
      '/api/xtgl/zjgl/czjl',
      '/api/system/paylist/list',
      '/api/system/paylist',
      '/api/system/legacy-paylist/list',
      '/api/system/legacy-paylist'
    ],
    params as unknown as Record<string, unknown>
  )
  return {
    records: pageData.list || [],
    total: Number(pageData.total || 0),
    current: Number(pageData.page || params.page || 1),
    size: Number(pageData.size || params.size || 15)
  }
}
