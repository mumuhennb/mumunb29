<template>
  <div class="adzs-page" v-loading="loading">
    <ElTabs v-model="activeTab">
      <ElTabPane label="写作中心" name="writeCenter"><TabWriteCenter /></ElTabPane>
      <ElTabPane label="PPT智能制作" name="ppt"><TabPpt /></ElTabPane>
      <ElTabPane label="小工具" name="tools"><TabTools /></ElTabPane>
      <ElTabPane label="查重降重" name="check"><TabCheck /></ElTabPane>
      <ElTabPane label="制作新模板" name="autodocCreate"><TabAutodocCreate /></ElTabPane>
      <ElTabPane label="模板列表" name="autodocList"><TabAutodocList /></ElTabPane>
      <ElTabPane label="论文订单" name="orderPaper"><TabOrderPaper /></ElTabPane>
      <ElTabPane label="PPT订单" name="orderPpt"><TabOrderPpt /></ElTabPane>
      <ElTabPane label="写作中心订单" name="orderAction"><TabOrderAction /></ElTabPane>
      <ElTabPane label="降重订单" name="orderCheck"><TabOrderCheck /></ElTabPane>
    </ElTabs>

    <ElDrawer v-model="autodocDetailVisible" title="模板详情" size="48%">
      <pre class="detail-pre">{{ autodocDetailText }}</pre>
    </ElDrawer>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, provide, reactive, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    changeAdzsAutodocStatus,
    createAdzsAutodoc,
    deleteAdzsAutodoc,
    estimateAdzsAigc,
    fetchAdzsAigcConfig,
    fetchAdzsAutodocDetail,
    fetchAdzsAutodocList,
    fetchAdzsCheckOrders,
    fetchAdzsDownload,
    fetchAdzsHealth,
    fetchAdzsKaitiTemplates,
    fetchAdzsList,
    fetchAdzsPaperFormFields,
    fetchAdzsPaperOrders,
    fetchAdzsPaperServices,
    fetchAdzsPaperTemplates,
    fetchAdzsPptOrders,
    fetchAdzsPptPreview,
    fetchAdzsPptTemplates,
    fetchAdzsPrice,
    fetchAdzsRwsTemplates,
    fetchAdzsStatus,
    fetchAdzsSxTemplates,
    generateAdzsKaitiOutline,
    generateAdzsOutline,
    generateAdzsPptOutline,
    generateAdzsRwsOutline,
    generateAdzsTitles,
    runAdzsToolChart,
    runAdzsToolIllustration,
    runAdzsToolLiterature,
    runAdzsToolOutline,
    runAdzsToolRewrite,
    submitAdzsCheckOrder,
    submitAdzsAigc,
    submitAdzsKaiti,
    submitAdzsPaper,
    submitAdzsPpt,
    submitAdzsRws,
    submitAdzsSx,
    submitAdzsSxrz,
    uploadAdzsCheckWordcount,
    type AdzsOrderItem,
    type AdzsPriceItem,
    type AdzsScene
  } from '@/api/lwxd/adzsapi'

  import { adzsStoreKey, type AdzsPageStore } from './store'
  import TabAutodocCreate from './tabs/TabAutodocCreate.vue'
  import TabAutodocList from './tabs/TabAutodocList.vue'
  import TabCheck from './tabs/TabCheck.vue'
  import TabOrderAction from './tabs/TabOrderAction.vue'
  import TabOrderCheck from './tabs/TabOrderCheck.vue'
  import TabOrderPaper from './tabs/TabOrderPaper.vue'
  import TabOrderPpt from './tabs/TabOrderPpt.vue'
  import TabPpt from './tabs/TabPpt.vue'
  import TabTools from './tabs/TabTools.vue'
  import TabWriteCenter from './tabs/TabWriteCenter.vue'

  defineOptions({ name: 'LwxdAdzs' })

  type OrderScene = 'paper' | 'ppt' | 'action' | 'check'

  interface AnyObj {
    [key: string]: any
  }

  interface OrderState {
    scene: OrderScene
    list: AdzsOrderItem[]
    loading: boolean
    query: { keyword: string; status: string; actiontype?: string }
    pager: { page: number; size: number; total: number }
  }

  const loading = ref(false)
  const activeTab = ref('writeCenter')
  const writeTab = ref<'paper' | 'kaiti' | 'rws' | 'sx' | 'sxrz'>('paper')
  const panelText = ref('')
  const syncing = ref('')
  const downloading = ref('')

  const health = ref<AnyObj>({})
  const balance = ref(0)
  const prices = ref<AdzsPriceItem[]>([])
  const paperServiceRows = ref<AnyObj[]>([])
  const aigcInfo = ref<AnyObj>({})
  const aigcEstimate = ref<AnyObj>({})

  const busy = reactive({
    health: false,
    title: false,
    outline: false,
    submit: false,
    kaitiTpl: false,
    kaitiOutline: false,
    kaitiSubmit: false,
    rwsTpl: false,
    rwsOutline: false,
    rwsSubmit: false,
    sxTpl: false,
    sxSubmit: false,
    sxrzSubmit: false,
    aigcEstimate: false,
    aigcSubmit: false,
    toolLiterature: false,
    toolRewrite: false,
    toolIllustration: false,
    toolChart: false,
    toolOutline: false,
    pptTpl: false,
    pptOutline: false,
    pptSubmit: false,
    checkWordcount: false,
    checkSubmit: false,
    autodocCreate: false,
    autodocList: false,
    autodocDetail: false,
    autodocDelete: false,
    autodocStatus: false
  })

  const paper = reactive({
    title: '',
    major: '',
    studentName: '',
    wordCount: 6000,
    wxnum: 25,
    requires: '',
    codetype: '否',
    wxquote: '鏍囨敞',
    language: '否',
    wxtype: 'all',
    threeLevel: false,
    literatures: [] as AnyObj[],
    galleryResources: [] as AnyObj[],
    templateId: '',
    templateType: 'public',
    selftemp: 0,
    ktbg: false,
    rws: false,
    jiangchong: false,
    recordId: '',
    outline: ''
  })

  const writeCenterStep = ref(1)
  const paperTitleSuggestOpen = ref(false)
  const paperTitleSuggest = reactive({
    researchInterest: '',
    titleType: 'empirical'
  })
  const paperTitleSuggestions = ref<string[]>([])
  const paperFormLoading = ref(false)
  const paperFormFields = ref<AnyObj[]>([])
  const paperFormValues = reactive<Record<string, any>>({})
  const paperTemplateLoading = ref(false)
  const paperTemplates = ref<AnyObj[]>([])
  const paperTemplateQuery = reactive({
    type: 'public',
    page: 1,
    size: 30,
    total: 0,
    keyword: ''
  })
  const paperLiteratureLoading = ref(false)
  const paperLiteratureRows = ref<AnyObj[]>([])

  const kaiti = reactive({
    tplName: '',
    templateId: 0,
    title: '',
    wxnum: 20,
    outline: '',
    templates: [] as AnyObj[]
  })

  const rws = reactive({
    tplName: '',
    templateId: 0,
    title: '',
    wxnum: 20,
    outline: '',
    templates: [] as AnyObj[]
  })

  const sx = reactive({
    tplName: '',
    templateId: 0,
    title: '',
    wxnum: 20,
    outline: '',
    templates: [] as AnyObj[]
  })

  const sxrz = reactive({
    title: '',
    company: '',
    unit: '',
    rztype: '',
    days: 7,
    wordsPerDay: 300,
    totalWords: 2100,
    outline: ''
  })

  const tools = reactive({
    keyword: '',
    content: '',
    referenceType: '全部',
    rewriteType: 'expand',
    matchType: '精准匹配',
    chartType: 'bar',
    enableReferences: true,
    enableOnlineData: false,
    titleType: 'empirical',
    outlineTopic: '',
    outlineField: '人文社科',
    outlineUseThirdLevel: false,
    titleResults: [] as AnyObj[],
    outlineResult: ''
  })

  const aigc = reactive({
    title: '',
    content: '',
    type: 'full',
    level: 'normal',
    wordCount: 0,
    orderAmount: 0,
    file: null as File | null,
    reportFile: null as File | null
  })

  const ppt = reactive({
    tplName: '',
    templateId: '',
    title: '',
    topic: '',
    chapterCount: 6,
    sectionRange: '3-6',
    outline: '',
    templatePage: 1,
    templateTotal: 0,
    templateSize: 12,
    templates: [] as AnyObj[]
  })

  const autodocForm = reactive({
    name: '',
    title: '',
    description: '',
    configText: ''
  })
  const autodocRows = ref<AnyObj[]>([])
  const autodocQuery = reactive({ keyword: '' })
  const autodocPager = reactive({ page: 1, size: 20, total: 0 })
  const autodocDetailVisible = ref(false)
  const autodocDetailText = ref('')

  function createOrderState(scene: OrderScene): OrderState {
    return reactive({
      scene,
      list: [] as AdzsOrderItem[],
      loading: false,
      query: { keyword: '', status: '', actiontype: '' },
      pager: { page: 1, size: 20, total: 0 }
    }) as OrderState
  }

  const paperOrders = createOrderState('paper')
  const pptOrders = createOrderState('ppt')
  const actionOrders = createOrderState('action')
  const checkOrders = createOrderState('check')
  const loadedTabs = new Set<string>()

  const paperPrice = computed(() => {
    let total = price('adlw')
    if (paper.ktbg) total += price('adlwkt')
    if (paper.rws) total += price('adlwrws')
    if (paper.jiangchong) total += price('adlwaigc')
    return total
  })

  function toObj(v: unknown): AnyObj {
    return v && typeof v === 'object' ? (v as AnyObj) : {}
  }

  function txt(...vals: unknown[]) {
    for (const v of vals) {
      if (v === null || v === undefined) continue
      const s = String(v).trim()
      if (s) return s
    }
    return ''
  }

  function firstObj(...vals: unknown[]) {
    for (const value of vals) {
      if (value === null || value === undefined) continue
      if (typeof value === 'string' && value.trim().length === 0) continue
      return value
    }
    return null
  }

  function key(v: unknown) {
    return String(v || '')
      .trim()
      .toLowerCase()
  }

  function money(v: unknown) {
    const n = Number(v || 0)
    return Number.isFinite(n) ? n.toFixed(2) : '0.00'
  }

  function fmtAny(v: unknown) {
    if (v === null || v === undefined) return ''
    if (typeof v === 'string') return v
    try {
      return JSON.stringify(v, null, 2)
    } catch {
      return String(v)
    }
  }

  function price(serviceKey: string) {
    const hit = prices.value.find((p) => key(p.serviceKey) === key(serviceKey))
    return Number(hit?.agentPrice ?? hit?.price ?? 0) || 0
  }

  function asFlag(v: unknown) {
    if (v === true || v === 1 || v === '1') return true
    const s = String(v ?? '')
      .trim()
      .toLowerCase()
    return s === 'true' || s === 'yes' || s === 'y' || s === 'on'
  }

  function toInt(v: unknown, fallback = 0) {
    const n = Number.parseInt(String(v ?? ''), 10)
    return Number.isFinite(n) ? n : fallback
  }

  function normalizeWidgetName(v: unknown) {
    const s = txt(v)
    return s || 'WidgetInput'
  }

  function normalizePaperFormField(row: AnyObj): AnyObj | null {
    const props = toObj(row.props)
    const field = txt(props.field, row.field)
    if (!field || field === 'title') return null

    const options = Array.isArray(props.options)
      ? props.options
          .map((it: unknown) => txt((it as AnyObj)?.value, (it as AnyObj)?.label, it))
          .filter((it: string) => !!it)
      : []

    return {
      field,
      widget: normalizeWidgetName(row.name || row.widget || props.widget),
      title: txt(props.title, row.title, field),
      placeholder: txt(props.placeholder),
      required: asFlag(props.isRequired ?? props.required),
      disabled: asFlag(props.disabled),
      rows: toInt(props.rows, 4),
      maxlength: toInt(props.maxlength ?? props.maxLength, 0),
      defaultValue: props.defaultValue ?? '',
      options,
      raw: row
    }
  }

  function syncPaperFromFormValues() {
    const lengthnum = toInt(paperFormValues.lengthnum, paper.wordCount || 6000)
    if (lengthnum > 0) paper.wordCount = lengthnum

    const wxnum = toInt(paperFormValues.wxnum, paper.wxnum || 25)
    if (wxnum >= 0) paper.wxnum = wxnum

    const major = txt(paperFormValues.major)
    if (major) paper.major = major
    const studentName = txt(paperFormValues.studentName, paperFormValues.student_name)
    if (studentName) paper.studentName = studentName
    const requires = txt(
      paperFormValues.requires,
      paperFormValues.about_msg,
      paperFormValues.aboutmsg,
      paperFormValues.content
    )
    if (requires) paper.requires = requires

    const codetype = txt(paperFormValues.codetype)
    if (codetype) paper.codetype = codetype
    const wxquote = txt(paperFormValues.wxquote)
    if (wxquote) paper.wxquote = wxquote
    const language = txt(paperFormValues.language)
    if (language) paper.language = language
    const wxtype = txt(paperFormValues.wxtype)
    if (wxtype) paper.wxtype = wxtype
  }

  function setPaperFormField(field: string, value: unknown) {
    paperFormValues[field] = value
    syncPaperFromFormValues()
  }

  function sceneName(v: unknown) {
    const s = key(v)
    if (s === 'kaiti') return '开题报告'
    if (s === 'rws') return '任务书'
    if (s === 'sx') return '实习报告'
    if (s === 'sxrz') return '实习日志'
    if (s === 'ppt') return 'PPT'
    if (s === 'aigc' || s === 'check') return '降重'
    return '论文'
  }

  function normalizePaperTemplateRow(input: unknown): AnyObj {
    const row = toObj(input)
    const id = txt(row.id, row.template_id, row.tempId, row.templateId)
    const title = txt(row.title, row.name, row.template_name)
    const cover = txt(row.cover, row.image, row.url, row.thumb)
    return {
      ...row,
      id,
      template_id: id || row.template_id,
      title: title || id || '未命名模板',
      name: txt(row.name, title, id || '未命名模板'),
      cover,
      image: txt(row.image, cover),
      url: txt(row.url, cover)
    }
  }

  function normalizeTemplateId(v: unknown) {
    return txt(v)
  }

  function parseOutline(v: string) {
    const s = String(v || '').trim()
    if (!s) return null
    const maybeJson =
      (s.startsWith('{') && s.endsWith('}')) || (s.startsWith('[') && s.endsWith(']'))
    if (maybeJson) {
      try {
        return JSON.parse(s)
      } catch {
        // fallback to plain text lines
      }
    }
    const lines = s
      .split(/\r?\n/)
      .map((line) => line.trim())
      .filter((line) => !!line)
    if (lines.length === 0) return null
    if (lines.length === 1) return lines[0]
    return lines
  }

  function pushOutlineLines(source: unknown, lines: string[], depth = 0) {
    if (source == null || depth > 8) return
    const indent = '  '.repeat(depth)
    if (Array.isArray(source)) {
      source.forEach((item) => pushOutlineLines(item, lines, depth))
      return
    }
    if (typeof source === 'string' || typeof source === 'number') {
      const text = txt(source)
      if (text) lines.push(`${indent}${text}`)
      return
    }
    const row = toObj(source)
    const heading = txt(
      row.title,
      row.name,
      row.chapter,
      row.chapterTitle,
      row.section,
      row.sectionTitle,
      row.heading,
      row.text,
      row.value
    )
    if (heading) lines.push(`${indent}${heading}`)

    const childSource =
      row.children ?? row.sections ?? row.items ?? row.list ?? row.outlines ?? row.nodes
    if (childSource != null) {
      pushOutlineLines(childSource, lines, heading ? depth + 1 : depth)
      return
    }

    if (heading) return
    for (const val of Object.values(row)) {
      if (val == null || typeof val === 'object') continue
      const text = txt(val)
      if (text) lines.push(`${indent}${text}`)
    }
  }

  function outlineToEditableText(source: unknown) {
    if (source == null) return ''
    if (typeof source === 'string') return source
    const lines: string[] = []
    pushOutlineLines(source, lines)
    if (lines.length > 0) return lines.join('\n')
    return fmtAny(source)
  }

  function extractTitleSuggestions(source: unknown, depth = 0): string[] {
    if (depth > 6 || source == null) return []
    if (Array.isArray(source)) {
      return source
        .map((it) => {
          if (it && typeof it === 'object') {
            const row = toObj(it)
            return txt(row.title, row.name, row.text, row.value)
          }
          return txt(it)
        })
        .filter((it) => !!it)
    }
    const row = toObj(source)
    for (const k of ['titles', 'rows', 'list', 'lists', 'data', 'result', 'items']) {
      const out = extractTitleSuggestions(row[k], depth + 1)
      if (out.length) return out
    }
    const one = txt(row.title, row.name, row.text, row.value)
    return one ? [one] : []
  }

  function findRows(source: unknown, depth = 0): AnyObj[] {
    if (depth > 6 || source == null) return []
    if (Array.isArray(source))
      return source.map((x) => toObj(x)).filter((x) => Object.keys(x).length > 0)
    const row = toObj(source)
    for (const k of ['titles', 'rows', 'list', 'lists', 'data', 'result', 'items']) {
      const out = findRows(row[k], depth + 1)
      if (out.length) return out
    }
    return []
  }

  function findOutline(source: unknown, depth = 0): unknown {
    if (depth > 6 || source == null) return null
    const row = toObj(source)
    if (row.outline != null) return row.outline
    if (row.outlines != null) return row.outlines
    return findOutline(row.data, depth + 1) ?? findOutline(row.result, depth + 1)
  }

  function findRecordId(source: unknown, depth = 0): string {
    if (depth > 6 || source == null) return ''
    if (typeof source === 'string' || typeof source === 'number') return String(source).trim()
    const row = toObj(source)
    const id = txt(row.recordId, row.record_id, row.id)
    if (id) return id
    return findRecordId(row.data, depth + 1) || findRecordId(row.result, depth + 1)
  }

  function findDownloadUrl(source: unknown, depth = 0): string {
    if (depth > 6 || source == null) return ''
    if (typeof source === 'string') {
      const s = source.trim()
      if (s.startsWith('http://') || s.startsWith('https://')) return s
      return ''
    }
    const row = toObj(source)
    const hit = txt(row.downloadUrl, row.download_url, row.url)
    if (hit.startsWith('http://') || hit.startsWith('https://')) return hit
    return (
      findDownloadUrl(row.data, depth + 1) ||
      findDownloadUrl(row.result, depth + 1) ||
      findDownloadUrl(row.rows, depth + 1) ||
      findDownloadUrl(row.list, depth + 1)
    )
  }

  function findPreviewUrl(source: unknown, depth = 0): string {
    if (depth > 6 || source == null) return ''
    if (typeof source === 'string') {
      const s = source.trim()
      if (s.startsWith('http://') || s.startsWith('https://')) return s
      return ''
    }
    const row = toObj(source)
    const hit = txt(row.previewUrl, row.preview_url, row.url)
    if (hit.startsWith('http://') || hit.startsWith('https://')) return hit
    return (
      findPreviewUrl(row.data, depth + 1) ||
      findPreviewUrl(row.result, depth + 1) ||
      findPreviewUrl(row.rows, depth + 1) ||
      findPreviewUrl(row.list, depth + 1)
    )
  }

  function tplLabel(row: AnyObj) {
    const id = normalizeTemplateId(row.id || row.template_id || row.tempId || row.templateId)
    const name = txt(row.name, row.title, row.template_name)
    return id && name ? `${id} - ${name}` : id || name || '未命名模板'
  }

  async function loadHealth() {
    busy.health = true
    try {
      health.value = toObj(await fetchAdzsHealth())
    } finally {
      busy.health = false
    }
  }

  async function loadPrice() {
    const data = await fetchAdzsPrice()
    prices.value = Array.isArray(data?.priceConfig) ? data.priceConfig : []
    balance.value = Number(data?.balance || 0) || 0
  }

  async function loadPaperServices() {
    try {
      const data = await fetchAdzsPaperServices()
      paperServiceRows.value = findRows(data)
    } catch {
      paperServiceRows.value = []
    }
  }

  async function loadPaperFormFields() {
    paperFormLoading.value = true
    try {
      const data = await fetchAdzsPaperFormFields()
      const rows = findRows(data)
        .map(normalizePaperFormField)
        .filter((row): row is AnyObj => !!row)
      paperFormFields.value = rows
      for (const row of rows) {
        if (!(row.field in paperFormValues)) {
          if (
            row.defaultValue !== undefined &&
            row.defaultValue !== null &&
            row.defaultValue !== ''
          ) {
            paperFormValues[row.field] = row.defaultValue
          } else if (Array.isArray(row.options) && row.options.length > 0) {
            paperFormValues[row.field] = row.options[0]
          } else if (row.widget === 'WidgetTextarea') {
            paperFormValues[row.field] = ''
          } else {
            paperFormValues[row.field] = ''
          }
        }
      }
      if (paperFormValues.lengthnum == null || String(paperFormValues.lengthnum).trim() === '') {
        paperFormValues.lengthnum = paper.wordCount
      }
      if (paperFormValues.wxnum == null || String(paperFormValues.wxnum).trim() === '') {
        paperFormValues.wxnum = paper.wxnum
      }
      if (!txt(paperFormValues.codetype)) paperFormValues.codetype = paper.codetype
      if (!txt(paperFormValues.wxquote)) paperFormValues.wxquote = paper.wxquote
      if (!txt(paperFormValues.language)) paperFormValues.language = paper.language
      if (!txt(paperFormValues.wxtype)) paperFormValues.wxtype = paper.wxtype
      syncPaperFromFormValues()
    } catch {
      paperFormFields.value = []
    } finally {
      paperFormLoading.value = false
    }
  }

  async function loadPaperTemplates(append = false) {
    paperTemplateLoading.value = true
    try {
      const data = await fetchAdzsPaperTemplates({
        type: paperTemplateQuery.type,
        page: paperTemplateQuery.page,
        name: paperTemplateQuery.keyword || undefined
      })
      const rows = findRows(data).map(normalizePaperTemplateRow)
      const total = toInt(toObj(data).total, rows.length)
      const page = toInt(toObj(data).page, paperTemplateQuery.page)
      const size = toInt(toObj(data).size || toObj(data).page_size, paperTemplateQuery.size)
      paperTemplateQuery.total = total > 0 ? total : rows.length
      paperTemplateQuery.page = page > 0 ? page : 1
      paperTemplateQuery.size = size > 0 ? size : paperTemplateQuery.size
      paperTemplates.value = append ? [...paperTemplates.value, ...rows] : rows
      if (!normalizeTemplateId(paper.templateId) && paperTemplates.value.length > 0) {
        const firstTemplate = paperTemplates.value[0]
        paper.templateId = normalizeTemplateId(firstTemplate.id || firstTemplate.template_id)
        paper.templateType = paperTemplateQuery.type
      }
    } catch {
      if (!append) paperTemplates.value = []
    } finally {
      paperTemplateLoading.value = false
    }
  }

  function switchPaperTemplateType(type: string) {
    const safeType = key(type) === 'private' ? 'private' : 'public'
    if (paperTemplateQuery.type === safeType) return
    paperTemplateQuery.type = safeType
    paperTemplateQuery.page = 1
    void loadPaperTemplates(false)
  }

  function searchPaperTemplates() {
    paperTemplateQuery.page = 1
    void loadPaperTemplates(false)
  }

  function onPaperTemplatePageChange(page: number) {
    paperTemplateQuery.page = page
    void loadPaperTemplates(false)
  }

  function selectPaperTemplate(row: AnyObj) {
    paper.templateId = normalizeTemplateId(
      row.id || row.template_id || row.tempId || row.templateId
    )
    paper.templateType = paperTemplateQuery.type
    paper.selftemp = paper.templateType === 'private' ? 1 : 0
  }

  async function loadKaitiTpl() {
    busy.kaitiTpl = true
    try {
      const data = await fetchAdzsKaitiTemplates({ page: 1, name: kaiti.tplName || undefined })
      kaiti.templates = findRows(data)
      if (!kaiti.templateId && kaiti.templates.length > 0) {
        kaiti.templateId = Number(kaiti.templates[0].id || kaiti.templates[0].template_id || 0)
      }
    } finally {
      busy.kaitiTpl = false
    }
  }

  async function loadRwsTpl() {
    busy.rwsTpl = true
    try {
      const data = await fetchAdzsRwsTemplates({ page: 1, name: rws.tplName || undefined })
      rws.templates = findRows(data)
      if (!rws.templateId && rws.templates.length > 0) {
        rws.templateId = Number(rws.templates[0].id || rws.templates[0].template_id || 0)
      }
    } finally {
      busy.rwsTpl = false
    }
  }

  async function loadSxTpl() {
    busy.sxTpl = true
    try {
      const data = await fetchAdzsSxTemplates({ page: 1, name: sx.tplName || undefined })
      sx.templates = findRows(data)
      if (!sx.templateId && sx.templates.length > 0) {
        sx.templateId = Number(sx.templates[0].id || sx.templates[0].template_id || 0)
      }
    } finally {
      busy.sxTpl = false
    }
  }

  async function loadPptTpl(page = 1) {
    busy.pptTpl = true
    try {
      const safePage = Math.max(1, Number(page || 1))
      const data = await fetchAdzsPptTemplates({ page: safePage, name: ppt.tplName || undefined })
      const rows = findRows(data).map(normalizePaperTemplateRow)
      ppt.templates = rows
      ppt.templatePage = Number(toObj(data).page || safePage)
      ppt.templateTotal = Number(toObj(data).total || rows.length || 0)
      if (!ppt.templateId && ppt.templates.length > 0) {
        ppt.templateId = txt(ppt.templates[0].id, ppt.templates[0].template_id)
      }
    } finally {
      busy.pptTpl = false
    }
  }

  function onPptTemplatePageChange(page: number) {
    const safePage = Math.max(1, Number(page || 1))
    void loadPptTpl(safePage)
  }

  async function onTitle(customPayload?: AnyObj) {
    const kw = txt(
      customPayload?.researchText,
      customPayload?.major,
      paperTitleSuggest.researchInterest,
      paper.major,
      paper.title,
      tools.keyword,
      tools.content
    )
    if (!kw) return ElMessage.warning('请先填写研究方向或关键词')
    const titleType = txt(customPayload?.titleType, paperTitleSuggest.titleType, tools.titleType) || 'empirical'
    busy.title = true
    try {
      const data = await generateAdzsTitles({
        major: kw,
        direction: kw,
        keyword: kw,
        researchText: kw,
        count: Number(customPayload?.count || 8),
        title_type: titleType,
        titleType
      })
      const suggestions = Array.from(new Set(extractTitleSuggestions(data))).filter((it) => !!it)
      const firstTitle = txt(suggestions[0])
      const titleItems = (Array.isArray(toObj(data).titles) ? (toObj(data).titles as AnyObj[]) : []).map((it) =>
        toObj(it)
      )
      tools.titleResults = titleItems
      paperTitleSuggestions.value = suggestions
      if (firstTitle && !txt(paper.title)) {
        paper.title = firstTitle
      } else if (firstTitle && txt(tools.content)) {
        tools.keyword = firstTitle
      }
      panelText.value = fmtAny(data)
      return data
    } finally {
      busy.title = false
    }
  }

  function togglePaperTitleSuggest() {
    paperTitleSuggestOpen.value = !paperTitleSuggestOpen.value
  }

  function usePaperTitle(title: string) {
    const value = txt(title)
    if (!value) return
    paper.title = value
    ElMessage.success('已回填题目')
  }

  function toLiteratureItem(source: unknown, idx = 0): AnyObj {
    if (source && typeof source === 'object') {
      const row = toObj(source)
      return {
        id: txt(row.id, row.doc_id, row.uid, row.sn, row.order_id, idx + 1),
        title: txt(row.title, row.name, row.doc_name, row.subject, row.keyword),
        author: txt(row.author, row.authors),
        year: txt(row.year, row.publish_year),
        source: txt(row.source, row.journal, row.url),
        abstract: txt(row.abstract, row.summary, row.content),
        raw: row
      }
    }
    const text = txt(source)
    return {
      id: String(idx + 1),
      title: text,
      author: '',
      year: '',
      source: '',
      abstract: '',
      raw: source
    }
  }

  function pickPaperLiteraturesFromRows() {
    const picked = paperLiteratureRows.value
      .filter((row) => asFlag(row._picked))
      .map((row) => toObj(row.raw && typeof row.raw === 'object' ? row.raw : row))
    paper.literatures = picked
  }

  async function loadPaperLiteratures() {
    const keyword = txt(
      paperFormValues.literatureKeyword,
      paperFormValues.keyword,
      paperTitleSuggest.researchInterest,
      paper.major,
      paper.title
    )
    if (!keyword) return ElMessage.warning('请先输入文献关键词')
    paperLiteratureLoading.value = true
    try {
      const data = await runAdzsToolLiterature({
        keyword,
        content: txt(paper.requires, paper.title),
        wxtype: txt(paper.wxtype)
      })
      panelText.value = fmtAny(data)
      const rows = findRows(data)
      if (rows.length > 0) {
        paperLiteratureRows.value = rows.map((row, idx) => {
          const item = toLiteratureItem(row, idx)
          item._picked = paper.literatures.some((lit) => txt(lit.id) === txt(item.id))
          return item
        })
      } else {
        const list = Array.isArray(toObj(data).titles) ? (toObj(data).titles as unknown[]) : []
        paperLiteratureRows.value = list.map((row, idx) => {
          const item = toLiteratureItem(row, idx)
          item._picked = paper.literatures.some((lit) => txt(lit.id) === txt(item.id))
          return item
        })
      }
      if (paperLiteratureRows.value.length === 0) {
        ElMessage.warning('未返回可选文献，可手动补充文献条目')
      }
    } finally {
      paperLiteratureLoading.value = false
    }
  }

  function setWriteCenterStep(step: number) {
    writeCenterStep.value = Math.max(1, Math.min(7, toInt(step, 1)))
    if (writeCenterStep.value === 2 && paperFormFields.value.length === 0) {
      void loadPaperFormFields()
    }
    if (writeCenterStep.value === 6 && paperTemplates.value.length === 0) {
      void loadPaperTemplates(false)
    }
  }

  function setPaperGalleryResources(input: unknown) {
    if (Array.isArray(input)) {
      paper.galleryResources = input.map((row) => toObj(row))
      return
    }
    const textValue = txt(input)
    if (!textValue) {
      paper.galleryResources = []
      return
    }
    try {
      const parsed = JSON.parse(textValue)
      if (Array.isArray(parsed)) {
        paper.galleryResources = parsed.map((row) => toObj(row))
      } else {
        paper.galleryResources = [toObj(parsed)]
      }
    } catch {
      paper.galleryResources = textValue
        .split(/\r?\n/)
        .map((line) => txt(line))
        .filter((line) => !!line)
        .map((line, idx) => ({ id: idx + 1, name: line }))
    }
  }

  function setPaperLiteratures(input: unknown) {
    if (Array.isArray(input)) {
      paper.literatures = input.map((row) => toObj(row))
      return
    }
    const textValue = txt(input)
    if (!textValue) {
      paper.literatures = []
      return
    }
    try {
      const parsed = JSON.parse(textValue)
      if (Array.isArray(parsed)) {
        paper.literatures = parsed.map((row) => toObj(row))
      } else {
        paper.literatures = [toObj(parsed)]
      }
    } catch {
      paper.literatures = textValue
        .split(/\r?\n/)
        .map((line) => txt(line))
        .filter((line) => !!line)
        .map((line, idx) => ({ id: idx + 1, title: line }))
    }
  }

  async function onPaperOutline() {
    if (!txt(paper.title)) return ElMessage.warning('请填写论文标题')
    syncPaperFromFormValues()
    busy.outline = true
    try {
      const payload: AnyObj = {
        title: paper.title,
        major: paper.major,
        word_count: paper.wordCount,
        wxnum: paper.wxnum,
        requirements: paper.requires,
        codetype: paper.codetype,
        wxquote: paper.wxquote,
        language: paper.language,
        wxtype: paper.wxtype,
        three_level: paper.threeLevel ? 1 : 0
      }
      if (paper.literatures.length > 0) {
        payload.literatures = paper.literatures
        payload.selected_literatures = paper.literatures
      }
      const data = await generateAdzsOutline(payload)
      const outline = findOutline(data)
      if (outline != null) paper.outline = outlineToEditableText(outline)
      const rid = findRecordId(data)
      if (rid) paper.recordId = rid
      panelText.value = fmtAny(data)
      ElMessage.success('鎻愮翰鐢熸垚瀹屾垚')
    } finally {
      busy.outline = false
    }
  }

  async function onPaperSubmit() {
    if (!txt(paper.title)) return ElMessage.warning('请填写论文标题')
    const outline = parseOutline(paper.outline)
    if (!outline) return ElMessage.warning('请先生成或填写提纲')
    syncPaperFromFormValues()
    busy.submit = true
    try {
      const payload: AnyObj = {
        title: paper.title,
        studentName: paper.studentName,
        major: paper.major,
        requires: paper.requires,
        word_count: paper.wordCount,
        wxnum: paper.wxnum,
        codetype: paper.codetype,
        wxquote: paper.wxquote,
        language: paper.language,
        wxtype: paper.wxtype,
        three_level: paper.threeLevel ? 1 : 0,
        outline,
        ktbg: paper.ktbg ? 1 : 0,
        rws: paper.rws ? 1 : 0,
        jiangchong: paper.jiangchong ? 1 : 0
      }
      if (txt(paper.recordId)) payload.record_id = txt(paper.recordId)
      if (normalizeTemplateId(paper.templateId))
        payload.template_id = normalizeTemplateId(paper.templateId)
      payload.selftemp = paper.templateType === 'private' ? 1 : 0
      if (paper.literatures.length > 0) {
        payload.literatures = paper.literatures
        payload.wenxianlist = paper.literatures
      }
      if (paper.galleryResources.length > 0) {
        payload.gallery_resources = paper.galleryResources
      }
      const data = await submitAdzsPaper(payload)
      panelText.value = fmtAny(data)
      ElMessage.success(`涓嬪崟鎴愬姛 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadPaperOrders()])
    } finally {
      busy.submit = false
    }
  }

  async function onKaitiOutline() {
    if (!txt(kaiti.title)) return ElMessage.warning('请填写开题标题')
    if (!kaiti.templateId) return ElMessage.warning('璇烽€夋嫨妯℃澘')
    busy.kaitiOutline = true
    try {
      const data = await generateAdzsKaitiOutline({
        title: kaiti.title,
        template_id: kaiti.templateId,
        wxnum: kaiti.wxnum
      })
      const outline = findOutline(data)
      if (outline != null) kaiti.outline = outlineToEditableText(outline)
      panelText.value = fmtAny(data)
      ElMessage.success('开题提纲生成完成')
    } finally {
      busy.kaitiOutline = false
    }
  }

  async function onKaitiSubmit() {
    if (!txt(kaiti.title)) return ElMessage.warning('请填写开题标题')
    if (!kaiti.templateId) return ElMessage.warning('璇烽€夋嫨妯℃澘')
    const outline = parseOutline(kaiti.outline)
    if (!outline) return ElMessage.warning('请先生成或填写提纲')
    busy.kaitiSubmit = true
    try {
      const data = await submitAdzsKaiti({
        title: kaiti.title,
        template_id: kaiti.templateId,
        outline,
        wxnum: kaiti.wxnum
      })
      panelText.value = fmtAny(data)
      ElMessage.success(`涓嬪崟鎴愬姛 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadActionOrders()])
    } finally {
      busy.kaitiSubmit = false
    }
  }

  async function onRwsOutline() {
    if (!txt(rws.title)) return ElMessage.warning('璇峰～鍐欎换鍔′功鏍囬')
    if (!rws.templateId) return ElMessage.warning('璇烽€夋嫨妯℃澘')
    busy.rwsOutline = true
    try {
      const data = await generateAdzsRwsOutline({
        title: rws.title,
        template_id: rws.templateId,
        wxnum: rws.wxnum
      })
      const outline = findOutline(data)
      if (outline != null) rws.outline = outlineToEditableText(outline)
      panelText.value = fmtAny(data)
      ElMessage.success('任务书提纲生成完成')
    } finally {
      busy.rwsOutline = false
    }
  }

  async function onRwsSubmit() {
    if (!txt(rws.title)) return ElMessage.warning('璇峰～鍐欎换鍔′功鏍囬')
    if (!rws.templateId) return ElMessage.warning('璇烽€夋嫨妯℃澘')
    const outline = parseOutline(rws.outline)
    if (!outline) return ElMessage.warning('请先生成或填写提纲')
    busy.rwsSubmit = true
    try {
      const data = await submitAdzsRws({
        title: rws.title,
        template_id: rws.templateId,
        outline,
        wxnum: rws.wxnum
      })
      panelText.value = fmtAny(data)
      ElMessage.success(`涓嬪崟鎴愬姛 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadActionOrders()])
    } finally {
      busy.rwsSubmit = false
    }
  }

  async function onSxSubmit() {
    if (!txt(sx.title)) return ElMessage.warning('请填写实习报告标题')
    if (!sx.templateId) return ElMessage.warning('璇烽€夋嫨妯℃澘')
    const outline = parseOutline(sx.outline)
    if (!outline) return ElMessage.warning('请填写实习报告大纲')
    busy.sxSubmit = true
    try {
      const data = await submitAdzsSx({
        title: sx.title,
        template_id: sx.templateId,
        outline,
        wxnum: sx.wxnum
      })
      panelText.value = fmtAny(data)
      ElMessage.success(`涓嬪崟鎴愬姛 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadActionOrders()])
    } finally {
      busy.sxSubmit = false
    }
  }

  async function onSxrzSubmit() {
    if (!txt(sxrz.company)) return ElMessage.warning('请填写单位名称')
    if (!txt(sxrz.unit)) return ElMessage.warning('请填写岗位名称')
    if (!txt(sxrz.rztype)) return ElMessage.warning('请填写日志类型')
    const outline = parseOutline(sxrz.outline)
    if (!outline) return ElMessage.warning('请填写日志大纲')
    busy.sxrzSubmit = true
    try {
      const data = await submitAdzsSxrz({
        title: sxrz.title,
        company: sxrz.company,
        unit: sxrz.unit,
        rztype: sxrz.rztype,
        num: sxrz.days,
        everynum: sxrz.wordsPerDay,
        textnum: sxrz.totalWords,
        outline
      })
      panelText.value = fmtAny(data)
      ElMessage.success(`涓嬪崟鎴愬姛 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadActionOrders()])
    } finally {
      busy.sxrzSubmit = false
    }
  }

  async function onPptOutline() {
    if (!txt(ppt.title, ppt.topic)) return ElMessage.warning('请先填写PPT主题')
    busy.pptOutline = true
    try {
      const data = await generateAdzsPptOutline({
        title: txt(ppt.title, ppt.topic),
        chapter_count: Number(ppt.chapterCount || 6),
        section_range: txt(ppt.sectionRange) || '3-6'
      })
      const outline = firstObj(toObj(data).outline, toObj(data).outline_content, findOutline(data))
      if (outline != null) {
        ppt.outline = outlineToEditableText(outline)
      }
      panelText.value = fmtAny(data)
      ElMessage.success('PPT大纲生成完成')
    } finally {
      busy.pptOutline = false
    }
  }

  async function onPptSubmit() {
    if (!txt(ppt.templateId)) return ElMessage.warning('请选择PPT模板')
    if (!txt(ppt.title, ppt.topic, ppt.outline))
      return ElMessage.warning('请至少填写标题、主题或内容中的一项')
    busy.pptSubmit = true
    try {
      const data = await submitAdzsPpt({
        title: ppt.title,
        topic: ppt.topic,
        outline: parseOutline(ppt.outline) ?? ppt.outline,
        outline_content: ppt.outline,
        chapter_count: Number(ppt.chapterCount || 6),
        section_range: txt(ppt.sectionRange) || '3-6',
        template_id: ppt.templateId
      })
      panelText.value = fmtAny(data)
      ElMessage.success(`下单成功 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadPptOrders()])
    } finally {
      busy.pptSubmit = false
    }
  }

  async function onToolLiterature() {
    if (!txt(tools.keyword, tools.content)) return ElMessage.warning('请先填写关键词或内容')
    busy.toolLiterature = true
    try {
      const data = await runAdzsToolLiterature({
        keyword: tools.keyword,
        keywords: tools.keyword,
        type: tools.referenceType,
        referenceType: tools.referenceType,
        content: tools.content
      })
      panelText.value = fmtAny(data)
      ElMessage.success('文献获取任务已提交')
      } finally {
      busy.toolLiterature = false
    }
  }

  async function onToolRewrite() {
    if (!txt(tools.content)) return ElMessage.warning('请输入改写内容')
    busy.toolRewrite = true
    try {
      const data = await runAdzsToolRewrite({
        keyword: tools.keyword,
        sourceText: tools.content,
        content: tools.content,
        rewriteType: tools.rewriteType,
        referenceType: tools.referenceType
      })
      panelText.value = fmtAny(data)
      ElMessage.success('改写任务已提交')
    } finally {
      busy.toolRewrite = false
    }
  }

  async function onToolIllustration() {
    if (!txt(tools.content)) return ElMessage.warning('请输入配图描述内容')
    busy.toolIllustration = true
    try {
      const data = await runAdzsToolIllustration({
        keyword: tools.keyword,
        content: tools.content,
        matchType: tools.matchType
      })
      panelText.value = fmtAny(data)
      ElMessage.success('配图任务已提交')
    } finally {
      busy.toolIllustration = false
    }
  }

  async function onToolChart() {
    if (!txt(tools.content)) return ElMessage.warning('请输入图表描述内容')
    busy.toolChart = true
    try {
      const data = await runAdzsToolChart({
        keyword: tools.keyword,
        content: tools.content,
        chartType: tools.chartType,
        chart_type: tools.chartType,
        enableReferences: tools.enableReferences ? 1 : 0,
        enableOnlineData: tools.enableOnlineData ? 1 : 0
      })
      panelText.value = fmtAny(data)
      ElMessage.success('图表任务已提交')
    } finally {
      busy.toolChart = false
    }
  }

  async function onToolOutline() {
    const topic = txt(tools.outlineTopic, tools.keyword, tools.content)
    if (!topic) return ElMessage.warning('请先填写论文主题')
    busy.toolOutline = true
    try {
      const data = await runAdzsToolOutline({
        topic,
        field: txt(tools.outlineField) || '人文社科',
        useThirdLevel: tools.outlineUseThirdLevel ? 1 : 0
      })
      const outline = firstObj(toObj(data).outline, toObj(data).outline_content, findOutline(data))
      tools.outlineResult = outlineToEditableText(outline)
      panelText.value = fmtAny(data)
      ElMessage.success('大纲生成成功')
      return data
    } finally {
      busy.toolOutline = false
    }
  }

  async function onAigcEstimate() {
    if (!txt(aigc.content)) return ElMessage.warning('请输入内容')
    busy.aigcEstimate = true
    try {
      const data = await estimateAdzsAigc({ content: aigc.content })
      aigcEstimate.value = toObj(data)
      panelText.value = fmtAny(data)
      ElMessage.success('估算完成')
    } finally {
      busy.aigcEstimate = false
    }
  }

  async function onAigcSubmit() {
    if (!txt(aigc.content)) return ElMessage.warning('请输入内容')
    busy.aigcSubmit = true
    try {
      const data = await submitAdzsAigc({ title: aigc.title, content: aigc.content })
      panelText.value = fmtAny(data)
      ElMessage.success(`下单成功 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadCheckOrders()])
    } finally {
      busy.aigcSubmit = false
    }
  }

  function clearCheckWordcount() {
    aigc.wordCount = 0
    aigc.orderAmount = 0
  }

  function updateCheckPrice(wordCount: number) {
    const safeWords = Math.max(0, Number(wordCount || 0))
    aigc.wordCount = safeWords
    const thousandWords = safeWords > 0 ? Math.ceil(safeWords / 1000) : 0
    aigc.orderAmount = Number((thousandWords * Number(price('adreduceaigc') || 0)).toFixed(2))
  }

  function onCheckMainFileChange(file: File | null) {
    aigc.file = file
    clearCheckWordcount()
  }

  function onCheckReportFileChange(file: File | null) {
    aigc.reportFile = file
  }

  function onCheckTypeChange(type: string) {
    aigc.type = txt(type) || 'full'
    if (aigc.type === 'full') aigc.reportFile = null
  }

  async function onCheckWordcount() {
    if (!aigc.file) return ElMessage.warning('请先上传待降重文档（.docx）')
    busy.checkWordcount = true
    try {
      const data = await uploadAdzsCheckWordcount(aigc.file)
      panelText.value = fmtAny(data)
      const parsed = toObj(data)
      const count = toInt(
        firstObj(
          parsed.wordCount,
          toObj(parsed.data).wordCount,
          toObj(parsed.data).wordcount,
          parsed.wordcount
        ),
        0
      )
      if (count <= 0) {
        ElMessage.warning('未解析到有效字数，请检查文件后重试')
        clearCheckWordcount()
        return
      }
      updateCheckPrice(count)
      ElMessage.success('字数检测完成')
    } finally {
      busy.checkWordcount = false
    }
  }

  async function onCheckSubmit() {
    if (!aigc.file) return ElMessage.warning('请先上传待降重文档（.docx）')
    if (aigc.type !== 'full' && !aigc.reportFile) {
      return ElMessage.warning('当前降重类型需要上传检测报告（.zip）')
    }
    busy.checkSubmit = true
    try {
      const data = await submitAdzsCheckOrder({
        file: aigc.file,
        reportFile: aigc.reportFile,
        type: txt(aigc.type) || 'full',
        level: txt(aigc.level) || 'normal',
        wordCount: aigc.wordCount > 0 ? aigc.wordCount : undefined
      })
      panelText.value = fmtAny(data)
      ElMessage.success(`下单成功 ${txt(toObj(data).orderId, toObj(toObj(data).data).orderId)}`)
      await Promise.all([loadPrice(), loadCheckOrders()])
    } finally {
      busy.checkSubmit = false
    }
  }

  function normalizeOrderScene(input: unknown, fallback: OrderScene) {
    const s = key(input)
    if (s === 'paper' || s === 'kaiti' || s === 'rws' || s === 'sx' || s === 'sxrz') return s
    if (s === 'aigc' || s === 'check') return 'check'
    if (s === 'ppt') return 'ppt'
    if (s === 'action') return 'action'
    return fallback
  }

  async function loadOrderState(state: OrderState) {
    state.loading = true
    try {
      const params = {
        page: state.pager.page,
        size: state.pager.size,
        keyword: state.query.keyword || undefined,
        status: state.query.status || undefined
      }
      let data
      if (state.scene === 'paper') data = await fetchAdzsPaperOrders(params)
      else if (state.scene === 'ppt') data = await fetchAdzsPptOrders(params)
      else if (state.scene === 'action') {
        const actionScene = txt(state.query.actiontype) || 'action'
        data = await fetchAdzsList({ ...params, scene: actionScene as AdzsScene })
      }
      else data = await fetchAdzsCheckOrders(params)

      state.list = (Array.isArray(data.list) ? data.list : []).map((row: AdzsOrderItem) => ({
        ...row,
        scene:
          txt(row.scene) ||
          (state.scene === 'check'
            ? 'aigc'
            : state.scene === 'action'
              ? txt(state.query.actiontype) || 'action'
              : state.scene)
      }))
      state.pager.total = Number(data.total || 0)
      state.pager.page = Number(data.page || state.pager.page)
      state.pager.size = Number(data.size || state.pager.size)
    } finally {
      state.loading = false
    }
  }

  async function loadPaperOrders() {
    await loadOrderState(paperOrders)
  }
  async function loadPptOrders() {
    await loadOrderState(pptOrders)
  }
  async function loadActionOrders() {
    await loadOrderState(actionOrders)
  }
  async function loadCheckOrders() {
    await loadOrderState(checkOrders)
  }

  function searchPaperOrders() {
    paperOrders.pager.page = 1
    void loadPaperOrders()
  }
  function searchPptOrders() {
    pptOrders.pager.page = 1
    void loadPptOrders()
  }
  function searchActionOrders() {
    actionOrders.pager.page = 1
    void loadActionOrders()
  }
  function searchCheckOrders() {
    checkOrders.pager.page = 1
    void loadCheckOrders()
  }

  function resetPaperOrders() {
    paperOrders.query.keyword = ''
    paperOrders.query.status = ''
    paperOrders.pager.page = 1
    void loadPaperOrders()
  }
  function resetPptOrders() {
    pptOrders.query.keyword = ''
    pptOrders.query.status = ''
    pptOrders.pager.page = 1
    void loadPptOrders()
  }
  function resetActionOrders() {
    actionOrders.query.keyword = ''
    actionOrders.query.status = ''
    actionOrders.query.actiontype = ''
    actionOrders.pager.page = 1
    void loadActionOrders()
  }
  function resetCheckOrders() {
    checkOrders.query.keyword = ''
    checkOrders.query.status = ''
    checkOrders.pager.page = 1
    void loadCheckOrders()
  }

  function onPaperOrderSizeChange() {
    paperOrders.pager.page = 1
    void loadPaperOrders()
  }
  function onPptOrderSizeChange() {
    pptOrders.pager.page = 1
    void loadPptOrders()
  }
  function onActionOrderSizeChange() {
    actionOrders.pager.page = 1
    void loadActionOrders()
  }
  function onCheckOrderSizeChange() {
    checkOrders.pager.page = 1
    void loadCheckOrders()
  }

  async function syncOrder(row: AdzsOrderItem, fallbackScene: OrderScene) {
    const orderId = txt(row.orderId)
    if (!orderId) return ElMessage.warning('订单号为空')
    syncing.value = orderId
    try {
      const scene = normalizeOrderScene(row.scene, fallbackScene)
      const apiScene = (scene === 'check' ? 'check' : scene) as AdzsScene
      const data = await fetchAdzsStatus(orderId, apiScene)
      panelText.value = fmtAny(data)
      ElMessage.success(`同步完成: ${txt(toObj(data).status, toObj(toObj(data).data).status) || '-'}`)
      await refreshOrderTab(fallbackScene)
    } finally {
      syncing.value = ''
    }
  }

  async function downloadOrder(row: AdzsOrderItem, fallbackScene: OrderScene) {
    const orderId = txt(row.orderId)
    if (!orderId) return ElMessage.warning('订单号为空')
    downloading.value = orderId
    try {
      const scene = normalizeOrderScene(row.scene, fallbackScene)
      const apiScene = (scene === 'check' ? 'check' : scene) as AdzsScene
      const data = await fetchAdzsDownload(orderId, apiScene)
      panelText.value = fmtAny(data)
      const url = findDownloadUrl(data)
      if (!url) {
        ElMessage.warning('未获取到下载地址')
        return
      }
      window.open(url, '_blank')
      ElMessage.success('下载地址已打开')
    } finally {
      downloading.value = ''
    }
  }

  async function onPptPreview(row: AdzsOrderItem) {
    const orderId = txt(row.orderId)
    if (!orderId) return ElMessage.warning('订单号为空')
    syncing.value = orderId
    try {
      const data = await fetchAdzsPptPreview(orderId)
      panelText.value = fmtAny(data)
      const url = findPreviewUrl(data)
      if (!url) {
        ElMessage.warning('未获取到预览地址')
        return
      }
      window.open(url, '_blank')
      ElMessage.success('预览地址已打开')
    } finally {
      syncing.value = ''
    }
  }

  async function refreshOrderTab(scene: OrderScene) {
    if (scene === 'paper') return loadPaperOrders()
    if (scene === 'ppt') return loadPptOrders()
    if (scene === 'action') return loadActionOrders()
    return loadCheckOrders()
  }

  function normalizeAutodocRow(row: AnyObj) {
    return {
      ...row,
      id: txt(row.id, row.template_id, row.templateId),
      name: txt(row.name, row.template_name, row.title),
      title: txt(row.title, row.name, row.template_name),
      avt: txt(row.avt, row.collegelogo, row.cover, row.image, row.url),
      create_time: txt(row.create_time, row.created_at, row.createTime, row.updated_at, row.update_time),
      updated_at: txt(row.updated_at, row.update_time, row.updatedAt, row.create_time),
      status: toInt(firstObj(row.status, row.zt), 1),
      zt: toInt(firstObj(row.zt, row.status), 1)
    }
  }

  async function loadAutodocList() {
    busy.autodocList = true
    try {
      const data = await fetchAdzsAutodocList({
        page: autodocPager.page,
        size: autodocPager.size,
        keyword: autodocQuery.keyword || undefined
      })
      const rows = findRows(data).map(normalizeAutodocRow)
      autodocRows.value = rows
      autodocPager.total = Number(toObj(data).total || rows.length || 0)
      autodocPager.page = Number(toObj(data).page || autodocPager.page)
      autodocPager.size = Number(toObj(data).size || autodocPager.size)
    } finally {
      busy.autodocList = false
    }
  }

  function searchAutodoc() {
    autodocPager.page = 1
    void loadAutodocList()
  }

  function resetAutodocQuery() {
    autodocQuery.keyword = ''
    autodocPager.page = 1
    void loadAutodocList()
  }

  function onAutodocSizeChange() {
    autodocPager.page = 1
    void loadAutodocList()
  }

  async function onAutodocCreate() {
    if (!txt(autodocForm.name)) return ElMessage.warning('请填写模板名称')
    busy.autodocCreate = true
    try {
      const payload: AnyObj = {
        name: autodocForm.name,
        title: autodocForm.title,
        description: autodocForm.description
      }
      if (txt(autodocForm.configText)) {
        try {
          payload.config = JSON.parse(autodocForm.configText)
        } catch {
          payload.config = autodocForm.configText
        }
      }
      const data = await createAdzsAutodoc(payload)
      panelText.value = fmtAny(data)
      ElMessage.success(`模板创建成功 ${txt(toObj(data).templateId, toObj(toObj(data).data).templateId)}`)
      await loadAutodocList()
    } finally {
      busy.autodocCreate = false
    }
  }

  function resetAutodocForm() {
    autodocForm.name = ''
    autodocForm.title = ''
    autodocForm.description = ''
    autodocForm.configText = ''
  }

  async function showAutodocDetail(row: AnyObj) {
    const templateId = txt(row.id, row.template_id, row.templateId)
    if (!templateId) return ElMessage.warning('模板ID为空')
    busy.autodocDetail = true
    try {
      const data = await fetchAdzsAutodocDetail(templateId)
      panelText.value = fmtAny(data)
      autodocDetailText.value = fmtAny(data)
      autodocDetailVisible.value = true
    } finally {
      busy.autodocDetail = false
    }
  }

  async function removeAutodoc(row: AnyObj) {
    const templateId = txt(row.id, row.template_id, row.templateId)
    if (!templateId) return ElMessage.warning('模板ID为空')
    await ElMessageBox.confirm(`确认删除模板 ${templateId} 吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    busy.autodocDelete = true
    try {
      const data = await deleteAdzsAutodoc(templateId)
      panelText.value = fmtAny(data)
      ElMessage.success('模板已删除')
      await loadAutodocList()
    } finally {
      busy.autodocDelete = false
    }
  }

  async function onAutodocStatusChange(row: AnyObj, enabled: boolean) {
    const templateId = txt(row.id, row.template_id, row.templateId)
    if (!templateId) return ElMessage.warning('模板ID为空')
    busy.autodocStatus = true
    try {
      const data = await changeAdzsAutodocStatus(templateId, enabled ? 1 : 0)
      panelText.value = fmtAny(data)
      row.status = enabled ? 1 : 0
      row.zt = enabled ? 1 : 0
      ElMessage.success('模板状态已更新')
    } finally {
      busy.autodocStatus = false
    }
  }

  async function loadTabData(tab: string, force = false) {
    const tabKey = txt(tab)
    if (!tabKey) return
    if (!force && loadedTabs.has(tabKey)) return

    if (tabKey === 'writeCenter') {
      await Promise.all([loadPaperServices(), loadPaperFormFields(), loadPaperTemplates(false)])
    } else if (tabKey === 'ppt') {
      await loadPptTpl()
    } else if (tabKey === 'check') {
      try {
        aigcInfo.value = toObj(await fetchAdzsAigcConfig())
      } catch {
        aigcInfo.value = {}
      }
    } else if (tabKey === 'autodocList') {
      await loadAutodocList()
    } else if (tabKey === 'orderPaper') {
      await loadPaperOrders()
    } else if (tabKey === 'orderPpt') {
      await loadPptOrders()
    } else if (tabKey === 'orderAction') {
      await loadActionOrders()
    } else if (tabKey === 'orderCheck') {
      await loadCheckOrders()
    }

    loadedTabs.add(tabKey)
  }

  watch(
    paperFormValues,
    () => {
      syncPaperFromFormValues()
    },
    { deep: true }
  )

  watch(
    () => paper.templateType,
    (v) => {
      paper.selftemp = key(v) === 'private' ? 1 : 0
    }
  )

  watch(
    activeTab,
    (tab) => {
      void loadTabData(tab)
    },
    { flush: 'post' }
  )

  const store: AdzsPageStore = {
    activeTab,
    writeTab,
    writeCenterStep,
    loading,
    busy,
    panelText,
    health,
    balance,
    prices,
    paperServiceRows,
    aigcInfo,
    aigcEstimate,
    syncing,
    downloading,
    paper,
    paperTitleSuggestOpen,
    paperTitleSuggest,
    paperTitleSuggestions,
    paperFormLoading,
    paperFormFields,
    paperFormValues,
    paperTemplateLoading,
    paperTemplates,
    paperTemplateQuery,
    paperLiteratureLoading,
    paperLiteratureRows,
    kaiti,
    rws,
    sx,
    sxrz,
    tools,
    aigc,
    ppt,
    autodocForm,
    autodocRows,
    autodocQuery,
    autodocPager,
    paperOrders,
    pptOrders,
    actionOrders,
    checkOrders,
    paperPrice,
    txt,
    money,
    price,
    fmtAny,
    tplLabel,
    sceneName,
    loadHealth,
    loadPrice,
    loadPaperServices,
    loadPaperFormFields,
    loadPaperTemplates,
    loadKaitiTpl,
    loadRwsTpl,
    loadSxTpl,
    loadPptTpl,
    onPptTemplatePageChange,
    onTitle,
    togglePaperTitleSuggest,
    usePaperTitle,
    setWriteCenterStep,
    setPaperFormField,
    syncPaperFromFormValues,
    setPaperGalleryResources,
    setPaperLiteratures,
    loadPaperLiteratures,
    pickPaperLiteraturesFromRows,
    switchPaperTemplateType,
    searchPaperTemplates,
    onPaperTemplatePageChange,
    selectPaperTemplate,
    onPaperOutline,
    onPaperSubmit,
    onKaitiOutline,
    onKaitiSubmit,
    onRwsOutline,
    onRwsSubmit,
    onSxSubmit,
    onSxrzSubmit,
    onPptOutline,
    onPptSubmit,
    onToolLiterature,
    onToolRewrite,
    onToolIllustration,
    onToolChart,
    onToolOutline,
    onAigcEstimate,
    onAigcSubmit,
    onCheckMainFileChange,
    onCheckReportFileChange,
    onCheckTypeChange,
    onCheckWordcount,
    onCheckSubmit,
    loadPaperOrders,
    loadPptOrders,
    loadActionOrders,
    loadCheckOrders,
    searchPaperOrders,
    searchPptOrders,
    searchActionOrders,
    searchCheckOrders,
    resetPaperOrders,
    resetPptOrders,
    resetActionOrders,
    resetCheckOrders,
    onPaperOrderSizeChange,
    onPptOrderSizeChange,
    onActionOrderSizeChange,
    onCheckOrderSizeChange,
    syncOrder,
    onPptPreview,
    downloadOrder,
    loadAutodocList,
    searchAutodoc,
    resetAutodocQuery,
    onAutodocSizeChange,
    onAutodocCreate,
    resetAutodocForm,
    showAutodocDetail,
    removeAutodoc,
    onAutodocStatusChange
  }

  provide(adzsStoreKey, store)

  onMounted(async () => {
    loading.value = true
    try {
      await Promise.all([loadPrice(), loadTabData('writeCenter', true)])
      if (activeTab.value !== 'writeCenter') {
        await loadTabData(activeTab.value, true)
      }
    } finally {
      loading.value = false
    }
  })
</script>

<style scoped lang="scss">
  .adzs-page {
    .mb12 {
      margin-bottom: 12px;
    }
    .row-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }
    .head-tip {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }
    .muted {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }
    .detail-pre {
      white-space: pre-wrap;
      word-break: break-all;
      font-size: 12px;
      line-height: 1.55;
      margin: 0;
    }
  }
</style>

