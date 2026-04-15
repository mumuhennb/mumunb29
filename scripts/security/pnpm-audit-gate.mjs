import fs from 'node:fs/promises'
import path from 'node:path'
import { spawnSync } from 'node:child_process'

const WAIVER_PATH = 'security/waivers/pnpm-audit-waiver.json'

function parseAuditOutput(raw) {
  const text = String(raw || '').trim()
  if (!text) {
    throw new Error('pnpm audit produced empty output')
  }

  try {
    return JSON.parse(text)
  } catch {
    const first = text.indexOf('{')
    const last = text.lastIndexOf('}')
    if (first >= 0 && last > first) {
      return JSON.parse(text.slice(first, last + 1))
    }
    throw new Error('Unable to parse pnpm audit JSON output')
  }
}

function toArray(value) {
  if (!value) return []
  return Array.isArray(value) ? value : [value]
}

async function loadWaiver() {
  const abs = path.resolve(process.cwd(), WAIVER_PATH)
  const raw = (await fs.readFile(abs, 'utf8')).replace(/^\uFEFF/, '')
  const json = JSON.parse(raw)
  const waived = new Set(toArray(json.waivedAdvisoryIds).map((id) => String(id)))
  return { waived, meta: json }
}

function summarize(advisory) {
  return `${advisory.id} ${advisory.module_name} ${advisory.severity} ${advisory.url || ''}`.trim()
}

async function main() {
  const cmd = spawnSync('pnpm', ['audit', '--prod', '--json'], {
    cwd: process.cwd(),
    encoding: 'utf8',
    stdio: ['ignore', 'pipe', 'pipe'],
    shell: true
  })

  if (cmd.error) {
    throw cmd.error
  }

  const report = parseAuditOutput(`${cmd.stdout || ''}\n${cmd.stderr || ''}`)
  const advisories = Object.values(report.advisories || {})
  const highOrCritical = advisories.filter((item) =>
    ['high', 'critical'].includes(String(item.severity || '').toLowerCase())
  )

  const { waived, meta } = await loadWaiver()

  const nonWaived = highOrCritical.filter((item) => !waived.has(String(item.id)))
  const staleWaived = highOrCritical.filter(
    (item) => waived.has(String(item.id)) && item.patched_versions && item.patched_versions !== '<0.0.0'
  )

  console.log(
    `[sca-gate] high/critical total=${highOrCritical.length}, waived=${highOrCritical.length - nonWaived.length}, nonWaived=${nonWaived.length}`
  )

  if (meta?.updatedAt) {
    console.log(`[sca-gate] waiver updatedAt=${meta.updatedAt}`)
  }

  if (nonWaived.length) {
    console.error('\n[sca-gate] non-waived high/critical vulnerabilities found:')
    nonWaived.forEach((item) => console.error(`  - ${summarize(item)}`))
    process.exit(1)
  }

  if (staleWaived.length) {
    console.error('\n[sca-gate] stale waivers detected (patched version now available):')
    staleWaived.forEach((item) => console.error(`  - ${summarize(item)} patched=${item.patched_versions}`))
    process.exit(1)
  }

  console.log('[sca-gate] pass')
}

main().catch((error) => {
  console.error('[sca-gate] failed:', error)
  process.exit(1)
})
