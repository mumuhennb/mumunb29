import request from '@/utils/http'

export function fetch_wctjapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/xdjk/wctj/list',
    params
  })
}

export function fetch_wctjapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/xdjk/wctj/detail/' + id
  })
}

export function save_wctjapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/xdjk/wctj/save',
    params: data
  })
}

export function remove_wctjapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/xdjk/wctj/remove',
    params: { id }
  })
}


