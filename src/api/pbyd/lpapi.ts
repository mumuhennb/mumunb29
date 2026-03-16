import request from '@/utils/http'

export function fetch_lpapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/pbyd/lp/list',
    params
  })
}

export function fetch_lpapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/pbyd/lp/detail/' + id
  })
}

export function save_lpapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/pbyd/lp/save',
    params: data
  })
}

export function remove_lpapi(id: number | string) {
  return request.post<any>({
    url: '/api/pbyd/lp/remove',
    params: { id }
  })
}


