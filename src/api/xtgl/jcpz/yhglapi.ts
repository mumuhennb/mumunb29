import request from '@/utils/http'

export function fetch_yhglapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/jcpz/yhgl/list',
    params
  })
}

export function fetch_yhglapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/jcpz/yhgl/detail/' + id
  })
}

export function save_yhglapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/jcpz/yhgl/save',
    params: data
  })
}

export function remove_yhglapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/jcpz/yhgl/remove',
    params: { id }
  })
}


