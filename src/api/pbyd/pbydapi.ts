import request from '@/utils/http'

export function fetch_pbydapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/pbyd/pbyd/list',
    params
  })
}

export function fetch_pbydapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/pbyd/pbyd/detail/' + id
  })
}

export function save_pbydapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/pbyd/pbyd/save',
    params: data
  })
}

export function remove_pbydapi(id: number | string) {
  return request.post<any>({
    url: '/api/pbyd/pbyd/remove',
    params: { id }
  })
}


