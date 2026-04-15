<template>
  <ElCard shadow="never" class="check-tab">
    <template #header>
      <div class="row-between">
        <span class="title">查重降重</span>
        <ElTag type="warning">单价 ¥{{ money(price('adreduceaigc')) }}/千字</ElTag>
      </div>
    </template>

    <div class="main">
      <div class="upload-card">
        <div class="section-title">上传待处理文档</div>
        <div class="upload-box" @click="pickMainFile">
          <div class="upload-name">{{ mainFileName || '点击上传 .docx 文件' }}</div>
          <div class="upload-tip">仅支持 Word 文档（.docx）</div>
        </div>
        <input ref="mainRef" type="file" accept=".docx" hidden @change="handleMainChange" />

        <div class="section-title">检测报告（可选）</div>
        <div class="upload-box" :class="{ disabled: aigc.type === 'full' }" @click="pickReportFile">
          <div class="upload-name">
            {{ reportFileName || (aigc.type === 'full' ? '全文降重无需报告' : '点击上传 .zip 检测报告') }}
          </div>
          <div class="upload-tip">非全文降重时必传 .zip 报告</div>
        </div>
        <input ref="reportRef" type="file" accept=".zip" hidden @change="handleReportChange" />
      </div>

      <div class="setting-card">
        <ElForm label-width="110px">
          <ElFormItem label="降重类型">
            <ElRadioGroup :model-value="aigc.type" @update:model-value="onCheckTypeChange">
              <ElRadioButton label="full">全文降重</ElRadioButton>
              <ElRadioButton label="weipu">维普降重</ElRadioButton>
              <ElRadioButton label="paperpass">PaperPass</ElRadioButton>
              <ElRadioButton label="paper">Paper系列</ElRadioButton>
            </ElRadioGroup>
          </ElFormItem>

          <ElFormItem label="降重程度">
            <ElRadioGroup v-model="aigc.level">
              <ElRadioButton label="normal">一般降重</ElRadioButton>
              <ElRadioButton label="deep">深度降重</ElRadioButton>
            </ElRadioGroup>
          </ElFormItem>
        </ElForm>

        <div class="price-box">
          <div class="price-row">
            <span>检测字数</span>
            <strong>{{ aigc.wordCount > 0 ? `${aigc.wordCount.toLocaleString()} 字` : '-' }}</strong>
          </div>
          <div class="price-row total">
            <span>预估金额</span>
            <strong>¥{{ money(aigc.orderAmount || 0) }}</strong>
          </div>
        </div>

        <div class="actions">
          <ElButton :loading="busy.checkWordcount" @click="onCheckWordcount">检测字数</ElButton>
          <ElButton type="primary" :loading="busy.checkSubmit" @click="onCheckSubmit">确认提交</ElButton>
        </div>
      </div>
    </div>
  </ElCard>
</template>

<script setup lang="ts">
  import { computed, inject, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const mainRef = ref<HTMLInputElement>()
  const reportRef = ref<HTMLInputElement>()

  const busy = s.busy
  const aigc = s.aigc
  const money = s.money
  const price = s.price
  const onCheckMainFileChange = s.onCheckMainFileChange
  const onCheckReportFileChange = s.onCheckReportFileChange
  const onCheckTypeChange = s.onCheckTypeChange
  const onCheckWordcount = s.onCheckWordcount
  const onCheckSubmit = s.onCheckSubmit

  const mainFileName = computed(() => (aigc.file ? (aigc.file as File).name : ''))
  const reportFileName = computed(() => (aigc.reportFile ? (aigc.reportFile as File).name : ''))

  function pickMainFile() {
    mainRef.value?.click()
  }

  function pickReportFile() {
    if (aigc.type === 'full') {
      ElMessage.warning('全文降重无需上传检测报告')
      return
    }
    reportRef.value?.click()
  }

  function handleMainChange(event: Event) {
    const file = (event.target as HTMLInputElement)?.files?.[0] || null
    onCheckMainFileChange(file)
  }

  function handleReportChange(event: Event) {
    const file = (event.target as HTMLInputElement)?.files?.[0] || null
    onCheckReportFileChange(file)
  }
</script>

<style scoped lang="scss">
  .check-tab {
    .row-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      flex-wrap: wrap;
    }

    .title {
      font-weight: 600;
    }

    .main {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 12px;
    }

    .upload-card,
    .setting-card {
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 10px;
      padding: 12px;
      background: #fff;
    }

    .section-title {
      font-size: 13px;
      color: var(--el-text-color-primary);
      margin-bottom: 8px;
      font-weight: 600;
    }

    .upload-box {
      border: 1px dashed var(--el-color-primary-light-5);
      border-radius: 8px;
      padding: 14px 10px;
      margin-bottom: 12px;
      cursor: pointer;
      background: color-mix(in srgb, var(--el-color-primary) 4%, white);
    }

    .upload-box.disabled {
      opacity: 0.6;
      cursor: not-allowed;
      border-color: var(--el-border-color);
      background: var(--el-fill-color-lighter);
    }

    .upload-name {
      font-size: 13px;
      color: var(--el-text-color-primary);
      word-break: break-all;
    }

    .upload-tip {
      margin-top: 4px;
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }

    .price-box {
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 8px;
      padding: 10px;
      background: #fcfdff;
    }

    .price-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 13px;
      color: var(--el-text-color-primary);
      margin-bottom: 8px;
    }

    .price-row:last-child {
      margin-bottom: 0;
    }

    .price-row.total {
      font-weight: 700;
      color: var(--el-color-primary);
    }

    .actions {
      margin-top: 12px;
      display: flex;
      justify-content: flex-end;
      gap: 8px;
    }

    @media (max-width: 960px) {
      .main {
        grid-template-columns: 1fr;
      }
    }
  }
</style>
