import request from '@/utils/http'

export function fetch_rbrbapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/sjtj/rbrb/list',
    params
  })
}

export function fetch_rbrbapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/sjtj/rbrb/detail/' + id
  })
}

export function save_rbrbapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/sjtj/rbrb/save',
    params: data
  })
}

export function remove_rbrbapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/sjtj/rbrb/remove',
    params: { id }
  })
}


