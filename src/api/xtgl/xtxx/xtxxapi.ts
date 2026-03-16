import request from '@/utils/http'

export function fetch_xtxxapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/xtxx/xtxx/list',
    params
  })
}

export function fetch_xtxxapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/xtxx/xtxx/detail/' + id
  })
}

export function save_xtxxapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/xtxx/xtxx/save',
    params: data
  })
}

export function remove_xtxxapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/xtxx/xtxx/remove',
    params: { id }
  })
}


