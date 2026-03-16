import request from '@/utils/http'

export function fetch_youmaapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/pbyd/youma/list',
    params
  })
}

export function fetch_youmaapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/pbyd/youma/detail/' + id
  })
}

export function save_youmaapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/pbyd/youma/save',
    params: data
  })
}

export function remove_youmaapi(id: number | string) {
  return request.post<any>({
    url: '/api/pbyd/youma/remove',
    params: { id }
  })
}


