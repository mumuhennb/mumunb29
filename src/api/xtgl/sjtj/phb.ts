import request from '@/utils/http'

export type PhbRankType = 'order' | 'recharge' | 'course' | 'invite'
export type PhbPeriod = 'this-week' | 'last-week' | 'total'

export interface PhbRankItem {
  name: string
  value: number
  formatted_value: string
}

export interface PhbRankCard {
  type: PhbRankType
  title: string
  name_label: string
  value_label: string
  items: PhbRankItem[]
}

export interface PhbWeeklySection {
  period: PhbPeriod
  cards: PhbRankCard[]
}

export interface PhbDailySection {
  date: string
  cards: PhbRankCard[]
}

export interface PhbOverviewPayload {
  forbidden?: boolean
  forbidden_message?: string
  weekly: PhbWeeklySection
  daily: PhbDailySection
  meta: {
    generated_at: string
    period_options: PhbPeriod[]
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

async function requestWithFallbackUrls<T>(
  urls: string[],
  params?: Record<string, unknown>,
  timeout?: number
) {
  const uniqueUrls = Array.from(new Set(urls))
  let lastError: unknown = null

  for (let index = 0; index < uniqueUrls.length; index++) {
    const url = uniqueUrls[index]
    try {
      return await request.get<T>({
        url,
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

export function fetchPhbOverview(params: { period: PhbPeriod; date: string }) {
  return requestWithFallbackUrls<PhbOverviewPayload>(
    [
      '/api/xtgl/sjtj/phb/overview',
      '/api/xtgl/sjtj/phb',
      '/api/system/phb/overview',
      '/api/system/phb',
      '/api/system/legacy-phb/overview',
      '/api/system/legacy-phb'
    ],
    params as unknown as Record<string, unknown>,
    30000
  )
}
