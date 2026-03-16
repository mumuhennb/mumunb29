import request from '@/utils/http'

const base = '/api/zxcz/zxsc'

export interface ZxscConfigData {
  user: {
    uid: number
    user: string
    name: string
    yqm?: string
    money: string | number
  }
  yqm: string
  merchant: {
    shopMsg: string
    isdf: '0' | '1'
    txAccount: string
    codepayUrl: string
    codepayId: string
    codepayKey: string
    paymentMethods: string
    template: '1' | '2' | string
  }
  stats: {
    withdrawable: string | number
    frozen: string | number
    totalIncome: string | number
    totalProducts: number
    todayOrders: number
    totalOrders: number
  }
  withdrawCfg: {
    feeRate: string | number
    minAmount: string | number
    maxAmount: string | number
    enabled: boolean
  }
  shopOpenEnabled?: boolean
  unlockMinBalance: string | number
  locked: boolean
}

export interface ZxscSavePayload {
  shopMsg: string
  isdf: '0' | '1'
  txAccount: string
  codepayUrl: string
  codepayId: string
  codepayKey: string
  paymentMethods: string
  template: '1' | '2' | string
}

export interface ZxscWithdrawPayload {
  money: number
  type: 'local' | 'alipay'
  account?: string
}

export interface ZxscTestPayPayload {
  codepayUrl: string
  codepayId: string
  codepayKey: string
  type: 'wxpay' | 'alipay' | 'qqpay'
}

export function fetchZxscConfig() {
  return request.get<ZxscConfigData>({
    url: `${base}/config`,
    showErrorMessage: false
  })
}

export function saveZxscConfig(data: ZxscSavePayload) {
  return request.post<{ ok: boolean; msg: string; yqm: string }>({
    url: `${base}/config/save`,
    data,
    showErrorMessage: false
  })
}

export function refreshZxscYqm() {
  return request.post<{ yqm: string; msg: string }>({
    url: `${base}/yqm/reset`,
    data: {},
    showErrorMessage: false
  })
}

export function fetchZxscStats() {
  return request.get<ZxscConfigData['stats']>({
    url: `${base}/stats`,
    showErrorMessage: false
  })
}

export function submitZxscWithdraw(data: ZxscWithdrawPayload) {
  return request.post<{
    msg: string
    money: string
    feeRate: string
    feeAmount: string
    netAmount: string
    type: string
  }>({
    url: `${base}/withdraw/submit`,
    data,
    showErrorMessage: false
  })
}

export function testZxscPay(data: ZxscTestPayPayload) {
  return request.post<{ ok: boolean; status: number; msg: string }>({
    url: `${base}/test-pay`,
    data,
    showErrorMessage: false
  })
}
