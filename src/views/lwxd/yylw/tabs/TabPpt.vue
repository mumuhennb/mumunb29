<template>
  <div class="ppt-tab">
    <ElRow :gutter="12" class="ppt-row">
      <ElCol :xs="24" :md="24" class="ppt-col">
        <ElCard shadow="never" class="full-card">
          <template #header>
            <div class="card-title-row">
              <span>上传与模板</span>
              <ElTag type="info" effect="light">预计费用 ¥{{ pptPrice }}</ElTag>
            </div>
          </template>

          <ElForm :model="pptForm" label-width="100px">
            <ElFormItem label="PPT 标题">
              <ElInput v-model.trim="pptForm.title" placeholder="可选，默认使用文件名" />
            </ElFormItem>

            <ElFormItem label="模板选择" required>
              <div class="template-picker">
                <div v-if="selectedTemplate" class="template-current">
                  <ElImage
                    v-if="selectedTemplate.preview"
                    :src="selectedTemplate.preview"
                    fit="cover"
                    class="template-thumb"
                    lazy
                  />
                  <div v-else class="template-thumb placeholder">无预览</div>
                  <div class="template-meta">
                    <div class="template-name">{{ selectedTemplate.name }}</div>
                    <div class="form-tip">模板ID：{{ selectedTemplate.id }}</div>
                  </div>
                </div>

                <ElSpace wrap>
                  <ElButton @click="openTemplateDialog">选择模板</ElButton>
                  <ElButton
                    text
                    type="danger"
                    :disabled="!pptForm.template_id"
                    @click="clearTemplate"
                  >
                    清空模板
                  </ElButton>
                </ElSpace>
                <div v-if="templateOptions.length === 0" class="form-tip">暂无模板</div>
              </div>
            </ElFormItem>

            <ElFormItem label="上传文档" required>
              <div class="upload-wrap">
                <label class="upload-trigger">
                  <input type="file" accept=".doc,.docx" @change="onFileChange($event, 'ppt')" />
                  <ElButton size="small" :icon="UploadFilled">
                    {{ pptFileName ? '重新上传文档 (.doc/.docx)' : '点击上传文档 (.doc/.docx)' }}
                  </ElButton>
                </label>
                <div v-if="pptFileName" class="upload-file-row">
                  <span class="success-text">已上传：{{ pptFileName }}</span>
                  <ElButton text type="danger" @click="clearUploadFile('ppt')">清除</ElButton>
                </div>
                <div class="form-tip">仅支持 doc/docx 格式</div>
              </div>
            </ElFormItem>

            <ElFormItem>
              <ElButton type="primary" :loading="submitting" @click="submitPpt">
                上传并生成任务
              </ElButton>
            </ElFormItem>
            <ElFormItem v-if="pptForm.task_id" label="当前任务">
              <div class="form-tip current-task">任务ID：{{ pptForm.task_id }}</div>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElDialog
      v-model="templateDialogVisible"
      title="选择PPT模板"
      width="min(1180px, 94vw)"
      top="4vh"
      :fullscreen="isMobileDialog"
      class="ppt-template-dialog"
      append-to-body
      destroy-on-close
    >
      <div class="template-toolbar">
        <ElTag type="info" effect="light">共 {{ templateOptions.length }} 个模板</ElTag>
      </div>

      <ElScrollbar max-height="62vh" v-if="templateOptions.length > 0">
        <div class="template-grid" :style="templateGridStyle">
          <button
            v-for="item in templateOptions"
            :key="item.id"
            type="button"
            class="template-card"
            :class="{ active: pendingTemplateId === item.id }"
            @click="pendingTemplateId = item.id"
          >
            <div class="template-preview-wrap" :style="templatePreviewStyle">
              <ElImage
                v-if="item.preview"
                :src="item.preview"
                fit="cover"
                class="template-preview"
                lazy
              />
              <div v-else class="template-preview placeholder">暂无预览</div>
              <ElTag
                v-if="pendingTemplateId === item.id"
                type="success"
                size="small"
                class="selected-flag"
              >
                已选
              </ElTag>
            </div>
            <div class="template-card-name">{{ item.name }}</div>
            <div class="template-card-meta">ID：{{ item.id }}</div>
          </button>
        </div>
      </ElScrollbar>
      <ElEmpty v-else :description="templatesLoading ? '模板加载中...' : '暂无模板'" />

      <template #footer>
        <ElSpace>
          <ElButton @click="templateDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :disabled="!pendingTemplateId" @click="confirmTemplateSelection">
            确认选择
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject, onBeforeUnmount, onMounted, ref, unref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { UploadFilled } from '@element-plus/icons-vue'
  import { fetchYylwPptTemplates } from '@/api/lwxd/yylwapi'
  import { yylwStoreKey, type YylwPageStore } from '../store'

  interface TemplateOption {
    id: string
    name: string
    preview: string
    path: string
    size: number
  }

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  const pptForm = s.pptForm
  const pptTemplates = s.pptTemplates
  const uploadFiles = s.uploadFiles as Record<string, File | null>
  const submitting = s.submitting
  const priceInfo = s.priceInfo as Record<string, any>
  const formatMoney = s.formatMoney as (value: unknown) => string

  const onFileChange = s.onFileChange as (ev: Event, key: string) => void
  const clearUploadFile = s.clearUploadFile as (key: string) => void
  const handleSubmitCurrent = s.handleSubmitCurrent as () => Promise<void>

  const templatesLoading = ref(false)
  const templateDialogVisible = ref(false)
  const pendingTemplateId = ref('')
  const isMobileDialog = ref(false)
  const isSingleColumnGrid = ref(false)

  const pptFileName = computed(() => uploadFiles.ppt?.name || '')

  function normalizeTemplatePreview(input: unknown, templateId: string) {
    const fallback = templateId
      ? `https://uuwrite.com/api/ppt/template-preview/${encodeURIComponent(templateId)}.jpg`
      : ''
    const raw = String(input || '').trim()
    if (!raw) return fallback
    if (raw.startsWith('/api/ppt/template-preview/')) {
      return `https://uuwrite.com${raw}`
    }
    if (raw.startsWith('api/ppt/template-preview/')) {
      return `https://uuwrite.com/${raw}`
    }
    if (/^https?:\/\/(localhost|127\.0\.0\.1|\[::1\])(?::\d+)?\//i.test(raw)) {
      const hit = raw.match(/\/api\/ppt\/template-preview\/[^?#]+/i)
      if (hit?.[0]) return `https://uuwrite.com${hit[0]}`
      return fallback || raw
    }
    return raw
  }

  const templateOptions = computed<TemplateOption[]>(() => {
    const source = unref(pptTemplates)
    const rows = Array.isArray(source) ? source : []
    return rows.map((item) => {
      const id = String(item.id || item.template_id || '')
      return {
        id,
        name: String(item.name || item.title || item.template_name || item.id || '未命名模板'),
        preview: normalizeTemplatePreview(
          item.preview || item.preview_url || item.cover || item.cover_url || '',
          id
        ),
        path: String(item.path || item.template_path || ''),
        size: Number(item.size || item.file_size || 0)
      }
    })
  })

  const selectedTemplate = computed(() => {
    const id = String(pptForm.template_id || '')
    if (!id) return null
    return templateOptions.value.find((item) => item.id === id) || null
  })

  const templateGridStyle = computed(() => ({
    display: 'grid',
    gridTemplateColumns: isSingleColumnGrid.value ? '1fr' : 'repeat(3, minmax(0, 1fr))',
    gap: '14px',
    paddingBottom: '10px'
  }))

  const templatePreviewStyle = computed(() => ({
    height: isSingleColumnGrid.value ? '180px' : '140px'
  }))

  function setPptTemplates(list: any[]) {
    if (pptTemplates && typeof pptTemplates === 'object' && 'value' in (pptTemplates as any)) {
      ;(pptTemplates as any).value = list
      return
    }
    if (Array.isArray(pptTemplates)) {
      ;(pptTemplates as any[]).splice(0, (pptTemplates as any[]).length, ...list)
    }
  }

  async function refreshTemplates() {
    templatesLoading.value = true
    try {
      const data = await fetchYylwPptTemplates()
      const rows = Array.isArray(data) ? data : []
      setPptTemplates(rows)
    } finally {
      templatesLoading.value = false
    }
  }

  async function openTemplateDialog() {
    pendingTemplateId.value = String(pptForm.template_id || '')
    if (templateOptions.value.length === 0 && !templatesLoading.value) {
      try {
        await refreshTemplates()
      } catch {
        // keep silent, footer has refresh
      }
    }
    templateDialogVisible.value = true
  }

  function confirmTemplateSelection() {
    if (!pendingTemplateId.value) {
      ElMessage.warning('请先选择模板')
      return
    }
    pptForm.template_id = pendingTemplateId.value
    templateDialogVisible.value = false
    ElMessage.success('模板已选择')
  }

  function clearTemplate() {
    pptForm.template_id = ''
    pendingTemplateId.value = ''
  }

  const pptPrice = computed(() => {
    const rows = Array.isArray(priceInfo?.priceConfig) ? priceInfo.priceConfig : []
    const hit = rows.find((item: any) => {
      const key = String(
        item?.service_type || item?.serviceType || item?.service_key || item?.serviceKey || ''
      ).toLowerCase()
      return key === 'ppt'
    })
    const base = Number(hit?.base_price ?? hit?.basePrice ?? hit?.price ?? 5)
    const rate = Number(priceInfo?.userRate || 1)
    return formatMoney(base * rate)
  })

  async function submitPpt() {
    await handleSubmitCurrent()
  }

  function syncDialogLayout() {
    if (typeof window === 'undefined') return
    const w = window.innerWidth
    isMobileDialog.value = w <= 768
    isSingleColumnGrid.value = w <= 900
  }

  onMounted(async () => {
    syncDialogLayout()
    window.addEventListener('resize', syncDialogLayout)
    if (templateOptions.value.length === 0) {
      try {
        await refreshTemplates()
      } catch {
        // keep silent: user can retry by switching tab or refresh
      }
    }
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', syncDialogLayout)
  })
</script>

<style scoped lang="scss">
  .ppt-tab {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .ppt-row {
      align-items: stretch;
    }

    .ppt-col {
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

    .current-task {
      margin-top: 0;
      color: var(--el-color-primary);
      font-family: var(--el-font-family-monospace, ui-monospace, SFMono-Regular, Menlo, monospace);
    }

    .template-picker {
      width: 100%;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    .template-current {
      display: grid;
      grid-template-columns: 120px 1fr;
      gap: 10px;
      padding: 8px;
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 8px;
      background: var(--el-fill-color-extra-light);
    }

    .template-thumb {
      width: 120px;
      height: 72px;
      border-radius: 6px;
      overflow: hidden;
      border: 1px solid var(--el-border-color);
      background: #fff;
    }

    .template-thumb.placeholder,
    .template-preview.placeholder {
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--el-text-color-secondary);
      font-size: 12px;
      background: var(--el-fill-color-light);
    }

    .template-meta {
      min-width: 0;
      display: flex;
      flex-direction: column;
      justify-content: center;
      gap: 4px;
    }

    .template-name {
      font-weight: 600;
      color: var(--el-text-color-primary);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    @media (max-width: 992px) {
      .card-title-row {
        flex-direction: column;
        align-items: flex-start;
      }

      .template-current {
        grid-template-columns: 1fr;
      }
    }
  }

  :deep(.ppt-template-dialog .el-dialog) {
    border-radius: 14px;
    overflow: hidden;
  }

  :deep(.ppt-template-dialog .el-dialog__header) {
    padding: 14px 18px;
    border-bottom: 1px solid var(--el-border-color-lighter);
    background: linear-gradient(
      90deg,
      var(--el-color-primary-light-9),
      var(--el-fill-color-extra-light)
    );
  }

  :deep(.ppt-template-dialog .el-dialog__body) {
    padding: 14px 18px 12px;
  }

  :deep(.ppt-template-dialog .el-dialog__footer) {
    border-top: 1px solid var(--el-border-color-lighter);
    padding: 10px 18px 14px;
  }

  :deep(.template-toolbar) {
    display: flex;
    align-items: center;
    justify-content: flex-start;
    gap: 10px;
    margin-bottom: 10px;
  }

  :deep(.template-card) {
    appearance: none;
    border: 1px solid var(--el-border-color);
    border-radius: 10px;
    background: #fff;
    padding: 8px;
    text-align: left;
    cursor: pointer;
    min-height: 218px;
    transition:
      border-color 0.15s ease,
      box-shadow 0.15s ease,
      transform 0.15s ease;
  }

  :deep(.template-card:hover) {
    border-color: var(--el-color-primary-light-5);
    transform: translateY(-1px);
  }

  :deep(.template-card.active) {
    border-color: var(--el-color-primary);
    box-shadow: 0 0 0 1px var(--el-color-primary-light-5) inset;
  }

  :deep(.template-preview-wrap) {
    width: 100%;
    position: relative;
    border-radius: 8px;
    overflow: hidden;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-fill-color-extra-light);
  }

  :deep(.template-preview) {
    width: 100%;
    height: 100%;
    display: block;
  }

  :deep(.template-card-name) {
    margin-top: 8px;
    font-weight: 500;
    color: var(--el-text-color-primary);
    line-height: 1.4;
    min-height: 40px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  :deep(.template-card-meta) {
    margin-top: 4px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.4;
    word-break: break-all;
  }

  :deep(.selected-flag) {
    position: absolute;
    top: 8px;
    right: 8px;
    z-index: 2;
  }
</style>
