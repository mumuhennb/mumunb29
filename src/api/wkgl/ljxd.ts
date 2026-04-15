import axios from 'axios'
import { useUserStore } from '@/store/modules/user'

const { VITE_API_URL, VITE_WITH_CREDENTIALS } = import.meta.env

const legacyClient = axios.create({
  baseURL: VITE_API_URL,
  timeout: 20000,
  withCredentials: VITE_WITH_CREDENTIALS === 'true'
})

const LJXD_API_BASE = '/api/wkgl/ljxd'

export interface LjxdApiResult<T = unknown> {
  code: number
  msg: string
  data: T | null
}

export interface LjxdClassItem {
  sort?: number
  cid: number
  name: string
  orderCount?: number
  noun?: string
  price?: number | string
  content?: string
  status?: number
  miaoshua?: number
  fenlei?: string | number
  fenleiName?: string
  nocheck?: number
  gaimi?: number
  zanting?: number
  rizhi?: number
  fankui?: number
  youxian?: number
  qiehuanxiangmu?: number
  zdyfskg?: number
  zdysckg?: number
  kjxxkg?: number
  shoudongjiaojuankg?: number
  anquanmoshikg?: number
  zhsrzkg?: number
  favorite?: number
}

export interface LjxdClassListParams {
  id?: string | number
  keyword?: string
  page?: number
  size?: number
}

export interface LjxdCommonClassListParams {
  limit?: number
}

export interface LjxdFenleiItem {
  id: string | number
  name: string
  sort?: number
  topSort?: number
  tjxm?: number
  tagsJson?: string
}

export interface LjxdCourseItem {
  id?: string | number
  name?: string
  kcjs?: string
  [key: string]: unknown
}

export interface LjxdQueryPayload {
  cid: number
  userinfo: string
}

export interface LjxdBatchQueryPayload {
  cid: number
  userinfos?: string[]
  userinfo?: string
}

export interface LjxdAiRevisePayload {
  text: string
}

export interface LjxdFavoriteTogglePayload {
  cid: number
  favorite?: boolean
}

export interface LjxdSubmitItem {
  userinfo: string
  userName: string
  data: {
    id: string
    name: string
    kcjs?: string
  }
}

export interface LjxdSubmitPayload {
  cid: number
  userinfo?: string
  nochake?: string
  shichang?: string
  score?: string
  xiuxi?: string
  jiaojuan?: string
  anquan?: string
  data?: LjxdSubmitItem[]
}

export interface LjxdProgressPayload {
  oid: number
}

export interface LjxdRepairPayload {
  oid: number
}

export interface LjxdAddBatchPayload {
  cid: number
  userinfo: string
  num?: number
}

export interface LjxdLoglistPayload {
  page?: number
}

type PlainObject = Record<string, unknown>

function isPlainObject(value: unknown): value is PlainObject {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}

function normalizeResult<T>(raw: unknown): LjxdApiResult<T> {
  if (isPlainObject(raw)) {
    const code = Number(raw.code ?? -1)
    const msg = String(raw.msg ?? raw.message ?? '')
    return {
      code: Number.isFinite(code) ? code : -1,
      msg,
      data: (raw.data ?? null) as T | null
    }
  }
  if (typeof raw === 'string') {
    return { code: -1, msg: raw, data: null }
  }
  return { code: -1, msg: '请求失败', data: null }
}

function getAuthHeaders() {
  const { accessToken } = useUserStore()
  if (!accessToken) return {}
  const token = accessToken.startsWith('Bearer ') ? accessToken : `Bearer ${accessToken}`
  return { Authorization: token }
}

async function ljxdPost<T>(url: string, data?: unknown): Promise<LjxdApiResult<T>> {
  try {
    const response = await legacyClient.post(url, data ?? {}, {
      headers: {
        ...getAuthHeaders()
      }
    })
    return normalizeResult<T>(response.data)
  } catch (error) {
    if (axios.isAxiosError(error)) {
      const payload = error.response?.data
      if (payload !== undefined) {
        return normalizeResult<T>(payload)
      }
      return { code: -1, msg: error.message || '网络异常', data: null }
    }
    return { code: -1, msg: '网络异常', data: null }
  }
}

export function fetchLjxdClassList(params?: string | number | LjxdClassListParams) {
  const payload: Record<string, string | number> = {}
  if (typeof params === 'string' || typeof params === 'number') {
    if (String(params) !== '') payload.id = String(params)
  } else if (params && typeof params === 'object') {
    if (params.id !== undefined && params.id !== null && String(params.id) !== '') {
      payload.id = String(params.id)
    }
    if (typeof params.keyword === 'string' && params.keyword.trim()) {
      payload.keyword = params.keyword.trim()
    }
    if (typeof params.page === 'number' && Number.isFinite(params.page) && params.page > 0) {
      payload.page = Math.trunc(params.page)
    }
    if (typeof params.size === 'number' && Number.isFinite(params.size) && params.size > 0) {
      payload.size = Math.trunc(params.size)
    }
  }
  return ljxdPost<LjxdClassItem[]>(`${LJXD_API_BASE}/getclassfl`, payload)
}

export function fetchLjxdFenleiList() {
  return ljxdPost<LjxdFenleiItem[]>(`${LJXD_API_BASE}/getfenlei`, {})
}

export function fetchLjxdClassListForBatch() {
  return ljxdPost<LjxdClassItem[]>(`${LJXD_API_BASE}/getclass_pl`, {})
}

export function fetchLjxdCommonClassList(params?: LjxdCommonClassListParams) {
  const payload: Record<string, number> = {}
  if (params && typeof params.limit === 'number' && Number.isFinite(params.limit) && params.limit > 0) {
    payload.limit = Math.trunc(params.limit)
  }
  return ljxdPost<LjxdClassItem[]>(`${LJXD_API_BASE}/getclass_common`, payload)
}

export function fetchLjxdFavoriteCidList() {
  return ljxdPost<number[]>(`${LJXD_API_BASE}/favorite/list`, {})
}

export function fetchLjxdFavoriteToggle(data: LjxdFavoriteTogglePayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/favorite/toggle`, data)
}

export function fetchLjxdQuery(data: LjxdQueryPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/get`, data)
}

export function fetchLjxdQueryBatch(data: LjxdBatchQueryPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/get_batch`, data)
}

export function fetchLjxdAiRevise(data: LjxdAiRevisePayload) {
  return ljxdPost<string>(`${LJXD_API_BASE}/ai_revise`, data)
}

export function fetchLjxdSubmit(data: LjxdSubmitPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/add`, data)
}

export function fetchLjxdProgress(data: LjxdProgressPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/progress`, data)
}

export function fetchLjxdRepair(data: LjxdRepairPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/repair`, data)
}

export function fetchLjxdAddBatch(data: LjxdAddBatchPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/add_pl`, data)
}

export function fetchLjxdLoglist(data: LjxdLoglistPayload) {
  return ljxdPost<unknown>(`${LJXD_API_BASE}/loglist1`, data)
}
