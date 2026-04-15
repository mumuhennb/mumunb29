const BASE_URL = process.env.DAST_BASE_URL || 'http://127.0.0.1:4173'
const PAYLOAD = "<script>alert('xss')</script>"

const targets = [
  '/',
  `/?q=${encodeURIComponent(PAYLOAD)}`,
  `/login?next=${encodeURIComponent(PAYLOAD)}`,
  `/register?invite=${encodeURIComponent("' OR 1=1 --")}`
]

function isServerError(status) {
  return status >= 500
}

async function requestPath(pathname) {
  const res = await fetch(`${BASE_URL}${pathname}`, {
    headers: {
      'User-Agent': 'dast-smoke-bot/1.0'
    }
  })
  const text = await res.text()
  return { pathname, status: res.status, text }
}

async function main() {
  const results = []
  for (const pathname of targets) {
    results.push(await requestPath(pathname))
  }

  const failures = []

  for (const item of results) {
    if (isServerError(item.status)) {
      failures.push(`${item.pathname} returned ${item.status}`)
      continue
    }

    if (item.pathname.includes('q=') || item.pathname.includes('next=')) {
      if (item.text.includes(PAYLOAD)) {
        failures.push(`${item.pathname} reflected raw XSS payload`)
      }
    }
  }

  if (failures.length) {
    console.error('[dast-smoke] failed:')
    failures.forEach((line) => console.error(`  - ${line}`))
    process.exit(1)
  }

  console.log(`[dast-smoke] pass on ${BASE_URL}, checked ${results.length} requests`)
}

main().catch((error) => {
  console.error('[dast-smoke] failed:', error)
  process.exit(1)
})
