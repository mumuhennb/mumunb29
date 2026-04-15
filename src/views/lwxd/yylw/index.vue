<template>
  <div class="yylw-page flex flex-col gap-4 pb-5" v-loading="loading">
    <ElTabs v-model="activeTab">
      <ElTabPane label="论文写作" name="paper"><TabPaper /></ElTabPane>
      <ElTabPane label="智能降重" name="dedup"><TabDedup /></ElTabPane>
      <ElTabPane label="论文排版" name="format"><TabFormat /></ElTabPane>
      <ElTabPane label="任务书" name="taskbook"><TabTaskbook /></ElTabPane>
      <ElTabPane label="开题报告" name="proposal"><TabProposal /></ElTabPane>
      <ElTabPane label="文献综述" name="literature"><TabLiterature /></ElTabPane>
      <ElTabPane label="答辩PPT" name="ppt"><TabPpt /></ElTabPane>
      <ElTabPane label="论文管理" name="manager"><TabManager /></ElTabPane>
    </ElTabs>

    <ElCard shadow="never" class="list-card">
      <template #header>
        <div class="card-header">
          <h3 class="card-title">任务列表</h3>
          <ElTag type="success" effect="light">共 {{ pagination.total }} 条</ElTag>
        </div>
      </template>

      <ElForm inline class="query-form">
        <ElFormItem label="类型">
          <ElSelect v-model="query.taskType" clearable style="width: 190px">
            <ElOption
              v-for="item in taskTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="状态">
          <ElInput v-model.trim="query.status" clearable style="width: 150px" />
        </ElFormItem>
        <ElFormItem label="关键词">
          <ElInput v-model.trim="query.keyword" clearable style="width: 220px" />
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton>
            <ElButton :icon="RefreshLeft" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>

      <ElTable :data="list" border stripe empty-text="暂无任务数据" max-height="560">
        <ElTableColumn type="index" label="#" width="58" />
        <ElTableColumn label="操作" width="420" align="center">
          <template #default="{ row }">
            <ElSpace wrap>
              <ElButton
                link
                type="primary"
                :loading="syncingId === Number(row.id)"
                @click="handleSyncStatus(row)"
              >
                同步
              </ElButton>
              <ElDropdown
                v-if="isPaperTask(row)"
                @command="(cmd: string) => handleTaskListAddonCommand(row, cmd)"
              >
                <ElButton link type="warning">附加操作</ElButton>
                <template #dropdown>
                  <ElDropdownMenu>
                    <ElDropdownItem command="genTaskbook">生成任务书</ElDropdownItem>
                    <ElDropdownItem command="taskbookStatus">任务书状态</ElDropdownItem>
                    <ElDropdownItem command="dlTaskbook">下载任务书</ElDropdownItem>
                    <ElDropdownItem divided command="genProposal">生成开题</ElDropdownItem>
                    <ElDropdownItem command="proposalStatus">开题状态</ElDropdownItem>
                    <ElDropdownItem command="dlProposal">下载开题</ElDropdownItem>
                  </ElDropdownMenu>
                </template>
              </ElDropdown>
              <ElButton link type="primary" @click="handleOpenDetail(row)">详情</ElButton>
              <ElButton link type="success" @click="handleDownload(row)">
                {{ downloadButtonText(row) }}
              </ElButton>
              <ElButton link type="danger" @click="handleDelete(row)">删除</ElButton>
            </ElSpace>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="id" label="ID" width="86" />
        <ElTableColumn v-if="isAdminUser" prop="uid" label="UID" width="86" />
        <ElTableColumn prop="taskId" label="任务ID" min-width="220" show-overflow-tooltip />
        <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
        <ElTableColumn label="类型" width="150" align="center">
          <template #default="{ row }">
            <ElTag effect="light">{{ taskTypeLabel(String(row.taskType || '')) }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="费用" width="96" align="right">
          <template #default="{ row }">{{ formatMoney(row.finalPrice) }}</template>
        </ElTableColumn>
        <ElTableColumn label="状态" width="120" align="center">
          <template #default="{ row }">
            <ElTag :type="statusTagType(row.status)">{{ statusText(row.status) }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="进度" width="96" align="center">
          <template #default="{ row }">{{ Number(row.progress || 0) }}%</template>
        </ElTableColumn>
        <ElTableColumn prop="message" label="状态信息" min-width="200" show-overflow-tooltip />
        <ElTableColumn prop="createdAt" label="创建时间" width="170" />
      </ElTable>

      <div class="pager-wrap">
        <ElPagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          background
          layout="sizes, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          @current-change="handleCurrentChange"
          @size-change="handleSizeChange"
        />
      </div>
    </ElCard>

    <ElDrawer v-model="detailDrawerVisible" title="任务详情" size="48%">
      <pre class="detail-json">{{ detailJsonText }}</pre>
    </ElDrawer>
  </div>
</template>

<script setup lang="ts">
  import axios from 'axios'
  import { computed, onMounted, provide, reactive, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { RefreshLeft, Search } from '@element-plus/icons-vue'
  import {
    createYylwTemplate,
    deleteYylwTask,
    deleteYylwTemplate,
    deleteYylwTemplateCover,
    fetchYylwDetail,
    fetchYylwFormatTemplates,
    fetchYylwHistory,
    fetchYylwListPage,
    fetchYylwPaperAddonStatus,
    fetchYylwPaperManagementList,
    fetchYylwPrice,
    fetchYylwPptTemplates,
    fetchYylwTemplateDetail,
    fetchYylwTemplateList,
    generateYylwOutline,
    generateYylwPaperAddon,
    generateYylwPpt,
    generateYylwTitles,
    parseYylwProposal,
    parseYylwTemplateFormat,
    parseYylwWordCount,
    queryYylwStatus,
    searchYylwLiterature,
    submitYylwFormat,
    submitYylwLiterature,
    submitYylwPaper,
    submitYylwPolish,
    submitYylwPolishDocument,
    submitYylwPpt,
    submitYylwProposal,
    submitYylwProposalFile,
    submitYylwRewrite,
    submitYylwRewriteDocument,
    submitYylwTaskbook,
    submitYylwTaskbookFile,
    type YylwOrderItem,
    updateYylwPptOutline,
    updateYylwTemplate,
    uploadYylwTemplateCover
  } from '@/api/lwxd/yylwapi'
  import { useUserStore } from '@/store/modules/user'

  import { yylwStoreKey, type YylwPageStore } from './store'
  import TabDedup from './tabs/TabDedup.vue'
  import TabFormat from './tabs/TabFormat.vue'
  import TabLiterature from './tabs/TabLiterature.vue'
  import TabManager from './tabs/TabManager.vue'
  import TabPaper from './tabs/TabPaper.vue'
  import TabPpt from './tabs/TabPpt.vue'
  import TabProposal from './tabs/TabProposal.vue'
  import TabTaskbook from './tabs/TabTaskbook.vue'

  defineOptions({ name: 'LwxdYylw' })

  const taskTypeOptions = [
    { label: '论文生成', value: 'paper' },
    { label: '改写', value: 'rewrite' },
    { label: '润色', value: 'polish' },
    { label: '任务书', value: 'taskbook' },
    { label: '开题报告', value: 'proposal' },
    { label: '论文排版', value: 'format' },
    { label: '文献综述', value: 'literature_review' },
    { label: '答辩PPT', value: 'ppt' }
  ]

  const loading = ref(false)
  const submitting = ref(false)
  const syncingId = ref(0)
  const activeTab = ref('paper')
  const dedupMode = ref<'rewrite' | 'polish' | 'tools'>('rewrite')
  const detailDrawerVisible = ref(false)

  const list = ref<YylwOrderItem[]>([])
  const detailData = ref<Record<string, any>>({})

  const formatTemplates = ref<any[]>([])
  const pptTemplates = ref<any[]>([])
  const templateListCache = ref<any[]>([])

  const literatureSearchText = ref('')
  const paperTitleSuggestions = ref<string[]>([])
  const paperOutlineText = ref('')
  const toolResultText = ref('')
  const historyType = ref('paper')
  const historyResultText = ref('')
  const paperMgmtResultText = ref('')
  const templateResultText = ref('')
  const userStore = useUserStore()

  const uploadFiles = reactive<Record<string, File | null>>({
    rewrite: null,
    polish: null,
    taskbook: null,
    proposal: null,
    format: null,
    ppt: null,
    toolWordCount: null,
    toolProposal: null,
    templateCover: null,
    templateFormat: null
  })

  const priceInfo = reactive<{ balance: number; userRate: number; priceConfig: any[] }>({
    balance: 0,
    userRate: 1,
    priceConfig: []
  })
  const query = reactive({ taskType: '', status: '', keyword: '' })
  const pagination = reactive({ current: 1, size: 10, total: 0 })

  const paperForm = reactive({
    title: '',
    subject_type: 'auto',
    sub_category: '',
    word_count: 6000,
    major: '',
    requirements: '',
    custom_outline: '',
    enable_chart: true,
    enable_table: true,
    enable_appendix: false,
    enable_citation: false,
    custom_references: '',
    generate_task_book: false,
    generate_proposal: false,
    reduce_aigc: false,
    template_config: null as Record<string, any> | null
  })

  const rewriteForm = reactive({
    title: '',
    mode: 'text',
    text: '',
    word_count: 3000,
    rewrite_mode: 'duplicate',
    platform: 'cnki'
  })

  const polishForm = reactive({
    title: '',
    mode: 'text',
    text: '',
    word_count: 3000,
    requirements: ''
  })

  const taskbookForm = reactive({
    mode: 'title',
    title: '',
    major: '',
    author_name: '',
    requirements: ''
  })
  const proposalForm = reactive({
    mode: 'title',
    title: '',
    major: '',
    author_name: '',
    requirements: ''
  })
  const formatForm = reactive({ title: '', template_id: '' })
  const literatureForm = reactive({
    title: '',
    keyword: '',
    word_count: 3000,
    requirements: '',
    selected_literature: [] as Record<string, any>[]
  })
  const pptForm = reactive({ title: '', template_id: '', task_id: '', outline: '[]' })
  const paperMgmtForm = reactive({ taskId: '', fileType: 'paper' })
  const templateForm = reactive({
    templateId: '',
    name: '',
    isPublic: false,
    configText: '{}'
  })

  const detailJsonText = computed(() => JSON.stringify(detailData.value || {}, null, 2))

  function formatMoney(value: unknown) {
    const n = Number(value || 0)
    return Number.isFinite(n) ? n.toFixed(2) : '0.00'
  }

  function safeStringify(value: unknown, maxChars = 120000) {
    const seen = new WeakSet<object>()
    const text = JSON.stringify(
      value,
      (key, val) => {
        if (typeof val === 'object' && val !== null) {
          if (seen.has(val)) return '[Circular]'
          seen.add(val)
        }
        if (key === 'config' || key === 'template_config') {
          if (typeof val === 'string' && val.length > 4000) {
            return `[omitted ${key}, length=${val.length}]`
          }
          if (val && typeof val === 'object') {
            return '[omitted large object]'
          }
        }
        if (typeof val === 'string' && val.length > 12000) {
          return `${val.slice(0, 12000)}...(truncated, length=${val.length})`
        }
        return val
      },
      2
    )
    if (!text) return ''
    if (text.length <= maxChars) return text
    return `${text.slice(0, maxChars)}\n...(truncated, total=${text.length})`
  }

  function compactTemplateItem(item: Record<string, any>) {
    return {
      id: String(item.id || item.template_id || ''),
      name: String(item.name || item.template_name || item.title || ''),
      is_public: item.is_public ?? item.isPublic ?? false,
      source: item.source || '',
      updated_at: item.updated_at || item.updatedAt || '',
      preview: item.preview || item.preview_url || '',
      has_config: item.config != null
    }
  }

  function taskTypeLabel(value: string) {
    return taskTypeOptions.find((item) => item.value === value)?.label || value || '-'
  }

  function statusTagType(status: unknown) {
    const s = String(status || '').toLowerCase()
    if (s.includes('completed') || s.includes('success')) return 'success'
    if (s.includes('failed') || s.includes('error')) return 'danger'
    if (s.includes('processing') || s.includes('running')) return 'warning'
    return 'info'
  }

  function statusText(status: unknown) {
    const s = String(status || '')
      .trim()
      .toLowerCase()
    if (!s) return '-'
    if (s === 'completed' || s === 'success') return '已完成'
    if (s === 'failed' || s === 'error') return '失败'
    if (s === 'processing' || s === 'running') return '处理中'
    if (s === 'pending' || s === 'queued') return '排队中'
    if (s === 'cancelled' || s === 'canceled') return '已取消'
    return String(status || '-')
  }

  const roleKeys = computed(() => {
    const roles = (userStore.getUserInfo as any)?.roles
    const values = Array.isArray(roles)
      ? roles
      : typeof roles === 'string'
        ? roles.split(/[,\s]+/)
        : []
    return values
      .map((item: unknown) =>
        String(item || '')
          .trim()
          .toUpperCase()
      )
      .filter(Boolean)
  })

  const isAdminUser = computed(
    () =>
      roleKeys.value.includes('R_SUPER') ||
      roleKeys.value.includes('R_ADMIN') ||
      roleKeys.value.includes('SUPER') ||
      roleKeys.value.includes('ADMIN') ||
      roleKeys.value.includes('超级管理员'.toUpperCase()) ||
      roleKeys.value.includes('管理员'.toUpperCase())
  )

  function rowTaskType(row: YylwOrderItem) {
    return String((row as any)?.taskType || (row as any)?.task_type || '')
      .trim()
      .toLowerCase()
  }

  function rowTaskId(row: YylwOrderItem) {
    return String((row as any)?.taskId || (row as any)?.task_id || '').trim()
  }

  function rowOrderId(row: YylwOrderItem) {
    const id = Number((row as any)?.id || 0)
    return Number.isFinite(id) && id > 0 ? id : 0
  }

  function isPaperTask(row: YylwOrderItem) {
    return rowTaskType(row) === 'paper'
  }

  function downloadButtonText(row: YylwOrderItem) {
    const type = rowTaskType(row)
    if (type === 'paper') return '下载论文'
    if (type === 'taskbook') return '下载任务书'
    if (type === 'proposal') return '下载开题'
    if (type === 'ppt') return '下载PPT'
    if (type === 'literature_review') return '下载综述'
    return '下载'
  }

  function parseFilenameFromDisposition(disposition: string) {
    const text = String(disposition || '').trim()
    if (!text) return ''
    const utf8 = text.match(/filename\*=UTF-8''([^;]+)/i)
    if (utf8?.[1]) {
      try {
        return decodeURIComponent(utf8[1])
      } catch {
        return utf8[1]
      }
    }
    const plain = text.match(/filename="?([^";]+)"?/i)
    return plain?.[1] || ''
  }

  function triggerBrowserDownload(blob: Blob, fileName: string) {
    const href = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = href
    link.download = fileName || 'download.docx'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(href)
  }

  async function downloadViaProxy(payload: Record<string, any>, fallbackFileName: string) {
    const token = String(userStore.accessToken || '')
    if (!token) {
      ElMessage.warning('登录已过期，请重新登录后下载')
      return false
    }

    const { VITE_API_URL, VITE_WITH_CREDENTIALS } = import.meta.env
    try {
      const resp = await axios.request<Blob>({
        url: '/api/lwxd/yylw/download/file',
        method: 'POST',
        baseURL: VITE_API_URL,
        withCredentials: VITE_WITH_CREDENTIALS === 'true',
        responseType: 'blob',
        headers: {
          Authorization: token,
          'Content-Type': 'application/json'
        },
        data: payload
      })

      const contentType = String(resp.headers?.['content-type'] || '')
      const blob = resp.data
      if (contentType.includes('application/json')) {
        const text = await blob.text()
        try {
          const json = JSON.parse(text || '{}')
          ElMessage.warning(String(json?.msg || '下载失败'))
        } catch {
          ElMessage.warning(text || '下载失败')
        }
        return false
      }

      const disposition = String(resp.headers?.['content-disposition'] || '')
      const fileName = parseFilenameFromDisposition(disposition) || fallbackFileName
      triggerBrowserDownload(blob, fileName)
      return true
    } catch (error: any) {
      const blob = error?.response?.data
      if (blob instanceof Blob) {
        const text = await blob.text().catch(() => '')
        if (text) {
          try {
            const json = JSON.parse(text)
            ElMessage.warning(String(json?.msg || '下载失败'))
            return false
          } catch {
            ElMessage.warning(text)
            return false
          }
        }
      }
      ElMessage.error(error?.message || '下载失败')
      return false
    }
  }

  function onFileChange(ev: Event, key: string) {
    const input = ev.target as HTMLInputElement
    uploadFiles[key] = input.files?.[0] || null
  }

  function clearUploadFile(key: string) {
    uploadFiles[key] = null
  }

  async function fetchList() {
    const data = await fetchYylwListPage({
      page: pagination.current,
      size: pagination.size,
      taskType: query.taskType || undefined,
      status: query.status || undefined,
      keyword: query.keyword || undefined
    })

    list.value = Array.isArray(data.list) ? data.list : []
    pagination.total = Number(data.total || 0)
    pagination.current = Number(data.page || 1)
    pagination.size = Number(data.size || 10)
  }

  function unwrapPayload<T = Record<string, any>>(payload: any): T {
    if (payload && typeof payload === 'object' && 'data' in payload) {
      return (payload.data ?? payload) as T
    }
    return (payload ?? {}) as T
  }

  async function refreshPriceInfo() {
    try {
      const data = unwrapPayload(await fetchYylwPrice())
      priceInfo.balance = Number(data?.balance ?? 0) || 0
      priceInfo.userRate = Number(data?.userRate ?? data?.addprice ?? 1) || 1
      priceInfo.priceConfig = Array.isArray(data?.priceConfig) ? data.priceConfig : []
    } catch {
      // keep previous values when price API fails
    }
  }

  async function refreshAll() {
    loading.value = true
    try {
      await Promise.all([fetchList(), refreshPriceInfo()])
    } finally {
      loading.value = false
    }
  }

  function resolveTaskTypeByTab(tab: string) {
    if (tab === 'dedup') {
      if (dedupMode.value === 'rewrite') return 'rewrite'
      if (dedupMode.value === 'polish') return 'polish'
      return ''
    }
    if (tab === 'paper') return 'paper'
    if (tab === 'taskbook') return 'taskbook'
    if (tab === 'proposal') return 'proposal'
    if (tab === 'format') return 'format'
    if (tab === 'literature') return 'literature_review'
    if (tab === 'ppt') return 'ppt'
    return ''
  }

  async function focusTaskListByType(taskType: string) {
    query.taskType = taskType || ''
    query.status = ''
    query.keyword = ''
    pagination.current = 1
    await fetchList()
  }

  async function handleSearchLiterature() {
    if (!literatureForm.keyword.trim()) {
      ElMessage.warning('请先输入关键词')
      return
    }
    const data = await searchYylwLiterature({ keyword: literatureForm.keyword })
    literatureSearchText.value = JSON.stringify(data?.data || data, null, 2)
    ElMessage.success('搜索完成')
  }

  async function handleGeneratePaperTitles() {
    if (!paperForm.major.trim()) {
      ElMessage.warning('请先输入专业方向')
      return
    }
    const data = await generateYylwTitles({ major: paperForm.major, count: 5 })
    const source = (data?.data || data) as Record<string, any>
    const titles = Array.isArray(source?.titles)
      ? source.titles.map((item: any) => String(item))
      : []
    paperTitleSuggestions.value = titles
    if (!paperForm.title.trim() && titles.length > 0) {
      paperForm.title = titles[0]
    }
  }

  async function handleGeneratePaperOutline() {
    if (!paperForm.title.trim()) {
      ElMessage.warning('请先输入论文标题')
      return
    }
    const data = await generateYylwOutline({ ...paperForm })
    const source = (data?.data || data) as Record<string, any>
    const outline = source?.outline
    paperOutlineText.value =
      typeof outline === 'string' ? outline : JSON.stringify(outline ?? source ?? data, null, 2)
  }

  async function handleUpdatePptOutline() {
    if (!pptForm.task_id.trim()) {
      ElMessage.warning('请先输入任务ID')
      return
    }
    let outline: any = []
    try {
      outline = JSON.parse(pptForm.outline || '[]')
    } catch {
      ElMessage.warning('大纲 JSON 格式错误')
      return
    }
    await updateYylwPptOutline({ task_id: pptForm.task_id, outline })
    ElMessage.success('大纲已更新')
  }

  async function handleGeneratePpt() {
    if (!pptForm.task_id.trim()) {
      ElMessage.warning('请先输入任务ID')
      return
    }
    await generateYylwPpt({ task_id: pptForm.task_id })
    ElMessage.success('已触发 PPT 生成')
  }

  function parseTemplateConfig() {
    try {
      return JSON.parse(templateForm.configText || '{}')
    } catch {
      return null
    }
  }

  async function handleParseWordCount(fileKey = 'toolWordCount') {
    const file = uploadFiles[fileKey]
    if (!file) {
      ElMessage.warning('请先选择文件')
      return
    }
    const data = await parseYylwWordCount(file)
    const source = (data?.data || data) as Record<string, any>
    const wc = Number(source?.word_count || source?.wordCount || 0)
    if (wc > 0) {
      rewriteForm.word_count = wc
      polishForm.word_count = wc
    }
    toolResultText.value = JSON.stringify(data, null, 2)
    ElMessage.success(wc > 0 ? `字数解析完成：${wc}` : '字数解析完成')
  }

  async function handleParseProposal(fileKey = 'toolProposal') {
    const file = uploadFiles[fileKey]
    if (!file) {
      ElMessage.warning('请先选择文件')
      return
    }
    const data = await parseYylwProposal(file)
    const source = (data?.data || data) as Record<string, any>

    const title = String(source?.title || '').trim()
    const major = String(source?.major || '').trim()
    const authorName = String(source?.author_name || source?.authorName || '').trim()
    const wordCount = Number(source?.word_count || source?.wordCount || 0)

    if (title) {
      paperForm.title = title
      proposalForm.title = title
      taskbookForm.title = title
    }
    if (major) {
      paperForm.major = major
      proposalForm.major = major
      taskbookForm.major = major
    }
    if (authorName) {
      proposalForm.author_name = authorName
      taskbookForm.author_name = authorName
    }
    if (wordCount > 0) {
      paperForm.word_count = wordCount
    }

    toolResultText.value = JSON.stringify(data, null, 2)
    ElMessage.success('开题报告解析完成，已回填可识别字段')
  }

  async function handleQueryHistory() {
    const data = await fetchYylwHistory(historyType.value)
    historyResultText.value = JSON.stringify(
      data?.items || data?.list || data?.data || data,
      null,
      2
    )
    ElMessage.success('历史查询完成')
  }

  async function handlePaperManagementList() {
    const data = await fetchYylwPaperManagementList({
      taskId: paperMgmtForm.taskId || undefined,
      task_id: paperMgmtForm.taskId || undefined
    })
    paperMgmtResultText.value = JSON.stringify(
      data?.items || data?.list || data?.data || data,
      null,
      2
    )
    ElMessage.success('论文管理列表查询完成')
  }

  async function handlePaperAddonGenerate(addonType: 'taskbook' | 'proposal') {
    if (!paperMgmtForm.taskId.trim()) {
      ElMessage.warning('请先输入任务ID')
      return
    }
    const data = await generateYylwPaperAddon(addonType, {
      taskId: paperMgmtForm.taskId,
      task_id: paperMgmtForm.taskId
    })
    paperMgmtResultText.value = JSON.stringify(data, null, 2)
    ElMessage.success(String(data?.msg || '已触发生成'))
  }

  async function handlePaperAddonStatus(addonType: 'taskbook' | 'proposal') {
    if (!paperMgmtForm.taskId.trim()) {
      ElMessage.warning('请先输入任务ID')
      return
    }
    const data = await fetchYylwPaperAddonStatus(addonType, {
      taskId: paperMgmtForm.taskId,
      task_id: paperMgmtForm.taskId
    })
    paperMgmtResultText.value = JSON.stringify(data, null, 2)
    ElMessage.success(String(data?.msg || '状态查询完成'))
  }

  async function handlePaperManagementDownload() {
    if (!paperMgmtForm.taskId.trim()) {
      ElMessage.warning('请先输入任务ID')
      return
    }
    const fileType =
      String(paperMgmtForm.fileType || 'paper')
        .trim()
        .toLowerCase() || 'paper'
    const ext = fileType === 'ppt' ? 'pptx' : 'docx'
    const fallbackName = `${paperMgmtForm.taskId}_${fileType}.${ext}`
    paperMgmtResultText.value = safeStringify({
      action: 'download',
      taskId: paperMgmtForm.taskId,
      fileType,
      via: '/api/lwxd/yylw/download/file'
    })
    await downloadViaProxy(
      {
        taskId: paperMgmtForm.taskId,
        task_id: paperMgmtForm.taskId,
        fileType,
        file_type: fileType
      },
      fallbackName
    )
  }

  async function handleTemplateList() {
    const data = await fetchYylwTemplateList({
      keyword: templateForm.name || undefined,
      isPublic: templateForm.isPublic
    })
    const rows = Array.isArray(data) ? data : []
    const liteRows = rows.map((item) => compactTemplateItem(item))
    templateListCache.value = liteRows
    const maxPreviewRows = 120
    templateResultText.value = safeStringify({
      total: liteRows.length,
      showing: Math.min(liteRows.length, maxPreviewRows),
      items: liteRows.slice(0, maxPreviewRows)
    })
    if (liteRows.length > maxPreviewRows) {
      ElMessage.info(`模板较多，操作结果仅展示前 ${maxPreviewRows} 条摘要，表格支持分页查看全部`)
    }
    ElMessage.success('模板列表加载完成')
  }

  async function handleTemplateDetail() {
    if (!templateForm.templateId.trim()) {
      ElMessage.warning('请先输入模板ID')
      return
    }
    const data = await fetchYylwTemplateDetail(templateForm.templateId)
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '模板详情加载完成'))
  }

  async function handleTemplateCreate() {
    const config = parseTemplateConfig()
    if (!templateForm.name.trim() || !config) {
      ElMessage.warning('请填写模板名称并保证配置 JSON 合法')
      return
    }
    const data = await createYylwTemplate({
      name: templateForm.name,
      config,
      isPublic: templateForm.isPublic
    })
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '模板创建成功'))
  }

  async function handleTemplateUpdate() {
    if (!templateForm.templateId.trim()) {
      ElMessage.warning('请先输入模板ID')
      return
    }
    const config = parseTemplateConfig()
    if (!config) {
      ElMessage.warning('配置 JSON 不合法')
      return
    }
    const data = await updateYylwTemplate(templateForm.templateId, {
      name: templateForm.name || undefined,
      config,
      isPublic: templateForm.isPublic
    })
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '模板更新成功'))
  }

  async function handleTemplateDelete() {
    if (!templateForm.templateId.trim()) {
      ElMessage.warning('请先输入模板ID')
      return
    }
    const data = await deleteYylwTemplate(templateForm.templateId)
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '模板删除成功'))
  }

  async function handleTemplateUploadCover() {
    const file = uploadFiles.templateCover
    if (!templateForm.templateId.trim() || !file) {
      ElMessage.warning('请先输入模板ID并选择封面文件')
      return
    }
    const data = await uploadYylwTemplateCover(templateForm.templateId, file)
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '封面上传成功'))
  }

  async function handleTemplateDeleteCover() {
    if (!templateForm.templateId.trim()) {
      ElMessage.warning('请先输入模板ID')
      return
    }
    const data = await deleteYylwTemplateCover(templateForm.templateId)
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '封面删除成功'))
  }

  async function handleTemplateParseFormat() {
    const file = uploadFiles.templateFormat
    if (!templateForm.templateId.trim() || !file) {
      ElMessage.warning('请先输入模板ID并选择文档')
      return
    }
    const data = await parseYylwTemplateFormat(templateForm.templateId, file)
    templateResultText.value = safeStringify(data)
    ElMessage.success(String(data?.msg || '模板格式解析完成'))
  }

  async function handleSubmitCurrent() {
    submitting.value = true
    try {
      let result: any = null
      const targetTaskType = resolveTaskTypeByTab(activeTab.value)

      if (activeTab.value === 'dedup') {
        if (dedupMode.value === 'rewrite') {
          if (rewriteForm.mode === 'document') {
            if (!uploadFiles.rewrite) {
              ElMessage.warning('请先上传 doc/docx 文件')
              return
            }
            result = await submitYylwRewriteDocument({ ...rewriteForm }, uploadFiles.rewrite)
          } else {
            const content = String(rewriteForm.text || '').trim()
            if (!content) {
              ElMessage.warning('请输入需要降重的文本')
              return
            }
            if (content.length < 100 || content.length > 3000) {
              ElMessage.warning('文本字数需在 100-3000 之间')
              return
            }
            result = await submitYylwRewrite({ ...rewriteForm })
          }
        } else if (dedupMode.value === 'polish') {
          const requirements = String(polishForm.requirements || '').trim()
          if (requirements.length < 2) {
            ElMessage.warning('请先填写润色要求')
            return
          }
          if (polishForm.mode === 'document') {
            if (!uploadFiles.polish) {
              ElMessage.warning('请先上传 doc/docx 文件')
              return
            }
            result = await submitYylwPolishDocument({ ...polishForm }, uploadFiles.polish)
          } else {
            const content = String(polishForm.text || '').trim()
            if (!content) {
              ElMessage.warning('请输入需要润色的文本')
              return
            }
            if (content.length < 100 || content.length > 3000) {
              ElMessage.warning('文本字数需在 100-3000 之间')
              return
            }
            result = await submitYylwPolish({ ...polishForm })
          }
        } else {
          ElMessage.warning('工具页无需提交任务')
          return
        }
      } else if (activeTab.value === 'taskbook') {
        if (taskbookForm.mode === 'file') {
          if (!uploadFiles.taskbook) {
            ElMessage.warning('请先上传 doc/docx 文件')
            return
          }
          result = await submitYylwTaskbookFile({ ...taskbookForm }, uploadFiles.taskbook)
        } else {
          if (!String(taskbookForm.title || '').trim()) {
            ElMessage.warning('请输入论文标题')
            return
          }
          result = await submitYylwTaskbook({ ...taskbookForm })
        }
      } else if (activeTab.value === 'proposal') {
        if (proposalForm.mode === 'file') {
          if (!uploadFiles.proposal) {
            ElMessage.warning('请先上传 doc/docx 文件')
            return
          }
          result = await submitYylwProposalFile({ ...proposalForm }, uploadFiles.proposal)
        } else {
          if (!String(proposalForm.title || '').trim()) {
            ElMessage.warning('请输入论文标题')
            return
          }
          result = await submitYylwProposal({ ...proposalForm })
        }
      } else if (activeTab.value === 'format') {
        if (!uploadFiles.format) {
          ElMessage.warning('请先上传 doc/docx 文件')
          return
        }
        result = await submitYylwFormat({ ...formatForm }, uploadFiles.format)
      } else if (activeTab.value === 'literature') {
        if (!String(literatureForm.keyword || '').trim()) {
          ElMessage.warning('请输入关键词后再提交')
          return
        }
        result = await submitYylwLiterature({ ...literatureForm })
      } else if (activeTab.value === 'ppt') {
        if (!uploadFiles.ppt) {
          ElMessage.warning('请先上传 doc/docx 文件')
          return
        }
        result = await submitYylwPpt({ ...pptForm }, uploadFiles.ppt)
        if (result?.taskId) pptForm.task_id = String(result.taskId)
      } else if (activeTab.value === 'paper') {
        result = await submitYylwPaper({ ...paperForm })
      }

      ElMessage.success(
        result?.taskId
          ? `提交成功，任务ID：${result.taskId}，请在底部任务列表查看进度`
          : '提交成功，请在底部任务列表查看进度'
      )
      await focusTaskListByType(targetTaskType)
    } finally {
      submitting.value = false
    }
  }

  async function handleSyncStatus(row: YylwOrderItem) {
    const id = rowOrderId(row)
    const taskId = rowTaskId(row)
    if (!id && !taskId) return
    syncingId.value = id || -1
    try {
      const result = await queryYylwStatus({
        id: id || undefined,
        taskId: taskId || undefined,
        task_id: taskId || undefined
      })
      ElMessage.success(String(result?.syncMsg || '同步完成'))
      await fetchList()
    } finally {
      syncingId.value = 0
    }
  }

  async function handleDownload(row: YylwOrderItem) {
    const taskId = rowTaskId(row)
    const id = rowOrderId(row)
    if (!taskId && !id) {
      ElMessage.warning('缺少任务标识，无法下载')
      return
    }
    const type = rowTaskType(row)
    const fallbackName = `${String(row.title || type || 'download').trim() || 'download'}.docx`
    await downloadViaProxy(
      {
        id: id || undefined,
        taskId: taskId || undefined,
        task_id: taskId || undefined,
        fileType:
          type === 'paper' ||
          type === 'taskbook' ||
          type === 'proposal' ||
          type === 'rewrite' ||
          type === 'polish'
            ? type
            : undefined
      },
      fallbackName
    )
  }

  async function handleTaskListAddonCommand(row: YylwOrderItem, command: string) {
    const taskId = rowTaskId(row)
    if (!taskId) {
      ElMessage.warning('缺少任务ID，无法执行该操作')
      return
    }

    if (command === 'genTaskbook') {
      const data = await generateYylwPaperAddon('taskbook', { taskId, task_id: taskId })
      ElMessage.success(String(data?.msg || '已触发任务书生成'))
      return
    }
    if (command === 'taskbookStatus') {
      const data = await fetchYylwPaperAddonStatus('taskbook', { taskId, task_id: taskId })
      ElMessage.success(String(data?.msg || '任务书状态查询完成'))
      return
    }
    if (command === 'dlTaskbook') {
      const fallbackName = `${String(row.title || '任务书').trim() || '任务书'}.docx`
      await downloadViaProxy(
        {
          id: rowOrderId(row) || undefined,
          taskId,
          task_id: taskId,
          fileType: 'taskbook',
          file_type: 'taskbook'
        },
        fallbackName
      )
      return
    }
    if (command === 'genProposal') {
      const data = await generateYylwPaperAddon('proposal', { taskId, task_id: taskId })
      ElMessage.success(String(data?.msg || '已触发开题生成'))
      return
    }
    if (command === 'proposalStatus') {
      const data = await fetchYylwPaperAddonStatus('proposal', { taskId, task_id: taskId })
      ElMessage.success(String(data?.msg || '开题状态查询完成'))
      return
    }
    if (command === 'dlProposal') {
      const fallbackName = `${String(row.title || '开题报告').trim() || '开题报告'}.docx`
      await downloadViaProxy(
        {
          id: rowOrderId(row) || undefined,
          taskId,
          task_id: taskId,
          fileType: 'proposal',
          file_type: 'proposal'
        },
        fallbackName
      )
    }
  }

  async function handleDelete(row: YylwOrderItem) {
    const id = rowOrderId(row)
    const taskId = rowTaskId(row)
    const data = await deleteYylwTask({
      id: id || undefined,
      taskId: taskId || undefined,
      task_id: taskId || undefined
    })
    ElMessage.success(String(data?.upstreamMsg || '已删除'))
    await fetchList()
  }

  async function handleOpenDetail(row: YylwOrderItem) {
    const id = Number(row.id || 0)
    if (!id) return
    detailData.value = await fetchYylwDetail(id)
    detailDrawerVisible.value = true
  }

  function handleSearch() {
    pagination.current = 1
    void fetchList()
  }

  function handleReset() {
    query.taskType = ''
    query.status = ''
    query.keyword = ''
    pagination.current = 1
    void fetchList()
  }

  function handleCurrentChange(page: number) {
    pagination.current = page
    void fetchList()
  }

  function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    void fetchList()
  }

  watch(activeTab, async (tab) => {
    if (tab === 'format' && formatTemplates.value.length === 0) {
      const data = await fetchYylwFormatTemplates()
      formatTemplates.value = Array.isArray(data) ? data : []
    }

    if (tab === 'ppt' && pptTemplates.value.length === 0) {
      const data = await fetchYylwPptTemplates()
      pptTemplates.value = Array.isArray(data) ? data : []
    }

    if (tab === 'manager' && templateListCache.value.length === 0) {
      await handleTemplateList()
    }
  })

  const store: YylwPageStore = {
    taskTypeOptions,
    dedupMode,
    submitting,
    refreshAll,
    focusTaskListByType,
    handleSubmitCurrent,
    formatMoney,
    priceInfo,

    paperForm,
    paperTitleSuggestions,
    paperOutlineText,
    handleGeneratePaperTitles,
    handleGeneratePaperOutline,

    rewriteForm,
    polishForm,
    toolResultText,

    taskbookForm,
    proposalForm,

    formatForm,
    formatTemplates,

    literatureForm,
    literatureSearchText,
    handleSearchLiterature,

    pptForm,
    pptTemplates,
    handleUpdatePptOutline,
    handleGeneratePpt,

    historyType,
    historyResultText,
    paperMgmtForm,
    paperMgmtResultText,
    templateForm,
    templateResultText,
    templateListCache,

    uploadFiles,
    onFileChange,
    clearUploadFile,
    handleParseWordCount,
    handleParseProposal,
    handleQueryHistory,
    handlePaperManagementList,
    handlePaperAddonGenerate,
    handlePaperAddonStatus,
    handlePaperManagementDownload,

    handleTemplateList,
    handleTemplateDetail,
    handleTemplateCreate,
    handleTemplateUpdate,
    handleTemplateDelete,
    handleTemplateUploadCover,
    handleTemplateDeleteCover,
    handleTemplateParseFormat,
    downloadTaskFile: downloadViaProxy
  }

  provide(yylwStoreKey, store)

  onMounted(() => {
    void refreshAll()
  })
