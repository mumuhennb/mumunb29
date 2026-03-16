import request from '@/utils/http'

export function fetch_yydapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/pbyd/yyd/list',
    params
  })
}

export function fetch_yydapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/pbyd/yyd/detail/' + id
  })
}

export function save_yydapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/pbyd/yyd/save',
    params: data
  })
}

export function remove_yydapi(id: number | string) {
  return request.post<any>({
    url: '/api/pbyd/yyd/remove',
    params: { id }
  })
}


