export interface MajorOption {
  value: string
  label: string
  category: string
  categoryName: string
  searchText: string
}

interface MajorCategory {
  categoryName: string
  items: Array<{ value: string; label: string }>
}

const DEFAULT_MAJOR_CATALOG: Record<string, MajorCategory> = {
  education: {
    categoryName: '教育学',
    items: [
      { value: 'preschool', label: '学前教育' },
      { value: 'primary', label: '小学教育' },
      { value: 'secondary', label: '中学教育' },
      { value: 'curriculum', label: '课程与教学论' },
      { value: 'edu_tech', label: '教育技术学' }
    ]
  },
  economics: {
    categoryName: '经济学',
    items: [
      { value: 'finance', label: '金融学' },
      { value: 'intl_trade', label: '国际经济与贸易' },
      { value: 'fiscal', label: '财政学' },
      { value: 'statistics', label: '经济统计学' },
      { value: 'insurance', label: '保险学' }
    ]
  },
  law: {
    categoryName: '法学与社会',
    items: [
      { value: 'law', label: '法学' },
      { value: 'social_work', label: '社会工作' },
      { value: 'public_admin', label: '公共管理' },
      { value: 'politics_edu', label: '思想政治教育' },
      { value: 'admin', label: '行政管理' }
    ]
  },
  literature: {
    categoryName: '文学与语言',
    items: [
      { value: 'chinese_lit', label: '汉语言文学' },
      { value: 'english', label: '英语' },
      { value: 'translation', label: '翻译' },
      { value: 'journalism', label: '新闻传播学' },
      { value: 'business_english', label: '商务英语' }
    ]
  },
  history: {
    categoryName: '历史与哲学',
    items: [
      { value: 'chinese_history', label: '中国史' },
      { value: 'world_history', label: '世界史' },
      { value: 'archaeology', label: '考古学' },
      { value: 'philosophy', label: '哲学' },
      { value: 'ethics', label: '伦理学' }
    ]
  },
  science: {
    categoryName: '理学',
    items: [
      { value: 'math', label: '数学与应用数学' },
      { value: 'physics', label: '应用物理学' },
      { value: 'chemistry', label: '应用化学' },
      { value: 'psychology', label: '心理学' },
      { value: 'stats_science', label: '统计学' }
    ]
  },
  engineering: {
    categoryName: '工学',
    items: [
      { value: 'cs', label: '计算机科学与技术' },
      { value: 'software', label: '软件工程' },
      { value: 'network', label: '网络工程' },
      { value: 'ai', label: '人工智能' },
      { value: 'big_data', label: '数据科学与大数据技术' },
      { value: 'electronic', label: '电子信息工程' },
      { value: 'electrical', label: '电气工程及其自动化' },
      { value: 'mechanical', label: '机械工程' },
      { value: 'civil_eng', label: '土木工程' },
      { value: 'automation', label: '自动化' }
    ]
  },
  agriculture: {
    categoryName: '农学',
    items: [
      { value: 'agronomy', label: '农学' },
      { value: 'horticulture', label: '园艺' },
      { value: 'plant_protection', label: '植物保护' },
      { value: 'animal_medicine', label: '动物医学' },
      { value: 'food_science', label: '食品科学与工程' }
    ]
  },
  medical: {
    categoryName: '医学',
    items: [
      { value: 'clinical', label: '临床医学' },
      { value: 'nursing', label: '护理学' },
      { value: 'pharmacy', label: '药学' },
      { value: 'public_health', label: '公共卫生' },
      { value: 'rehabilitation', label: '康复治疗学' }
    ]
  },
  management: {
    categoryName: '管理学',
    items: [
      { value: 'business_admin', label: '工商管理' },
      { value: 'accounting', label: '会计学' },
      { value: 'marketing', label: '市场营销' },
      { value: 'hr', label: '人力资源管理' },
      { value: 'logistics', label: '物流管理' },
      { value: 'ecommerce', label: '电子商务' }
    ]
  },
  art: {
    categoryName: '艺术学',
    items: [
      { value: 'visual_comm', label: '视觉传达设计' },
      { value: 'env_design', label: '环境设计' },
      { value: 'digital_media', label: '数字媒体艺术' },
      { value: 'music', label: '音乐学' },
      { value: 'broadcasting', label: '播音与主持艺术' }
    ]
  }
}

function safeText(value: unknown) {
  return value == null ? '' : String(value).trim()
}

