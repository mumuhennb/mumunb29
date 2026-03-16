import request from '@/utils/http'

export function fetch_ybpapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/ybp/ybp/list',
    params
  })
}

export function fetch_ybpapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/ybp/ybp/detail/' + id
  })
}

export function save_ybpapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/ybp/ybp/save',
    params: data
  })
}

export function remove_ybpapi(id: number | string) {
  return request.post<any>({
    url: '/api/ybp/ybp/remove',
    params: { id }
  })
}


