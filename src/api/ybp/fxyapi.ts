import request from '@/utils/http'

export interface FxyAnalysisCards {
  today_orders: number
  yesterday_orders: number
  today_check: number
  yesterday_check: number
  today_addtask: number
  yesterday_addtask: number
  today_invite: number
  yesterday_invite: number
  week_orders: number
  month_orders: number
  today_fee: number
  yesterday_fee: number
  total_fee: number
}

export interface FxyAnalysisOrderPie {
  total: number
  completed: number
  processing: number
  completion_rate: number
}

export interface FxyAnalysisWeekLogs {
  ck: number[]
  add: number[]
}

export interface FxyAnalysisMonthLine {
  days: string[]
  orders: number[]
  agents: number[]
}

export interface FxyAnalysisMonthTrend {
  months: string[]
  orders: number[]
  invites: number[]
}

export interface FxyAnalysisWeekSummary {
  days: string[]
  orders: number[]
  invites: number[]
  fees: number[]
}

export interface FxyAnalysisWeekQuality {
  days: string[]
  completion_rate: number[]
  failure_rate: number[]
}

export interface FxyAnalysisMonthCompare {
  month_orders: number
  last_month_orders: number
  month_completion_rate: number
  last_month_completion_rate: number
}

export interface FxyAnalysisNameValueItem {
  name: string
  value: number
}

export interface FxyAnalysisGeoTopItem {
  name: string
  count: number
}

export interface FxyAnalysisGeo {
  provinces: FxyAnalysisNameValueItem[]
  top: FxyAnalysisGeoTopItem[]
}

export interface FxyAnalysisMeta {
  hot_range: string
  geo_range: string
  cache_ttl: number
}

export interface FxyAnalysisData {
  cards: FxyAnalysisCards
  order_pie: FxyAnalysisOrderPie
  week_logs: FxyAnalysisWeekLogs
  week_summary: FxyAnalysisWeekSummary
  week_quality: FxyAnalysisWeekQuality
  month_line: FxyAnalysisMonthLine
  month_trend: FxyAnalysisMonthTrend
  month_compare: FxyAnalysisMonthCompare
  hot_orders: FxyAnalysisNameValueItem[]
  geo: FxyAnalysisGeo
  meta: FxyAnalysisMeta
}

