import request from '@/utils/http'
import type { AppRouteRecord } from '@/types/router'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

export interface JsglRow {
  roleId: number
  roleName: string
  roleCode: string
  description: string
  enabled: boolean
  createTime: string
}

export interface JsglSavePayload {
  roleName: string
  roleCode: string
  description?: string
  enabled: boolean
}

export interface JsglGrantPayload {
  menuId: number
  grantType?: 'button' | 'module' | string
  authMark: string
}

export interface JsglPermPayload {
  menuIds: number[]
  authList: JsglGrantPayload[]
}

export interface JsglUsersPayload {
  userIds: number[]
}

export interface JsglUserRow {
  uid: number
  user: string
  name: string
}

interface JsglPage<T> {
  records: T[]
  total: number
  current: number
  size: number
}

interface IdResp {
  id?: number
}

const base = '/api/xtgl/yhpz/jsgl'

const asNum = (val: unknown, def = 0): number => {
  const num = Number(val)
  return Number.isFinite(num) ? num : def
}

const asStr = (val: unknown): string =>
  val === undefined || val === null ? '' : String(val).trim()

const asBool = (val: unknown, def = true): boolean => {
  if (typeof val === 'boolean') return val
  if (val === 1 || val === '1') return true
  if (val === 0 || val === '0') return false
  if (typeof val === 'string') {
    const text = val.trim().toLowerCase()
    if (text === 'true') return true
    if (text === 'false') return false
  }
  return def
}

const normalizeRole = (raw: Record<string, any>): JsglRow => ({
  roleId: asNum(raw.roleId ?? raw.id ?? raw.role_id),
  roleName: asStr(raw.roleName ?? raw.role_name),
  roleCode: asStr(raw.roleCode ?? raw.roleKey ?? raw.role_key),
  description: asStr(raw.description),
  enabled: asBool(raw.enabled ?? raw.status, true),
  createTime: asStr(raw.createTime ?? raw.create_time)
})

const normalizePage = <T>(raw: any, params: Record<string, any>): JsglPage<T> => {
  const records = Array.isArray(raw?.records)
    ? raw.records
    : Array.isArray(raw?.list)
      ? raw.list
      : Array.isArray(raw)
        ? raw
        : []

  return {
    records,
    total: asNum(raw?.total, records.length),
    current: asNum(raw?.current ?? raw?.page, asNum(params.current, 1)),
    size: asNum(raw?.size ?? raw?.limit, asNum(params.size, 20))
  }
}

export async function fetchJsglList(
  params: Record<string, any> = {},
  options: ApiRequestOptions = {}
): Promise<JsglPage<JsglRow>> {
  const data = await request.get<any>({
    url: `${base}/lb`,
    params,
    showErrorMessage: options.showErrorMessage
  })
  const page = normalizePage<Record<string, any>>(data, params)
  return {
    records: page.records.map((item) => normalizeRole(item)),
    total: page.total,
    current: page.current,
    size: page.size
  }
}

export async function createJsgl(
  data: JsglSavePayload,
  options: ApiRequestOptions = {}
): Promise<number> {
  const out = await request.post<IdResp>({
    url: `${base}/xz`,
    data,
    showErrorMessage: options.showErrorMessage
  })
  return asNum(out?.id)
}

export async function updateJsgl(
  id: number,
  data: JsglSavePayload,
  options: ApiRequestOptions = {}
): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/xg/${id}`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export async function deleteJsgl(id: number, options: ApiRequestOptions = {}): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/sc/${id}`,
    showErrorMessage: options.showErrorMessage
  })
}

export async function fetchJsglMenus(options: ApiRequestOptions = {}): Promise<AppRouteRecord[]> {
  const data = await request.get<AppRouteRecord[]>({
    url: `${base}/cd`,
    showErrorMessage: options.showErrorMessage
  })
  return Array.isArray(data) ? data : []
}

export async function fetchJsglPerm(
  roleId: number,
  options: ApiRequestOptions = {}
): Promise<JsglPermPayload> {
  const data = await request.get<JsglPermPayload>({
    url: `${base}/qx/${roleId}`,
    showErrorMessage: options.showErrorMessage
  })
  return {
    menuIds: Array.isArray(data?.menuIds)
      ? data.menuIds.map((item) => asNum(item)).filter((item) => item > 0)
      : [],
    authList: Array.isArray(data?.authList)
      ? data.authList
          .map((item) => ({
            menuId: asNum(item?.menuId),
            grantType: asStr(item?.grantType || 'button') || 'button',
            authMark: asStr(item?.authMark)
          }))
          .filter((item) => item.menuId > 0 && !!item.authMark)
      : []
  }
}

export async function saveJsglPerm(
  roleId: number,
  data: JsglPermPayload,
  options: ApiRequestOptions = {}
): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/qx/${roleId}`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export async function fetchJsglUsers(
  roleId: number,
  options: ApiRequestOptions = {}
): Promise<JsglUsersPayload> {
  const data = await request.get<JsglUsersPayload>({
    url: `${base}/cy/${roleId}`,
    showErrorMessage: options.showErrorMessage
  })
  return {
    userIds: Array.isArray(data?.userIds)
      ? data.userIds.map((item) => asNum(item)).filter((item) => item > 0)
      : []
  }
}

export async function saveJsglUsers(
  roleId: number,
  data: JsglUsersPayload,
  options: ApiRequestOptions = {}
): Promise<boolean> {
  return request.post<boolean>({
    url: `${base}/cy/${roleId}`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export async function fetchJsglUserList(
  params: Record<string, any> = {},
  options: ApiRequestOptions = {}
): Promise<JsglPage<JsglUserRow>> {
  const data = await request.get<any>({
    url: `${base}/yh`,
    params,
    showErrorMessage: options.showErrorMessage
  })

  const page = normalizePage<Record<string, any>>(data, params)
  const records = page.records
    .map((item) => ({
      uid: asNum(item.uid ?? item.id),
      user: asStr(item.user ?? item.userName),
      name: asStr(item.name ?? item.nickName ?? item.user ?? item.userName)
    }))
    .filter((item) => item.uid > 0)

  return {
    records,
    total: page.total,
    current: page.current,
    size: page.size
  }
}

export const fetch_jsglapi_list = fetchJsglList
export const save_jsglapi = createJsgl
export const remove_jsglapi = deleteJsgl
