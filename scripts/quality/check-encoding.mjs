import fs from 'node:fs/promises'
import path from 'node:path'

const TARGETS = [
  'src/locales',
  'src/views/auth',
  'backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java',
  'backend/java/src/main/java/com/qingka/minimal/config/AuthGate.java',
  'backend/java/src/main/java/com/qingka/minimal/djbz/ddfk/service/impl/DdfkSvcImpl.java'
]

const TEXT_EXTENSIONS = new Set([
  '.ts',
  '.tsx',
  '.js',
  '.jsx',
  '.vue',
  '.json',
  '.md',
  '.yml',
  '.yaml',
  '.java',
  '.xml',
  '.sql',
  '.scss',
  '.css',
  '.txt'
])

const suspiciousChars = /[鎴鏃鍚鏍缁锛銆闂閿鐧鍜诲]/g

async function statSafe(filePath) {
  try {
    return await fs.stat(filePath)
  } catch {
    return null
  }
}

async function collectFiles(entryPath, output = []) {
  const stat = await statSafe(entryPath)
  if (!stat) return output

  if (stat.isFile()) {
    const ext = path.extname(entryPath).toLowerCase()
    if (TEXT_EXTENSIONS.has(ext)) {
      output.push(entryPath)
    }
    return output
  }

  const names = await fs.readdir(entryPath)
  for (const name of names) {
    const fullPath = path.join(entryPath, name)
    const childStat = await statSafe(fullPath)
    if (!childStat) continue
    if (childStat.isDirectory()) {
      await collectFiles(fullPath, output)
    } else if (childStat.isFile()) {
      const ext = path.extname(fullPath).toLowerCase()
      if (TEXT_EXTENSIONS.has(ext)) {
        output.push(fullPath)
      }
    }
  }

  return output
}

function checkFile(buffer, filePath) {
  const issues = []

  const hasBom =
    buffer.length >= 3 && buffer[0] === 0xef && buffer[1] === 0xbb && buffer[2] === 0xbf
  if (hasBom) {
    issues.push('UTF-8 BOM detected')
  }

  const text = buffer.toString('utf8')
  if (text.includes('\uFFFD') || text.includes('�')) {
    issues.push('Replacement character detected (possible encoding corruption)')
  }

  const lines = text.split(/\r?\n/)
  lines.forEach((line, index) => {
    const matchCount = (line.match(suspiciousChars) || []).length
    if (matchCount >= 4) {
      issues.push(`Suspicious mojibake-like sequence at line ${index + 1}`)
    }
  })

  return issues.map((issue) => `${filePath}: ${issue}`)
}

async function main() {
  const absTargets = TARGETS.map((entry) => path.resolve(process.cwd(), entry))
  const files = []

  for (const target of absTargets) {
    await collectFiles(target, files)
  }

  const uniqueFiles = [...new Set(files)]
  const problems = []

  for (const file of uniqueFiles) {
    const buffer = await fs.readFile(file)
    problems.push(...checkFile(buffer, path.relative(process.cwd(), file)))
  }

  if (problems.length) {
    console.error('[encoding-check] failed with issues:')
    problems.forEach((item) => console.error(`  - ${item}`))
    process.exit(1)
  }

  console.log(`[encoding-check] ok: ${uniqueFiles.length} files checked`)
}

main().catch((error) => {
  console.error('[encoding-check] failed:', error)
  process.exit(1)
})
