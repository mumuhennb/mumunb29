import request from '@/utils/http'

export interface BaitanOrderItem {
  id: number
  type: string
  userName: string
  nikeName?: string
  sid?: string
  endDate?: string
  status?: string
  uid?: number
  passWord?: string
  createTime?: string
  updateTime?: string
  week?: string
  report?: string
  [key: string]: any
}

export interface BaitanListResult {
  list: BaitanOrderItem[]
  total: number
  page: number
  size: number
}

export interface BaitanListParams {
  page: number
  size: number
  keyword?: string
  search?: string
}

function normalizePage(source: any, fallbackPage: number, fallbackSize: number): BaitanListResult {
  return {
    list: Array.isArray(source?.list) ? source.list : [],
    total: Number(source?.total || 0),
    page: Number(source?.page || fallbackPage || 1),
    size: Number(source?.size || fallbackSize || 20)
  }
}

export async function fetchBaitanList(params: BaitanListParams) {
  const data = await request.get<any>({
    url: '/api/sxdk/baitan/list',
    params
  })
  return normalizePage(data, params.page, params.size)
}

export function fetchBaitanDetail(id: number) {
  return request.get<BaitanOrderItem>({
    url: '/api/sxdk/baitan/detail/' + id
  })
}

export function createBaitanOrder(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/baitan/add',
    data: payload
  })
}

export function updateBaitanOrder(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/baitan/edit',
    data: payload
  })
}

export function deleteBaitanOrder(id: number) {
  return request.post<any>({
    url: '/api/sxdk/baitan/del',
    data: { id }
  })
}

export function addBaitanDays(id: number, days: number) {
  return request.post<any>({
    url: '/api/sxdk/baitan/sendAddDay',
    data: { id, days }
  })
}

export function searchBaitanPhoneInfo(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/baitan/searchPhoneInfo',
    data: payload
  })
}

export function fetchBaitanLogs(id: number) {
  return request.post<any>({
    url: '/api/sxdk/baitan/getLog',
    data: { id }
  })
}

export function fetchBaitanNotice() {
  return request.post<any>({
    url: '/api/sxdk/baitan/getNotice',
    data: {}
  })
}

export function fetchBaitanSourceOrder(id: number) {
  return request.post<any>({
    url: '/api/sxdk/baitan/querySourceOrder',
    data: { id }
  })
}

export function fetchBaitanPrice(type: string, days: number) {
  return request.post<any>({
    url: '/api/sxdk/baitan/price',
    data: { type, days }
  })
}
