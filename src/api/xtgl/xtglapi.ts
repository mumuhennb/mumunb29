import request from '@/utils/http'

export function fetch_xtglapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/xtgl/list',
    params
  })
}

export function fetch_xtglapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/xtgl/detail/' + id
  })
}

export function save_xtglapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/xtgl/save',
    params: data
  })
}

export function remove_xtglapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/xtgl/remove',
    params: { id }
  })
}


