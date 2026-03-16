import request from '@/utils/http'

export function fetch_tgtzapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/tongzhi/tgtz/tgtz/list',
    params
  })
}

export function fetch_tgtzapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/tongzhi/tgtz/tgtz/detail/' + id
  })
}

export function save_tgtzapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/tongzhi/tgtz/tgtz/save',
    params: data
  })
}

export function remove_tgtzapi(id: number | string) {
  return request.post<any>({
    url: '/api/tongzhi/tgtz/tgtz/remove',
    params: { id }
  })
}


