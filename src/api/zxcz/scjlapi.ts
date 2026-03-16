import request from '@/utils/http'

const base = '/api/zxcz/scjl'

export interface ScjlItem {
  id: number
  merchantUid: number
  outTradeNo: string
  tradeNo: string
  buyerAccount: string
  buyerPassword: string
  school: string
  courseName: string
  courseCount: number
  payAmount: number | string
  costAmount: number | string
  finalIncome: number | string
  settleMode: 'platform' | 'merchant' | string
  settleModeText: string
  status: 'pending' | 'paid' | 'completed' | 'failed' | 'closed' | string
  statusText: string
  errorMsg: string
  createTime: string
  payTime: string
  completeTime: string
  payType: string
  payStatus: 0 | 1
  payTradeNo: string
  payEndTime: string
  canManual: boolean
  canRetry: boolean
}

export interface ScjlListParams {
  page: number
  size: number
  keyword?: string
  status?: string
}

export interface ScjlListResp {
  total: number
  page: number
  size: number
  list: ScjlItem[]
}

export interface ScjlStatsResp {
  orderCount: number
  todayOrders: number
  totalPayAmount: number | string
  totalIncome: number | string
}

export function fetchScjlList(params: ScjlListParams) {
  return request.get<ScjlListResp>({
    url: `${base}/list`,
    params,
    showErrorMessage: false
  })
}

export function fetchScjlStats() {
  return request.get<ScjlStatsResp>({
    url: `${base}/stats`,
    showErrorMessage: false
  })
}

export function manualCompleteScjl(outTradeNo: string) {
  return request.post<{ ok: boolean; msg: string; outTradeNo: string }>({
    url: `${base}/manual-complete`,
    data: { outTradeNo },
    showErrorMessage: false
  })
}

export function retryScjl(outTradeNo: string) {
  return request.post<{ ok: boolean; msg: string; outTradeNo: string }>({
    url: `${base}/retry`,
    data: { outTradeNo },
    showErrorMessage: false
  })
}
