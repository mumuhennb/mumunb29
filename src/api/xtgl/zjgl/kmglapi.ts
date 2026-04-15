import request from '@/utils/http'

export interface KmglItem {
  id: number
  codeKey: string
  code: string
  price: string
  status: string
  user: string
  userUid: string
  useTime: string
  addTime: string
  updateTime: string
  limitPerBatch: string
  expireAt: string
}

interface KmglListResponse {
  total: number
  page: number
  size: number
  list: KmglItem[]
}

export interface KmglCreatePayload {
  codeKey: string
  price: string | number
  quantity: number
  limitPerBatch?: number
  expireAt?: string
}

export interface KmglUpdatePayload {
  codeKey?: string
  price?: string | number
  status?: 0 | 1 | 2
}

export function fetchKmglList(params: {
  page: number
  size: number
  code?: string
  user?: string
  price?: string | number
  status?: number
}) {
  return request
    .get<KmglListResponse>({
      url: '/api/xtgl/zjgl/kmgl/list',
      params,
      showErrorMessage: false
    })
    .then((pageData) => ({
      records: pageData.list || [],
      total: Number(pageData.total || 0),
      current: Number(pageData.page || params.page || 1),
      size: Number(pageData.size || params.size || 10)
    }))
}

export function createKmglBatch(data: KmglCreatePayload) {
  return request.post<number>({
    url: '/api/xtgl/zjgl/kmgl',
    data,
    showErrorMessage: false
  })
}

export function updateKmglItem(id: number, data: KmglUpdatePayload) {
  return request.put<boolean>({
    url: `/api/xtgl/zjgl/kmgl/${id}`,
    data,
    showErrorMessage: false
  })
}

export function markKmglUsed(id: number) {
  return request.post<boolean>({
    url: `/api/xtgl/zjgl/kmgl/${id}/mark-used`,
    showErrorMessage: false
  })
}

export function deleteKmglBatch(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/zjgl/kmgl',
    data: { ids },
    showErrorMessage: false
  })
}
