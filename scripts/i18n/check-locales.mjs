import fs from 'node:fs/promises'
import path from 'node:path'

const LOCALE_FILES = {
  zh: 'src/locales/langs/zh.json',
  en: 'src/locales/langs/en.json'
}

function flattenMessages(input, prefix = '', map = new Map()) {
  if (Array.isArray(input)) {
    input.forEach((item, index) => {
      const key = prefix ? `${prefix}.${index}` : String(index)
      flattenMessages(item, key, map)
    })
    return map
  }

  if (input && typeof input === 'object') {
    Object.entries(input).forEach(([key, value]) => {
      const next = prefix ? `${prefix}.${key}` : key
      flattenMessages(value, next, map)
    })
    return map
  }

  map.set(prefix, input)
  return map
}

function diffKeys(sourceMap, targetMap) {
  return [...sourceMap.keys()].filter((key) => !targetMap.has(key)).sort()
}

function findEmptyValues(map) {
  const output = []
  map.forEach((value, key) => {
    if (typeof value === 'string' && value.trim() === '') {
      output.push(key)
    }
  })
  return output.sort()
}

async function loadLocale(filePath) {
  const absPath = path.resolve(process.cwd(), filePath)
  const raw = await fs.readFile(absPath, 'utf8')
  return JSON.parse(raw)
}

async function main() {
  const [zh, en] = await Promise.all([
    loadLocale(LOCALE_FILES.zh),
    loadLocale(LOCALE_FILES.en)
  ])

  const zhMap = flattenMessages(zh)
  const enMap = flattenMessages(en)

  const zhMissing = diffKeys(enMap, zhMap)
  const enMissing = diffKeys(zhMap, enMap)
  const zhEmpty = findEmptyValues(zhMap)
  const enEmpty = findEmptyValues(enMap)

  const hasError = zhMissing.length || enMissing.length || zhEmpty.length || enEmpty.length

  if (!hasError) {
    console.log('[i18n-check] ok: zh/en key parity and non-empty values verified')
    return
  }

  if (zhMissing.length) {
    console.error(`\n[i18n-check] missing in zh (${zhMissing.length}):`)
    zhMissing.forEach((key) => console.error(`  - ${key}`))
  }

  if (enMissing.length) {
    console.error(`\n[i18n-check] missing in en (${enMissing.length}):`)
    enMissing.forEach((key) => console.error(`  - ${key}`))
  }

  if (zhEmpty.length) {
    console.error(`\n[i18n-check] empty values in zh (${zhEmpty.length}):`)
    zhEmpty.forEach((key) => console.error(`  - ${key}`))
  }

  if (enEmpty.length) {
    console.error(`\n[i18n-check] empty values in en (${enEmpty.length}):`)
    enEmpty.forEach((key) => console.error(`  - ${key}`))
  }

  process.exit(1)
}

main().catch((error) => {
  console.error('[i18n-check] failed:', error)
  process.exit(1)
})
