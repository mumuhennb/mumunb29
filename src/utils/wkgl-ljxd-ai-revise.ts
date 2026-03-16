export function aiReviseMultiline(info: unknown): string {
  const text = String(info ?? '')
  if (!text.trim()) return ''

  return text
    .split(/\r\n|\r|\n/)
    .map((line) => {
      try {
        return aiRevise(line)
      } catch {
        return String(line ?? '')
      }
    })
    .join('\n')
}

export function aiRevise(info: unknown): string {
  let s = String(info ?? '')
  if (!s.trim()) return ''

  s = convertChineseSymbols(s)
  s = s.replace(/[\u3000\s\t]+/g, ' ').trim()

  s = s.replace(
    /(学校|院校|学院|大学|继续教育(?:学院|中心)?|账号|帐号|学号|用户名?|登录账号|登陆账号|手机(?:号)?|电话|手机号|密码|pass(?:word)?|pwd)\s*[:：-]?\s*/gi,
    ' '
  )

  let school = ''
  const schoolMatch = s.match(/^\s*([\u4e00-\u9fa5]{2,}(?:大学|学院|继续教育(?:学院|中心)?))/)
  if (schoolMatch) {
    school = schoolMatch[1]
  }

  s = s.replace(/[\u4e00-\u9fa5]/g, '')
  s = s.replace(/\s+/g, ' ').trim()

  if (school) {
    s = `${school} ${s}`
  }

  s = s
    .replace(/^[\s:–-]+|[\s:–-]+$/g, '')
    .replace(/\s+/g, ' ')
    .trim()
  return s
}

export function convertChineseSymbols(text: unknown): string {
  const source = String(text ?? '')
  const map: Record<string, string> = {
    '，': ',',
    '。': '.',
    '！': '!',
    '？': '?',
    '；': ';',
    '：': ':',
    '“': '"',
    '”': '"',
    '‘': "'",
    '’': "'",
    '（': '(',
    '）': ')',
    '【': '[',
    '】': ']',
    '《': '<',
    '》': '>',
    '—': '-',
    '…': '...',
    '·': '`'
  }

  let output = ''
  for (let i = 0; i < source.length; i += 1) {
    const ch = source.charAt(i)
    output += map[ch] ?? ch
  }

  return output
}

export function removePunctuation(str: unknown): string {
  return String(str ?? '').replace(/[!"#$%&'()*+,\-./:;<=>?@[\\\]^_`{|}~]/g, '')
}
