import request from '@/utils/http'

export interface XhzFinanceSummary {
  total_liability: number
  total_recharge: number
  total_consumption: number
  total_users: number
  net_exposure: number
}

export interface XhzConversionTrack {
  check_count: number
  order_count: number
  conversion_rate: number
}

export interface XhzConversionSummary {
  api: XhzConversionTrack
  web: XhzConversionTrack
  invite_register_count: number
  start_time: string
  log_days: number
}

export interface XhzLevelItem {
  level_id: number
  level_name: string
  user_count: number
  total_balance: number
}

export interface XhzCategoryItem {
  category_id: number
  category_name: string
  order_count: number
  total_amount: number
}

export interface XhzRiskWarning {
  level: 'high' | 'mid' | string
  message: string
}

export interface XhzRiskUser {
  uid: number
  account: string
  balance: number
  recharge: number
  consumption: number
  warnings: XhzRiskWarning[]
  registered_at: string
}

export interface XhzRiskSummary {
  scanned_user_count: number
  abnormal_user_count: number
  users: XhzRiskUser[]
  top_samples: XhzRiskUser[]
}

export interface XhzAiRiskAlert {
  title: string
  level: string
  desc: string
}

export interface XhzAiGrowthPoint {
  title: string
  desc: string
}

export interface XhzAiData {
  score: number
  summary: string
  risk_alerts: XhzAiRiskAlert[]
  growth_points: XhzAiGrowthPoint[]
  abnormal_users_comment: string
}

export interface XhzAiResult {
  ok: boolean
  from_cache?: boolean
  warning?: string
  error?: string
  generated_at?: string
  data?: XhzAiData
}

export interface XhzOverviewPayload {
  finance: XhzFinanceSummary
  conversion: XhzConversionSummary
  level_distribution: XhzLevelItem[]
  top_categories: XhzCategoryItem[]
  risk: XhzRiskSummary
  ai: XhzAiResult
  meta: {
    generated_at: string
    log_days: number
  }
}

type RequestError = {
  code?: number
}

function shouldFallback(error: unknown) {
  const code = Number((error as RequestError | undefined)?.code)
  if (!Number.isFinite(code)) {
    return true
  }
  return code === 404 || code === 405
}

async function requestWithUrls<T>(
  urls: string[],
  params?: Record<string, unknown>,
  timeout?: number
) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null
  for (let index = 0; index < uniqueUrls.length; index++) {
    try {
      return await request.get<T>({
        url: uniqueUrls[index],
        params,
        timeout,
        showErrorMessage: false
      })
    } catch (error) {
      lastError = error
      if (!shouldFallback(error) || index === uniqueUrls.length - 1) {
        throw error
      }
    }
  }
  throw lastError
}

export function fetchXhzOverview(params?: { refreshAi?: boolean }) {
  return requestWithUrls<XhzOverviewPayload>(
    [
      '/api/xtgl/sjtj/xhz/overview',
      '/api/xtgl/sjtj/xhz',
      '/api/system/sjtjxhz/overview',
      '/api/system/legacy-sjtjxhz/overview',
      '/api/system/sjtjxhz',
      '/api/system/legacy-sjtjxhz'
    ],
    params as unknown as Record<string, unknown>,
    45000
  )
}


