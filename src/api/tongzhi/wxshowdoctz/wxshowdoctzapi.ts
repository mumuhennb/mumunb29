import request from '@/utils/http'

export function fetch_wxshowdoctzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/tongzhi/wxshowdoctz/wxshowdoctz/list',
    params
  })
}

export function fetch_wxshowdoctzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/tongzhi/wxshowdoctz/wxshowdoctz/detail/' + id
  })
}

export function save_wxshowdoctzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/tongzhi/wxshowdoctz/wxshowdoctz/save',
    params: data
  })
}

export function remove_wxshowdoctzapi(id: number | string) {
  return request.post<any>({
    url: '/api/tongzhi/wxshowdoctz/wxshowdoctz/remove',
    params: { id }
  })
}


