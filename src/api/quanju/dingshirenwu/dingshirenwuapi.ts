import request from '@/utils/http'

export function fetch_dingshirenwuapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/quanju/dingshirenwu/dingshirenwu/list',
    params
  })
}

export function fetch_dingshirenwuapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/quanju/dingshirenwu/dingshirenwu/detail/' + id
  })
}

export function save_dingshirenwuapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/quanju/dingshirenwu/dingshirenwu/save',
    params: data
  })
}

export function remove_dingshirenwuapi(id: number | string) {
  return request.post<any>({
    url: '/api/quanju/dingshirenwu/dingshirenwu/remove',
    params: { id }
  })
}


