import request from '@/utils/http'

export function fetch_kcdbapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/wangke/ckjk/kcdb/list',
    params
  })
}

export function fetch_kcdbapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/wangke/ckjk/kcdb/detail/' + id
  })
}

export function save_kcdbapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/wangke/ckjk/kcdb/save',
    params: data
  })
}

export function remove_kcdbapi(id: number | string) {
  return request.post<any>({
    url: '/api/wangke/ckjk/kcdb/remove',
    params: { id }
  })
}


