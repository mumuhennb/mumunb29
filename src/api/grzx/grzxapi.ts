import request from '@/utils/http'

export function fetch_grzxapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/grzx/grzx/list',
    params
  })
}

export function fetch_grzxapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/grzx/grzx/detail/' + id
  })
}

export function save_grzxapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/grzx/grzx/save',
    params: data
  })
}

export function remove_grzxapi(id: number | string) {
  return request.post<any>({
    url: '/api/grzx/grzx/remove',
    params: { id }
  })
}


