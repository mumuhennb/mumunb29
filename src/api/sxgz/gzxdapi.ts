import request from '@/utils/http'

export function fetch_gzxdapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/sxgz/gzxd/list',
    params
  })
}

export function fetch_gzxdapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/sxgz/gzxd/detail/' + id
  })
}

export function save_gzxdapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxgz/gzxd/save',
    params: data
  })
}

export function remove_gzxdapi(id: number | string) {
  return request.post<any>({
    url: '/api/sxgz/gzxd/remove',
    params: { id }
  })
}


