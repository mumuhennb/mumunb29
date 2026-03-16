import request from '@/utils/http'

const base = '/api/zxcz/spfl'

export interface SpflCategory {
  id: number
  name: string
  sort: number
}

export interface SpflItem {
  cid: number
  fenleiId: string
  fenleiName: string
  baseName: string
  title: string
  basePrice: number | string
  costPrice: number | string
  salePrice: number | string
  sort: number
  status: 0 | 1
  customized: boolean
  updatedAt: string
}

export interface SpflListParams {
  page: number
  size: number
  keyword?: string
  fenlei?: string
  status?: number
  _t?: number
}

export interface SpflListResp {
  total: number
  page: number
  size: number
  list: SpflItem[]
}

export interface SpflSavePayload {
  cid: number
  title?: string
  price?: number
  sort?: number
  status?: 0 | 1
}

export interface SpflBatchStatusPayload {
  cids: number[]
  status: 0 | 1
}

export interface SpflBatchIncreasePayload {
  cids: number[]
  mode: 'fixed' | 'percent'
  value: number
}

export interface SpflRestorePayload {
  cids?: number[]
}

export function fetchSpflCategories() {
  return request.get<{ list: SpflCategory[] }>({
    url: `${base}/categories`,
    showErrorMessage: false
  })
}

export function fetchSpflList(params: SpflListParams) {
  return request.get<SpflListResp>({
    url: `${base}/list`,
    params,
    showErrorMessage: false
  })
}

export function saveSpflItem(data: SpflSavePayload) {
  return request.post<{ msg: string; cid: number }>({
    url: `${base}/item/save`,
    data,
    showErrorMessage: false
  })
}

export function batchSpflStatus(data: SpflBatchStatusPayload) {
  return request.post<{ msg: string; affected: number }>({
    url: `${base}/batch/status`,
    data,
    showErrorMessage: false
  })
}

export function batchSpflIncreasePrice(data: SpflBatchIncreasePayload) {
  return request.post<{ msg: string; affected: number }>({
    url: `${base}/batch/increase-price`,
    data,
    showErrorMessage: false
  })
}

export function restoreSpflDefault(data: SpflRestorePayload) {
  return request.post<{ msg: string; affected: number }>({
    url: `${base}/restore-default`,
    data,
    showErrorMessage: false
  })
}
