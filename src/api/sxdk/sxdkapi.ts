import request from '@/utils/http'

export function fetch_sxdkapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/sxdk/sxdk/list',
    params
  })
}

export function fetch_sxdkapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/sxdk/sxdk/detail/' + id
  })
}

export function save_sxdkapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/sxdk/save',
    params: data
  })
}

export function remove_sxdkapi(id: number | string) {
  return request.post<any>({
    url: '/api/sxdk/sxdk/remove',
    params: { id }
  })
}


