import request from '@/utils/http'

export function fetch_yhpzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/yhpz/yhpz/list',
    params
  })
}

export function fetch_yhpzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/yhpz/yhpz/detail/' + id
  })
}

export function save_yhpzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/yhpz/yhpz/save',
    params: data
  })
}

export function remove_yhpzapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/yhpz/yhpz/remove',
    params: { id }
  })
}


