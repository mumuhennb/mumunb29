import request from '@/utils/http'

export function fetch_ljxdapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/xdjk/ljxd/list',
    params
  })
}

export function fetch_ljxdapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/xdjk/ljxd/detail/' + id
  })
}

export function save_ljxdapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/xdjk/ljxd/save',
    params: data
  })
}

export function remove_ljxdapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/xdjk/ljxd/remove',
    params: { id }
  })
}


