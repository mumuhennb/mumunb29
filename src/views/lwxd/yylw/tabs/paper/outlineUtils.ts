export interface OutlineSubsection {
  subsection_title: string
  subsection_desc?: string
}

export interface OutlineSection {
  section_title: string
  section_desc?: string
  subsections: OutlineSubsection[]
}

export interface OutlineChapter {
  chapter_title: string
  chapter_desc?: string
  sections: OutlineSection[]
}

export type NumberingStyle = 'chapter' | 'chinese' | 'number' | 'number_chinese' | 'custom'

export interface CustomNumbering {
  level1?: string
  level2?: string
  level3?: string
}

const CHINESE_NUMS = ['一', '二', '三', '四', '五', '六', '七', '八', '九', '十']
const CIRCLED_NUMS = ['①', '②', '③', '④', '⑤', '⑥', '⑦', '⑧', '⑨', '⑩']

function safeText(value: unknown) {
  return value == null ? '' : String(value).trim()
}

function pickValue(source: Record<string, unknown>, keys: string[]) {
  for (const key of keys) {
    const value = safeText(source[key])
    if (value) return value
  }
  return ''
}

function asArray(value: unknown) {
  return Array.isArray(value) ? value : []
}

function normalizeSubsection(item: Record<string, unknown>) {
  return {
    subsection_title: stripNumbering(
      pickValue(item, ['subsection_title', 'subTitle', 'subtitle', 'title', 'name'])
    ),
    subsection_desc: safeText(item.subsection_desc || item.description || item.desc)
  }
}

function normalizeSection(item: Record<string, unknown>) {
  const subsectionsSource = asArray(item.subsections || item.children || item.items)
  const subsections: OutlineSubsection[] = subsectionsSource
    .filter((sub) => sub && typeof sub === 'object')
    .map((sub) => normalizeSubsection(sub as Record<string, unknown>))
    .filter((sub) => safeText(sub.subsection_title))

  return {
    section_title: stripNumbering(pickValue(item, ['section_title', 'title', 'name'])),
    section_desc: safeText(item.section_desc || item.description || item.desc),
    subsections
  }
}

function normalizeChapter(item: Record<string, unknown>) {
  const sectionsSource = asArray(item.sections || item.children || item.items)
  const sections: OutlineSection[] = sectionsSource
    .filter((section) => section && typeof section === 'object')
    .map((section) => normalizeSection(section as Record<string, unknown>))
    .filter((section) => safeText(section.section_title))

  return {
    chapter_title: stripNumbering(pickValue(item, ['chapter_title', 'title', 'name'])),
    chapter_desc: safeText(item.chapter_desc || item.description || item.desc),
    sections
  }
}

export function parseOutlineText(text: string) {
  const chapters: OutlineChapter[] = []
  const lines = text
    .split(/\r?\n/)
    .map((line) => safeText(line))
    .filter(Boolean)

  let currentChapter: OutlineChapter | null = null
  let currentSection: OutlineSection | null = null

  for (const line of lines) {
    const chapterMatched =
      /^第[一二三四五六七八九十百\d]+[章节]\s*/.test(line) ||
      /^[一二三四五六七八九十百]+[、.．]\s*/.test(line)
    const subsectionMatched = /^\d+\.\d+\.\d+\s*/.test(line)
    const sectionMatched = /^\d+\.\d+\s*/.test(line) || /^\([一二三四五六七八九十]+\)\s*/.test(line)

    if (chapterMatched || !currentChapter) {
      currentChapter = {
        chapter_title: stripNumbering(line),
        chapter_desc: '',
        sections: []
      }
      chapters.push(currentChapter)
      currentSection = null
      continue
    }

    if (subsectionMatched && currentSection) {
      currentSection.subsections.push({
        subsection_title: stripNumbering(line),
        subsection_desc: ''
      })
      continue
    }

    if (sectionMatched || !currentSection) {
      currentSection = {
        section_title: stripNumbering(line),
        section_desc: '',
        subsections: []
      }
      currentChapter.sections.push(currentSection)
      continue
    }

    if (currentSection) {
      currentSection.subsections.push({
        subsection_title: stripNumbering(line),
        subsection_desc: ''
      })
    }
  }

  return chapters.filter((chapter) => safeText(chapter.chapter_title))
}

