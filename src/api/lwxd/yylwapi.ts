import request from '@/utils/http'

export type YylwTaskType =
  | 'paper'
  | 'rewrite'
  | 'polish'
  | 'taskbook'
  | 'proposal'
  | 'internship_log'
  | 'internship_weekly'
  | 'internship_report'
  | 'format'
  | 'literature_review'
  | 'ppt'
export type YylwMode = 'text' | 'document'

export interface YylwHealthInfo {
  orderTable?: boolean
  priceTable?: boolean
  deductTable?: boolean
  upstreamConfigured?: boolean
  upstreamBaseUrl?: string
  now?: string
  [key: string]: any
}

export interface YylwOrderItem {
  id: number
  uid?: number
  taskId?: string
  taskType?: YylwTaskType
  mode?: YylwMode
  title?: string
  major?: string
  requirements?: string
  sourceFileName?: string
  productType?: string
  productName?: string
  wordCount?: number
  basePrice?: number
  finalPrice?: number
  status?: string
  progress?: number
  message?: string
  resultUrl?: string
  createdAt?: string
  updatedAt?: string
  completedAt?: string
  [key: string]: any
}

export interface YylwListParams {
  page: number
  size: number
  taskType?: string
  status?: string
  keyword?: string
}

export interface YylwListResult {
  list: YylwOrderItem[]
  total: number
  page: number
  size: number
}

function normalizePage(source: any, fallbackPage: number, fallbackSize: number): YylwListResult {
  return {
    list: Array.isArray(source?.list) ? source.list : [],
    total: Number(source?.total || 0),
    page: Number(source?.page || fallbackPage || 1),
    size: Number(source?.size || fallbackSize || 20)
  }
}

function asFormData(payload: Record<string, any>, file?: File) {
  const form = new FormData()
  Object.entries(payload || {}).forEach(([k, v]) => {
    if (v === null || v === undefined || v === '') return
    form.append(k, typeof v === 'object' ? JSON.stringify(v) : String(v))
  })
  if (file) form.append('file', file)
  return form
}

export function fetchYylwHealth() {
  return request.get<YylwHealthInfo>({
    url: '/api/lwxd/yylw/health'
  })
}

export function fetchYylwPrice() {
  return request.get<any>({
    url: '/api/lwxd/yylw/price'
  })
}

export async function fetchYylwListPage(params: YylwListParams) {
  const data = await request.get<any>({
    url: '/api/lwxd/yylw/list',
    params
  })
  return normalizePage(data, params.page, params.size)
}

export function fetchYylwDetail(id: number | string) {
  return request.get<YylwOrderItem>({
    url: '/api/lwxd/yylw/detail/' + id
  })
}

export function generateYylwTitles(payload: { major: string; count?: number }) {
  return request.post<any>({
    url: '/api/lwxd/yylw/titles',
    data: payload
  })
}

export function generateYylwOutline(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/outline',
    data: payload,
    timeout: 180000
  })
}

export function submitYylwPaper(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/paper/submit',
    data: payload
  })
}

export function submitYylwRewrite(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/rewrite/submit',
    data: payload
  })
}

export function submitYylwRewriteDocument(payload: Record<string, any>, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/rewrite/document/submit',
    data: asFormData(payload, file)
  })
}

export function submitYylwPolish(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/polish/submit',
    data: payload
  })
}

export function submitYylwPolishDocument(payload: Record<string, any>, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/polish/document/submit',
    data: asFormData(payload, file)
  })
}

export function submitYylwTaskbook(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/taskbook/submit',
    data: payload
  })
}

export function submitYylwTaskbookFile(payload: Record<string, any>, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/taskbook/file/submit',
    data: asFormData(payload, file)
  })
}

export function submitYylwProposal(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/proposal/submit',
    data: payload
  })
}

export function submitYylwProposalFile(payload: Record<string, any>, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/proposal/file/submit',
    data: asFormData(payload, file)
  })
}

export function submitYylwInternshipLog(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/internship/log/submit',
    data: payload
  })
}

export function submitYylwInternshipWeekly(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/internship/weekly/submit',
    data: payload
  })
}

export function submitYylwInternshipReport(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/internship/report/submit',
    data: payload
  })
}

export function submitYylwFormat(payload: Record<string, any>, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/format/submit',
    data: asFormData(payload, file)
  })
}

export function searchYylwLiterature(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/literature/search',
    data: payload
  })
}

export function submitYylwLiterature(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/literature/submit',
    data: payload
  })
}

export function parseYylwWordCount(file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/tool/parse-word-count',
    data: asFormData({}, file)
  })
}

