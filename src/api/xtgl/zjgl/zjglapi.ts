import request from '@/utils/http'

export function fetch_zjglapi_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/zjgl/zjgl/list',
    params
  })
}

export function fetch_zjglapi_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/zjgl/zjgl/detail/' + id
  })
}

export function save_zjglapi(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/zjgl/zjgl/save',
    params: data
  })
}

export function remove_zjglapi(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/zjgl/zjgl/remove',
    params: { id }
  })
}


