import request from '@/utils/http'

export interface GrzyInfo {
  uid?: number
  uuid?: number
  user?: string
  name?: string
  money?: number
  zcz?: number
  addprice?: number
  agentTopAddprice?: number
  inviteRateMin?: number
  key?: string
  yqm?: string
  yqprice?: number
  apikeyzd?: number
  apikeyfy?: number
  notice?: string
  my_notice?: string
  qq?: string
  wx?: string
  email?: string
  wxshowdoc?: string
  tgBotToken?: string
  tgChatId?: string
  [key: string]: unknown
}

export interface GrzyProfileUpdatePayload {
  name?: string
  pass?: string
  yqprice?: number
  qq?: string
  wx?: string
  tgBotToken?: string
  tgChatId?: string
  notice?: string
  email?: string
  wxshowdoc?: string
}

export interface GrzyPasswordUpdatePayload {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

export interface GrzyParentMigratePayload {
  parentUid: number
  inviteCode: string
}

export interface GrzyKeyActionResult {
  msg: string
  key: string
  cost: number
  free: boolean
}

export interface GrzyInviteCodeResult {
  yqm: string
}

export function fetchGrzyInfo() {
  return request.get<GrzyInfo>({
    url: '/api/grzx/grzy/info'
  })
}

export function updateGrzyProfile(data: GrzyProfileUpdatePayload) {
  return request.post<boolean>({
    url: '/api/grzx/grzy/profile/update',
    data
  })
}

export function updateGrzyPassword(data: GrzyPasswordUpdatePayload) {
  return request.post<boolean>({
    url: '/api/grzx/grzy/password/update',
    data
  })
}

export function migrateGrzyParent(data: GrzyParentMigratePayload) {
  return request.post<Record<string, unknown>>({
    url: '/api/grzx/grzy/parent/migrate',
    data
  })
}

export function openGrzyApiKey() {
  return request.post<GrzyKeyActionResult>({
    url: '/api/grzx/grzy/key/open'
  })
}

export function refreshGrzyApiKey() {
  return request.post<GrzyKeyActionResult>({
    url: '/api/grzx/grzy/key/refresh'
  })
}

export function closeGrzyApiKey() {
  return request.post<GrzyKeyActionResult>({
    url: '/api/grzx/grzy/key/close'
  })
}

export function regenerateGrzyInviteCode() {
  return request.post<GrzyInviteCodeResult>({
    url: '/api/grzx/grzy/invite-code/regenerate'
  })
}
