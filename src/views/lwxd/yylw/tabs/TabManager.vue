<template>
  <div class="manager-tab">
    <ElTabs v-model="innerTab">
      <ElTabPane label="论文管理" name="papers">
        <ElCard shadow="never" class="mb-12">
          <ElForm inline>
            <ElFormItem label="任务ID">
              <ElInput
                v-model.trim="query.taskId"
                placeholder="精确查询"
                clearable
                style="width: 220px"
              />
            </ElFormItem>
            <ElFormItem label="状态">
              <ElSelect v-model="query.status" clearable style="width: 150px">
                <ElOption label="排队中" value="pending" />
                <ElOption label="生成中" value="processing" />
                <ElOption label="已完成" value="completed" />
                <ElOption label="失败" value="failed" />
              </ElSelect>
            </ElFormItem>
            <ElFormItem label="关键词">
              <ElInput
                v-model.trim="query.keyword"
                placeholder="标题/任务ID"
                clearable
                style="width: 220px"
              />
            </ElFormItem>
            <ElFormItem>
              <ElSpace>
                <ElButton type="primary" :loading="listLoading" @click="loadPapers">查询</ElButton>
                <ElButton @click="resetQuery">重置</ElButton>
                <ElButton
                  type="success"
                  :disabled="selectedRows.length === 0"
                  :loading="batchDownloading"
                  @click="batchDownload"
                >
                  批量下载论文
                </ElButton>
              </ElSpace>
            </ElFormItem>
          </ElForm>
        </ElCard>

        <ElTable
          :data="paperRows"
          border
          stripe
          max-height="560"
          empty-text="暂无论文记录"
          v-loading="listLoading"
          @selection-change="handleSelectionChange"
        >
          <ElTableColumn type="selection" width="52" />
          <ElTableColumn prop="taskId" label="任务ID" min-width="220" show-overflow-tooltip />
          <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
          <ElTableColumn prop="taskTypeLabel" label="类型" width="110" align="center" />
          <ElTableColumn label="状态" width="110" align="center">
            <template #default="{ row }">
              <ElTag :type="statusTagType(row.status)">{{ statusText(row.status) }}</ElTag>
            </template>
          </ElTableColumn>
          <ElTableColumn label="进度" width="84" align="center">
            <template #default="{ row }">{{ row.progress }}%</template>
          </ElTableColumn>
          <ElTableColumn prop="createdAt" label="创建时间" width="170" />
          <ElTableColumn label="操作" width="360" align="center" fixed="right">
            <template #default="{ row }">
              <ElSpace>
                <ElButton
                  link
                  type="primary"
                  :loading="syncingTaskId === row.taskId"
                  @click="syncPaper(row)"
                >
                  同步
                </ElButton>
                <ElButton link type="success" @click="downloadPaper(row)">下载论文</ElButton>
                <ElDropdown @command="(cmd: string) => handleAddonCommand(row, cmd)">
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
                <ElButton link type="danger" @click="deletePaper(row)">删除</ElButton>
              </ElSpace>
            </template>
          </ElTableColumn>
        </ElTable>
      </ElTabPane>

      <ElTabPane label="历史查询" name="history">
        <ElCard shadow="never">
          <ElForm inline>
            <ElFormItem label="历史类型">
              <ElSelect v-model="historyType" style="width: 220px">
                <ElOption
                  v-for="item in taskTypeOptions"
                  :key="`history-${item.value}`"
                  :label="item.label"
                  :value="item.value"
                />
              </ElSelect>
            </ElFormItem>
            <ElFormItem>
              <ElButton type="primary" @click="handleQueryHistory">查询历史</ElButton>
            </ElFormItem>
          </ElForm>

          <pre class="result-box">{{ historyResultText || '暂无历史数据' }}</pre>
        </ElCard>
      </ElTabPane>

      <ElTabPane label="模板管理" name="templates">
        <ElCard shadow="never">
          <ElForm :model="templateForm" label-width="96px">
            <ElFormItem label="模板ID">
              <ElInput v-model.trim="templateForm.templateId" placeholder="查看/更新/删除时填写" />
            </ElFormItem>

            <ElFormItem label="模板名称">
              <ElInput v-model.trim="templateForm.name" placeholder="创建模板时必填" />
            </ElFormItem>

            <ElFormItem label="公开模板">
              <ElSwitch v-model="templateForm.isPublic" />
            </ElFormItem>

            <ElFormItem label="配置 JSON">
              <ElInput v-model="templateForm.configText" type="textarea" :rows="4" />
            </ElFormItem>

            <ElFormItem>
              <ElSpace wrap>
                <ElButton
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateList)"
                >
                  模板列表
                </ElButton>
                <ElButton
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateDetail)"
                >
                  模板详情
                </ElButton>
                <ElButton
                  type="primary"
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateCreate)"
                >
                  新建模板
                </ElButton>
                <ElButton
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateUpdate)"
                >
                  更新模板
                </ElButton>
                <ElButton
                  type="danger"
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateDelete)"
                >
                  删除模板
                </ElButton>
              </ElSpace>
            </ElFormItem>

            <ElFormItem label="模板封面">
              <div class="file-row">
                <input
                  type="file"
                  accept="image/*"
                  @change="onFileChange($event, 'templateCover')"
                />
                <ElButton
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateUploadCover)"
                >
                  上传封面
                </ElButton>
                <ElButton
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateDeleteCover)"
                >
                  删除封面
                </ElButton>
              </div>
            </ElFormItem>

            <ElFormItem label="格式解析">
              <div class="file-row">
                <input
                  type="file"
                  accept=".doc,.docx"
                  @change="onFileChange($event, 'templateFormat')"
                />
                <ElButton
                  :loading="templateActionLoading"
                  @click="runTemplateAction(handleTemplateParseFormat)"
                >
                  解析格式
                </ElButton>
              </div>
            </ElFormItem>
          </ElForm>

          <ElDivider />

          <ElTable
            :data="templateRows"
            border
            stripe
            max-height="300"
            empty-text="请先点击“模板列表”"
          >
            <ElTableColumn prop="id" label="ID" min-width="180" show-overflow-tooltip />
            <ElTableColumn prop="name" label="名称" min-width="220" show-overflow-tooltip />
            <ElTableColumn prop="visibility" label="可见性" width="90" align="center" />
            <ElTableColumn prop="updatedAt" label="更新时间" width="170" />
            <ElTableColumn label="操作" width="220" align="center" fixed="right">
              <template #default="{ row }">
                <ElSpace>
                  <ElButton
                    link
                    type="primary"
                    :disabled="!row.id"
                    @click="openTemplatePreview(row)"
                  >
                    预览
                  </ElButton>
                  <ElButton link type="warning" :disabled="!row.id" @click="openTemplateEdit(row)">
                    编辑
                  </ElButton>
                  <ElButton
                    link
                    type="danger"
                    :disabled="!row.id"
                    :loading="templateDeletingId === row.id"
                    @click="removeTemplateRow(row)"
                  >
                    删除
                  </ElButton>
                </ElSpace>
              </template>
            </ElTableColumn>
          </ElTable>
          <div class="pager-row">
            <ElPagination
              v-model:current-page="templatePager.current"
              v-model:page-size="templatePager.size"
              background
              layout="total, sizes, prev, pager, next"
              :page-sizes="[10, 20, 50, 100]"
              :total="templateTotal"
            />
          </div>
        </ElCard>

        <ElDialog
          v-model="templatePreviewVisible"
          title="模板预览"
          width="min(920px, 94vw)"
          append-to-body
        >
          <div class="template-detail-box" v-loading="templatePreviewLoading">
            <ElDescriptions :column="2" border>
              <ElDescriptionsItem label="模板ID">
                {{ templatePreviewData.id || '-' }}
              </ElDescriptionsItem>
              <ElDescriptionsItem label="模板名称">
                {{ templatePreviewData.name || '-' }}
              </ElDescriptionsItem>
              <ElDescriptionsItem label="可见性">
                {{ templatePreviewData.visibility }}
              </ElDescriptionsItem>
              <ElDescriptionsItem label="更新时间">
                {{ templatePreviewData.updatedAt }}
              </ElDescriptionsItem>
            </ElDescriptions>

            <div>
              <div class="template-section-title">封面预览</div>
              <ElImage
                v-if="templatePreviewData.preview"
                :src="templatePreviewData.preview"
                fit="contain"
                class="template-preview-image"
              />
              <div v-else class="template-empty-placeholder">暂无封面预览</div>
            </div>

            <div class="template-json-box">
              <div class="template-section-title">配置 JSON</div>
              <ElInput
                :model-value="templatePreviewData.configText"
                type="textarea"
                :rows="16"
                readonly
              />
            </div>
          </div>

          <template #footer>
            <ElSpace>
              <ElButton @click="templatePreviewVisible = false">关闭</ElButton>
              <ElButton
                type="primary"
                :disabled="!templatePreviewData.id"
                @click="openEditFromPreview"
              >
                编辑模板
              </ElButton>
            </ElSpace>
          </template>
        </ElDialog>

        <ElDialog
          v-model="templateEditVisible"
          title="编辑模板"
          width="min(920px, 94vw)"
          append-to-body
          destroy-on-close
        >
          <div v-loading="templateEditLoading">
            <ElForm :model="templateEditForm" label-width="90px">
              <ElFormItem label="模板ID">
                <ElInput v-model="templateEditForm.templateId" disabled />
              </ElFormItem>
              <ElFormItem label="模板名称">
                <ElInput v-model.trim="templateEditForm.name" placeholder="请输入模板名称" />
              </ElFormItem>
              <ElFormItem label="公开模板">
                <ElSwitch v-model="templateEditForm.isPublic" />
              </ElFormItem>
              <ElFormItem label="配置 JSON">
                <ElInput v-model="templateEditForm.configText" type="textarea" :rows="18" />
              </ElFormItem>
            </ElForm>
          </div>

          <template #footer>
            <ElSpace>
              <ElButton @click="templateEditVisible = false">取消</ElButton>
              <ElButton type="primary" :loading="templateEditSaving" @click="saveTemplateEdit">
                保存
              </ElButton>
            </ElSpace>
          </template>
        </ElDialog>
      </ElTabPane>
    </ElTabs>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject, onMounted, reactive, ref, unref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    deleteYylwTemplate,
    deleteYylwTask,
    fetchYylwTemplateDetail,
    fetchYylwPaperAddonStatus,
    fetchYylwPaperManagementList,
    generateYylwPaperAddon,
    queryYylwStatus,
    updateYylwTemplate
  } from '@/api/lwxd/yylwapi'
  import { yylwStoreKey, type YylwPageStore } from '../store'

  interface PaperRow {
    id: number
    taskId: string
    title: string
    taskType: string
    taskTypeLabel: string
    status: string
    progress: number
    createdAt: string
  }

  interface TemplateRow {
    id: string
    name: string
    visibility: string
    isPublic: boolean
    updatedAt: string
    preview: string
    raw: Record<string, any>
  }

  interface TemplateDetailState {
    id: string
    name: string
    isPublic: boolean
    visibility: string
    updatedAt: string
    preview: string
    configValue: unknown
    configText: string
    raw: Record<string, any>
  }

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  const taskTypeOptions = s.taskTypeOptions as Array<{ label: string; value: string }>
  const historyType = s.historyType
  const historyResultText = s.historyResultText
  const handleQueryHistory = s.handleQueryHistory as () => Promise<void>

  const templateForm = s.templateForm
  const templateListCache = s.templateListCache

  const onFileChange = s.onFileChange as (ev: Event, key: string) => void
  const handleTemplateList = s.handleTemplateList as () => Promise<void>
  const handleTemplateDetail = s.handleTemplateDetail as () => Promise<void>
  const handleTemplateCreate = s.handleTemplateCreate as () => Promise<void>
  const handleTemplateUpdate = s.handleTemplateUpdate as () => Promise<void>
  const handleTemplateDelete = s.handleTemplateDelete as () => Promise<void>
  const handleTemplateUploadCover = s.handleTemplateUploadCover as () => Promise<void>
  const handleTemplateDeleteCover = s.handleTemplateDeleteCover as () => Promise<void>
  const handleTemplateParseFormat = s.handleTemplateParseFormat as () => Promise<void>
  const downloadTaskFile = s.downloadTaskFile as (
    payload: Record<string, any>,
    fallbackFileName: string
  ) => Promise<boolean>

  const innerTab = ref<'papers' | 'history' | 'templates'>('papers')
  const templateActionLoading = ref(false)
  const templatePager = reactive({ current: 1, size: 20 })
  const templateDeletingId = ref('')
  const templatePreviewVisible = ref(false)
  const templatePreviewLoading = ref(false)
  const templateEditVisible = ref(false)
  const templateEditLoading = ref(false)
  const templateEditSaving = ref(false)

  const templatePreviewData = ref<TemplateDetailState>(buildTemplateDetailState())
  const templateEditForm = reactive({
    templateId: '',
    name: '',
    isPublic: false,
    configText: '{}'
  })

  const query = reactive({
    taskId: '',
    status: '',
    keyword: ''
  })

  const listLoading = ref(false)
  const batchDownloading = ref(false)
  const syncingTaskId = ref('')
  const selectedRows = ref<PaperRow[]>([])
  const paperRows = ref<PaperRow[]>([])

  const taskTypeMap = computed(() => {
    const map: Record<string, string> = {}
    taskTypeOptions.forEach((item) => {
      map[item.value] = item.label
    })
    return map
  })

  const templateSource = computed<TemplateRow[]>(() => {
    const source = Array.isArray(unref(templateListCache))
      ? (unref(templateListCache) as any[])
      : []
    return source.map((item) => {
      const raw = asPlainObject(item)
      const isPublic = parseBoolean(raw.is_public ?? raw.isPublic ?? raw.public)
      return {
        id: normalizeText(raw.id, raw.template_id),
        name: normalizeText(raw.name, raw.title, raw.template_name, '未命名模板'),
        visibility: isPublic ? '公开' : '私有',
        isPublic,
        updatedAt: normalizeTime(raw.updated_at || raw.updatedAt),
        preview: normalizeText(raw.preview, raw.preview_url, raw.cover, raw.cover_url),
        raw
      } as TemplateRow
    })
  })

  const templateTotal = computed(() => templateSource.value.length)

  const templateRows = computed(() => {
    const start = (templatePager.current - 1) * templatePager.size
    const end = start + templatePager.size
    return templateSource.value.slice(start, end)
  })

  watch(
    templateTotal,
    (total) => {
      if (templatePager.current !== 1) {
        templatePager.current = 1
      }
      if (total > 0 && (templatePager.current - 1) * templatePager.size >= total) {
        templatePager.current = 1
      }
    },
    { immediate: true }
  )

  watch(
    () => templatePager.size,
    () => {
      templatePager.current = 1
    }
  )

  function statusTagType(status: string) {
    const s = String(status || '').toLowerCase()
    if (s.includes('completed') || s.includes('success')) return 'success'
    if (s.includes('failed') || s.includes('error')) return 'danger'
    if (s.includes('processing') || s.includes('running')) return 'warning'
    return 'info'
  }

  function statusText(status: string) {
    const s = String(status || '').toLowerCase()
    if (s === 'completed' || s === 'success') return '已完成'
    if (s === 'failed' || s === 'error') return '失败'
    if (s === 'processing' || s === 'running') return '生成中'
    if (s === 'pending' || s === 'queued') return '排队中'
    return status || '-'
  }

  function normalizeTime(value: unknown) {
    const text = String(value || '').trim()
    if (!text) return '-'
    const date = new Date(text)
    if (Number.isNaN(date.getTime())) return text
    return date.toLocaleString('zh-CN', { hour12: false })
  }

  function normalizeText(...values: unknown[]) {
    for (const value of values) {
      const text = String(value ?? '').trim()
      if (text) return text
    }
    return ''
  }

  function asPlainObject(source: unknown): Record<string, any> {
    if (!source || typeof source !== 'object' || Array.isArray(source)) return {}
    return source as Record<string, any>
  }

  function parseBoolean(value: unknown) {
    if (typeof value === 'boolean') return value
    const text = normalizeText(value).toLowerCase()
    return (
      text === '1' ||
      text === 'true' ||
      text === 'yes' ||
      text === 'y' ||
      text === 'public' ||
      text === '公开'
    )
  }

  function formatJsonText(value: unknown) {
    if (value === null || value === undefined || value === '') return '{}'
    if (typeof value === 'string') {
      const text = value.trim()
      if (!text) return '{}'
      try {
        return JSON.stringify(JSON.parse(text), null, 2)
      } catch {
        return text
      }
    }
    try {
      return JSON.stringify(value, null, 2) || '{}'
    } catch {
      return '{}'
    }
  }

  function buildTemplateDetailState(): TemplateDetailState {
    return {
      id: '',
      name: '',
      isPublic: false,
      visibility: '私有',
      updatedAt: '-',
      preview: '',
      configValue: {},
      configText: '{}',
      raw: {}
    }
  }

  function mergeTemplateDetailPayload(payload: unknown) {
    const source = payload as Record<string, any>
    const merged: Record<string, any> = {}
    const candidates = [
      source,
      source?.data,
      source?.template,
      source?.item,
      source?.record,
      source?.data?.template,
      source?.data?.item,
      source?.data?.record,
      source?.data?.data
    ]
    candidates.forEach((candidate) => {
      Object.assign(merged, asPlainObject(candidate))
    })
    return merged
  }

  function pickTemplateConfigValue(merged: Record<string, any>) {
    const candidates = [
      merged.config,
      merged.template_config,
      merged.config_json,
      merged.templateConfig,
      merged.raw_config
    ]
    for (const value of candidates) {
      if (value === null || value === undefined) continue
      if (typeof value === 'string' && !value.trim()) continue
      return value
    }
    return {}
  }

  function toTemplateDetailState(payload: unknown, row?: TemplateRow): TemplateDetailState {
    const merged = mergeTemplateDetailPayload(payload)
    const fallbackRaw = row?.raw || {}
    const configValue = pickTemplateConfigValue(merged)
    const isPublic = parseBoolean(
      merged.is_public ??
        merged.isPublic ??
        merged.public ??
        fallbackRaw.is_public ??
        fallbackRaw.isPublic ??
        row?.isPublic
    )

    return {
      id: normalizeText(
        merged.template_id,
        merged.id,
        fallbackRaw.template_id,
        fallbackRaw.id,
        row?.id
      ),
      name: normalizeText(
        merged.name,
        merged.title,
        merged.template_name,
        fallbackRaw.name,
        fallbackRaw.title,
        row?.name,
        '未命名模板'
      ),
      isPublic,
      visibility: isPublic ? '公开' : '私有',
      updatedAt: normalizeTime(
        merged.updated_at ||
          merged.updatedAt ||
          fallbackRaw.updated_at ||
          fallbackRaw.updatedAt ||
          row?.updatedAt
      ),
      preview: normalizeText(
        merged.preview,
        merged.preview_url,
        merged.cover,
        merged.cover_url,
        merged.screenshot,
        fallbackRaw.preview,
        fallbackRaw.preview_url,
        fallbackRaw.cover,
        fallbackRaw.cover_url,
        row?.preview
      ),
      configValue,
      configText: formatJsonText(configValue),
      raw: asPlainObject(payload)
    }
  }

  function applyTemplateEditForm(detail: TemplateDetailState) {
    templateEditForm.templateId = detail.id
    templateEditForm.name = detail.name
    templateEditForm.isPublic = detail.isPublic
    templateEditForm.configText = detail.configText || '{}'
  }

  function syncTemplateOperationForm(detail: TemplateDetailState) {
    templateForm.templateId = detail.id
    templateForm.name = detail.name
    templateForm.isPublic = detail.isPublic
    templateForm.configText = detail.configText || '{}'
  }

  async function fetchTemplateStateByRow(row: TemplateRow) {
    const data = await fetchYylwTemplateDetail(row.id)
    return toTemplateDetailState(data, row)
  }

  function asItems(source: any): any[] {
    if (Array.isArray(source)) return source
    if (Array.isArray(source?.items)) return source.items
    if (Array.isArray(source?.list)) return source.list
    if (Array.isArray(source?.data?.items)) return source.data.items
    if (Array.isArray(source?.data?.list)) return source.data.list
    if (Array.isArray(source?.data)) return source.data
    return []
  }

  function normalizePaperRow(row: Record<string, any>): PaperRow {
    const taskType = String(row.task_type || row.taskType || 'paper')
    const status = String(row.status || row.task_status || 'pending').toLowerCase()
    const progress = Number(
      row.progress || (status === 'completed' || status === 'failed' ? 100 : 0)
    )

    return {
      id: Number(row.id || 0),
      taskId: String(row.task_id || row.taskId || row.id || ''),
      title: String(row.title || row.product_name || '论文任务'),
      taskType,
      taskTypeLabel: taskTypeMap.value[taskType] || taskType,
      status,
      progress: Number.isFinite(progress) ? Math.max(0, Math.min(100, progress)) : 0,
      createdAt: normalizeTime(row.created_at || row.createdAt || row.updated_at || row.updatedAt)
    }
  }

  function passesFilter(row: PaperRow) {
    if (query.taskId && row.taskId !== query.taskId) return false
    if (query.status && row.status !== query.status) return false
    if (query.keyword) {
      const kw = query.keyword.toLowerCase()
      const inTitle = row.title.toLowerCase().includes(kw)
      const inTaskId = row.taskId.toLowerCase().includes(kw)
      if (!inTitle && !inTaskId) return false
    }
    return true
  }

  async function loadPapers() {
    listLoading.value = true
    try {
      const data = await fetchYylwPaperManagementList({
        taskId: query.taskId || undefined,
        task_id: query.taskId || undefined,
        page: 1,
        size: 200
      })
      const source = data?.data || data
      const rows = asItems(source).map((item) => normalizePaperRow(item))
      paperRows.value = rows.filter((item) => !!item.taskId).filter((item) => passesFilter(item))
    } finally {
      listLoading.value = false
    }
  }

  function resetQuery() {
    query.taskId = ''
    query.status = ''
    query.keyword = ''
    void loadPapers()
  }

  function handleSelectionChange(rows: PaperRow[]) {
    selectedRows.value = rows
  }

  async function syncPaper(row: PaperRow) {
    syncingTaskId.value = row.taskId
    try {
      await queryYylwStatus({ id: row.id || undefined, taskId: row.taskId, task_id: row.taskId })
      await loadPapers()
      ElMessage.success('状态已同步')
    } finally {
      syncingTaskId.value = ''
    }
  }

  async function downloadPaper(row: PaperRow) {
    await downloadTaskFile(
      {
        id: row.id || undefined,
        taskId: row.taskId,
        task_id: row.taskId,
        fileType: 'paper',
        file_type: 'paper'
      },
      `${row.title || '论文'}.docx`
    )
  }

  async function handleAddonCommand(row: PaperRow, command: string) {
    if (command === 'genTaskbook') {
      await generateYylwPaperAddon('taskbook', { taskId: row.taskId, task_id: row.taskId })
      ElMessage.success('已触发任务书生成')
      return
    }
    if (command === 'taskbookStatus') {
      const data = await fetchYylwPaperAddonStatus('taskbook', {
        taskId: row.taskId,
        task_id: row.taskId
      })
      ElMessage.success(String(data?.msg || '任务书状态查询完成'))
      return
    }
    if (command === 'dlTaskbook') {
      await downloadTaskFile(
        {
          id: row.id || undefined,
          taskId: row.taskId,
          task_id: row.taskId,
          fileType: 'taskbook',
          file_type: 'taskbook'
        },
        `${row.title || '任务书'}.docx`
      )
      return
    }

    if (command === 'genProposal') {
      await generateYylwPaperAddon('proposal', { taskId: row.taskId, task_id: row.taskId })
      ElMessage.success('已触发开题生成')
      return
    }
    if (command === 'proposalStatus') {
      const data = await fetchYylwPaperAddonStatus('proposal', {
        taskId: row.taskId,
        task_id: row.taskId
      })
      ElMessage.success(String(data?.msg || '开题状态查询完成'))
      return
    }
    if (command === 'dlProposal') {
      await downloadTaskFile(
        {
          id: row.id || undefined,
          taskId: row.taskId,
          task_id: row.taskId,
          fileType: 'proposal',
          file_type: 'proposal'
        },
        `${row.title || '开题报告'}.docx`
      )
    }
  }

  async function deletePaper(row: PaperRow) {
    await deleteYylwTask({ id: row.id || undefined, taskId: row.taskId, task_id: row.taskId })
    ElMessage.success('已删除')
    await loadPapers()
  }

  async function batchDownload() {
    if (selectedRows.value.length === 0) return
    batchDownloading.value = true
    try {
      let hit = 0
      for (const row of selectedRows.value) {
        const ok = await downloadTaskFile(
          {
            id: row.id || undefined,
            taskId: row.taskId,
            task_id: row.taskId,
            fileType: 'paper',
            file_type: 'paper'
          },
          `${row.title || '论文'}.docx`
        )
        if (ok) {
          hit += 1
          await new Promise((resolve) => setTimeout(resolve, 300))
        }
      }
      if (hit === 0) {
        ElMessage.warning('选中记录暂无可下载文件')
      } else {
        ElMessage.success(`已触发 ${hit} 个下载任务`)
      }
    } finally {
      batchDownloading.value = false
    }
  }

  async function openTemplatePreview(row: TemplateRow) {
    if (!row.id) {
      ElMessage.warning('模板ID为空，无法预览')
      return
    }
    templatePreviewVisible.value = true
    const fallbackState = toTemplateDetailState(row.raw, row)
    templatePreviewData.value = fallbackState
    syncTemplateOperationForm(fallbackState)

    templatePreviewLoading.value = true
    try {
      const detail = await fetchTemplateStateByRow(row)
      templatePreviewData.value = detail
      syncTemplateOperationForm(detail)
    } catch {
      ElMessage.warning('模板详情加载失败，已展示列表信息')
    } finally {
      templatePreviewLoading.value = false
    }
  }

  async function openTemplateEdit(row: TemplateRow) {
    if (!row.id) {
      ElMessage.warning('模板ID为空，无法编辑')
      return
    }
    templateEditVisible.value = true
    const fallbackState = toTemplateDetailState(row.raw, row)
    applyTemplateEditForm(fallbackState)
    syncTemplateOperationForm(fallbackState)

    templateEditLoading.value = true
    try {
      const detail = await fetchTemplateStateByRow(row)
      applyTemplateEditForm(detail)
      syncTemplateOperationForm(detail)
      if (templatePreviewVisible.value && templatePreviewData.value.id === detail.id) {
        templatePreviewData.value = detail
      }
    } catch {
      ElMessage.warning('模板详情加载失败，已填充列表中的模板信息')
    } finally {
      templateEditLoading.value = false
    }
  }

  function openEditFromPreview() {
    const currentId = normalizeText(templatePreviewData.value.id)
    if (!currentId) return
    templatePreviewVisible.value = false
    const hit = templateSource.value.find((item) => item.id === currentId)
    if (hit) {
      void openTemplateEdit(hit)
      return
    }
    const syntheticRow: TemplateRow = {
      id: currentId,
      name: templatePreviewData.value.name,
      visibility: templatePreviewData.value.visibility,
      isPublic: templatePreviewData.value.isPublic,
      updatedAt: templatePreviewData.value.updatedAt,
      preview: templatePreviewData.value.preview,
      raw: templatePreviewData.value.raw
    }
    void openTemplateEdit(syntheticRow)
  }

  async function saveTemplateEdit() {
    if (templateEditSaving.value) return
    const templateId = normalizeText(templateEditForm.templateId)
    const name = normalizeText(templateEditForm.name)
    if (!templateId) {
      ElMessage.warning('缺少模板ID，无法保存')
      return
    }
    if (!name) {
      ElMessage.warning('请输入模板名称')
      return
    }

    let configValue: unknown = {}
    try {
      configValue = JSON.parse(templateEditForm.configText || '{}')
    } catch {
      ElMessage.warning('配置 JSON 格式不正确，请修正后再保存')
      return
    }

    templateEditSaving.value = true
    try {
      await updateYylwTemplate(templateId, {
        name,
        config: configValue,
        isPublic: templateEditForm.isPublic
      })

      const detail: TemplateDetailState = {
        ...templatePreviewData.value,
        id: templateId,
        name,
        isPublic: templateEditForm.isPublic,
        visibility: templateEditForm.isPublic ? '公开' : '私有',
        configValue,
        configText: formatJsonText(configValue),
        updatedAt: normalizeTime(new Date())
      }
      templatePreviewData.value = detail
      syncTemplateOperationForm(detail)
      templateEditVisible.value = false
      ElMessage.success('模板更新成功')
      await handleTemplateList()
    } catch {
      // HTTP interceptors already show the backend error message.
    } finally {
      templateEditSaving.value = false
    }
  }

  async function removeTemplateRow(row: TemplateRow) {
    if (!row.id) {
      ElMessage.warning('模板ID为空，无法删除')
      return
    }
    try {
      await ElMessageBox.confirm(
        `确定删除模板「${row.name || row.id}」吗？删除后不可恢复。`,
        '删除确认',
        {
          type: 'warning',
          confirmButtonText: '确定删除',
          cancelButtonText: '取消'
        }
      )
    } catch {
      return
    }

    templateDeletingId.value = row.id
    try {
      await deleteYylwTemplate(row.id)
      if (templatePreviewData.value.id === row.id) {
        templatePreviewVisible.value = false
        templatePreviewData.value = buildTemplateDetailState()
      }
      if (normalizeText(templateEditForm.templateId) === row.id) {
        templateEditVisible.value = false
      }
      if (normalizeText(templateForm.templateId) === row.id) {
        templateForm.templateId = ''
      }
      await handleTemplateList()
      ElMessage.success('模板删除成功')
    } catch {
      // HTTP interceptors already show the backend error message.
    } finally {
      templateDeletingId.value = ''
    }
  }

  async function runTemplateAction(action: () => Promise<void>) {
    if (templateActionLoading.value) return
    templateActionLoading.value = true
    try {
      await action()
    } finally {
      templateActionLoading.value = false
    }
  }

  onMounted(() => {
    void loadPapers()
  })
