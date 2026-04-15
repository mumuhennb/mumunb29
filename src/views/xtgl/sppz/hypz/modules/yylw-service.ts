import type { HypzYylwServiceConfig } from '@/api/xtgl/sppz/hypzapi'

export type PaperServiceType = 'yylw' | 'zwlw' | 'adzs'

export type YylwServiceKey =
  | 'paper'
  | 'rewrite_text'
  | 'rewrite_document'
  | 'polish_text'
  | 'polish_document'
  | 'taskbook'
  | 'proposal'
  | 'reduce_aigc'
  | 'zhiwen6000'
  | 'zhiwen8000'
  | 'zhiwen10000'
  | 'zhiwen12000'
  | 'zhiwen15000'
  | 'zhiwenktbg'
  | 'zhiwenrws'
  | 'zhiwenjiangchong'
  | 'zhiwenjdaigcl'
  | 'zhiwenxgdl'
  | 'adlw'
  | 'adlwkt'
  | 'adlwrws'
  | 'adlwaigc'
  | 'adkaiti'
  | 'adrws'
  | 'adreduceaigc'

export type YylwServiceRow = HypzYylwServiceConfig & { serviceKey: YylwServiceKey | string }

export const YYLW_SERVICE_DEFAULT_ROWS: YylwServiceRow[] = [
  { serviceKey: 'paper', serviceName: '论文生成', price: 5.0, status: 1 },
  { serviceKey: 'rewrite_text', serviceName: '文本改写', price: 0.5, status: 1 },
  { serviceKey: 'rewrite_document', serviceName: '文档改写', price: 1.0, status: 1 },
  { serviceKey: 'polish_text', serviceName: '文本润色', price: 1.2, status: 1 },
  { serviceKey: 'polish_document', serviceName: '文档润色', price: 1.2, status: 1 },
  { serviceKey: 'taskbook', serviceName: '任务书', price: 2.0, status: 1 },
  { serviceKey: 'proposal', serviceName: '开题报告', price: 3.0, status: 1 },
  { serviceKey: 'reduce_aigc', serviceName: 'AIGC降痕', price: 1.5, status: 1 }
]

export const ZWLW_SERVICE_DEFAULT_ROWS: YylwServiceRow[] = [
  { serviceKey: 'zhiwen6000', serviceName: '论文6000字', price: 20.0, status: 1 },
  { serviceKey: 'zhiwen8000', serviceName: '论文8000字', price: 26.0, status: 1 },
  { serviceKey: 'zhiwen10000', serviceName: '论文10000字', price: 32.0, status: 1 },
  { serviceKey: 'zhiwen12000', serviceName: '论文12000字', price: 38.0, status: 1 },
  { serviceKey: 'zhiwen15000', serviceName: '论文15000字', price: 46.0, status: 1 },
  { serviceKey: 'zhiwenktbg', serviceName: '论文增值服务-开题报告', price: 2.0, status: 1 },
  { serviceKey: 'zhiwenrws', serviceName: '论文增值服务-任务书', price: 2.0, status: 1 },
  {
    serviceKey: 'zhiwenjiangchong',
    serviceName: '论文增值服务-降低AIGC痕迹',
    price: 5.0,
    status: 1
  },
  {
    serviceKey: 'zhiwenjdaigcl',
    serviceName: '论文服务-查重/AIGC降重(千字)',
    price: 5.0,
    status: 1
  },
  { serviceKey: 'zhiwenxgdl', serviceName: '论文服务-段落改写(千字)', price: 5.0, status: 1 }
]

export const ADZS_SERVICE_DEFAULT_ROWS: YylwServiceRow[] = [
  { serviceKey: 'adlw', serviceName: '高级论文', price: 20.0, status: 1 },
  { serviceKey: 'adlwkt', serviceName: '论文增值服务-开题报告', price: 0.5, status: 1 },
  { serviceKey: 'adlwrws', serviceName: '论文增值服务-任务书', price: 0.5, status: 1 },
  { serviceKey: 'adlwaigc', serviceName: '论文增值服务-AIGC降重', price: 0.5, status: 1 },
  { serviceKey: 'adkaiti', serviceName: '开题报告', price: 5.0, status: 1 },
  { serviceKey: 'adrws', serviceName: '任务书', price: 5.0, status: 1 },
  { serviceKey: 'adreduceaigc', serviceName: 'AIGC降重', price: 0.8, status: 1 }
]

