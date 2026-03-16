import request from '@/utils/http'

export function fetch_sjxdapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/xdjk/sjxd/list',
    params
  })
}

export function fetch_sjxdapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/xdjk/sjxd/detail/' + id
  })
}

export function save_sjxdapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/xdjk/sjxd/save',
    params: data
  })
}

export function remove_sjxdapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/xdjk/sjxd/remove',
    params: { id }
  })
}


