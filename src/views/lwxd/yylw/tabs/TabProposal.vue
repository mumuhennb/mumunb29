<template>
  <div class="proposal-tab">
    <ElRow :gutter="12" class="proposal-row">
      <ElCol :xs="24" :md="10" class="proposal-col">
        <ElCard shadow="never" class="full-card">
          <template #header>
            <div class="card-title-row">
              <span>开题报告生成</span>
              <ElTag type="info" effect="light">预计费用 ¥{{ proposalPrice }}</ElTag>
            </div>
          </template>

          <ElForm :model="proposalForm" label-width="96px">
            <ElFormItem label="生成方式">
              <ElRadioGroup v-model="proposalForm.mode">
                <ElRadioButton label="title">标题生成</ElRadioButton>
                <ElRadioButton label="file">文件生成</ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>

            <template v-if="proposalForm.mode === 'title'">
              <ElFormItem label="论文标题" required>
                <ElInput v-model.trim="proposalForm.title" placeholder="请输入论文标题" />
              </ElFormItem>
              <ElFormItem label="专业方向">
                <ElInput v-model.trim="proposalForm.major" placeholder="可选" />
              </ElFormItem>
              <ElFormItem label="作者姓名">
                <ElInput v-model.trim="proposalForm.author_name" placeholder="可选" />
              </ElFormItem>
            </template>

            <template v-else>
              <ElFormItem label="上传文档" required>
                <div class="upload-wrap">
                  <label class="upload-trigger">
                    <input
                      type="file"
                      accept=".doc,.docx"
                      @change="onFileChange($event, 'proposal')"
                    />
                    <ElButton size="small" :icon="UploadFilled">
                      {{
                        proposalFileName ? '重新上传文档 (.doc/.docx)' : '点击上传文档 (.doc/.docx)'
                      }}
                    </ElButton>
                  </label>
                  <div v-if="proposalFileName" class="upload-file-row">
                    <span class="success-text">已上传：{{ proposalFileName }}</span>
                    <ElButton text type="danger" @click="clearUploadFile('proposal')"
                      >清除</ElButton
                    >
                  </div>
                  <div class="form-tip">仅支持 doc/docx 格式</div>
                </div>
              </ElFormItem>
              <ElFormItem label="任务标题">
                <ElInput v-model.trim="proposalForm.title" placeholder="可选，不填则使用文件名" />
              </ElFormItem>
            </template>

            <ElFormItem label="补充要求">
              <ElInput
                v-model.trim="proposalForm.requirements"
                type="textarea"
                :rows="3"
                placeholder="可选：例如研究方法、章节侧重、排版要求"
              />
            </ElFormItem>

            <ElFormItem>
              <ElButton type="primary" :loading="submitting" @click="submitProposal">
                提交开题任务
              </ElButton>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :md="14" class="proposal-col">
        <ElCard shadow="never" class="full-card">
          <template #header>
            <div class="card-title-row">
              <span>生成记录</span>
              <ElButton text :loading="recordsLoading" @click="loadRecords">刷新</ElButton>
            </div>
          </template>

          <ElTable
            :data="records"
            border
            stripe
            max-height="520"
            empty-text="暂无开题记录"
            v-loading="recordsLoading"
          >
            <ElTableColumn prop="title" label="标题" min-width="220" show-overflow-tooltip />
            <ElTableColumn prop="modeLabel" label="模式" width="96" align="center" />
            <ElTableColumn label="状态" width="110" align="center">
              <template #default="{ row }">
                <ElTag :type="statusTagType(row.status)">{{ statusText(row.status) }}</ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn label="进度" width="84" align="center">
              <template #default="{ row }">{{ row.progress }}%</template>
            </ElTableColumn>
            <ElTableColumn prop="createdAt" label="创建时间" width="170" />
            <ElTableColumn label="操作" width="220" align="center" fixed="right">
              <template #default="{ row }">
                <ElSpace>
                  <ElButton
                    link
                    type="primary"
                    :loading="syncingTaskId === row.taskId"
                    @click="syncRecord(row)"
                  >
                    同步
                  </ElButton>
                  <ElButton link type="success" @click="downloadRecord(row)">下载</ElButton>
                  <ElButton link type="danger" @click="deleteRecord(row)">删除</ElButton>
                </ElSpace>
              </template>
            </ElTableColumn>
          </ElTable>
        </ElCard>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject, onMounted, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { UploadFilled } from '@element-plus/icons-vue'
  import { deleteYylwTask, fetchYylwHistory, queryYylwStatus } from '@/api/lwxd/yylwapi'
  import { yylwStoreKey, type YylwPageStore } from '../store'

  interface ProposalRecord {
    id: number
    taskId: string
    title: string
    modeLabel: string
    status: string
    progress: number
    createdAt: string
  }

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  const proposalForm = s.proposalForm
  const uploadFiles = s.uploadFiles as Record<string, File | null>
  const submitting = s.submitting
  const priceInfo = s.priceInfo as Record<string, any>
  const formatMoney = s.formatMoney as (value: unknown) => string

  const onFileChange = s.onFileChange as (ev: Event, key: string) => void
  const clearUploadFile = s.clearUploadFile as (key: string) => void
  const handleSubmitCurrent = s.handleSubmitCurrent as () => Promise<void>
  const downloadTaskFile = s.downloadTaskFile as (
    payload: Record<string, any>,
    fallbackFileName: string
  ) => Promise<boolean>

  const recordsLoading = ref(false)
  const syncingTaskId = ref('')
  const records = ref<ProposalRecord[]>([])

  const proposalFileName = computed(() => uploadFiles.proposal?.name || '')

  const proposalPrice = computed(() => {
    const rows = Array.isArray(priceInfo?.priceConfig) ? priceInfo.priceConfig : []
    const hit = rows.find((item: any) => {
      const key = String(
        item?.service_type || item?.serviceType || item?.service_key || item?.serviceKey || ''
      ).toLowerCase()
      return key === 'proposal'
    })
    const base = Number(hit?.base_price ?? hit?.basePrice ?? hit?.price ?? 5)
    const rate = Number(priceInfo?.userRate || 1)
    return formatMoney(base * rate)
  })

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

  function asItems(source: any): any[] {
    if (Array.isArray(source)) return source
    if (Array.isArray(source?.items)) return source.items
    if (Array.isArray(source?.list)) return source.list
    if (Array.isArray(source?.data?.items)) return source.data.items
    if (Array.isArray(source?.data?.list)) return source.data.list
    if (Array.isArray(source?.data)) return source.data
    return []
  }

  function normalizeTime(value: unknown) {
    const text = String(value || '').trim()
    if (!text) return '-'
    const date = new Date(text)
    if (Number.isNaN(date.getTime())) return text
    return date.toLocaleString('zh-CN', { hour12: false })
  }

  function normalizeRecord(row: Record<string, any>): ProposalRecord {
    const status = String(row.status || row.task_status || 'pending').toLowerCase()
    const progress = Number(
      row.progress || (status === 'completed' || status === 'failed' ? 100 : 0)
    )

    return {
      id: Number(row.id || 0),
      taskId: String(row.task_id || row.taskId || row.id || ''),
      title: String(row.title || '开题报告生成'),
      modeLabel: String(row.mode || '').toLowerCase() === 'document' ? '文件' : '标题',
      status,
      progress: Number.isFinite(progress) ? Math.max(0, Math.min(100, progress)) : 0,
      createdAt: normalizeTime(row.created_at || row.createdAt || row.updated_at || row.updatedAt)
    }
  }

  async function loadRecords() {
    recordsLoading.value = true
    try {
      const data = await fetchYylwHistory('proposal')
      const source = data?.data || data
      records.value = asItems(source)
        .map((item) => normalizeRecord(item))
        .filter((item) => !!item.taskId)
    } finally {
      recordsLoading.value = false
    }
  }

  async function submitProposal() {
    await handleSubmitCurrent()
    await loadRecords()
  }

  async function syncRecord(row: ProposalRecord) {
    if (!row.taskId) return
    syncingTaskId.value = row.taskId
    try {
      await queryYylwStatus({ id: row.id || undefined, taskId: row.taskId, task_id: row.taskId })
      await loadRecords()
      ElMessage.success('状态已同步')
    } finally {
      syncingTaskId.value = ''
    }
  }

  async function downloadRecord(row: ProposalRecord) {
    if (!row.taskId) return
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

  async function deleteRecord(row: ProposalRecord) {
    if (!row.taskId) return
    await deleteYylwTask({ id: row.id || undefined, taskId: row.taskId, task_id: row.taskId })
    ElMessage.success('已删除')
    await loadRecords()
  }

  watch(
    () => proposalForm.mode,
    (mode: string) => {
      if (mode === 'title') {
        clearUploadFile('proposal')
      }
    }
  )

  onMounted(() => {
    if (!proposalForm.mode) {
      proposalForm.mode = 'title'
    }
    void loadRecords()
  })
</script>

<style scoped lang="scss">
  .proposal-tab {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .proposal-row {
      align-items: stretch;
    }

    .proposal-col {
      display: flex;
    }

    .full-card {
      width: 100%;
    }

    .card-title-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .upload-wrap {
      width: 100%;
      display: flex;
      flex-direction: column;
      gap: 6px;
    }

    .upload-trigger {
      width: fit-content;
    }

    .upload-trigger input[type='file'] {
      display: none;
    }

    .upload-file-row {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }

    .success-text {
      color: var(--el-color-success);
      font-size: 12px;
    }

    .form-tip {
      margin-top: 6px;
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }

    @media (max-width: 768px) {
      .card-title-row {
        flex-direction: column;
        align-items: flex-start;
      }
    }
  }
</style>