function tryParseJsonText(text: string) {
  const raw = safeText(text)
  if (!raw) return null
  const first = raw[0]
  if (first !== '{' && first !== '[' && first !== '"') return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

function parseOutlineArray(source: unknown[], depth: number) {
  if (source.length === 0) return [] as OutlineChapter[]

  const textRows = source.map((item) => safeText(item)).filter(Boolean)
  if (textRows.length > 0 && source.every((item) => typeof item === 'string')) {
    const fromText = parseOutlineText(textRows.join('\n'))
    if (fromText.length > 0) return fromText
  }

  const chapters = source
    .filter((item) => item && typeof item === 'object')
    .map((item) => normalizeChapter(item as Record<string, unknown>))
    .filter((item) => safeText(item.chapter_title))
  if (chapters.length > 0) return chapters

  for (const item of source) {
    const nested = parseOutlineCandidate(item, depth + 1)
    if (nested.length > 0) return nested
  }
  return [] as OutlineChapter[]
}

function parseOutlineObject(row: Record<string, unknown>, depth: number) {
  const candidateKeys = [
    'chapters',
    'chapterList',
    'chapter_list',
    'outline',
    'custom_outline',
    'text',
    'content',
    'items',
    'list',
    'rows',
    'records',
    'result',
    'data'
  ]

  for (const key of candidateKeys) {
    if (!(key in row)) continue
    const nested = parseOutlineCandidate(row[key], depth + 1)
    if (nested.length > 0) return nested
  }

  const hasChapterHint =
    'chapter_title' in row ||
    'sections' in row ||
    'children' in row ||
    ('title' in row && (Array.isArray(row.sections) || Array.isArray(row.children)))
  if (hasChapterHint) {
    const chapter = normalizeChapter(row)
    if (safeText(chapter.chapter_title)) return [chapter]
  }

  return [] as OutlineChapter[]
}

function parseOutlineCandidate(source: unknown, depth = 0): OutlineChapter[] {
  if (depth > 6 || source == null) return [] as OutlineChapter[]

  if (Array.isArray(source)) {
    return parseOutlineArray(source, depth)
  }

  if (typeof source === 'string') {
    const parsedJson = tryParseJsonText(source)
    if (parsedJson != null) {
      const nested = parseOutlineCandidate(parsedJson, depth + 1)
      if (nested.length > 0) return nested
    }
    return parseOutlineText(source)
  }

  if (typeof source === 'object') {
    return parseOutlineObject(source as Record<string, unknown>, depth)
  }

  return [] as OutlineChapter[]
}

export function parseOutlineFromResponse(source: unknown) {
  return parseOutlineCandidate(source, 0)
}

export function stripNumbering(title: string) {
  const text = safeText(title)
  if (!text) return ''
  return text
    .replace(/^第[一二三四五六七八九十百\d]+章节\s*/u, '')
    .replace(/^第[一二三四五六七八九十百\d]+章\s*/u, '')
    .replace(/^第[一二三四五六七八九十百\d]+节\s*/u, '')
    .replace(/^第[一二三四五六七八九十百\d]+小节\s*/u, '')
    .replace(/^[一二三四五六七八九十百]+[、.．]\s*/u, '')
    .replace(/^\([一二三四五六七八九十百\d]+\)\s*/u, '')
    .replace(/^\d+\.\d+\.\d+\s*/, '')
    .replace(/^\d+\.\d+\s*/, '')
    .replace(/^\d+[.、]\s*/, '')
    .replace(/^[A-Z][.、]\s*/, '')
    .replace(/^[a-z][.、]\s*/, '')
    .replace(/^[①②③④⑤⑥⑦⑧⑨⑩]\s*/, '')
    .trim()
}

export function hasNumberPrefix(title: string) {
  const text = safeText(title)
  if (!text) return false
  return /^(第[一二三四五六七八九十百\d]+[章节小节]|[一二三四五六七八九十百]+[、.．]|\([一二三四五六七八九十百\d]+\)|\d+[.、]|\d+\.\d+|\d+\.\d+\.\d+|[A-Za-z][.、]|[①②③④⑤⑥⑦⑧⑨⑩])/.test(
    text
  )
}

function formatByTemplate(template: string, index: number, chapter = 0, section = 0) {
  const num = index + 1
  if (!template) return ''

  if (/^[①②③④⑤⑥⑦⑧⑨⑩]/.test(template)) {
    return CIRCLED_NUMS[index] || `${num}`
  }
  if (/^第[一二三四五六七八九十]+章节/.test(template)) {
    return `第${CHINESE_NUMS[index] || num}章节 `
  }
  if (/^第[一二三四五六七八九十]+小节/.test(template)) {
    return `第${CHINESE_NUMS[index] || num}小节 `
  }
  if (/^第[一二三四五六七八九十]+章/.test(template)) {
    return `第${CHINESE_NUMS[index] || num}章 `
  }
  if (/^第\d+章/.test(template)) {
    return `第${num}章 `
  }
  if (/^[一二三四五六七八九十]+[、.．]/.test(template)) {
    const suffix = template.match(/[、.．]/)?.[0] || '、'
    return `${CHINESE_NUMS[index] || num}${suffix}`
  }
  if (/^\([一二三四五六七八九十]+\)/.test(template)) {
    return `(${CHINESE_NUMS[index] || num}) `
  }
  if (/^\d+\.\d+\.\d+/.test(template)) {
    return `${chapter}.${section}.${num} `
  }
  if (/^\d+\.\d+/.test(template)) {
    return `${chapter}.${num} `
  }
  if (/^\d+[.、]/.test(template)) {
    const suffix = template.match(/[.、]/)?.[0] || '.'
    return `${num}${suffix} `
  }
  if (/^[A-Z][.、]/.test(template)) {
    const suffix = template.match(/[.、]/)?.[0] || '.'
    const value = String.fromCharCode(64 + num)
    return `${value}${suffix} `
  }
  if (/^[a-z][.、]/.test(template)) {
    const suffix = template.match(/[.、]/)?.[0] || '.'
    const value = String.fromCharCode(96 + num)
    return `${value}${suffix} `
  }
  return template
}

export function getChapterNumber(index: number, style: NumberingStyle, custom?: CustomNumbering) {
  if (style === 'custom' && custom?.level1) {
    return formatByTemplate(custom.level1, index)
  }
  const num = index + 1
  if (style === 'chinese') return `${CHINESE_NUMS[index] || num}、`
  if (style === 'number') return `${num}.`
  if (style === 'number_chinese') return `${num}、`
  return `第${CHINESE_NUMS[index] || num}章`
}

export function getSectionNumber(
  chapterIndex: number,
  sectionIndex: number,
  style: NumberingStyle,
  custom?: CustomNumbering
) {
  if (style === 'custom' && custom?.level2) {
    return formatByTemplate(custom.level2, sectionIndex, chapterIndex + 1)
  }
  const secNum = sectionIndex + 1
  if (style === 'chinese') return `(${CHINESE_NUMS[sectionIndex] || secNum})`
  return `${chapterIndex + 1}.${secNum}`
}

export function getSubsectionNumber(
  chapterIndex: number,
  sectionIndex: number,
  subsectionIndex: number,
  style: NumberingStyle,
  custom?: CustomNumbering
) {
  if (style === 'custom' && custom?.level3) {
    return formatByTemplate(custom.level3, subsectionIndex, chapterIndex + 1, sectionIndex + 1)
  }
  const subNum = subsectionIndex + 1
  if (style === 'chinese') return `${subNum}.`
  return `${chapterIndex + 1}.${sectionIndex + 1}.${subNum}`
}

export function buildCustomOutline(
  chapters: OutlineChapter[],
  style: NumberingStyle,
  custom?: CustomNumbering
) {
  const lines: string[] = []

  chapters.forEach((chapter, chapterIndex) => {
    const chapterTitle = safeText(chapter.chapter_title)
    if (!chapterTitle) return

    const chapterLine = hasNumberPrefix(chapterTitle)
      ? chapterTitle
      : `${getChapterNumber(chapterIndex, style, custom)} ${chapterTitle}`
    lines.push(chapterLine.trim())

    chapter.sections.forEach((section, sectionIndex) => {
      const sectionTitle = safeText(section.section_title)
      if (!sectionTitle) return
      const sectionLine = hasNumberPrefix(sectionTitle)
        ? sectionTitle
        : `${getSectionNumber(chapterIndex, sectionIndex, style, custom)} ${sectionTitle}`
      lines.push(sectionLine.trim())

      section.subsections.forEach((subsection, subsectionIndex) => {
        const subsectionTitle = safeText(subsection.subsection_title)
        if (!subsectionTitle) return
        const subsectionLine = hasNumberPrefix(subsectionTitle)
          ? subsectionTitle
          : `${getSubsectionNumber(
              chapterIndex,
              sectionIndex,
              subsectionIndex,
              style,
              custom
            )} ${subsectionTitle}`
        lines.push(subsectionLine.trim())
      })
    })

    lines.push('')
  })

  return lines.join('\n').trim()
}
