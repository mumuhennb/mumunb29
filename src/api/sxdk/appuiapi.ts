import request from '@/utils/http'

export function fetch_appuiapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/sxdk/appui/list',
    params
  })
}

export function fetch_appuiapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/sxdk/appui/detail/' + id
  })
}

export function save_appuiapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/sxdk/appui/save',
    params: data
  })
}

export function remove_appuiapi(id: number | string) {
  return request.post<any>({
    url: '/api/sxdk/appui/remove',
    params: { id }
  })
}


