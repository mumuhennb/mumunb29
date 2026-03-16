import request from '@/utils/http'

export function fetch_keepapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/pbyd/keep/list',
    params
  })
}

export function fetch_keepapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/pbyd/keep/detail/' + id
  })
}

export function save_keepapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/pbyd/keep/save',
    params: data
  })
}

export function remove_keepapi(id: number | string) {
  return request.post<any>({
    url: '/api/pbyd/keep/remove',
    params: { id }
  })
}


