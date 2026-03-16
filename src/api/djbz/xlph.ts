import request from '@/utils/http'

export type XlphBoardType = 'daili' | 'today' | 'week' | 'all'

export interface XlphRankRow {
  rank: number
  name: string
  uid?: number
  cid?: number
  orderNum?: number
  totalOrderNum?: number
  weeklyOrderNum?: number
  zcz?: number
  money?: number
}

interface XlphListRawResponse {
  data?: unknown[]
  count?: number
  total?: number
  pagesize?: number
  current_page?: number
  last_page?: number
  type?: XlphBoardType
}

export interface XlphListParams {
  type: XlphBoardType
  page: number
  size: number
  keyword?: string
}

export interface XlphListResult {
  records: XlphRankRow[]
  total: number
  current: number
  size: number
  lastPage: number
  type: XlphBoardType
}

function normalizeBoardType(value: unknown): XlphBoardType {
  const boardType = String(value ?? '')
    .trim()
    .toLowerCase()
  if (
    boardType === 'daili' ||
    boardType === 'today' ||
    boardType === 'week' ||
    boardType === 'all'
  ) {
    return boardType
  }
  return 'today'
}

function toNumber(value: unknown, fallbackValue = 0) {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : fallbackValue
}

function normalizeRows(list: unknown[]): XlphRankRow[] {
  return list.map((row, index) => {
    const item = row && typeof row === 'object' ? (row as Record<string, unknown>) : {}
    return {
      rank: toNumber(item.rank, index + 1),
      name: String(item.name ?? '-'),
      uid: item.uid === undefined ? undefined : toNumber(item.uid),
      cid: item.cid === undefined ? undefined : toNumber(item.cid),
      orderNum: item.orderNum === undefined ? undefined : toNumber(item.orderNum),
      totalOrderNum: item.totalOrderNum === undefined ? undefined : toNumber(item.totalOrderNum),
      weeklyOrderNum: item.weeklyOrderNum === undefined ? undefined : toNumber(item.weeklyOrderNum),
      zcz: item.zcz === undefined ? undefined : toNumber(item.zcz),
      money: item.money === undefined ? undefined : toNumber(item.money)
    }
  })
}

export async function fetchXlphRankList(params: XlphListParams): Promise<XlphListResult> {
  const payload = await request.get<XlphListRawResponse>({
    url: '/api/djbz/xlph/list',
    params: {
      type: params.type,
      page: params.page,
      pagesize: params.size,
      limit: params.size,
      keyword: params.keyword?.trim() || ''
    },
    timeout: 30000,
    showErrorMessage: false
  })

  const records = normalizeRows(Array.isArray(payload?.data) ? payload.data : [])
  const total = toNumber(payload?.total ?? payload?.count, records.length)
  const size = Math.max(1, toNumber(payload?.pagesize, params.size || 15))
  const current = Math.max(1, toNumber(payload?.current_page, params.page || 1))
  const lastPage = Math.max(1, toNumber(payload?.last_page, Math.ceil(total / size)))

  return {
    records,
    total,
    current,
    size,
    lastPage,
    type: normalizeBoardType(payload?.type ?? params.type)
  }
}
