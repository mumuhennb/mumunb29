import request from '@/utils/http'

export function fetch_epayapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/epay/epay/list',
    params
  })
}

export function fetch_epayapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/epay/epay/detail/' + id
  })
}

export function save_epayapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/epay/epay/save',
    params: data
  })
}

export function remove_epayapi(id: number | string) {
  return request.post<any>({
    url: '/api/epay/epay/remove',
    params: { id }
  })
}


