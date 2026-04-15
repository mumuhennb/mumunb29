import request from '@/utils/http'

export interface ZxczOrderItem {
  oid: number
  out_trade_no: string
  type: string
  uid: number
  user_name?: string
  name: string
  money: string
  money2?: string
  addtime: string
  endtime: string
  status: number
  status_text?: string
  activity_hit?: number
  repair_uid?: number
  repair_reason?: string
  repair_time?: string
  can_repair?: boolean
}

export interface ZxczActivityOverview {
  enabled: boolean
  name: string
  dayOfWeek: number
  dayLabel: string
  open: boolean
  count: number
  participated: boolean
  maxAmount: number
  giftRange: string
  minPercent: number
  maxPercent: number
  giftMode?: 'random' | 'fixed'
  fixedPercent?: number
  bonusCap?: number
  normalGiftEnabled: boolean
  mijiaJoin: boolean
  zhiyaJoin?: boolean
  isMijiaUser?: boolean
  isZhiyaUser?: boolean
  giftEligible?: boolean
  giftBlockedReason?: string
  giftBlockedReasons?: string[]
  normalRules: Array<{
    min: number
    max: number
    percent: number
    label: string
  }>
  ruleTexts: string[]
}

export interface ZxczOverview {
  siteName: string
  minPay: number
  isAlipay: boolean
  isWxpay: boolean
  isQqpay: boolean
  hasPayMethod: boolean
  onlineRechargeAllowed?: boolean
  onlineRechargeReason?: string
  user: {
    uid: number
    uuid: number
    user: string
    money: string
    czAuth?: number
    isAdmin?: boolean
  }
  parent?: {
    uid: number
    qq: string
    wx: string
    moneyText: string
    notice: string
  }
  thursday: {
    open: boolean
    count: number
    participated: boolean
  }
  activity?: ZxczActivityOverview
  orders?: ZxczOrderItem[]
}

export interface ZxczOrderPageResult {
  list: ZxczOrderItem[]
  total: number
  page: number
  size: number
}

export interface ZxczOrderExportResult {
  fileName: string
  csv: string
  count: number
}

export interface ZxczCreateOrderResult {
  out_trade_no: string
  money: string
  name: string
}

export interface ZxczPayQrcodeResult {
  out_trade_no: string
  type: string
  amount: string
  gateway_order_id: string
  pay_url: string
  qrcode: string
  qrcode_data: string
  scheme: string
  gateway_status: number
  expire_time: number
  redirect?: string
}

export interface ZxczPayStatusResult {
  out_trade_no: string
  order_status: number
  paid: boolean
  type: string
  amount: string
  gift_amount: string
  credited_amount: string
  gift_hit: boolean
  trade_no: string
  addtime: string
  endtime: string
  message: string
  status_text?: string
}

export interface ZxczKamiVerifyResult {
  code: number
  msg: string
  price: string
}

export interface ZxczKamiRedeemResult {
  msg: string
  price: string
  money: string
}

export interface ZxczRepairResult {
  out_trade_no: string
  order_status: number
  status_text: string
  paid: boolean
  amount: string
  credited_amount: string
  message: string
}

export function fetchZxczOverview() {
  return request.get<ZxczOverview>({
    url: '/api/grzx/zxcz/overview'
  })
}

export function fetchZxczOrders(params: {
  page?: number
  size?: number
  status?: number
  keyword?: string
  uidKeyword?: string
  startAt?: string
  endAt?: string
}) {
  return request.get<ZxczOrderPageResult>({
    url: '/api/grzx/zxcz/orders',
    params
  })
}

export function exportZxczOrders(params: {
  status?: number
  keyword?: string
  uidKeyword?: string
  startAt?: string
  endAt?: string
}) {
  return request.get<ZxczOrderExportResult>({
    url: '/api/grzx/zxcz/orders/export',
    params
  })
}

export function createZxczOrder(money: number) {
  return request.post<ZxczCreateOrderResult>({
    url: '/api/grzx/zxcz/create',
    data: { money }
  })
}

export function submitZxczPay(outTradeNo: string, type: string) {
  return request.post<any>({
    url: '/api/grzx/zxcz/submit',
    data: { outTradeNo, type }
  })
}

export function fetchZxczPayQrcode(outTradeNo: string, type: string) {
  return request.post<ZxczPayQrcodeResult>({
    url: '/api/grzx/zxcz/qrcode',
    data: { outTradeNo, type }
  })
}

export function fetchZxczPayStatus(outTradeNo: string) {
  return request.get<ZxczPayStatusResult>({
    url: '/api/grzx/zxcz/status',
    params: { outTradeNo }
  })
}

export function repairZxczOrder(outTradeNo: string, reason?: string) {
  return request.post<ZxczRepairResult>({
    url: '/api/grzx/zxcz/repair',
    data: { outTradeNo, reason }
  })
}

export function verifyZxczKami(kamiCode: string) {
  return request.post<ZxczKamiVerifyResult>({
    url: '/api/grzx/zxcz/kami/verify',
    data: { kamiCode }
  })
}

export function redeemZxczKami(kamiCode: string) {
  return request.post<ZxczKamiRedeemResult>({
    url: '/api/grzx/zxcz/kami/redeem',
    data: { kamiCode }
  })
}