export function parseYylwProposal(file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/tool/parse-proposal',
    data: asFormData({}, file)
  })
}

export function fetchYylwHistory(historyType: string) {
  return request.get<any>({
    url: '/api/lwxd/yylw/history/' + encodeURIComponent(historyType)
  })
}

export function fetchYylwPaperManagementList(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/paper-management/list',
    data: payload
  })
}

export function generateYylwPaperAddon(
  addonType: 'taskbook' | 'proposal',
  payload: { taskId?: string; task_id?: string }
) {
  return request.post<any>({
    url: '/api/lwxd/yylw/paper-management/addon/' + addonType + '/generate',
    data: payload
  })
}

export function fetchYylwPaperAddonStatus(
  addonType: 'taskbook' | 'proposal',
  payload: { taskId?: string; task_id?: string }
) {
  return request.post<any>({
    url: '/api/lwxd/yylw/paper-management/addon/' + addonType + '/status',
    data: payload
  })
}

export function queryYylwPaperManagementDownload(payload: {
  taskId?: string
  task_id?: string
  fileType?: string
  file_type?: string
}) {
  return request.post<any>({
    url: '/api/lwxd/yylw/paper-management/download',
    data: payload
  })
}

export async function fetchYylwTemplateList(params?: { keyword?: string; isPublic?: boolean }) {
  const data = await request.get<any>({
    url: '/api/lwxd/yylw/template/list',
    params
  })
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.items)) return data.items
  if (Array.isArray(data?.list)) return data.list
  if (Array.isArray(data?.data)) return data.data
  return []
}

export function fetchYylwTemplateDetail(templateId: string) {
  return request.get<any>({
    url: '/api/lwxd/yylw/template/detail/' + encodeURIComponent(templateId)
  })
}

export function createYylwTemplate(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/template/create',
    data: payload
  })
}

export function updateYylwTemplate(templateId: string, payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/template/update/' + encodeURIComponent(templateId),
    data: payload
  })
}

export function deleteYylwTemplate(templateId: string) {
  return request.post<any>({
    url: '/api/lwxd/yylw/template/delete/' + encodeURIComponent(templateId)
  })
}

export function uploadYylwTemplateCover(templateId: string, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/template/upload-cover',
    data: asFormData({ templateId, template_id: templateId }, file)
  })
}

export function deleteYylwTemplateCover(templateId: string) {
  return request.post<any>({
    url: '/api/lwxd/yylw/template/delete-cover/' + encodeURIComponent(templateId)
  })
}

export function parseYylwTemplateFormat(templateId: string, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/template/parse-format',
    data: asFormData({ templateId, template_id: templateId }, file)
  })
}

function normalizeArrayPayload(source: any): any[] {
  if (Array.isArray(source)) return source
  if (Array.isArray(source?.templates)) return source.templates
  if (Array.isArray(source?.items)) return source.items
  if (Array.isArray(source?.list)) return source.list
  if (Array.isArray(source?.data?.templates)) return source.data.templates
  if (Array.isArray(source?.data?.items)) return source.data.items
  if (Array.isArray(source?.data?.list)) return source.data.list
  if (Array.isArray(source?.data)) return source.data
  if (Array.isArray(source?.data?.data?.templates)) return source.data.data.templates
  return []
}

export async function fetchYylwFormatTemplates() {
  const data = await request.get<any>({
    url: '/api/lwxd/yylw/format/templates'
  })
  return normalizeArrayPayload(data)
}

export async function fetchYylwPptTemplates() {
  const data = await request.get<any>({
    url: '/api/lwxd/yylw/ppt/templates'
  })
  return normalizeArrayPayload(data)
}

export function submitYylwPpt(payload: Record<string, any>, file: File) {
  return request.post<any>({
    url: '/api/lwxd/yylw/ppt/submit',
    data: asFormData(payload, file)
  })
}

export function updateYylwPptOutline(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/ppt/outline/update',
    data: payload
  })
}

export function generateYylwPpt(payload: Record<string, any>) {
  return request.post<any>({
    url: '/api/lwxd/yylw/ppt/generate',
    data: payload
  })
}

export function queryYylwStatus(payload: { id?: number; taskId?: string; task_id?: string }) {
  return request.post<any>({
    url: '/api/lwxd/yylw/status',
    data: payload
  })
}

export function queryYylwDownload(payload: { id?: number; taskId?: string; task_id?: string }) {
  return request.post<any>({
    url: '/api/lwxd/yylw/download',
    data: payload
  })
}

export function deleteYylwTask(payload: { id?: number; taskId?: string; task_id?: string }) {
  return request.post<any>({
    url: '/api/lwxd/yylw/delete',
    data: payload
  })
}