const toNumber = (value: unknown, fallback = 0) => {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

const toArray = <T>(value: unknown): T[] => {
  return Array.isArray(value) ? (value as T[]) : []
}

const toRecord = (value: unknown): Record<string, any> => {
  if (!value || typeof value !== 'object') return {}
  return value as Record<string, any>
}

const normalizeNameValue = (value: unknown): FxyAnalysisNameValueItem[] => {
  return toArray<Record<string, any>>(value).map((item) => ({
    name: String(item?.name ?? '-'),
    value: toNumber(item?.value)
  }))
}

const normalizeGeoTop = (value: unknown): FxyAnalysisGeoTopItem[] => {
  return toArray<Record<string, any>>(value).map((item) => ({
    name: String(item?.name ?? '-'),
    count: toNumber(item?.count ?? item?.value)
  }))
}

export function createEmptyFxyAnalysis(): FxyAnalysisData {
  return {
    cards: {
      today_orders: 0,
      yesterday_orders: 0,
      today_check: 0,
      yesterday_check: 0,
      today_addtask: 0,
      yesterday_addtask: 0,
      today_invite: 0,
      yesterday_invite: 0,
      week_orders: 0,
      month_orders: 0,
      today_fee: 0,
      yesterday_fee: 0,
      total_fee: 0
    },
    order_pie: {
      total: 0,
      completed: 0,
      processing: 0,
      completion_rate: 0
    },
    week_logs: {
      ck: [0, 0, 0, 0, 0, 0, 0],
      add: [0, 0, 0, 0, 0, 0, 0]
    },
    week_summary: {
      days: [],
      orders: [],
      invites: [],
      fees: []
    },
    week_quality: {
      days: [],
      completion_rate: [],
      failure_rate: []
    },
    month_line: {
      days: [],
      orders: [],
      agents: []
    },
    month_trend: {
      months: [],
      orders: [],
      invites: []
    },
    month_compare: {
      month_orders: 0,
      last_month_orders: 0,
      month_completion_rate: 0,
      last_month_completion_rate: 0
    },
    hot_orders: [],
    geo: {
      provinces: [],
      top: []
    },
    meta: {
      hot_range: 'last_30_days',
      geo_range: 'last_30_days',
      cache_ttl: 30
    }
  }
}

export function normalizeFxyAnalysis(raw: unknown): FxyAnalysisData {
  const empty = createEmptyFxyAnalysis()
  const root = toRecord(raw)

  const cardsRaw = toRecord(root.cards)
  const orderPieRaw = toRecord(root.order_pie ?? root.orderPie)
  const weekLogsRaw = toRecord(root.week_logs ?? root.weekLogs)
  const weekSummaryRaw = toRecord(root.week_summary ?? root.weekSummary)
  const weekQualityRaw = toRecord(root.week_quality ?? root.weekQuality)
  const monthLineRaw = toRecord(root.month_line ?? root.monthLine)
  const monthTrendRaw = toRecord(root.month_trend ?? root.monthTrend)
  const monthCompareRaw = toRecord(root.month_compare ?? root.monthCompare)
  const geoRaw = toRecord(root.geo)
  const metaRaw = toRecord(root.meta)

  return {
    cards: {
      today_orders: toNumber(cardsRaw.today_orders ?? cardsRaw.todayOrders),
      yesterday_orders: toNumber(cardsRaw.yesterday_orders ?? cardsRaw.yesterdayOrders),
      today_check: toNumber(cardsRaw.today_check ?? cardsRaw.todayCheck),
      yesterday_check: toNumber(cardsRaw.yesterday_check ?? cardsRaw.yesterdayCheck),
      today_addtask: toNumber(cardsRaw.today_addtask ?? cardsRaw.todayAddtask),
      yesterday_addtask: toNumber(cardsRaw.yesterday_addtask ?? cardsRaw.yesterdayAddtask),
      today_invite: toNumber(cardsRaw.today_invite ?? cardsRaw.todayInvite),
      yesterday_invite: toNumber(cardsRaw.yesterday_invite ?? cardsRaw.yesterdayInvite),
      week_orders: toNumber(cardsRaw.week_orders ?? cardsRaw.weekOrders),
      month_orders: toNumber(cardsRaw.month_orders ?? cardsRaw.monthOrders),
      today_fee: toNumber(cardsRaw.today_fee ?? cardsRaw.todayFee),
      yesterday_fee: toNumber(cardsRaw.yesterday_fee ?? cardsRaw.yesterdayFee),
      total_fee: toNumber(cardsRaw.total_fee ?? cardsRaw.totalFee)
    },
    order_pie: {
      total: toNumber(orderPieRaw.total),
      completed: toNumber(orderPieRaw.completed),
      processing: toNumber(orderPieRaw.processing),
      completion_rate: toNumber(orderPieRaw.completion_rate ?? orderPieRaw.completionRate)
    },
    week_logs: {
      ck: toArray<unknown>(weekLogsRaw.ck).map((item) => toNumber(item)),
      add: toArray<unknown>(weekLogsRaw.add).map((item) => toNumber(item))
    },
    week_summary: {
      days: toArray<unknown>(weekSummaryRaw.days).map((item) => String(item ?? '')),
      orders: toArray<unknown>(weekSummaryRaw.orders).map((item) => toNumber(item)),
      invites: toArray<unknown>(weekSummaryRaw.invites).map((item) => toNumber(item)),
      fees: toArray<unknown>(weekSummaryRaw.fees).map((item) => toNumber(item))
    },
    week_quality: {
      days: toArray<unknown>(weekQualityRaw.days).map((item) => String(item ?? '')),
      completion_rate: toArray<unknown>(weekQualityRaw.completion_rate).map((item) => toNumber(item)),
      failure_rate: toArray<unknown>(weekQualityRaw.failure_rate).map((item) => toNumber(item))
    },
    month_line: {
      days: toArray<unknown>(monthLineRaw.days).map((item) => String(item ?? '')),
      orders: toArray<unknown>(monthLineRaw.orders).map((item) => toNumber(item)),
      agents: toArray<unknown>(monthLineRaw.agents).map((item) => toNumber(item))
    },
    month_trend: {
      months: toArray<unknown>(monthTrendRaw.months).map((item) => String(item ?? '')),
      orders: toArray<unknown>(monthTrendRaw.orders).map((item) => toNumber(item)),
      invites: toArray<unknown>(monthTrendRaw.invites).map((item) => toNumber(item))
    },
    month_compare: {
      month_orders: toNumber(monthCompareRaw.month_orders ?? monthCompareRaw.monthOrders),
      last_month_orders: toNumber(
        monthCompareRaw.last_month_orders ?? monthCompareRaw.lastMonthOrders
      ),
      month_completion_rate: toNumber(
        monthCompareRaw.month_completion_rate ?? monthCompareRaw.monthCompletionRate
      ),
      last_month_completion_rate: toNumber(
        monthCompareRaw.last_month_completion_rate ?? monthCompareRaw.lastMonthCompletionRate
      )
    },
    hot_orders: normalizeNameValue(root.hot_orders ?? root.hotOrders),
    geo: {
      provinces: normalizeNameValue(geoRaw.provinces),
      top: normalizeGeoTop(geoRaw.top)
    },
    meta: {
      hot_range: String(metaRaw.hot_range ?? metaRaw.hotRange ?? empty.meta.hot_range),
      geo_range: String(metaRaw.geo_range ?? metaRaw.geoRange ?? empty.meta.geo_range),
      cache_ttl: toNumber(metaRaw.cache_ttl ?? metaRaw.cacheTtl, empty.meta.cache_ttl)
    }
  }
}

export async function getFxyAnalysis(): Promise<FxyAnalysisData> {
  const raw = await request.post<any>({
    url: '/api/dashboard/analysis',
    params: {}
  })
  return normalizeFxyAnalysis(raw)
}
