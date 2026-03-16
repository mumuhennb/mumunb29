import request from '@/utils/http'

export function fetch_hdgl2api_list(params: Record<string, any> = {}) {
  return request.get<any>({
    url: '/api/xtgl/hdpz/hdgl2/list',
    params
  })
}

export function fetch_hdgl2api_detail(id: number | string) {
  return request.get<any>({
    url: '/api/xtgl/hdpz/hdgl2/detail/' + id
  })
}

export function save_hdgl2api(data: Record<string, any>) {
  return request.post<any>({
    url: '/api/xtgl/hdpz/hdgl2/save',
    params: data
  })
}

export function remove_hdgl2api(id: number | string) {
  return request.post<any>({
    url: '/api/xtgl/hdpz/hdgl2/remove',
    params: { id }
  })
}


