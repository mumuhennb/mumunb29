import request from '@/utils/http'

type RequestError = {
  code?: number
  message?: string
}

export interface DdlbOrderRow {
  oid: number
  uid: number
  cid: number
  fenlei: number | string
  hid: number | string
  pt?: string
  yid: string
  ptname: string
  school: string
  user: string
  pass: string
  kcname: string
  status: string
  dockstatus: string | number
  process: string
  remarks: string
  fees: string
  addtime: string
  miaoshua?: string | number
  noun?: string
  gaimi?: number
  zanting?: number
  rizhi?: number
  fankui?: number
  youxian?: number
  qiehuanxiangmu?: number
  zdyfskg?: number
  zdysckg?: number
  kjxxkg?: number
  shoudongjiaojuankg?: number
  anquanmoshikg?: number
  zhsrzkg?: number
  kechengzhuanhuankg?: number
  shichangxiugaikg?: number
  zhouqixiugaikg?: number
  yjyxuexijilukg?: number
}

export interface DdlbOrderListResponse {
  code: number
  data: DdlbOrderRow[]
  current_page: number
  last_page: number
  uid: number
  count: number
  pagesize: number
}

const API = {
  primary: '/api/ddlb',
  fallback: '/api/system/dingdan',
  legacy: '/api/system/legacy-dingdan'
}

type DdlbListEndpointKey =
  | 'primary'
  | 'fallbackOrderlist'
  | 'legacyOrderlist'
  | 'fallbackOrderlistfl'
  | 'legacyOrderlistfl'
  | 'fallbackDispatchOrderlist'
  | 'legacyDispatchOrderlist'

const DDLB_LIST_ENDPOINTS: Array<{ key: DdlbListEndpointKey; url: string }> = [
  { key: 'primary', url: `${API.primary}/orderlist` },
  { key: 'fallbackOrderlist', url: `${API.fallback}/orderlist` },
  { key: 'legacyOrderlist', url: `${API.legacy}/orderlist` },
  { key: 'fallbackOrderlistfl', url: `${API.fallback}/orderlistfl` },
  { key: 'legacyOrderlistfl', url: `${API.legacy}/orderlistfl` },
  { key: 'fallbackDispatchOrderlist', url: `${API.fallback}/dispatch?act=orderlist` },
  { key: 'legacyDispatchOrderlist', url: `${API.legacy}/dispatch?act=orderlist` }
]

let cachedDdlbListEndpoint: DdlbListEndpointKey | null = null
let cachedClassOptions: Array<{ cid: number; name: string }> | null = null

function shouldFallback(error: unknown) {
  const err = error as RequestError | undefined
  const code = Number(err?.code)
  const message = String(err?.message || '').toLowerCase()
  if (message.includes('no static resource')) return true
  if (!Number.isFinite(code)) return true
  return code === 404 || code === 405
}

async function requestWithFallback<T>(
  primaryUrl: string,
  fallbackUrl: string,
  method: 'get' | 'post' | 'put' | 'delete',
  data?: Record<string, unknown>,
  legacyUrl?: string
) {
  const fallbackUrls = [fallbackUrl, legacyUrl].filter(Boolean) as string[]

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
    if (!shouldFallback(error)) throw error
  }

  let lastError: unknown = null
  for (const url of fallbackUrls) {
    try {
      if (method === 'get') {
        return await request.get<T>({ url, params: data, showErrorMessage: false })
      }
      if (method === 'post') {
        return await request.post<T>({ url, data, showErrorMessage: false })
      }
      if (method === 'put') {
        return await request.put<T>({ url, data, showErrorMessage: false })
      }
      return await request.del<T>({ url, data, showErrorMessage: false })
    } catch (error) {
      if (!shouldFallback(error)) throw error
      lastError = error
    }
  }

  throw lastError || new Error('ddlb api unavailable')
}

async function postDdlbListByEndpoint(
  endpointKey: DdlbListEndpointKey,
  payload: Record<string, unknown>
) {
  const endpoint = DDLB_LIST_ENDPOINTS.find((item) => item.key === endpointKey)
  if (!endpoint) throw new Error(`Unknown ddlb endpoint: ${endpointKey}`)
  return request.post<DdlbOrderListResponse>({
    url: endpoint.url,
    data: payload,
    showErrorMessage: false
  })
}

export function fetchDdlbClassOptions() {
  if (cachedClassOptions) {
    return Promise.resolve(cachedClassOptions)
  }
  return requestWithFallback<Array<{ cid: number; name: string }>>(
    `${API.primary}/class-options`,
    `${API.fallback}/class-options`,
    'get',
    undefined,
    `${API.legacy}/class-options`
  ).then((res) => {
    cachedClassOptions = Array.isArray(res) ? res : []
    return cachedClassOptions
  })
}