const PAPER_SERVICE_DEFAULT_ROWS: Record<PaperServiceType, YylwServiceRow[]> = {
  yylw: YYLW_SERVICE_DEFAULT_ROWS,
  zwlw: ZWLW_SERVICE_DEFAULT_ROWS,
  adzs: ADZS_SERVICE_DEFAULT_ROWS
}

function toBinaryFlag(value: unknown): 0 | 1 {
  if (typeof value === 'boolean') return value ? 1 : 0
  const num = Number(value)
  return num === 1 ? 1 : 0
}

export function normalizePaperServiceKey(value: unknown, type: PaperServiceType = 'yylw') {
  const raw = String(value || '')
    .trim()
    .toLowerCase()
  if (!raw) return ''

  if (type === 'yylw') {
    if (raw === 'task_book') return 'taskbook'
    if (raw === 'reduceaigc' || raw === 'reduce-aigc') return 'reduce_aigc'
  }

  if (type === 'adzs') {
    if (raw === 'adzs' || raw === 'aidian') return 'adlw'
    if (raw === 'adlw_aigc' || raw === 'adlw-aigc') return 'adlwaigc'
    if (raw === 'adreduce') return 'adreduceaigc'
  }

  return raw
}

function normalizeRow(
  input: Partial<HypzYylwServiceConfig>,
  fallback: YylwServiceRow
): YylwServiceRow {
  const price = Number(input?.price ?? fallback.price ?? 0)
  return {
    serviceKey: fallback.serviceKey,
    serviceName: String(input?.serviceName || fallback.serviceName || '').trim(),
    price: Number.isFinite(price) ? Number(price.toFixed(2)) : Number(fallback.price || 0),
    status: toBinaryFlag(input?.status ?? fallback.status)
  }
}

export function getCorePaperServiceKeySet(type: PaperServiceType = 'yylw') {
  return new Set(
    PAPER_SERVICE_DEFAULT_ROWS[type].map((item) => normalizePaperServiceKey(item.serviceKey, type))
  )
}

export function createDefaultPaperServiceRows(type: PaperServiceType = 'yylw') {
  return PAPER_SERVICE_DEFAULT_ROWS[type].map((item) => ({
    serviceKey: item.serviceKey,
    serviceName: item.serviceName,
    price: Number(item.price || 0),
    status: toBinaryFlag(item.status)
  }))
}

export function normalizePaperServiceRows(
  type: PaperServiceType,
  rows: HypzYylwServiceConfig[] | undefined | null
) {
  const source = Array.isArray(rows) ? rows : []
  const rowMap = new Map<string, HypzYylwServiceConfig>()
  source.forEach((item) => {
    const key = normalizePaperServiceKey(item?.serviceKey || (item as any)?.service_type, type)
    if (!key) return
    rowMap.set(key, item)
  })

  const merged = PAPER_SERVICE_DEFAULT_ROWS[type].map((preset) => {
    const presetKey = normalizePaperServiceKey(preset.serviceKey, type)
    const current = rowMap.get(presetKey)
    rowMap.delete(presetKey)
    return normalizeRow(current || {}, preset)
  })

  rowMap.forEach((item, key) => {
    const dynamicPrice = Number(item?.price ?? 0)
    merged.push({
      serviceKey: key,
      serviceName: String(item?.serviceName || key).trim(),
      price: Number.isFinite(dynamicPrice) ? Number(dynamicPrice.toFixed(2)) : 0,
      status: toBinaryFlag(item?.status)
    })
  })

  return merged
}

export function createDefaultYylwServiceRows() {
  return createDefaultPaperServiceRows('yylw')
}

export function normalizeYylwServiceRows(rows: HypzYylwServiceConfig[] | undefined | null) {
  return normalizePaperServiceRows('yylw', rows)
}
