import request from '@/utils/http'

const base = '/api/xtgl/xtxx/update-center'

export function fetchUpdateCenterInfo() {
  return request.get<Record<string, any>>({
    url: `${base}/info`,
    showErrorMessage: false
  })
}

export function fetchUpdateCenterCheck() {
  return request.post<Record<string, any>>({
    url: `${base}/check`,
    showErrorMessage: true
  })
}

export function fetchUpdateCenterUpgrade() {
  return request.post<Record<string, any>>({
    url: `${base}/upgrade`,
    showErrorMessage: true
  })
}
