import request from '@/utils/http'

export interface HdpzActivityItem {
  hid: number
  title: string
  type: string
  content: string
  requireValue: string
  reward: string
  startTime: string
  endTime: string
  status: number
  sort: number
  addtime: string
  endtime: string
}

export interface HdpzReceiveLogItem {
  id: number
  uid: number
  hid: number
  title: string
  reward: string
  addtime: string
}

interface HdpzActivityListResponse {
  total: number
  page: number
  size: number
  list: HdpzActivityItem[]
}

interface HdpzReceiveLogListResponse {
  total: number
  page: number
  size: number
  list: HdpzReceiveLogItem[]
}

interface HdpzUserSummaryResponse {
  list: Record<string, any>[]
}

interface HdpzDeleteRequest {
  ids: number[]
}

export function fetchHdpzActivityList(params: {
  page: number
  size: number
  keyword?: string
  type?: string
  status?: number
}) {
  return request
    .get<HdpzActivityListResponse>({
      url: '/api/xtgl/hdpz/hdpz/list',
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

export function saveHdpzActivity(data: {
  hid?: number
  title: string
  type: string
  content?: string
  requireValue: string | number
  reward: string | number
  startTime?: string
  endTime?: string
  sort?: number
  status?: number
}) {
  return request.post<number>({
    url: '/api/xtgl/hdpz/hdpz/save',
    data,
    showErrorMessage: false
  })
}

export function deleteHdpzActivities(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/hdpz/hdpz/delete',
    data: { ids } as HdpzDeleteRequest,
    showErrorMessage: false
  })
}

export function fetchHdpzReceiveLogList(params: {
  page: number
  size: number
  uid?: number
  hid?: number
}) {
  return request
    .get<HdpzReceiveLogListResponse>({
      url: '/api/xtgl/hdpz/hdpz/logs',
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

export function deleteHdpzReceiveLogs(ids: number[]) {
  return request.del<boolean>({
    url: '/api/xtgl/hdpz/hdpz/logs',
    data: { ids } as HdpzDeleteRequest,
    showErrorMessage: false
  })
}

export function fetchHdpzUserSummary(limit = 3) {
  return request.get<HdpzUserSummaryResponse>({
    url: '/api/xtgl/hdpz/hdpz/user/summary',
    params: { limit },
    showErrorMessage: false
  })
}

export function fetchHdpzUserList(params: { page: number; size: number }) {
  return request.get<HdpzActivityListResponse>({
    url: '/api/xtgl/hdpz/hdpz/user/list',
    params,
    showErrorMessage: false
  })
}

export function receiveHdpzReward(hid: number) {
  return request.put<boolean>({
    url: '/api/xtgl/hdpz/hdpz/user/receive',
    data: { hid },
    showErrorMessage: false
  })
}
