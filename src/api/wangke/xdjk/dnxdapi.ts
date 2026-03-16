import request from '@/utils/http'

export function fetch_dnxdapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/xdjk/dnxd/list',
    params
  })
}

export function fetch_dnxdapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/xdjk/dnxd/detail/' + id
  })
}

export function save_dnxdapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/xdjk/dnxd/save',
    params: data
  })
}

export function remove_dnxdapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/xdjk/dnxd/remove',
    params: { id }
  })
}


