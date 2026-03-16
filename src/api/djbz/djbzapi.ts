import request from '@/utils/http'

export function fetch_djbzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/djbz/djbz/list',
    params
  })
}

export function fetch_djbzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/djbz/djbz/detail/' + id
  })
}

export function save_djbzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/djbz/djbz/save',
    params: data
  })
}

export function remove_djbzapi(id: number | string) {
  return request.post<any>({
    url: '/api/djbz/djbz/remove',
    params: { id }
  })
}


