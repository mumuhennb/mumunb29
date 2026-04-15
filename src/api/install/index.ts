import request from '@/utils/http'

const INSTALL_TOKEN_HEADER = 'X-Install-Token'
let cachedInstallToken = ''
let cachedInstallTokenExpireAt = 0

export interface InstallEnvItem {
  type: string
  name: string
  need: string
  now: string
  ok: boolean
  msg: string
}

export interface InstallDbConfig {
  host: string
  port: number
  dbName: string
  user: string
  password: string
}

export interface InstallSiteConfig {
  siteName: string
  adminUser: string
  adminPassword: string
}

export interface InstallExecuteParams {
  mode: 'full' | 'incremental'
  db: InstallDbConfig
  site: InstallSiteConfig
}

export interface InstallSchemaPreviewColumnItem {
  column: string
  afterColumn?: string
  addSql: string
  fallbackSql?: string
}

export interface InstallSchemaPreviewOrderDriftItem {
  position: number
  expected: string
  current: string
}

export interface InstallSchemaPreviewTableItem {
  table: string
  exists: boolean
  missingTable: boolean
  expectedColumnCount: number
  currentColumnCount?: number
  missingColumnCount: number
  orderDrift: boolean
  orderDriftCount: number
  createTableSql?: string
  planSqlPreview: string[]
  missingColumns: InstallSchemaPreviewColumnItem[]
  orderDriftSamples: InstallSchemaPreviewOrderDriftItem[]
}

export interface InstallSchemaPreviewSummary {
  missingTables: number
  existingTables: number
  missingColumns: number
  orderDriftTables: number
  menuSeedRows?: number
  menuDbRows?: number
  menuMissingById?: number
  menuChangedById?: number
  menuExtraById?: number
}

export interface InstallSchemaPreviewMenuDiff {
  missingIdsSample: number[]
  changedIdsSample: number[]
  extraIdsSample: number[]
}

export interface InstallSchemaPreviewResult {
  mode: 'full' | 'incremental'
  checkedAt: string
  host: string
  port: number
  dbName: string
  databaseExists: boolean
  summary: InstallSchemaPreviewSummary
  tables: InstallSchemaPreviewTableItem[]
  menuDiff?: InstallSchemaPreviewMenuDiff
}

function cacheInstallToken(data: Record<string, any> | null | undefined) {
  const token = String(data?.installToken || '').trim()
  const ttlSec = Number(data?.installTokenExpireSec || 0)
  if (!token || !Number.isFinite(ttlSec) || ttlSec <= 0) {
    cachedInstallToken = ''
    cachedInstallTokenExpireAt = 0
    return
  }
  cachedInstallToken = token
  cachedInstallTokenExpireAt = Date.now() + ttlSec * 1000
}

function clearInstallToken() {
  cachedInstallToken = ''
  cachedInstallTokenExpireAt = 0
}

function installHeaders() {
  if (!cachedInstallToken) return undefined
  return { [INSTALL_TOKEN_HEADER]: cachedInstallToken }
}

async function ensureInstallToken() {
  if (cachedInstallToken && Date.now() < cachedInstallTokenExpireAt - 1000) return
  await fetchInstallStatus()
}

export async function fetchInstallStatus() {
  const data = await request.get<Record<string, any>>({
    url: '/api/install/status',
    showErrorMessage: false
  })
  cacheInstallToken(data)
  return data
}

export function fetchInstallEnvCheck() {
  return request.get<InstallEnvItem[]>({
    url: '/api/install/env-check',
    showErrorMessage: false
  })
}

export async function fetchInstallDbCheck(db: InstallDbConfig) {
  await ensureInstallToken()
  return request.post<Record<string, any>>({
    url: '/api/install/db-check',
    params: { db },
    headers: installHeaders(),
    showErrorMessage: true
  })
}

export async function fetchInstallExecute(params: InstallExecuteParams) {
  await ensureInstallToken()
  try {
    return await request.post<Record<string, any>>({
      url: '/api/install/execute',
      params,
      headers: installHeaders(),
      showErrorMessage: true
    })
  } finally {
    clearInstallToken()
  }
}

export async function fetchInstallCalibrate(params: Pick<InstallExecuteParams, 'mode' | 'db'>) {
  await ensureInstallToken()
  try {
    return await request.post<Record<string, any>>({
      url: '/api/install/calibrate',
      params: {
        mode: 'incremental',
        db: params.db,
        site: { siteName: '', adminUser: '', adminPassword: '' }
      },
      headers: installHeaders(),
      showErrorMessage: true
    })
  } finally {
    clearInstallToken()
  }
}

export async function fetchInstallSchemaPreview(params: Pick<InstallExecuteParams, 'mode' | 'db'>) {
  await ensureInstallToken()
  return request.post<InstallSchemaPreviewResult>({
    url: '/api/install/schema-preview',
    params,
    headers: installHeaders(),
    showErrorMessage: true
  })
}
