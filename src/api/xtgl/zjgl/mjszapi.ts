import request from '@/utils/http'

export interface MjszListItem {
  mid: number
  uid: number
  cid: number
  mode: number
  price: string
  addtime: string
  uptime: string
  className: string
  categoryId: number
  categoryName: string
}

export interface MjszOptionItem {
  id: number
  name: string
}

interface MjszListResponse {
  total: number
  page: number
  size: number
  list: MjszListItem[]
}

interface MjszOptionsResponse {
  goods: MjszOptionItem[]
  categories: MjszOptionItem[]
  agents: MjszOptionItem[]
}

export interface MjszCreatePayload {
  type: 0 | 1 | 2 | 3
  uid: number
  mode: 0 | 1 | 2 | 3 | 4 | 5
  price: string | number
  cid?: number
  cidList?: number[]
}

export interface MjszUpdatePayload {
  uid?: number
  cid?: number
  mode?: 0 | 1 | 2 | 3 | 4 | 5
  price?: string | number
}

export function fetchMjszList(params: { page: number; size: number; uidKeyword?: string }) {
  return request
    .get<MjszListResponse>({
      url: '/api/xtgl/zjgl/mjsz/list',
      params,
      showErrorMessage: false
    })
    .then((pageData) => ({
      records: pageData.list || [],
      total: Number(pageData.total || 0),
      current: Number(pageData.page || params.page || 1),
      size: Number(pageData.size || params.size || 25)
    }))
}

export function fetchMjszOptions() {
  return request.get<MjszOptionsResponse>({
    url: '/api/xtgl/zjgl/mjsz/options',
    showErrorMessage: false
  })
}

export function createMjsz(data: MjszCreatePayload) {
  return request.post<number>({
    url: '/api/xtgl/zjgl/mjsz',
    data,
    showErrorMessage: false
  })
}

export function updateMjsz(mid: number, data: MjszUpdatePayload) {
  return request.put<boolean>({
    url: `/api/xtgl/zjgl/mjsz/${mid}`,
    data,
    showErrorMessage: false
  })
}

export function deleteMjszBatch(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/zjgl/mjsz',
    data: { ids },
    showErrorMessage: false
  })
}
