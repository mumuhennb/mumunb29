import request from '@/utils/http'

export function fetch_sxgzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/sxgz/sxgz/list',
    params
  })
}

export function fetch_sxgzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/sxgz/sxgz/detail/' + id
  })
}

export function save_sxgzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxgz/sxgz/save',
    params: data
  })
}

export function remove_sxgzapi(id: number | string) {
  return request.post<any>({
    url: '/api/sxgz/sxgz/remove',
    params: { id }
  })
}


