import request from '@/utils/http'

export function fetch_jcpzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/jcpz/jcpz/list',
    params
  })
}

export function fetch_jcpzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/jcpz/jcpz/detail/' + id
  })
}

export function save_jcpzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/jcpz/jcpz/save',
    params: data
  })
}

export function remove_jcpzapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/jcpz/jcpz/remove',
    params: { id }
  })
}


