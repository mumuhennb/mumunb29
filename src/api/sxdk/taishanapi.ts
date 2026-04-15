import request from '@/utils/http'

export interface TaishanOrderItem {
  id: number
  sxdkId?: number
  uid?: number
  platform: string
  phone: string
  password?: string
  code?: number
  name?: string
  address?: string
  up_check_time?: string
  down_check_time?: string
  check_week?: string
  checkWeekList?: number[]
  end_time?: string
  runType?: number
  wxpush?: string
  createTime?: string
  updateTime?: string
  day_paper?: number
  week_paper?: number
  month_paper?: number
  [key: string]: any
}

export interface TaishanListParams {
  page: number
  size: number
  keyword?: string
  search?: string
}

export interface TaishanListResult {
  list: TaishanOrderItem[]
  total: number
  page: number
  size: number
}

function normalizePage(source: any, fallbackPage: number, fallbackSize: number): TaishanListResult {
  return {
    list: Array.isArray(source?.list) ? source.list : [],
    total: Number(source?.total || 0),
    page: Number(source?.page || fallbackPage || 1),
    size: Number(source?.size || fallbackSize || 20)
  }
}

export async function fetchTaishanList(params: TaishanListParams) {
  const data = await request.get<any>({
    url: '/api/sxdk/taishan/list',
    params
  })
  return normalizePage(data, params.page, params.size)
}

export function fetchTaishanDetail(id: number) {
  return request.get<TaishanOrderItem>({
    url: '/api/sxdk/taishan/detail/' + id
  })
}

export function fetchTaishanBalance() {
  return request.get<any>({
    url: '/api/sxdk/taishan/balance'
  })
}

export function fetchTaishanPrice(platform: string, days: number, runType = 1) {
  return request.post<any>({
    url: '/api/sxdk/taishan/price',
    data: { platform, days, runType }
  })
}

export function createTaishanOrder(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/taishan/add',
    data: payload
  })
}

export function updateTaishanOrder(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/taishan/edit',
    data: payload
  })
}

export function deleteTaishanOrder(id: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/del',
    data: { id }
  })
}

export function fetchTaishanLogs(id: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/getLog',
    data: { id }
  })
}

export function fetchTaishanNotice() {
  return request.post<any>({
    url: '/api/sxdk/taishan/getNotice',
    data: {}
  })
}

export function fetchTaishanSourceOrder(id: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/querySourceOrder',
    data: { id }
  })
}

export function searchTaishanPhoneInfo(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/taishan/searchPhoneInfo',
    data: payload
  })
}

export function taishanNowCheck(id: number, platform?: string) {
  return request.post<any>({
    url: '/api/sxdk/taishan/nowCheck',
    data: { id, platform }
  })
}

export function taishanBuPapers(payload: { id: number; startTime: string; endTime: string; levelName: string }) {
  return request.post<any>({
    url: '/api/sxdk/taishan/buPapers',
    data: payload
  })
}

export function taishanChangeCheckCode(id: number, code: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/changeCheckCode',
    data: { id, code }
  })
}

export function taishanChangeHolidayCode(id: number, code: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/changeHolidayCode',
    data: { id, code }
  })
}

export function taishanUseShowDoc(id: number, wxpush: string) {
  return request.post<any>({
    url: '/api/sxdk/taishan/useShowDoc',
    data: { id, wxpush }
  })
}

export function taishanGetCommentList(id?: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/getCommentList',
    data: id ? { id } : {}
  })
}

export function taishanAddComment(id: number | undefined, question: string) {
  return request.post<any>({
    url: '/api/sxdk/taishan/addComment',
    data: id ? { id, question } : { question }
  })
}

export function taishanGetAsyncTask(id: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/getAsyncTask',
    data: { id }
  })
}

export function taishanXybBindWx(id: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/xybBindWx',
    data: { id }
  })
}

export function taishanGetWxPush(id: number) {
  return request.post<any>({
    url: '/api/sxdk/taishan/getWxPush',
    data: { id }
  })
}

export function taishanXxyGetSchoolList() {
  return request.post<any>({
    url: '/api/sxdk/taishan/xxyGetSchoolList',
    data: {}
  })
}

export function taishanXxtGetSchoolList(filter: string) {
  return request.post<any>({
    url: '/api/sxdk/taishan/xxtGetSchoolList',
    data: { filter }
  })
}

export function taishanHzjGetSchoolList() {
  return request.post<any>({
    url: '/api/sxdk/taishan/hzjGetSchoolList',
    data: {}
  })
}

export function taishanXxyAddressSearchPoi(payload: { text: string; lat?: string; lng?: string }) {
  return request.post<any>({
    url: '/api/sxdk/taishan/xxyAddressSearchPoi',
    data: payload
  })
}

export function taishanSyncOrders() {
  return request.post<any>({
    url: '/api/sxdk/taishan/syncOrders',
    data: {}
  })
}
