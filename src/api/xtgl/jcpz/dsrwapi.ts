import request from '@/utils/http'

export interface DsrwPzItem {
  id: number
  rwbm: string
  rwmc: string
  rwlx: string
  sfkq: 0 | 1
  zxzq: number
  plsl: number
  zdcs: number
  px: number
  kzcs?: string
  gxsj?: string
}

export interface DsrwPzSavePayload {
  rwbm: string
  rwmc: string
  rwlx: string
  sfkq: 0 | 1
  zxzq: number
  plsl: number
  zdcs: number
  px?: number
  kzcs?: string
}

export interface DsrwDlzt {
  tjdl: number
  tbdl: number
  pldl: number
}

export interface DsrwRzItem {
  id: number
  rwbm: string
  rwmc: string
  rwlx: string
  zt: string
  clsl: number
  cgsl: number
  sbsl: number
  hsms: number
  zxxx: string
  tjdl: number
  tbdl: number
  pldl: number
  cfsj: string
  jssj?: string
  cflx: string
}

export interface DsrwRzmxItem {
  id: number
  rzid: number
  rwbm: string
  ddid?: number
  mxzt: string
  mxlx: string
  nr: string
  status?: number
  orderStatus?: string
  orderProcess?: string
  orderRemarks?: string
  xqjson?: string
  statusBefore?: string
  statusAfter?: string
  processBefore?: string
  processAfter?: string
  remarksBefore?: string
  remarksAfter?: string
  showFlag?: number
  cjsj: string
}

export interface DsrwRzmxDetail {
  rzid: number
  rwbm: string
  rwmc: string
  rwlx: string
  zt: string
  clsl: number
  cgsl: number
  sbsl: number
  hsms: number
  zxxx: string
  cfsj: string
  jssj?: string
  qbsl: number
  cgmxsl: number
  sbmxsl: number
  hzmxsl: number
  detailPage?: number
  detailSize?: number
  detailTotal?: number
  list: DsrwRzmxItem[]
}

export interface DsrwRzPage {
  total: number
  page: number
  size: number
  list: DsrwRzItem[]
}

export interface DsrwLogCleanupResult {
  executed: boolean
  skipped: boolean
  reason: string
  retentionDays: number
  batchSize: number
  rounds: number
  deletedLogs: number
  deletedDetails: number
}

const base = '/api/xtgl/jcpz/dsrw'

export function fetchDsrwConfigList(params?: { keyword?: string; rwlx?: string; sfkq?: 0 | 1 }) {
  return request.get<DsrwPzItem[]>({
    url: `${base}/pz`,
    params,
    showErrorMessage: false
  })
}

export function createDsrwConfig(payload: DsrwPzSavePayload) {
  return request.post<number>({
    url: `${base}/pz`,
    data: payload,
    showErrorMessage: false
  })
}

export function updateDsrwConfig(id: number, payload: Partial<DsrwPzSavePayload>) {
  return request.put<boolean>({
    url: `${base}/pz/${id}`,
    data: payload,
    showErrorMessage: false
  })
}

export function removeDsrwConfigs(ids: number[]) {
  return request.post<boolean>({
    url: `${base}/pz/sc`,
    data: { ids },
    showErrorMessage: false
  })
}

export function sortDsrwConfig(id: number, type: 'up' | 'down') {
  return request.post<boolean>({
    url: `${base}/pz/px/${id}`,
    data: { type },
    showErrorMessage: false
  })
}

export function exportDsrwConfigs(params?: { keyword?: string; rwlx?: string; sfkq?: 0 | 1 }) {
  return request.get<DsrwPzItem[]>({
    url: `${base}/pz/export`,
    params,
    showErrorMessage: false
  })
}

export function importDsrwConfigs(rows: DsrwPzSavePayload[]) {
  return request.post<{ total: number; success: number; failed: number; errors: string[] }>({
    url: `${base}/pz/import`,
    data: { rows },
    showErrorMessage: false
  })
}

export function runDsrwTask(rwbm: string) {
  return request.post<boolean>({
    url: `${base}/pz/${encodeURIComponent(rwbm)}/run`,
    showErrorMessage: false
  })
}

export function runDsrwLogCleanup() {
  return request.post<DsrwLogCleanupResult>({
    url: `${base}/rz/cleanup`,
    showErrorMessage: false
  })
}

export function updateDsrwEnabled(rwbm: string, sfkq: 0 | 1) {
  return request.put<boolean>({
    url: `${base}/pz/${encodeURIComponent(rwbm)}/sfkq`,
    data: { sfkq },
    showErrorMessage: false
  })
}

export function fetchDsrwQueueStatus() {
  return request.get<DsrwDlzt>({
    url: `${base}/dlzt`,
    showErrorMessage: false
  })
}

export function fetchDsrwLogPage(params: {
  page: number
  size: number
  rwbm?: string
  rwlx?: string
  zt?: string
  kssj?: string
  jssj?: string
}) {
  return request.get<DsrwRzPage>({
    url: `${base}/rz`,
    params,
    showErrorMessage: false
  })
}

export function fetchDsrwLogDetail(
  rzid: number,
  mxzt?: string,
  showChanged = true,
  page?: number,
  size?: number
) {
  return request.get<DsrwRzmxDetail>({
    url: `${base}/rz/${rzid}/mx`,
    params: {
      ...(mxzt ? { mxzt } : {}),
      ...(typeof page === 'number' ? { page } : {}),
      ...(typeof size === 'number' ? { size } : {}),
      showChanged: showChanged ? 1 : 0
    },
    showErrorMessage: false
  })
}
