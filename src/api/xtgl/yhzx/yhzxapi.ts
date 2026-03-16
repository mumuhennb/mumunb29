import request from '@/utils/http'

export function fetch_yhzxapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/yhzx/yhzx/list',
    params
  })
}

export function fetch_yhzxapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/yhzx/yhzx/detail/' + id
  })
}

export function save_yhzxapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/yhzx/yhzx/save',
    params: data
  })
}

export function remove_yhzxapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/yhzx/yhzx/remove',
    params: { id }
  })
}


