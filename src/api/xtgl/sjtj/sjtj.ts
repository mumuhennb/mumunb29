import request from '@/utils/http'

export interface SjtjKpiItem {
  orders: number
  amount: number
  completed: number
  completion_rate: number
  new_agents: number
}

export interface SjtjOverviewPayload {
  kpi: Record<'day' | 'week' | 'month' | 'year', SjtjKpiItem>
  trend: {
    days: string[]
    amount: number[]
    orders: number[]
  }
  status: {
    labels: string[]
    counts: number[]
  }
  top_plat: Array<{
    ptname: string
    total_fee: number
    order_cnt: number
  }>
  top_class: Array<{
    class_name: string
    order_count: number
    completed_count: number
    processing_count: number
    completion_rate: number
  }>
  rules: {
    sources: Array<{ title: string; detail: string }>
    products: Array<{ title: string; detail: string }>
    categories: Array<{ title: string; detail: string }>
  }
  ai: {
    ok: boolean
    error?: string
    data?: {
      summary: string
      highlights: string[]
      risks: string[]
      actions: Array<{
        title: string
        priority: string
        detail: string
      }>
    }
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
        showErrorMessage: false,
        timeout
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

export function fetchSjtjOverview(params?: { refreshAi?: boolean }) {
  return requestWithUrls<SjtjOverviewPayload>(
    [
      '/api/xtgl/sjtj/overview',
      '/api/xtgl/sjtj',
      '/api/system/sjtj/overview',
      '/api/system/legacy-sjtj/overview',
      '/api/system/sjtj',
      '/api/system/legacy-sjtj'
    ],
    params as unknown as Record<string, unknown>,
    30000
  ).catch((error) => {
    if (!shouldFallback(error)) {
      throw error
    }
    return fetchYbpFallbackPayload()
  })
}

interface DashboardUserInfoResponse {
  code?: number
  msg?: string
  dashboard?: {
    orders?: {
      total?: number
      today?: number
      completed?: number
      completion_rate?: number
    }
    class_stats?: Array<{
      class_name?: string
      order_count?: number
      completed_count?: number
      processing_count?: number
      completion_rate?: number
    }>
  }
}

async function fetchYbpFallbackPayload(): Promise<SjtjOverviewPayload> {
  const response = await request.post<DashboardUserInfoResponse>({
    url: '/api/ybpapi/userinfo',
    data: {},
    showErrorMessage: false
  })

  if (!(response.code === 0 || response.code === 1)) {
    throw new Error(response.msg || 'ybp fallback failed')
  }

  const dashboard = response.dashboard || {}
  const orderStats = dashboard.orders || {}
  const classStats = dashboard.class_stats || []

  const completionRate = Number(orderStats.completion_rate || 0)
  const percentRate =
    completionRate > 0 && completionRate <= 1 ? completionRate * 100 : completionRate
  const totalOrders = Number(orderStats.total || 0)
  const todayOrders = Number(orderStats.today || 0)
  const completedOrders = Number(orderStats.completed || 0)
  const fallbackAmount = Number(totalOrders || 0)

  const mapKpiItem = (orderCount: number, amount: number) => ({
    orders: orderCount,
    amount,
    completed: completedOrders,
    completion_rate: Number.isFinite(percentRate) ? percentRate : 0,
    new_agents: 0
  })

  return {
    kpi: {
      day: mapKpiItem(todayOrders, Number(todayOrders || 0)),
      week: mapKpiItem(totalOrders, fallbackAmount),
      month: mapKpiItem(totalOrders, fallbackAmount),
      year: mapKpiItem(totalOrders, fallbackAmount)
    },
    trend: {
      days: [],
      amount: [],
      orders: []
    },
    status: {
      labels: [],
      counts: []
    },
    top_plat: [],
    top_class: classStats.slice(0, 10).map((item) => ({
      class_name: String(item.class_name || ''),
      order_count: Number(item.order_count || 0),
      completed_count: Number(item.completed_count || 0),
      processing_count: Number(item.processing_count || 0),
      completion_rate: Number(item.completion_rate || 0)
    })),
    rules: {
      sources: [],
      products: [],
      categories: []
    },
    ai: {
      ok: false,
      error: '当前后端未部署 xtgl/sjtj 新接口，已回退到 ybp 基础数据模式。'
    }
  }
}
