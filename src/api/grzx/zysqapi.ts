import request from '@/utils/http'

export interface GrzxZysqPlanItem {
  id: number
  category_id: number
  category_name: string
  amount: string
  discount_rate: string
  days: number
  status: number
  addtime: string
}

export interface GrzxZysqRecordItem {
  id: number
  uid: number
  config_id: number
  category_id: number
  category_name: string
  amount: string
  money: string
  discount_rate: string
  days: number
  status: number
  addtime: string
  endtime: string
}

interface GrzxZysqListResponse<T> {
  code: number
  data: T[]
  current_page?: number
  last_page?: number
  total?: number
  per_page?: number
}

export function fetchGrzxZysqPlans(params?: {
  page?: number
  limit?: number
  needPage?: boolean
  status?: number
  keyword?: string
}) {
  const requestParams: Record<string, string | number | boolean> = {}
  if (params?.page) requestParams.page = params.page
  if (params?.limit) requestParams.limit = params.limit
  if (params?.needPage !== undefined) requestParams.needPage = params.needPage
  if (params?.status !== undefined) requestParams.status = params.status
  if (params?.keyword) requestParams.keyword = params.keyword

  return request.get<GrzxZysqListResponse<GrzxZysqPlanItem>>({
    url: '/api/grzx/zysq/plans',
    params: requestParams
  })
}

export function fetchGrzxZysqRecords(params: {
  page: number
  limit: number
  categoryId?: number | ''
  status?: number | ''
  startTime?: string
  endTime?: string
}) {
  const requestParams: Record<string, string | number> = {
    page: params.page,
    limit: params.limit
  }
  if (params.categoryId !== '' && params.categoryId !== undefined) {
    requestParams.categoryId = Number(params.categoryId)
  }
  if (params.status !== '' && params.status !== undefined) {
    requestParams.status = Number(params.status)
  }
  if (params.startTime) requestParams.startTime = params.startTime
  if (params.endTime) requestParams.endTime = params.endTime

  return request.get<GrzxZysqListResponse<GrzxZysqRecordItem>>({
    url: '/api/grzx/zysq/records',
    params: requestParams
  })
}

export function applyGrzxZysq(configId: number) {
  return request.post<{ code: number; msg?: string }>({
    url: '/api/grzx/zysq/apply',
    data: { configId }
  })
}

export function redeemGrzxZysq(recordId: number) {
  return request.post<{ code: number; msg?: string }>({
    url: `/api/grzx/zysq/records/${recordId}/redeem`
  })
}
