import request from '@/utils/http'

export function fetch_wkglapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/xdjk/wkgl/list',
    params
  })
}

export function fetch_wkglapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/xdjk/wkgl/detail/' + id
  })
}

export function save_wkglapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/xdjk/wkgl/save',
    params: data
  })
}

export function remove_wkglapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/xdjk/wkgl/remove',
    params: { id }
  })
}


