export type RequestMethod = 'GET' | 'POST_FORM' | 'POST_JSON'

export interface MapRow {
  upstream: string
  local: string
}

export interface ApiConfigRow {
  code: string
  name: string
  enabled: 0 | 1
  method: RequestMethod
  path: string
  reqMap: MapRow[]
  respMap: MapRow[]
  hint?: string
}

export interface SelectOption {
  label: string
  value: string
}

export const METHOD_OPTIONS: Array<{ label: string; value: RequestMethod }> = [
  { label: 'GET', value: 'GET' },
  { label: 'POST表单', value: 'POST_FORM' },
  { label: 'POST JSON', value: 'POST_JSON' }
]

export const REQUEST_LOCAL_OPTIONS: SelectOption[] = [
  { value: 'uid', label: 'uid（货源UID）' },
  { value: 'key', label: 'key（货源Key）' },
  { value: 'user', label: 'user（账号）' },
  { value: 'pass', label: 'pass（密码）' },
  { value: 'platform', label: 'platform（对接ID）' },
  { value: 'school', label: 'school（学校）' },
  { value: 'kcid', label: 'kcid（课程ID）' },
  { value: 'kcname', label: 'kcname（课程名称）' },
  { value: 'yid', label: 'yid（上游订单号）' },
  { value: 'newPassword', label: 'newPassword（新密码）' },
  { value: 'remarkOption', label: 'remarkOption（备注选项）' },
  { value: 'remarks', label: 'remarks（备注）' }
]

export const RESPONSE_LOCAL_OPTIONS: SelectOption[] = [
  { value: 'kcid', label: 'kcid（课程ID）' },
  { value: 'kcname', label: 'kcname（课程名称）' },
  { value: 'yid', label: 'yid（上游订单号）' },
  { value: 'status', label: 'status（状态）' },
  { value: 'progress', label: 'progress（进度）' },
  { value: 'remarks', label: 'remarks（备注）' },
  { value: 'money', label: 'money（余额）' },
  { value: 'user', label: 'user（账号）' }
]

export const DEFAULT_API_MAPPINGS: Record<string, { reqMap: MapRow[]; respMap: MapRow[] }> = {
  chake: {
    reqMap: [
      { upstream: 'uid', local: 'uid' },
      { upstream: 'key', local: 'key' },
      { upstream: 'school', local: 'school' },
      { upstream: 'user', local: 'user' },
      { upstream: 'pass', local: 'pass' },
      { upstream: 'platform', local: 'platform' }
    ],
    respMap: [
      { upstream: 'id', local: 'kcid' },
      { upstream: 'name', local: 'kcname' }
    ]
  },
  xiadan: {
    reqMap: [
      { upstream: 'uid', local: 'uid' },
      { upstream: 'key', local: 'key' },
      { upstream: 'platform', local: 'platform' },
      { upstream: 'school', local: 'school' },
      { upstream: 'user', local: 'user' },
      { upstream: 'pass', local: 'pass' },
      { upstream: 'kcname', local: 'kcname' },
      { upstream: 'kcid', local: 'kcid' }
    ],
    respMap: [{ upstream: 'id', local: 'yid' }]
  },
  jindu: {
    reqMap: [
      { upstream: 'id', local: 'yid' },
      { upstream: 'username', local: 'user' },
      { upstream: 'kcid', local: 'kcid' },
      { upstream: 'kcname', local: 'kcname' },
      { upstream: 'platform', local: 'platform' }
    ],
    respMap: [
      { upstream: 'status', local: 'status' },
      { upstream: 'progress', local: 'progress' },
      { upstream: 'remarks', local: 'remarks' },
      { upstream: 'id', local: 'yid' }
    ]
  },
  bushua: {
    reqMap: [{ upstream: 'id', local: 'yid' }],
    respMap: []
  },
  gaimi: {
    reqMap: [
      { upstream: 'id', local: 'yid' },
      { upstream: 'new_pass', local: 'newPassword' }
    ],
    respMap: []
  },
  zanting: {
    reqMap: [{ upstream: 'id', local: 'yid' }],
    respMap: []
  },
  rizhi: {
    reqMap: [
      { upstream: 'uid', local: 'uid' },
      { upstream: 'key', local: 'key' },
      { upstream: 'oid', local: 'yid' }
    ],
    respMap: [{ upstream: 'text', local: 'remarks' }]
  },
  fankui: {
    reqMap: [
      { upstream: 'oid', local: 'yid' },
      { upstream: 'fankui', local: 'remarks' }
    ],
    respMap: []
  },
  yue: {
    reqMap: [
      { upstream: 'uid', local: 'uid' },
      { upstream: 'key', local: 'key' }
    ],
    respMap: [{ upstream: 'money', local: 'money' }]
  },
  youxian: {
    reqMap: [
      { upstream: 'uid', local: 'uid' },
      { upstream: 'key', local: 'key' },
      { upstream: 'oid', local: 'yid' }
    ],
    respMap: [{ upstream: 'msg', local: 'remarks' }]
  },
  qiehuanxiangmu: {
    reqMap: [
      { upstream: 'project_id', local: 'platform' },
      { upstream: 'id', local: 'yid' }
    ],
    respMap: []
  }
}

export function createDefaultApis(): ApiConfigRow[] {
  return [
    {
      code: 'chake',
      name: '查课',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=get',
      reqMap: [],
      respMap: []
    },
    {
      code: 'xiadan',
      name: '下单',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=add',
      reqMap: [],
      respMap: []
    },
    {
      code: 'jindu',
      name: '进度',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=chadan',
      reqMap: [],
      respMap: []
    },
    {
      code: 'bushua',
      name: '补刷',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=budan',
      reqMap: [],
      respMap: []
    },
    {
      code: 'gaimi',
      name: '改密',
      enabled: 0,
      method: 'POST_FORM',
      path: '/api.php?act=gaimi',
      reqMap: [],
      respMap: []
    },
    {
      code: 'zanting',
      name: '暂停',
      enabled: 0,
      method: 'POST_FORM',
      path: '/api.php?act=stop',
      reqMap: [],
      respMap: []
    },
    {
      code: 'rizhi',
      name: '日志',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=cha_logwk',
      reqMap: [],
      respMap: []
    },
    {
      code: 'fankui',
      name: '反馈',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=fankui',
      reqMap: [],
      respMap: []
    },
    {
      code: 'yue',
      name: '余额',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=money',
      reqMap: [],
      respMap: []
    },
    {
      code: 'youxian',
      name: '优先上号',
      enabled: 1,
      method: 'POST_FORM',
      path: '/api.php?act=youxian',
      reqMap: [],
      respMap: []
    },
    {
      code: 'qiehuanxiangmu',
      name: '切换项目',
      enabled: 0,
      method: 'POST_FORM',
      path: '',
      reqMap: [],
      respMap: [],
      hint: '当前货源未统一该能力，按供应商文档自定义'
    }
  ]
}

export function cloneMapRows(rows: MapRow[]): MapRow[] {
  return (rows || []).map((item) => ({
    upstream: String(item.upstream || '').trim(),
    local: String(item.local || '').trim()
  }))
}
