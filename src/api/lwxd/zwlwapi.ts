import request from '@/utils/http'

function asFormData(payload: Record<string, any>, file?: File) {
  const form = new FormData()
  Object.entries(payload || {}).forEach(([k, v]) => {
    if (v === null || v === undefined || v === '') return
    form.append(k, typeof v === 'object' ? JSON.stringify(v) : String(v))
  })
  if (file) form.append('file', file)
  return form
}

export function fetchZwlwHealth() {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/zwlw/health'
  })
}

export function fetchZwlwPrice() {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/zwlw/price'
  })
}

export function generateZwlwTitles(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/titles',
    data: payload
  })
}

export function generateZwlwOutline(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/outline',
    data: payload,
    timeout: 180000
  })
}

export function fetchZwlwOutlineStatus(orderId: string) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/zwlw/outline-status',
    params: { orderId }
  })
}

export function submitZwlwPaper(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/paper/submit',
    data: payload
  })
}

export function countZwlwWords(file: File) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/dedup/count-words',
    data: asFormData({}, file)
  })
}

export function submitZwlwDedupFile(payload: Record<string, any>, file: File) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/dedup/file',
    data: asFormData(payload, file)
  })
}

export function submitZwlwTextRewrite(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/dedup/text/rewrite',
    data: payload,
    timeout: 180000
  })
}

export function submitZwlwTextRewriteAigc(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/dedup/text/rewrite-aigc',
    data: payload,
    timeout: 180000
  })
}

export function submitZwlwParaEdit(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/para-edit',
    data: payload,
    timeout: 180000
  })
}

export function fetchZwlwList(params: Record<string, any>) {
  return request.get<{
    list: Record<string, any>[]
    total: number
    page: number
    size: number
  }>({
    url: '/api/lwxd/zwlw/list',
    params
  })
}

export function fetchZwlwDownload(params: { orderId: string; fileName?: string }) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/zwlw/download',
    params
  })
}

export function generateZwlwTaskbook(payload: { orderId?: string; id?: string }) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/addon/taskbook/generate',
    data: payload
  })
}

export function generateZwlwProposal(payload: { orderId?: string; id?: string }) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/addon/proposal/generate',
    data: payload
  })
}

export function fetchZwlwTemplateList(params: {
  pageNum?: number
  pageSize?: number
  name?: string
  isPublic?: number
}) {
  return request.get<Record<string, any>>({
    url: '/api/lwxd/zwlw/template/list',
    params
  })
}

export function uploadZwlwTemplateCover(file: File) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/template/upload-cover',
    data: asFormData({}, file)
  })
}

export function saveZwlwTemplate(payload: Record<string, any>) {
  return request.post<Record<string, any>>({
    url: '/api/lwxd/zwlw/template/save',
    data: payload
  })
}
