import request from '@/utils/http'

export function fetch_tzpzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/tzpz/tzpz/list',
    params
  })
}

export function fetch_tzpzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/tzpz/tzpz/detail/' + id
  })
}

export function save_tzpzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/tzpz/tzpz/save',
    params: data
  })
}

export function remove_tzpzapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/tzpz/tzpz/remove',
    params: { id }
  })
}


