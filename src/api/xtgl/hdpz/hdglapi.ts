import request from '@/utils/http'

export interface HdglLogItem {
  id: number
  uid: number
  hid: number
  title: string
  reward: string
  addtime: string
}

interface HdglLogListResponse {
  total: number
  page: number
  size: number
  list: HdglLogItem[]
}

export function fetchHdglLogList(params: {
  page: number
  size: number
  uid?: number
  hid?: number
}) {
  return request
    .get<HdglLogListResponse>({
      url: '/api/xtgl/hdpz/hdgl/list',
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

export function deleteHdglLogs(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/hdpz/hdgl/delete',
    data: { ids },
    showErrorMessage: false
  })
}