</script>

<style scoped lang="scss">
  .yylw-page {
    :deep(.el-card) {
      border-radius: 10px;
    }

    :deep(.el-tabs__nav-wrap) {
      overflow: auto;
    }

    :deep(.el-tabs__item) {
      white-space: nowrap;
    }

    :deep(.file-row) {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
      width: 100%;
    }

    :deep(.file-row input[type='file']) {
      max-width: 100%;
      min-height: 34px;
      padding: 2px;
      border: 1px solid var(--el-border-color);
      border-radius: 8px;
      background: #fff;
      color: var(--el-text-color-regular);
      box-sizing: border-box;
    }

    :deep(.file-row input[type='file']::file-selector-button) {
      margin-right: 8px;
      border: 0;
      border-radius: 6px;
      background: var(--el-color-primary-light-9);
      color: var(--el-color-primary);
      font-weight: 600;
      padding: 7px 12px;
      cursor: pointer;
      transition: background 0.2s ease;
    }

    :deep(.file-row input[type='file']:hover::file-selector-button) {
      background: var(--el-color-primary-light-8);
    }

    .card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
    }

    .card-title {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
    }

    .submit-row {
      margin-top: 12px;
      display: flex;
      justify-content: flex-end;
    }

    .query-form {
      margin-bottom: 10px;
    }

    .pager-wrap {
      margin-top: 12px;
      display: flex;
      justify-content: center;
    }

    .detail-json {
      margin: 0;
      white-space: pre-wrap;
      word-break: break-word;
      line-height: 1.5;
      font-size: 12px;
      background: var(--el-fill-color-extra-light);
      border-radius: 10px;
      padding: 12px;
    }

    @media (max-width: 1200px) {
      :deep(.el-table) {
        font-size: 13px;
      }
    }

    @media (max-width: 768px) {
      :deep(.el-form--inline) {
        display: grid;
        grid-template-columns: 1fr;
        gap: 8px;
      }

      :deep(.el-form--inline .el-form-item) {
        margin-right: 0;
        margin-bottom: 0;
      }

      :deep(.el-form--inline .el-input),
      :deep(.el-form--inline .el-select),
      :deep(.el-form--inline .el-input-number) {
        width: 100% !important;
      }

      :deep(.file-row input[type='file']),
      :deep(.file-row .el-button) {
        width: 100%;
      }

      :deep(.el-dialog) {
        width: 96vw !important;
      }

      .card-header {
        flex-direction: column;
        align-items: flex-start;
      }
    }
  }
</style>
