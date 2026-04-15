export type BizCategoryOption = {
  value: string
  label: string
}

export const FALLBACK_BIZ_CATEGORY_OPTIONS: BizCategoryOption[] = [
  { value: 'wangke', label: '网课' },
  { value: 'lunwen', label: '论文' },
  { value: 'daka', label: '打卡' },
  { value: 'yundong', label: '运动' },
  { value: 'gaizhangbingli', label: '盖章病例' },
  { value: 'qiangguo', label: '强国' }
]

export const BIZ_CATEGORY_LABEL_MAP: Record<string, string> = {
  wangke: '网课',
  lunwen: '论文',
  daka: '打卡',
  yundong: '运动',
  gaizhangbingli: '盖章病例',
  qiangguo: '强国'
}

export function inferBizCategoryByPt(ptValue: unknown) {
  const pt = String(ptValue || '')
    .trim()
    .toLowerCase()
  if (!pt) return 'wangke'
  if (
    pt === 'yylw' ||
    pt === 'zwlw' ||
    pt === 'zhiwen' ||
    pt === 'adzs' ||
    pt === 'adlw' ||
    pt === 'aidian' ||
    pt.includes('lunwen') ||
    pt.includes('paper') ||
    (pt.includes('lw') && !pt.includes('wktm'))
  ) {
    return 'lunwen'
  }
  if (
    pt.includes('daka') ||
    pt.includes('baitan') ||
    pt.includes('taishan') ||
    pt.includes('appui') ||
    pt === 'ui'
  ) {
    return 'daka'
  }
  if (pt.includes('yundong')) return 'yundong'
  if (pt.includes('gaizhang') || pt.includes('bingli')) return 'gaizhangbingli'
  if (pt.includes('qiangguo')) return 'qiangguo'
  return 'wangke'
}

export function normalizeBizCategoryValue(value: unknown, ptValue: unknown = '') {
  const raw = String(value || '')
    .trim()
    .toLowerCase()
  if (!raw) return inferBizCategoryByPt(ptValue)
  if (raw === 'wk' || raw === '网课') return 'wangke'
  if (raw === 'lw' || raw === '论文') return 'lunwen'
  if (
    raw === 'dk' ||
    raw === '打卡' ||
    raw === 'baitan' ||
    raw === 'taishan' ||
    raw === 'appui' ||
    raw === 'ui'
  ) {
    return 'daka'
  }
  if (raw === 'yd' || raw === '运动') return 'yundong'
  if (raw === 'gzb' || raw === 'gaizhang' || raw === 'bingli' || raw === '盖章病例') {
    return 'gaizhangbingli'
  }
  if (raw === 'qg' || raw === '强国') return 'qiangguo'
  return raw
}

export function normalizeBizCategoryLabel(value: unknown, fallbackLabel: unknown) {
  const key = normalizeBizCategoryValue(value)
  return BIZ_CATEGORY_LABEL_MAP[key] || String(fallbackLabel || key || '').trim()
}

export function createEmptyBizCategoryStats(
  options: BizCategoryOption[] = FALLBACK_BIZ_CATEGORY_OPTIONS
) {
  return options.reduce(
    (acc, item) => {
      acc[item.value] = 0
      return acc
    },
    {} as Record<string, number>
  )
}

export function parseBizCategoryStats(raw: unknown, options: BizCategoryOption[]) {
  const stats = options.reduce(
    (acc, item) => {
      acc[item.value] = 0
      return acc
    },
    {} as Record<string, number>
  )
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) {
    return stats
  }
  Object.entries(raw as Record<string, unknown>).forEach(([key, value]) => {
    const normalizedKey = normalizeBizCategoryValue(key)
    if (!normalizedKey) return
    const count = Number(value)
    stats[normalizedKey] = Number.isFinite(count) ? count : 0
  })
  return stats
}
