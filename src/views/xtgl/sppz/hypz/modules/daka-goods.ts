import type { HypzTypeOption } from '@/api/xtgl/sppz/hypzapi'

export interface DakaGoodsRow {
  type: string
  name: string
  price: number
  status: 0 | 1
}

export const DAKA_TYPE_OPTIONS: HypzTypeOption[] = [
  { value: 'baitan', label: '摆摊实习打卡' },
  { value: 'taishan', label: '泰山打卡' },
  { value: 'appui', label: 'AppUI 打卡' }
]

const DAKA_DEFAULT_GOODS_BAITAN: DakaGoodsRow[] = [
  { type: '1', name: '工学云', price: 1, status: 1 },
  { type: '2', name: '校友邦', price: 1, status: 1 },
  { type: '3', name: '青职通', price: 1, status: 1 },
  { type: '4', name: '职校家园', price: 1, status: 1 },
  { type: '5', name: '习讯云', price: 1, status: 1 },
  { type: '6', name: '江西职教', price: 1, status: 1 },
  { type: '7', name: '学习通', price: 1, status: 1 },
  { type: '8', name: '慧职教', price: 1, status: 1 },
  { type: '9', name: '广西职业', price: 1, status: 1 },
  { type: '10', name: '云实习助理', price: 1, status: 1 },
  { type: '11', name: '习行（学生版）', price: 1, status: 1 },
  { type: '12', name: '湘洲港实习', price: 1, status: 1 },
  { type: '13', name: '校企益邦', price: 1, status: 1 },
  { type: '14', name: '博行', price: 1, status: 1 },
  { type: '15', name: 'C30在线', price: 1, status: 1 },
  { type: '16', name: '智慧教服', price: 1, status: 1 },
  { type: '17', name: '畅想智行', price: 1, status: 1 },
  { type: '20', name: '渤海职业', price: 1, status: 1 },
  { type: '21', name: '甘肃卫生职业', price: 1, status: 1 },
  { type: '22', name: '泸州职业', price: 1, status: 1 },
  { type: '23', name: '数智三职', price: 1, status: 1 },
  { type: '24', name: '泉州职业（智慧泉海）', price: 1, status: 1 },
  { type: '25', name: 'I学院', price: 1, status: 1 },
  { type: '26', name: '四川机电', price: 1, status: 1 },
  { type: '27', name: '石家庄职业技术学院', price: 1, status: 1 },
  { type: '28', name: '苏州职业技术大学', price: 1, status: 1 },
  { type: '29', name: '慧通江职', price: 1, status: 1 },
  { type: '30', name: '深圳信息', price: 1, status: 1 }
]

const DAKA_DEFAULT_GOODS_TAISHAN: DakaGoodsRow[] = [
  { type: 'zxjy', name: '职校家园', price: 1, status: 1 },
  { type: 'qzt', name: '青职通', price: 1, status: 1 },
  { type: 'gxy', name: '工学云', price: 1, status: 1 },
  { type: 'xyb', name: '校友邦', price: 1, status: 1 },
  { type: 'xxy', name: '习讯云', price: 1, status: 1 },
  { type: 'xxt', name: '学习通', price: 1, status: 1 },
  { type: 'hzj', name: '慧职教', price: 1, status: 1 },
  { type: 'gxzy', name: '广西职业学院', price: 1, status: 1 },
  { type: 'jxzhjy', name: '江西智慧教育', price: 1, status: 1 }
]

const DAKA_DEFAULT_GOODS_APPUI: DakaGoodsRow[] = [
  { type: 'appui', name: 'AppUI 打卡', price: 1, status: 1 }
]

function toBinaryFlag(value: unknown): 0 | 1 {
  if (typeof value === 'boolean') return value ? 1 : 0
  const num = Number(value)
  return num === 1 ? 1 : 0
}

export function createEmptyDakaGood(): DakaGoodsRow {
  return {
    type: '',
    name: '',
    price: 1,
    status: 1
  }
}

export function normalizeDakaType(typeValue: unknown) {
  return String(typeValue || '')
    .trim()
    .toLowerCase()
}

function getDakaDefaultGoodsByType(typeValue: unknown) {
  const type = normalizeDakaType(typeValue)
  if (type === 'taishan') return DAKA_DEFAULT_GOODS_TAISHAN
  if (type === 'appui' || type === 'ui') return DAKA_DEFAULT_GOODS_APPUI
  return DAKA_DEFAULT_GOODS_BAITAN
}

export function createDefaultDakaGoods(typeValue?: unknown) {
  return getDakaDefaultGoodsByType(typeValue).map((item) => ({
    type: String(item.type || ''),
    name: String(item.name || ''),
    price: Number(item.price || 0),
    status: toBinaryFlag(item.status)
  }))
}

function stringifyDakaGoodsRows(rows: DakaGoodsRow[]) {
  return rows
    .map((item) => ({
      type: String(item.type || '').trim(),
      name: String(item.name || '').trim(),
      price: Number(item.price || 0),
      status: toBinaryFlag(item.status)
    }))
    .sort((a, b) => `${a.type}|${a.name}`.localeCompare(`${b.type}|${b.name}`))
    .map((item) => `${item.type}|${item.name}|${item.price}|${item.status}`)
    .join('||')
}

export function shouldResetDakaGoodsByTypeSwitch(currentRows: DakaGoodsRow[], prevType: unknown) {
  if (!Array.isArray(currentRows) || currentRows.length === 0) return true
  const currentKey = stringifyDakaGoodsRows(currentRows)
  const prevDefaultKey = stringifyDakaGoodsRows(createDefaultDakaGoods(prevType))
  return currentKey === prevDefaultKey
}

export function parseDakaGoods(raw: unknown, fallbackDefault = false, typeValue?: unknown) {
  const empty = fallbackDefault ? createDefaultDakaGoods(typeValue) : []
  if (raw == null || raw === '') {
    return empty
  }
  let list: unknown = raw
  if (typeof raw === 'string') {
    const text = raw.trim()
    if (!text) return empty
    try {
      list = JSON.parse(text)
    } catch {
      return empty
    }
  }
  if (!Array.isArray(list)) {
    return empty
  }
  const parsed = list
    .map((item) => {
      if (!item || typeof item !== 'object') {
        return createEmptyDakaGood()
      }
      const source = item as Record<string, unknown>
      const price = Number(source.price ?? 0)
      return {
        type: String(source.type ?? '').trim(),
        name: String(source.name ?? '').trim(),
        price: Number.isFinite(price) ? price : 0,
        status: toBinaryFlag(source.status)
      } as DakaGoodsRow
    })
    .filter((item) => item.type || item.name)

  return parsed.length > 0 ? parsed : empty
}