function normalizeCategoryName(raw: string) {
  const text = raw.trim()
  if (!text) return '未分类'
  return text
    .replace(/[_-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .replace(/^./, (s) => s.toUpperCase())
}

function normalizeToOption(
  value: string,
  label: string,
  category: string,
  categoryName: string
): MajorOption {
  const safeLabel = label.trim()
  const safeValue = value.trim()
  const safeCategory = category.trim() || 'unknown'
  const safeCategoryName = categoryName.trim() || '未分类'
  return {
    value: safeValue,
    label: safeLabel,
    category: safeCategory,
    categoryName: safeCategoryName,
    searchText: `${safeLabel} ${safeCategoryName}`.toLowerCase()
  }
}

function parseMaybeJson(input: unknown) {
  if (typeof input !== 'string') return input
  const text = input.trim()
  if (!text) return null
  if (!(text.startsWith('{') || text.startsWith('['))) return input
  try {
    return JSON.parse(text)
  } catch {
    return input
  }
}

function isLikelyMajorKey(key: string) {
  const text = key.toLowerCase()
  return /(major|subject|category|专业|学科|分类|sub)/i.test(text)
}

function readArrayOptions(source: unknown) {
  if (!Array.isArray(source)) return [] as Array<{ value: string; label: string }>
  const out: Array<{ value: string; label: string }> = []
  for (const item of source) {
    if (!item || typeof item !== 'object') continue
    const row = item as Record<string, unknown>
    const label = safeText(row.label || row.name || row.title || row.text)
    if (!label) continue
    const value = safeText(row.value || row.code || row.key || row.id || label)
    out.push({ value, label })
  }
  return out
}

function walkMajorNodes(
  node: unknown,
  out: Map<string, MajorOption>,
  category = '',
  categoryName = '',
  depth = 0
) {
  if (node == null || depth > 6) return
  const parsedNode = parseMaybeJson(node)

  if (Array.isArray(parsedNode)) {
    const direct = readArrayOptions(parsedNode)
    if (direct.length > 0) {
      const safeCategory = category || 'hypz'
      const safeCategoryName = categoryName || '上游配置'
      for (const item of direct) {
        const option = normalizeToOption(item.value, item.label, safeCategory, safeCategoryName)
        out.set(`${option.category}|${option.value}|${option.label}`, option)
      }
      return
    }

    for (const item of parsedNode) {
      walkMajorNodes(item, out, category, categoryName, depth + 1)
    }
    return
  }

  if (typeof parsedNode !== 'object') return

  const row = parsedNode as Record<string, unknown>
  const label = safeText(row.label || row.name || row.title)
  if (label) {
    const value = safeText(row.value || row.code || row.key || row.id || label)
    const safeCategory = category || 'hypz'
    const safeCategoryName = categoryName || '上游配置'
    const option = normalizeToOption(value, label, safeCategory, safeCategoryName)
    out.set(`${option.category}|${option.value}|${option.label}`, option)
  }

  for (const [key, value] of Object.entries(row)) {
    const parsedValue = parseMaybeJson(value)
    if (parsedValue == null) continue

    const nextCategory = isLikelyMajorKey(key) && !category ? key : category
    const nextCategoryName =
      isLikelyMajorKey(key) && !categoryName ? normalizeCategoryName(key) : categoryName
    walkMajorNodes(parsedValue, out, nextCategory, nextCategoryName, depth + 1)
  }
}

export function buildDefaultMajorOptions() {
  const out: MajorOption[] = []
  for (const [category, group] of Object.entries(DEFAULT_MAJOR_CATALOG)) {
    for (const item of group.items) {
      out.push(normalizeToOption(item.value, item.label, category, group.categoryName))
    }
  }
  return out
}

export function extractMajorOptionsFromHypzRow(row: Record<string, unknown> | null | undefined) {
  if (!row || typeof row !== 'object') return [] as MajorOption[]
  const out = new Map<string, MajorOption>()

  const candidates = [
    row.major_catalog,
    row.majorCatalog,
    row.subjects,
    row.subject_map,
    row.subjectMap,
    row.sub_categories,
    row.subCategories,
    row.majors,
    row.major_list,
    row.gonggong_cs,
    row.gonggong_tou,
    row.chake_pz,
    row.xiadan_pz,
    row.jindu_pz,
    row.youxian_pz,
    row.beizhu
  ]

  for (const item of candidates) {
    walkMajorNodes(item, out)
  }

  return Array.from(out.values())
}
