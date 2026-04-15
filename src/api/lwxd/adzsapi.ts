import request from '@/utils/http'

export type AdzsScene =
  | 'paper'
  | 'kaiti'
  | 'rws'
  | 'sx'
  | 'sxrz'
  | 'aigc'
  | 'ppt'
  | 'action'
  | 'check'

export interface AdzsPriceItem {
  serviceKey: string
  serviceName: string
  price: number
  agentPrice: number
  status: number
  scene?: AdzsScene | string
}

export interface AdzsPriceInfo {
  balance: number
  userRate: number
  priceConfig: AdzsPriceItem[]
}

export interface AdzsOrderItem {
  orderId: string
  title?: string
  studentName?: string
  major?: string
  status?: string
  orderAmount?: number
  createTime?: string
  scene?: AdzsScene | string
  serviceKey?: string
  raw?: Record<string, any>
}

export interface AdzsListParams {
  page: number
  size: number
  keyword?: string
  status?: string
  scene?: AdzsScene
}

export interface AdzsListResult {
  list: AdzsOrderItem[]
  total: number
  page: number
  size: number
}

export interface AdzsTemplateQuery {
  page?: number
  name?: string
}

export interface AdzsPaperTemplateQuery extends AdzsTemplateQuery {
  type?: 'public' | 'private'
}

export interface AdzsAutodocListParams {
  page?: number
  size?: number
  keyword?: string
}

function normalizePage(source: any, fallbackPage: number, fallbackSize: number): AdzsListResult {
  return {
    list: Array.isArray(source?.list) ? source.list : [],
    total: Number(source?.total || 0),
    page: Number(source?.page || fallbackPage || 1),
    size: Number(source?.size || fallbackSize || 20)
  }
}

export function fetchAdzsHealth() {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/health'
  })
}

export function fetchAdzsPrice() {
  return request.get<AdzsPriceInfo>({
    url: '/api/lwxd/adzs/price'
  })
}

export function generateAdzsTitles(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/titles',
    data: payload
  })
}

export function generateAdzsOutline(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/outline',
    data: payload,
    timeout: 180000
  })
}

export function submitAdzsPaper(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/paper/submit',
    data: payload
  })
}

export function fetchAdzsPaperFormFields() {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/paper/form-fields'
  })
}

export function fetchAdzsPaperTemplates(params: AdzsPaperTemplateQuery = {}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/paper/templates',
    params: {
      type: params.type || 'public',
      page: Number(params.page || 1),
      name: params.name || undefined
    }
  })
}

export function fetchAdzsKaitiTemplates(params: AdzsTemplateQuery = {}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/kaiti/templates',
    params: {
      page: Number(params.page || 1),
      name: params.name || undefined
    }
  })
}

export function generateAdzsKaitiOutline(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/kaiti/outline',
    data: payload,
    timeout: 180000
  })
}

export function submitAdzsKaiti(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/kaiti/submit',
    data: payload
  })
}

export function fetchAdzsRwsTemplates(params: AdzsTemplateQuery = {}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/rws/templates',
    params: {
      page: Number(params.page || 1),
      name: params.name || undefined
    }
  })
}

export function generateAdzsRwsOutline(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/rws/outline',
    data: payload,
    timeout: 180000
  })
}

export function submitAdzsRws(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/rws/submit',
    data: payload
  })
}

export function fetchAdzsSxTemplates(params: AdzsTemplateQuery = {}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/sx/templates',
    params: {
      page: Number(params.page || 1),
      name: params.name || undefined
    }
  })
}

export function submitAdzsSx(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/sx/submit',
    data: payload
  })
}

export function submitAdzsSxrz(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/sxrz/submit',
    data: payload
  })
}

export function fetchAdzsPaperServices() {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/paper/services'
  })
}

export function fetchAdzsAigcConfig() {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/aigc/config'
  })
}

export function estimateAdzsAigc(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/aigc/estimate',
    data: payload
  })
}

export function submitAdzsAigc(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/aigc/submit',
    data: payload,
    timeout: 180000
  })
}

export function runAdzsToolLiterature(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/tools/literature',
    data: payload,
    timeout: 180000
  })
}

export function runAdzsToolRewrite(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/tools/rewrite',
    data: payload,
    timeout: 180000
  })
}

