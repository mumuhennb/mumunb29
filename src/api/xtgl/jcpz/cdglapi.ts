import request from '@/utils/http'
import type { AppRouteRecord } from '@/types/router'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

export interface MenuSavePayload {
  pid?: number
  name?: string
  type?: string
  path?: string
  component?: string
  redirect?: string
  authCode?: string
  status?: number
  sort?: number
  permissionMode?: 'none' | 'custom' | string
  meta?: Record<string, any>
}

export interface MenuAuthPayload {
  authMark: string
  authName: string
  authSort?: number
  status?: number
}

export interface MenuModulePayload {
  moduleKey: string
  moduleName: string
  moduleSort?: number
  status?: number
}

export interface CdglDetailRow {
  id: number
  pid?: number
  name?: string
  type?: string
  path?: string
  component?: string
  redirect?: string
  authCode?: string
  status?: number
  sort?: number
  permissionMode?: string
  meta?: string | Record<string, any>
}

interface CdglSaveResult {
  id?: number
}

const base = '/api/xtgl/jcpz/cdgl'

export function fetchGetMenuList(
  params: { includeDisabled?: boolean } = {},
  options: ApiRequestOptions = {}
) {
  return request.get<AppRouteRecord[]>({
    url: `${base}/lb`,
    params: { all: params.includeDisabled ? 1 : 0 },
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchGetMenuDetail(id: number, options: ApiRequestOptions = {}) {
  return request.get<CdglDetailRow>({
    url: `${base}/xq/${id}`,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchCreateMenu(data: MenuSavePayload, options: ApiRequestOptions = {}) {
  return request.post<CdglSaveResult>({
    url: `${base}/xz`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchUpdateMenu(id: number, data: MenuSavePayload, options: ApiRequestOptions = {}) {
  return request.post<CdglSaveResult>({
    url: `${base}/xg/${id}`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchDeleteMenu(id: number, options: ApiRequestOptions = {}) {
  return request.post<boolean>({
    url: `${base}/sc/${id}`,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchCreateMenuAuth(
  menuId: number,
  data: MenuAuthPayload,
  options: ApiRequestOptions = {}
) {
  return request.post<boolean>({
    url: `${base}/an/xz/${menuId}`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchUpdateMenuAuth(
  menuId: number,
  oldAuthMark: string,
  data: MenuAuthPayload,
  options: ApiRequestOptions = {}
) {
  return request.post<boolean>({
    url: `${base}/an/xg/${menuId}`,
    data: {
      ...data,
      oldMark: oldAuthMark
    },
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchDeleteMenuAuth(
  menuId: number,
  authMark: string,
  options: ApiRequestOptions = {}
) {
  return request.post<boolean>({
    url: `${base}/an/sc/${menuId}`,
    data: { authMark },
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchCreateMenuModule(
  menuId: number,
  data: MenuModulePayload,
  options: ApiRequestOptions = {}
) {
  return request.post<boolean>({
    url: `${base}/mk/xz/${menuId}`,
    data,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchUpdateMenuModule(
  menuId: number,
  oldModuleKey: string,
  data: MenuModulePayload,
  options: ApiRequestOptions = {}
) {
  return request.post<boolean>({
    url: `${base}/mk/xg/${menuId}`,
    data: {
      ...data,
      oldKey: oldModuleKey
    },
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchDeleteMenuModule(
  menuId: number,
  moduleKey: string,
  options: ApiRequestOptions = {}
) {
  return request.post<boolean>({
    url: `${base}/mk/sc/${menuId}`,
    data: { moduleKey },
    showErrorMessage: options.showErrorMessage
  })
}
