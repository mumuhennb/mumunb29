<template>
  <div class="format-tab">
    <ElRow :gutter="12">
      <ElCol :xs="24" :md="12">
        <ElCard shadow="never">
          <template #header>
            <div class="card-title-row">
              <span>上传论文</span>
              <span class="sub-tip">仅支持 doc/docx</span>
            </div>
          </template>

          <ElForm :model="formatForm" label-width="100px">
            <ElFormItem label="任务标题">
              <ElInput
                v-model.trim="formatForm.title"
                placeholder="可选，默认使用文件名"
                clearable
              />
            </ElFormItem>

            <ElFormItem label="上传文档" required>
              <div class="upload-wrap">
                <label class="upload-trigger">
                  <input type="file" accept=".doc,.docx" @change="onFileChange($event, 'format')" />
                  <ElButton size="small" :icon="UploadFilled">
                    {{ formatFileName ? '重新上传文档 (.doc/.docx)' : '点击上传文档 (.doc/.docx)' }}
                  </ElButton>
                </label>
                <div v-if="formatFileName" class="upload-file-row">
                  <span class="success-text">已上传：{{ formatFileName }}</span>
                  <ElButton text type="danger" @click="clearUploadFile('format')">清除</ElButton>
                </div>
                <div class="form-tip">仅支持 doc/docx 格式</div>
              </div>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :md="12">
        <ElCard shadow="never">
          <template #header>
            <div class="card-title-row">
              <span>模板设置</span>
              <span class="sub-tip">可选，不选则使用通用标准模板</span>
            </div>
          </template>

          <ElForm :model="formatForm" label-width="100px">
            <ElFormItem label="模板模式">
              <ElRadioGroup v-model="templateMode">
                <ElRadioButton label="default">通用标准模板</ElRadioButton>
                <ElRadioButton label="custom">自定义模板</ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>

            <ElFormItem v-if="templateMode === 'custom'" label="选择模板">
              <ElSelect v-model="formatForm.template_id" filterable clearable style="width: 100%">
                <ElOption
                  v-for="item in templateOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </ElSelect>
              <div class="form-tip" v-if="templateOptions.length === 0">
                暂无可用模板，请先到“论文管理 > 模板管理”中创建。
              </div>
            </ElFormItem>

            <ElFormItem label="预计费用">
              <ElTag type="info" effect="light">¥{{ formatPrice }}</ElTag>
            </ElFormItem>

            <ElFormItem>
              <ElButton type="primary" :loading="submitting" @click="handleSubmitCurrent">
                提交排版任务
              </ElButton>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject, ref, watch } from 'vue'
  import { UploadFilled } from '@element-plus/icons-vue'
  import { yylwStoreKey, type YylwPageStore } from '../store'

  interface TemplateOption {
    id: string
    name: string
  }

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  const formatForm = s.formatForm
  const formatTemplates = s.formatTemplates as any[]
  const uploadFiles = s.uploadFiles as Record<string, File | null>
  const priceInfo = s.priceInfo as Record<string, any>
  const submitting = s.submitting

  const onFileChange = s.onFileChange as (ev: Event, key: string) => void
  const clearUploadFile = s.clearUploadFile as (key: string) => void
  const handleSubmitCurrent = s.handleSubmitCurrent as () => Promise<void>
  const formatMoney = s.formatMoney as (value: unknown) => string

  const templateMode = ref<'default' | 'custom'>(formatForm.template_id ? 'custom' : 'default')

  const templateOptions = computed<TemplateOption[]>(() => {
    return (Array.isArray(formatTemplates) ? formatTemplates : []).map((item) => ({
      id: String(item.id || item.template_id || ''),
      name: String(item.name || item.title || item.template_name || item.id || '未命名模板')
    }))
  })

  const formatFileName = computed(() => uploadFiles.format?.name || '')

  const formatPrice = computed(() => {
    const rows = Array.isArray(priceInfo?.priceConfig) ? priceInfo.priceConfig : []
    const hit = rows.find((item: any) => {
      const key = String(
        item?.service_type || item?.serviceType || item?.service_key || item?.serviceKey || ''
      ).toLowerCase()
      return key === 'format'
    })
    const base = Number(hit?.base_price ?? hit?.basePrice ?? hit?.price ?? 3)
    const rate = Number(priceInfo?.userRate || 1)
    return formatMoney(base * rate)
  })

  watch(templateMode, (mode) => {
    if (mode === 'default') {
      formatForm.template_id = ''
    }
  })

  watch(
    () => formatForm.template_id,
    (value) => {
      if (value) {
        templateMode.value = 'custom'
      }
    }
  )
</script>

<style scoped lang="scss">
  .format-tab {
    display: flex;
    flex-direction: column;
    gap: 12px;

    .card-title-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .sub-tip {
      font-size: 12px;
      color: var(--el-text-color-secondary);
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
