import request from '@/utils/http'

export interface DlglAgentListParams {
  current?: number
  size?: number
  type?: number
  qq?: string
  status?: '0' | '1' | ''
}

export interface DlglAgentItem {
  uid: number
  uuid: number
  active: number
  user: string
  name: string
  qq: string
  money: number
  addprice: number
  dd: number
  dlNum: number
  key: string
  yqm: string
  zcz: number
  addtime: string
  endtime: string
  czAuth: number
}

export interface DlglAgentListResult {
  records: DlglAgentItem[]
  total: number
  current: number
  size: number
}

export interface DlglLevelItem {
  sort: number
  name: string
  rate: number
  money: number
}

export interface DlglLevelOptions {
  levels: DlglLevelItem[]
  currentAddPrice: number
  userKtmoney: number
  defaultPass: string
  admin: boolean
  crossRechargeEnabled?: boolean
  userHtkhEnabled?: boolean
  flatOpenAllowed?: boolean
  agentFlatOpenExtraFee?: number
  apiKeyOpenFee?: number
}

export interface DlglUidPayload {
  uid: number
}

export interface DlglUidMoneyPayload extends DlglUidPayload {
  money: number
}

export interface DlglRatePayload extends DlglUidPayload {
  addprice: number
}

export interface DlglInvitePayload extends DlglUidPayload {
  yqm?: string
}

export interface DlglActivePayload extends DlglUidPayload {
  active: 0 | 1
}

export interface DlglBatchDeletePayload {
  uids: number[]
}

export interface DlglAddPayload {
  name: string
  user: string
  pass: string
  addprice: number
  qq?: string
  wx?: string
  active?: 0 | 1
  yqprice?: number
  money?: number
  zcz?: number
  dd?: number
  wxpush?: string
  kuahu?: '0' | '1'
  key?: string
  czAuth?: '0' | '1'
}

export interface DlglResetPasswordPayload extends DlglUidPayload {
  pass: string
}

export interface DlglAgentDetail extends DlglAgentItem {
  parentUser?: string
  parentName?: string
}

export function fetchDlglAgentList(params: DlglAgentListParams = {}) {
  return request.get<DlglAgentListResult>({
    url: '/api/grzx/dlgl/list',
    params
  })
}

export function fetchDlglAgentDetail(uid: number | string) {
  return request.get<DlglAgentDetail>({
    url: '/api/grzx/dlgl/detail/' + uid
  })
}

export function fetchDlglLevelOptions() {
  return request.get<DlglLevelOptions>({
    url: '/api/grzx/dlgl/levels'
  })
}

export function createDlglAgent(data: DlglAddPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/add',
    data
  })
}

export function rechargeDlglAgent(data: DlglUidMoneyPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/recharge',
    data
  })
}

export function deductDlglAgent(data: DlglUidMoneyPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/deduct',
    data
  })
}

export function crossRechargeDlglAgent(data: DlglUidMoneyPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/cross-recharge',
    data
  })
}

export function updateDlglAgentRate(data: DlglRatePayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/rate',
    data
  })
}

export function openDlglAgentKey(data: DlglUidPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/key/open',
    data
  })
}

export function closeDlglAgentKey(data: DlglUidPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/key/close',
    data
  })
}

export function setDlglInviteCode(data: DlglInvitePayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/invite-code',
    data
  })
}

export function toggleDlglCzAuth(data: DlglUidPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/cz-auth/toggle',
    data
  })
}

export function resetDlglAgentPassword(data: DlglResetPasswordPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/password/reset',
    data
  })
}

export function updateDlglAgentActive(data: DlglActivePayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/active',
    data
  })
}

export function deleteDlglAgent(data: DlglUidPayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/delete',
    data
  })
}

export function batchDeleteDlglAgents(data: DlglBatchDeletePayload) {
  return request.post<boolean>({
    url: '/api/grzx/dlgl/delete-batch',
    data
  })
}

export const fetch_dlglapi_list = fetchDlglAgentList
export const fetch_dlglapi_detail = fetchDlglAgentDetail
export const save_dlglapi = createDlglAgent
export const remove_dlglapi = (id: number | string) => deleteDlglAgent({ uid: Number(id) })
