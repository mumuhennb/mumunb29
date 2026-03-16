import request from '@/utils/http'

export type RqKey = 'all' | 'this_month' | 'last_month' | 'this_year'

export interface FltjRow {
  className: string
  orderCount: number
  doneCount: number
  runCount: number
  rate: number
}

export interface BadRow {
  id: number
  user: string
  pt: string
  status: string
  level: number
  time: string
}

export interface TopRow {
  uid: number
  name: string
  qq: string
  count: number
}

export interface TrendData {
  labels: string[]
  values: number[]
}

export interface ZbRes {
  money: number
  charge: number
  qdTime: string
  ord: {
    total: number
    today: number
    done: number
    run: number
    rate: number
  }
  agt: {
    total: number
    active7: number
  }
  fltj: FltjRow[]
  fltjMap: Partial<Record<RqKey, FltjRow[]>>
  trend: TrendData
  bad: BadRow[]
  top: TopRow[]
}

export interface RzQry {
  kw?: string
  type?: string
  page?: number
  limit?: number
}

export interface RzRow {
  id: number
  type: string
  text: string
  time: string
}

export interface HdRow {
  id: number
  title: string
  type: string
  typeText: string
  progress: number
  status: string
  timeText: string
  reward: string
  desc: string
}

export interface QdRes {
  ok: boolean
  msg: string
  time: string
}

function num(v: unknown, d = 0) {
  const n = Number(v)
  return Number.isFinite(n) ? n : d
}

function pct(v: unknown) {
  const n = num(v)
  if (n >= 0 && n <= 1) return n * 100
  return n
}

function arr<T>(v: unknown): T[] {
  return Array.isArray(v) ? (v as T[]) : []
}

function normFltj(list: unknown): FltjRow[] {
  return arr<Record<string, unknown>>(list).map((it, idx) => ({
    className: String(it.class_name ?? it.className ?? `分类${idx + 1}`),
    orderCount: num(it.order_count ?? it.orderCount),
    doneCount: num(it.completed_count ?? it.doneCount),
    runCount: num(it.processing_count ?? it.runCount),
    rate: pct(it.completion_rate ?? it.rate)
  }))
}

function normTop(list: unknown): TopRow[] {
  return arr<Record<string, unknown>>(list).map((it, idx) => ({
    uid: num(it.uid, idx + 1),
    name: String(it.name ?? ''),
    qq: String(it.user ?? it.qq ?? ''),
    count: num(it.count)
  }))
}

function normBad(list: unknown): BadRow[] {
  return arr<Record<string, unknown>>(list).map((it, idx) => ({
    id: num(it.id, idx + 1),
    user: String(it.user ?? ''),
    pt: String(it.ptname ?? it.pt ?? ''),
    status: String(it.status ?? '--'),
    level: num(it.priority ?? it.level, 3),
    time: String(it.addtime ?? it.time ?? '')
  }))
}

function toMonthLabel(ym: unknown) {
  const raw = String(ym ?? '').trim()
  if (!raw) return ''
  const mm = raw.slice(5, 7)
  if (/^\d{2}$/.test(mm)) {
    return `${Number(mm)}月`
  }
  return raw
}

function normTrend(raw: unknown): TrendData {
  const src = (raw ?? {}) as Record<string, unknown>
  const labelsRaw = arr<unknown>(src.labels)
  const valuesRaw = arr<unknown>(src.values)
  const labels = labelsRaw.map((it) => toMonthLabel(it))
  const values = valuesRaw.map((it) => num(it))

  if (labels.length && values.length === labels.length) {
    return { labels, values }
  }
  if (labels.length) {
    return {
      labels,
      values: labels.map((_, idx) => values[idx] ?? 0)
    }
  }
  return {
    labels: [],
    values: []
  }
}

function normZb(raw: Record<string, any>): ZbRes {
  const dashboard = raw?.dashboard ?? raw?.data?.dashboard ?? {}
  const orders = dashboard?.orders ?? {}
  const agents = dashboard?.agents ?? {}
  const clsMapRaw = dashboard?.class_stats_period ?? {}

  return {
    money: num(raw?.money ?? raw?.profile?.money),
    charge: num(raw?.zcz ?? raw?.charge ?? raw?.profile?.zcz),
    qdTime: String(raw?.last_qd_time ?? raw?.lastQdTime ?? ''),
    ord: {
      total: num(orders.total),
      today: num(orders.today),
      done: num(orders.completed),
      run: num(orders.processing),
      rate: pct(orders.completion_rate)
    },
    agt: {
      total: num(agents.total),
      active7: num(agents.active_7d)
    },
    fltj: normFltj(dashboard?.class_stats),
    fltjMap: {
      all: normFltj(clsMapRaw?.all),
      this_month: normFltj(clsMapRaw?.this_month),
      last_month: normFltj(clsMapRaw?.last_month),
      this_year: normFltj(clsMapRaw?.this_year)
    },
    trend: normTrend(dashboard?.order_trend),
    bad: normBad(dashboard?.abnormal_orders),
    top: normTop(dashboard?.leaderboard)
  }
}

export async function getZb(): Promise<ZbRes> {
  const raw = await request.get<any>({
    url: '/api/ybp/gzt/zb',
    params: {}
  })
  return normZb(raw ?? {})
}

export async function getRz(qry: RzQry = {}): Promise<RzRow[]> {
  const raw = await request.get<any>({
    url: '/api/ybp/gzt/rz',
    params: {
      page: qry.page ?? 1,
      limit: qry.limit ?? 20,
      type: qry.type ?? '',
      kw: qry.kw ?? ''
    }
  })

  return arr<Record<string, unknown>>(raw?.data ?? raw?.list ?? raw).map((it, idx) => ({
    id: num(it.id, idx + 1),
    type: String(it.type ?? '系统'),
    text: String(it.text ?? it.content ?? '-'),
    time: String(it.addtime ?? it.time ?? '-')
  }))
}

export async function getHd(limit = 6): Promise<HdRow[]> {
  const raw = await request.get<any>({
    url: '/api/ybp/gzt/hd',
    params: { limit }
  })

  return arr<Record<string, unknown>>(raw?.list ?? raw?.data?.list ?? raw).map((it, idx) => ({
    id: num(it.hid ?? it.id, idx + 1),
    title: String(it.title ?? ''),
    type: String(it.type ?? ''),
    typeText: String(it.type_text ?? it.typeText ?? ''),
    progress: pct(it.progress_percent ?? it.progress),
    status: String(it.receive_status ?? it.status ?? '进行中'),
    timeText: String(it.time_text ?? it.timeText ?? ''),
    reward: String(it.reward ?? ''),
    desc: String(it.desc ?? it.content ?? '暂无活动描述')
  }))
}

export async function postQd(): Promise<QdRes> {
  const raw = await request.post<any>({
    url: '/api/ybp/gzt/qd',
    params: {}
  })
  return {
    ok: Boolean(raw?.ok ?? true),
    msg: String(raw?.msg ?? '签到成功'),
    time: String(raw?.time ?? new Date().toLocaleString())
  }
}
