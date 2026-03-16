import request from '@/utils/http'

export interface TzszSettingsData {
  settings: {
    channels: {
      showdoc: number
      email: number
      tg: number
    }
    events: {
      login: number
      logout: number
      gongdan: number
      gonggao: number
      ddwc: number
      ddyckg: number
      yeyjkg: number
      yqzckg: number
      xgmmkg: number
      mrsjkg: number
      huoyuan_yue: number
    }
    quiet_hours: {
      start: string
      end: string
    }
    thresholds: {
      yeyzsz: number
      apiyeyzsz: number
      hyyeyzsz: number
    }
  }
  creds: {
    showdoc: string
    email: string
    tgBotToken: string
    tgChatId: string
  }
  hint?: string
}

export interface TzszSavePayload {
  channels: TzszSettingsData['settings']['channels']
  events: TzszSettingsData['settings']['events']
  quietHours: {
    start: string
    end: string
  }
  thresholds: {
    yeyzsz: number
    apiyeyzsz: number
    hyyeyzsz: number
  }
  creds: TzszSettingsData['creds']
}

export interface TzszTestPayload {
  content: string
}

export interface TzszTestResult {
  okAny: boolean
  msg: string
  detail: Record<string, string>
}

export interface TzszShowdocQrcodeResult {
  url: string
  qrscene: string
}

export interface TzszShowdocScanPayload {
  qrscene: string
}

export interface TzszShowdocScanResult {
  bound: boolean
  msg: string
  token?: string
  url?: string
  status?: number
}

export function fetchTzszSettings() {
  return request.get<TzszSettingsData>({
    url: '/api/grzx/tzsz/settings',
    showErrorMessage: false
  })
}

export function saveTzszSettings(data: TzszSavePayload) {
  return request.post<boolean>({
    url: '/api/grzx/tzsz/save',
    data
  })
}

export function testTzszNotify(data: TzszTestPayload) {
  return request.post<TzszTestResult>({
    url: '/api/grzx/tzsz/test',
    data
  })
}

export function fetchTzszShowdocQrcode() {
  return request.get<TzszShowdocQrcodeResult>({
    url: '/api/grzx/tzsz/showdoc/qrcode'
  })
}

export function checkTzszShowdocScanStatus(data: TzszShowdocScanPayload) {
  return request.post<TzszShowdocScanResult>({
    url: '/api/grzx/tzsz/showdoc/scan-status',
    data
  })
}
