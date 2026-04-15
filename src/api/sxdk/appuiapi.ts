import request from '@/utils/http'

export interface AppuiOrderItem {
  id: number
  oid: number
  uid?: number
  cid?: string
  hid?: string
  ptname?: string
  school?: string
  name?: string
  user?: string
  pass?: string
  kcid?: string
  kcname?: string
  fees?: number
  noun?: string
  addtime?: string
  dockstatus?: string
  status?: string
  process?: string
  yid?: string
  week?: string
  report?: string
  weekList?: number[]
  reportList?: number[]
  is_holidays?: boolean
  shangban_time?: string
  xiaban_time?: string
  [key: string]: any
}

export interface AppuiClassItem {
  pid: string
  name: string
  price: number
  unitPrice?: number
  content?: string
  yes_school?: number
  [key: string]: any
}

export interface AppuiListParams {
  page: number
  size: number
  cid?: string
  user?: string
  address?: string
}

export interface AppuiListResult {
  list: AppuiOrderItem[]
  total: number
  page: number
  size: number
}

function normalizePage(source: any, fallbackPage: number, fallbackSize: number): AppuiListResult {
  return {
    list: Array.isArray(source?.list) ? source.list : [],
    total: Number(source?.total || 0),
    page: Number(source?.page || fallbackPage || 1),
    size: Number(source?.size || fallbackSize || 20)
  }
}

export async function fetchAppuiListPage(params: AppuiListParams) {
  const data = await request.get<any>({
    url: '/api/sxdk/appui/list',
    params
  })
  return normalizePage(data, params.page, params.size)
}

export function fetchAppuiDetail(id: number | string) {
  return request.get<any>({
    url: '/api/sxdk/appui/detail/' + id
  })
}

export function fetchAppuiBalance() {
  return request.get<any>({
    url: '/api/sxdk/appui/balance'
  })
}

export function fetchAppuiClassList() {
  return request.post<any>({
    url: '/api/sxdk/appui/getClass',
    data: {}
  })
}

export function fetchAppuiSchoolList(pid: string) {
  return request.post<any>({
    url: '/api/sxdk/appui/getSchoolList',
    data: { pid }
  })
}

export function queryAppuiAccount(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/appui/queryAccount',
    data: payload
  })
}

export function createAppuiOrder(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/appui/add',
    data: payload
  })
}

export function updateAppuiOrder(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/appui/edit',
    data: payload
  })
}

export function fetchAppuiLogs(payload: { id?: number; yid?: string }) {
  return request.post<any>({
    url: '/api/sxdk/appui/getLog',
    data: payload
  })
}

export function resetAppuiLog(oid: number | string) {
  return request.post<any>({
    url: '/api/sxdk/appui/resetLog',
    data: { oid }
  })
}

export function addAppuiDays(id: number, days: number) {
  return request.post<any>({
    url: '/api/sxdk/appui/addDays',
    data: { id, days }
  })
}
