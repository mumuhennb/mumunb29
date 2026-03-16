import request from '@/utils/http'

export interface CzrzQuery {
  current?: number
  size?: number
  page?: number
  limit?: number
  type?: string
  types?: string
  qq?: string
  startTime?: string
  endTime?: string
  dateRange?: string[]
}

export interface CzrzItem {
  id: number
  uid: number
  type: string
  text: string
  money: string
  smoney?: string
  ip?: string
  city?: string
  address?: string
  addtime: string
}

export interface CzrzListResult {
  records: CzrzItem[]
  total: number
  current: number
  size: number
}

export interface CzrzClearPayload {
  ids?: Array<number | string>
  all?: boolean
  type?: string
  types?: string
  qq?: string
  startTime?: string
  endTime?: string
}

export interface CzrzClearResult {
  deleted: number
}

export interface CzrzExportPayload {
  type?: string
  types?: string
  qq?: string
  startTime?: string
  endTime?: string
  dateRange?: string[]
  limit?: number
}

export interface CzrzExportResult {
  records: CzrzItem[]
  total: number
}

export function fetchCzrzList(data: CzrzQuery = {}) {
  return request.post<CzrzListResult>({
    url: '/api/grzx/czrz/list',
    data
  })
}

export function fetchCzrzDetail(id: number | string) {
  return request.get<CzrzItem>({
    url: '/api/grzx/czrz/detail/' + id
  })
}

export function fetchCzrzTypeOptions() {
  return request.get<string[]>({
    url: '/api/grzx/czrz/types'
  })
}

export function clearCzrzLogs(data: CzrzClearPayload) {
  return request.post<CzrzClearResult>({
    url: '/api/grzx/czrz/clear',
    data
  })
}

export function exportCzrzLogs(data: CzrzExportPayload = {}) {
  return request.post<CzrzExportResult>({
    url: '/api/grzx/czrz/export',
    data
  })
}

// compatibility aliases
export const fetch_czrzapi_list = fetchCzrzList
export const fetch_czrzapi_detail = fetchCzrzDetail
export const save_czrzapi = clearCzrzLogs
export const remove_czrzapi = (id: number | string) => clearCzrzLogs({ ids: [id] })