</script>

<style scoped lang="scss">
  .manager-tab {
    .mb-12 {
      margin-bottom: 12px;
    }

    .card-title-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .file-row {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }

    .result-box {
      width: 100%;
      max-height: 260px;
      overflow: auto;
      white-space: pre-wrap;
      word-break: break-word;
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 8px;
      padding: 10px;
      background: var(--el-fill-color-extra-light);
      margin: 0;
      line-height: 1.6;
      font-size: 13px;
    }

    .mt-12 {
      margin-top: 12px;
    }

    .pager-row {
      margin-top: 10px;
      display: flex;
      justify-content: flex-end;
    }

    .template-detail-box {
      display: flex;
      flex-direction: column;
      gap: 14px;
    }

    .template-section-title {
      margin-bottom: 8px;
      font-size: 13px;
      color: var(--el-text-color-secondary);
    }

    .template-preview-image {
      width: 100%;
      min-height: 160px;
      max-height: 320px;
      border-radius: 8px;
      border: 1px solid var(--el-border-color-lighter);
      background: var(--el-fill-color-extra-light);
    }

    .template-empty-placeholder {
      border: 1px dashed var(--el-border-color);
      border-radius: 8px;
      min-height: 120px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--el-text-color-secondary);
      font-size: 13px;
      background: var(--el-fill-color-extra-light);
    }

    .template-json-box {
      :deep(textarea) {
        font-family: var(
          --el-font-family-monospace,
          ui-monospace,
          SFMono-Regular,
          Menlo,
          monospace
        );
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
      :deep(.el-form--inline .el-select) {
        width: 100% !important;
      }
    }
  }
</style>