export function runAdzsToolIllustration(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/tools/illustration',
    data: payload,
    timeout: 180000
  })
}

export function runAdzsToolChart(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/tools/chart',
    data: payload,
    timeout: 180000
  })
}

export function runAdzsToolOutline(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/tools/outline',
    data: payload,
    timeout: 180000
  })
}

export function uploadAdzsCheckWordcount(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/check/wordcount',
    data: form,
    timeout: 180000
  })
}

export function submitAdzsCheckOrder(payload: {
  file: File
  reportFile?: File | null
  type: string
  level: string
  wordCount?: number
}) {
  const form = new FormData()
  form.append('file', payload.file)
  if (payload.reportFile) form.append('reportFile', payload.reportFile)
  form.append('type', payload.type || 'full')
  form.append('level', payload.level || 'normal')
  if (payload.wordCount && payload.wordCount > 0) {
    form.append('word_count', String(payload.wordCount))
  }
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/check/create-order',
    data: form,
    timeout: 180000
  })
}

export async function fetchAdzsList(params: AdzsListParams) {
  const data = await request.get<any>({
    url: '/api/lwxd/adzs/list',
    params
  })
  return normalizePage(data, params.page, params.size)
}

async function fetchAdzsOrderPage(url: string, params: Omit<AdzsListParams, 'scene'>) {
  const data = await request.get<any>({ url, params })
  return normalizePage(data, params.page, params.size)
}

export async function fetchAdzsPaperOrders(params: Omit<AdzsListParams, 'scene'>) {
  return fetchAdzsOrderPage('/api/lwxd/adzs/orders/paper', params)
}

export async function fetchAdzsPptOrders(params: Omit<AdzsListParams, 'scene'>) {
  return fetchAdzsOrderPage('/api/lwxd/adzs/orders/ppt', params)
}

export async function fetchAdzsActionOrders(params: Omit<AdzsListParams, 'scene'>) {
  return fetchAdzsOrderPage('/api/lwxd/adzs/orders/action', params)
}

export async function fetchAdzsCheckOrders(params: Omit<AdzsListParams, 'scene'>) {
  return fetchAdzsOrderPage('/api/lwxd/adzs/orders/check', params)
}

export function fetchAdzsPptTemplates(params: AdzsTemplateQuery = {}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/ppt/templates',
    params: {
      page: Number(params.page || 1),
      name: params.name || undefined
    }
  })
}

export function submitAdzsPpt(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/ppt/submit',
    data: payload,
    timeout: 180000
  })
}

export function generateAdzsPptOutline(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/ppt/outline',
    data: payload,
    timeout: 180000
  })
}

export function fetchAdzsPptPreview(orderId: string) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/ppt/preview/' + encodeURIComponent(orderId)
  })
}

export function createAdzsAutodoc(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/autodoc/create',
    data: payload
  })
}

export function fetchAdzsAutodocList(params: AdzsAutodocListParams = {}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/autodoc/list',
    params: {
      page: Number(params.page || 1),
      size: Number(params.size || 20),
      keyword: params.keyword || undefined
    }
  })
}

export function fetchAdzsAutodocDetail(templateId: string) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/autodoc/detail/' + encodeURIComponent(templateId)
  })
}

export function deleteAdzsAutodoc(templateId: string) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/autodoc/delete/' + encodeURIComponent(templateId)
  })
}

export function changeAdzsAutodocStatus(templateId: string, status: number) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/adzs/autodoc/status/' + encodeURIComponent(templateId),
    data: { status: status ? 1 : 0 }
  })
}

export function fetchAdzsStatus(orderId: string, scene?: AdzsScene) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/status/' + encodeURIComponent(orderId),
    params: { scene: scene || undefined }
  })
}

export function fetchAdzsDownload(orderId: string, scene?: AdzsScene) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/adzs/download/' + encodeURIComponent(orderId),
    params: { scene: scene || undefined }
  })
}

export function fetchAdzsPptStatus(orderId: string) {
  return fetchAdzsStatus(orderId, 'ppt')
}

export function fetchAdzsPptDownload(orderId: string) {
  return fetchAdzsDownload(orderId, 'ppt')
}
