import request from '@/utils/http'

export function fetch_xsxdapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/xdjk/xsxd/list',
    params
  })
}

export function fetch_xsxdapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/xdjk/xsxd/detail/' + id
  })
}

export function save_xsxdapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/xdjk/xsxd/save',
    params: data
  })
}

export function remove_xsxdapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/xdjk/xsxd/remove',
    params: { id }
  })
}


