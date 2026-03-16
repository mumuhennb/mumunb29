import request from '@/utils/http'

export interface ZypzConfigItem {
  id: number
  categoryId: number
  categoryName: string
  amount: string
  discountRate: string
  days: number
  status: number
  addtime: string
}

export interface ZypzUserRecordItem {
  id: number
  uid: number
  user: string
  addtime: string
  endtime: string
  status: number
  money: string
  days: number
}

export interface ZypzCategoryItem {
  id: number
  name: string
}

interface ZypzListResponse {
  total: number
  page: number
  size: number
  list: ZypzConfigItem[]
}

interface ZypzCategoryResponse {
  categories: ZypzCategoryItem[]
}

interface ZypzUsersResponse {
  users: ZypzUserRecordItem[]
}

export function fetchZypzConfigList(params: {
  page: number
  size: number
  keyword?: string
  status?: number
}) {
  return request
    .get<ZypzListResponse>({
      url: '/api/xtgl/zypz/zypz/list',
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

export function fetchZypzCategoryList() {
  return request.get<ZypzCategoryResponse>({
    url: '/api/xtgl/zypz/zypz/categories',
    showErrorMessage: false
  })
}

export function saveZypzConfig(data: {
  id?: number
  categoryId: number
  amount: string | number
  discountRate: string | number
  days: number
}) {
  return request.post<number>({
    url: '/api/xtgl/zypz/zypz/config',
    data,
    showErrorMessage: false
  })
}

export function deleteZypzConfigs(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/zypz/zypz/config',
    data: { ids },
    showErrorMessage: false
  })
}

export function updateZypzConfigStatus(id: number, status: 0 | 1) {
  return request.put<boolean>({
    url: `/api/xtgl/zypz/zypz/config/${id}/status`,
    data: { status },
    showErrorMessage: false
  })
}

export function fetchZypzUsers(configId: number) {
  return request.get<ZypzUsersResponse>({
    url: '/api/xtgl/zypz/zypz/records',
    params: { configId },
    showErrorMessage: false
  })
}

export function cancelZypzRecord(recordId: number) {
  return request.post<boolean>({
    url: `/api/xtgl/zypz/zypz/records/${recordId}/cancel`,
    showErrorMessage: false
  })
}
