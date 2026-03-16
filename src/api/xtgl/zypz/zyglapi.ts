import request from '@/utils/http'

export interface ZyglRecordItem {
  id: number
  uid: number
  user: string
  categoryName: string
  amount: string
  discountRate: string
  days: number
  addtime: string
  endtime: string
  status: number
}

export interface ZyglCategoryItem {
  id: number
  name: string
}

interface ZyglRecordListResponse {
  total: number
  page: number
  size: number
  list: ZyglRecordItem[]
}

interface ZyglCategoryResponse {
  categories: ZyglCategoryItem[]
}

export function fetchZyglCategoryList() {
  return request.get<ZyglCategoryResponse>({
    url: '/api/xtgl/zypz/zygl/categories',
    showErrorMessage: false
  })
}

export function fetchZyglRecordList(params: {
  page: number
  size: number
  uid?: number
  categoryId?: number
  status?: number
}) {
  return request
    .get<ZyglRecordListResponse>({
      url: '/api/xtgl/zypz/zygl/records/list',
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

export function cancelZyglRecord(recordId: number) {
  return request.post<boolean>({
    url: `/api/xtgl/zypz/zygl/records/${recordId}/cancel`,
    showErrorMessage: false
  })
}
