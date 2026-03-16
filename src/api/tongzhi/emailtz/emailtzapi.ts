import request from '@/utils/http'

export function fetch_emailtzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/tongzhi/emailtz/emailtz/list',
    params
  })
}

export function fetch_emailtzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/tongzhi/emailtz/emailtz/detail/' + id
  })
}

export function save_emailtzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/tongzhi/emailtz/emailtz/save',
    params: data
  })
}

export function remove_emailtzapi(id: number | string) {
  return request.post<any>({
    url: '/api/tongzhi/emailtz/emailtz/remove',
    params: { id }
  })
}