export function fetchDdlbOrderList(payload: Record<string, unknown>) {
  const tryKnownEndpoint = async () => {
    if (!cachedDdlbListEndpoint) return null
    try {
      return await postDdlbListByEndpoint(cachedDdlbListEndpoint, payload)
    } catch (error) {
      if (!shouldFallback(error)) throw error
      cachedDdlbListEndpoint = null
      return null
    }
  }

  const probeEndpoints = async () => {
    let lastError: unknown = null
    for (const endpoint of DDLB_LIST_ENDPOINTS) {
      try {
        const res = await postDdlbListByEndpoint(endpoint.key, payload)
        cachedDdlbListEndpoint = endpoint.key
        return res
      } catch (error) {
        if (!shouldFallback(error)) throw error
        lastError = error
      }
    }
    throw lastError || new Error('ddlb order list api unavailable')
  }

  return tryKnownEndpoint().then((res) => {
    if (res) return res
    return probeEndpoints()
  })
}

export function updateDdlbStatus(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/status-order`,
    `${API.fallback}/status-order`,
    'post',
    payload,
    `${API.legacy}/status-order`
  )
}

export function batchSyncDdlbOrders(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/batch-sync`,
    `${API.fallback}/batch-sync`,
    'post',
    payload,
    `${API.legacy}/batch-sync`
  )
}

export function batchResubmitDdlbOrders(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/batch-resubmit`,
    `${API.fallback}/batch-resubmit`,
    'post',
    payload,
    `${API.legacy}/batch-resubmit`
  )
}

export function batchDeleteDdlbOrders(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/batch-delete`,
    `${API.fallback}/batch-delete`,
    'post',
    payload,
    `${API.legacy}/batch-delete`
  )
}

export function syncDdlbOrder(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/uporder`,
    `${API.fallback}/uporder`,
    'post',
    { oid },
    `${API.legacy}/uporder`
  )
}

export function resubmitDdlbOrder(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/bs`,
    `${API.fallback}/bs`,
    'post',
    { oid },
    `${API.legacy}/bs`
  )
}

export function stopDdlbOrder(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/stop`,
    `${API.fallback}/stop`,
    'post',
    { oid },
    `${API.legacy}/stop`
  )
}

export function prioritizeDdlbOrder(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/youxian`,
    `${API.fallback}/youxian`,
    'post',
    { oid },
    `${API.legacy}/youxian`
  )
}

export function submitDdlbFeedback(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/fankui`,
    `${API.fallback}/fankui`,
    'post',
    payload,
    `${API.legacy}/fankui`
  )
}

export function changeDdlbPassword(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/gaimi`,
    `${API.fallback}/gaimi`,
    'post',
    payload,
    `${API.legacy}/gaimi`
  )
}

export function retryDdlbDock(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/duijie`,
    `${API.fallback}/duijie`,
    'post',
    { oid },
    `${API.legacy}/duijie`
  )
}

export function fetchDdlbRunLog(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/cha-logwk`,
    `${API.fallback}/cha-logwk`,
    'post',
    { oid },
    `${API.legacy}/cha-logwk`
  )
}

export function fetchDdlbOrderTrace(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/order-trace`,
    `${API.fallback}/order-trace`,
    'post',
    { oid },
    `${API.legacy}/order-trace`
  )
}

export function fetchDdlbZhsLog(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/cha-zhs-log`,
    `${API.fallback}/cha-zhs-log`,
    'post',
    { oid },
    `${API.legacy}/cha-zhs-log`
  )
}

export function fetchDdlbYjyStudyLog(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/yjy-study-log`,
    `${API.fallback}/yjy-study-log`,
    'post',
    { oid },
    `${API.legacy}/yjy-study-log`
  )
}

export function submitDdlbTicket(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/submit-gongdan`,
    `${API.fallback}/submit-gongdan`,
    'post',
    payload,
    `${API.legacy}/submit-gongdan`
  )
}

export function fetchDdlbProjectOptions(oid: number) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/getname`,
    `${API.fallback}/getname`,
    'post',
    { oid },
    `${API.legacy}/getname`
  )
}

export function switchDdlbProject(payload: Record<string, unknown>) {
  return requestWithFallback<Record<string, unknown>>(
    `${API.primary}/editname`,
    `${API.fallback}/editname`,
    'post',
    payload,
    `${API.legacy}/editname`
  )
}
