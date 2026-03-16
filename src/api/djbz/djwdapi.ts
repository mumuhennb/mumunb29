import request from '@/utils/http'

export interface DjwdCategoryItem {
  code: string
  name: string
  count: number
}

export interface DjwdParamItem {
  name: string
  required: boolean
  description: string
  defaultValue: string
}

export interface DjwdDocItem {
  code: string
  title: string
  categoryCode: string
  categoryName: string
  act: string
  method: 'POST' | 'GET'
  description: string
  status: string
  sampleCode: string
  params: DjwdParamItem[]
}

export interface DjwdListParams {
  category?: string
  keyword?: string
}

export interface DjwdExportResult {
  fileName: string
  content: string
}

const base = '/api/djbz/djwd'

const asStr = (value: unknown): string => (value === undefined || value === null ? '' : String(value))

const asNum = (value: unknown, fallback = 0): number => {
  const out = Number(value)
  return Number.isFinite(out) ? out : fallback
}

const normalizeMethod = (value: unknown): 'POST' | 'GET' => {
  const upper = asStr(value).toUpperCase()
  return upper === 'GET' ? 'GET' : 'POST'
}

const isProgressDoc = (doc: Pick<DjwdDocItem, 'code' | 'act' | 'categoryCode'>): boolean => {
  const code = asStr(doc.code).toLowerCase()
  const act = asStr(doc.act).toLowerCase()
  const category = asStr(doc.categoryCode).toLowerCase()
  return code === 'chadan' || act === 'chadan' || category === 'progress'
}

const normalizeProgressParams = (params: DjwdParamItem[]): DjwdParamItem[] => {
  const map = new Map<string, DjwdParamItem>()

  params.forEach((item) => {
    const name = asStr(item?.name).trim()
    if (!name) return
    const key = name.toLowerCase()
    if (key === 'uid' || key === 'key') return
    if (!map.has(key)) {
      map.set(key, {
        name,
        required: item.required === true,
        description: asStr(item.description),
        defaultValue: asStr(item.defaultValue)
      })
    }
  })

  const yid = map.get('yid') || {
    name: 'yid',
    required: false,
    description: '上游订单号（与 username 二选一）',
    defaultValue: ''
  }
  const username = map.get('username') || {
    name: 'username',
    required: false,
    description: '学生账号（与 yid 二选一）',
    defaultValue: ''
  }

  yid.required = false
  username.required = false
  if (!asStr(yid.description)) yid.description = '上游订单号（与 username 二选一）'
  if (!asStr(username.description)) username.description = '学生账号（与 yid 二选一）'

  map.set('yid', yid)
  map.set('username', username)

  const ordered: DjwdParamItem[] = [yid, username]
  map.forEach((item, key) => {
    if (key === 'yid' || key === 'username') return
    ordered.push(item)
  })

  return ordered
}

const normalizeProgressSampleCode = (sampleCode: string): string => {
  const code = asStr(sampleCode).trim()
  if (code && !/["']uid["']\s*=>|["']key["']\s*=>/i.test(code)) {
    return sampleCode
  }
  return [
    'if ($type == "courserX") {',
    '  $dx_url = "$dx_rl/api.php?act=chadan";',
    '  $data = array("yid" => $yid, "username" => $user); // 二选一',
    '  $result = get_url($dx_url, $data);',
    '  $result = json_decode($result, true);',
    '  return $result;',
    '}'
  ].join('\n')
}

const normalizeParam = (raw: Record<string, unknown>): DjwdParamItem => ({
  name: asStr(raw.name),
  required: raw.required === true || asStr(raw.required) === '1',
  description: asStr(raw.description),
  defaultValue: asStr(raw.defaultValue)
})

const normalizeDoc = (raw: Record<string, unknown>): DjwdDocItem => {
  const out: DjwdDocItem = {
    code: asStr(raw.code),
    title: asStr(raw.title),
    categoryCode: asStr(raw.categoryCode),
    categoryName: asStr(raw.categoryName),
    act: asStr(raw.act),
    method: normalizeMethod(raw.method),
    description: asStr(raw.description),
    status: asStr(raw.status || 'ready'),
    sampleCode: asStr(raw.sampleCode),
    params: Array.isArray(raw.params)
      ? raw.params.map((item) => normalizeParam((item || {}) as Record<string, unknown>))
      : []
  }

  if (isProgressDoc(out)) {
    out.params = normalizeProgressParams(out.params)
    out.sampleCode = normalizeProgressSampleCode(out.sampleCode)
  }

  return out
}

const normalizeCategory = (raw: Record<string, unknown>): DjwdCategoryItem => ({
  code: asStr(raw.code),
  name: asStr(raw.name),
  count: asNum(raw.count)
})

export async function fetchDjwdCategories(): Promise<DjwdCategoryItem[]> {
  const data = await request.get<any>({
    url: `${base}/categories`
  })
  const list = Array.isArray(data) ? data : []
  return list.map((item: Record<string, unknown>) => normalizeCategory(item || {}))
}

export async function fetchDjwdDocList(params: DjwdListParams = {}): Promise<DjwdDocItem[]> {
  const data = await request.get<any>({
    url: `${base}/list`,
    params
  })
  const list = Array.isArray(data) ? data : []
  return list.map((item: Record<string, unknown>) => normalizeDoc(item || {}))
}

export async function fetchDjwdDocDetail(code: string): Promise<DjwdDocItem> {
  const data = await request.get<any>({
    url: `${base}/detail/${encodeURIComponent(code)}`
  })
  return normalizeDoc((data || {}) as Record<string, unknown>)
}

export async function exportDjwdDoc(code: string): Promise<DjwdExportResult> {
  const data = await request.get<any>({
    url: `${base}/export/${encodeURIComponent(code)}`
  })
  return {
    fileName: asStr(data?.fileName) || `djwd-${code}.md`,
    content: asStr(data?.content)
  }
}

// backward compatible aliases
export function fetch_djwdapi_list(params: Record<string, any> = {}) {
  return fetchDjwdDocList({
    category: asStr(params?.category || params?.type),
    keyword: asStr(params?.keyword || params?.q)
  })
}

export function fetch_djwdapi_detail(id: number | string) {
  return fetchDjwdDocDetail(String(id || ''))
}

export function save_djwdapi(data: Record<string, any>) {
  return request.post<string>({
    url: `${base}/save`,
    data
  })
}

export function remove_djwdapi(id: number | string) {
  return request.post<boolean>({
    url: `${base}/remove`,
    data: { code: String(id || '') }
  })
}
