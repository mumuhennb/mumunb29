import request from '@/utils/http'

const base = '/api/xtgl/zjgl/txsh'

export interface TxshItem {
  id: number
  uid: number
  userName: string
  nickName: string
  amount: number | string
  feeRate: number | string
  feeAmount: number | string
  netAmount: number | string
  type: string
  typeText: string
  account: string
  status: 0 | 1 | 2
  statusText: string
  remark: string
  operatorUid: number
  operatorUser: string
  operatorName: string
  createdAt: string
  processedAt: string
  updatedAt: string
}

export interface TxshListParams {
  page: number
  size: number
  uid?: number
  status?: number
  type?: string
  keyword?: string
}

export interface TxshListResp {
  total: number
  page: number
  size: number
  list: TxshItem[]
}

export interface TxshStatsResp {
  totalCount: number
  pendingCount: number
  approvedCount: number
  rejectedCount: number
  pendingAmount: number | string
  approvedAmount: number | string
  rejectedAmount: number | string
}

export interface TxshProcessPayload {
  id: number
  status: 1 | 2
  remark?: string
}

export function fetchTxshList(params: TxshListParams) {
  return request.get<TxshListResp>({
    url: `${base}/list`,
    params,
    showErrorMessage: false
  })
}

export function fetchTxshStats() {
  return request.get<TxshStatsResp>({
    url: `${base}/stats`,
    showErrorMessage: false
  })
}

export function processTxsh(data: TxshProcessPayload) {
  return request.post<{ ok: boolean; id: number; status: 1 | 2; msg: string }>({
    url: `${base}/process`,
    data,
    showErrorMessage: false
  })
}
