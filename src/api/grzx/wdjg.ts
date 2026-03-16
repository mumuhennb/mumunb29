import request from '@/utils/http'

export interface WdjgQuery {
  page: number
  limit: number
  pageSize?: number
  fenleiId?: string
  name?: string
  status?: string
}

export interface WdjgRow {
  sort: number | string
  cid: number | string
  fenlei: number | string
  fenlei_name: string
  name: string
  content: string
  status: number | string
  status_text: string
  top_price: number
  user_price: number
  addtime: string
}

export interface WdjgPageData {
  count: number
  page: number
  limit: number
  data: WdjgRow[]
}

export interface WdjgFenleiOption {
  id: string
  name: string
}

export function fetchWdjgPage(data: WdjgQuery) {
  return request.post<WdjgPageData>({
    url: '/api/grzx/wdjg/list',
    data
  })
}

export function fetchWdjgFenleiOptions() {
  return request.get<WdjgFenleiOption[]>({
    url: '/api/grzx/wdjg/fenlei-options'
  })
}
