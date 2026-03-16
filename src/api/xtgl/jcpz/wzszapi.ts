import request from '@/utils/http'

export type WzszSettingsMap = Record<string, string>
export type WzszSettingsSavePayload = Record<string, string | number | boolean | null>

const base = '/api/xtgl/jcpz/wzsz'

export function fetchWzszSettings() {
  return request.get<WzszSettingsMap>({
    url: `${base}/get`,
    showErrorMessage: false
  })
}

export function fetchSaveWzszSettings(data: WzszSettingsSavePayload) {
  return request.post<boolean>({
    url: `${base}/save`,
    data,
    showErrorMessage: false
  })
}
