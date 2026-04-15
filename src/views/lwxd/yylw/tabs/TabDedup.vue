<template>
  <div class="dedup-tab">
    <ElTabs v-model="dedupMode">
      <ElTabPane label="智能降重" name="rewrite">
        <ElCard shadow="never" class="mode-card-wrap">
          <template #header>
            <div class="card-title-row">
              <span>降重模式</span>
              <span class="sub-tip">按旧版流程：先选模式，再提交文本/文档</span>
            </div>
          </template>

          <ElForm label-width="100px">
            <ElFormItem label="降重模式">
              <ElRadioGroup v-model="rewriteForm.rewrite_mode" class="mode-tab-group">
                <ElRadioButton
                  v-for="item in rewriteModeOptions"
                  :key="item.value"
                  :label="item.value"
                >
                  {{ item.label }}
                </ElRadioButton>
              </ElRadioGroup>
              <div class="form-tip">{{ rewriteModeDesc }}</div>
            </ElFormItem>
          </ElForm>

          <ElForm label-width="100px" class="mt-12">
            <ElFormItem v-if="rewriteForm.rewrite_mode !== 'duplicate'" label="检测平台">
              <ElRadioGroup v-model="rewriteForm.platform">
                <ElRadioButton
                  v-for="item in platformOptions"
                  :key="item.value"
                  :label="item.value"
                >
                  {{ item.label }}
                </ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>

            <ElFormItem label="任务标题">
              <ElInput
                v-model.trim="rewriteForm.title"
                placeholder="可选，默认按任务类型自动命名"
              />
            </ElFormItem>

            <ElFormItem label="处理方式">
              <ElRadioGroup v-model="rewriteForm.mode">
                <ElRadio label="text">文本降重</ElRadio>
                <ElRadio label="document">文档降重</ElRadio>
              </ElRadioGroup>
            </ElFormItem>

            <template v-if="rewriteForm.mode === 'text'">
              <ElFormItem label="文本内容" required>
                <ElInput
                  v-model.trim="rewriteForm.text"
                  type="textarea"
                  :rows="8"
                  maxlength="3000"
                  show-word-limit
                  placeholder="请输入要降重的文本，支持 100-3000 字"
                />
              </ElFormItem>
              <ElFormItem label="文本字数">
                <ElInputNumber v-model="rewriteForm.word_count" :min="100" :step="100" />
              </ElFormItem>
            </template>

            <template v-else>
              <ElFormItem label="上传文档" required>
                <div class="upload-wrap">
                  <div class="upload-action-row">
                    <label class="upload-trigger">
                      <input
                        type="file"
                        accept=".doc,.docx"
                        @change="onFileChange($event, 'rewrite')"
                      />
                      <ElButton size="small" :icon="UploadFilled">
                        {{
                          rewriteFileName
                            ? '重新上传文档 (.doc/.docx)'
                            : '点击上传文档 (.doc/.docx)'
                        }}
                      </ElButton>
                    </label>
                    <ElButton text type="primary" @click="handleParseWordCount('rewrite')">
                      解析字数
                    </ElButton>
                  </div>
                  <div v-if="rewriteFileName" class="upload-file-row">
                    <span class="success-text">已上传：{{ rewriteFileName }}</span>
                    <ElButton text type="danger" @click="clearUploadFile('rewrite')">清除</ElButton>
                  </div>
                  <div class="form-tip">仅支持 doc/docx 格式</div>
                </div>
              </ElFormItem>
              <ElFormItem label="预估字数">
                <ElInputNumber v-model="rewriteForm.word_count" :min="1000" :step="100" />
              </ElFormItem>
            </template>

            <ElFormItem>
              <ElButton type="primary" :loading="submitting" @click="handleSubmitCurrent">
                提交降重任务
              </ElButton>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElTabPane>

      <ElTabPane label="智能润色" name="polish">
        <ElCard shadow="never">
          <template #header>
            <div class="card-title-row">
              <span>润色要求</span>
              <span class="sub-tip">先选快捷要求，可继续补充细节</span>
            </div>
          </template>

          <ElForm label-width="100px">
            <ElFormItem label="润色要求选择">
              <ElRadioGroup v-model="polishRequirementPreset" class="mode-tab-group">
                <ElRadioButton v-for="item in polishQuickOptions" :key="item" :label="item">
                  {{ item }}
                </ElRadioButton>
                <ElRadioButton :label="CUSTOM_POLISH_REQUIREMENT">自定义</ElRadioButton>
              </ElRadioGroup>
            </ElFormItem>
          </ElForm>

          <ElForm label-width="100px" class="mt-12">
            <ElFormItem label="任务标题">
              <ElInput v-model.trim="polishForm.title" placeholder="可选，默认按任务类型自动命名" />
            </ElFormItem>

            <ElFormItem label="处理方式">
              <ElRadioGroup v-model="polishForm.mode">
                <ElRadio label="text">文本润色</ElRadio>
                <ElRadio label="document">文档润色</ElRadio>
              </ElRadioGroup>
            </ElFormItem>

            <template v-if="polishForm.mode === 'text'">
              <ElFormItem label="文本内容" required>
                <ElInput
                  v-model.trim="polishForm.text"
                  type="textarea"
                  :rows="8"
                  maxlength="3000"
                  show-word-limit
                  placeholder="请输入要润色的文本，支持 100-3000 字"
                />
              </ElFormItem>
              <ElFormItem label="文本字数">
                <ElInputNumber v-model="polishForm.word_count" :min="100" :step="100" />
              </ElFormItem>
            </template>

            <template v-else>
              <ElFormItem label="上传文档" required>
                <div class="upload-wrap">
                  <div class="upload-action-row">
                    <label class="upload-trigger">
                      <input
                        type="file"
                        accept=".doc,.docx"
                        @change="onFileChange($event, 'polish')"
                      />
                      <ElButton size="small" :icon="UploadFilled">
                        {{
                          polishFileName ? '重新上传文档 (.doc/.docx)' : '点击上传文档 (.doc/.docx)'
                        }}
                      </ElButton>
                    </label>
                    <ElButton text type="primary" @click="handleParseWordCount('polish')">
                      解析字数
                    </ElButton>
                  </div>
                  <div v-if="polishFileName" class="upload-file-row">
                    <span class="success-text">已上传：{{ polishFileName }}</span>
                    <ElButton text type="danger" @click="clearUploadFile('polish')">清除</ElButton>
                  </div>
                  <div class="form-tip">仅支持 doc/docx 格式</div>
                </div>
              </ElFormItem>
              <ElFormItem label="预估字数">
                <ElInputNumber v-model="polishForm.word_count" :min="1000" :step="100" />
              </ElFormItem>
            </template>

            <ElFormItem label="详细要求" required>
              <ElInput
                v-model.trim="polishForm.requirements"
                type="textarea"
                :rows="3"
                placeholder="例如：改得更学术、增强逻辑、简化语句"
              />
            </ElFormItem>

            <ElFormItem>
              <ElButton type="primary" :loading="submitting" @click="handleSubmitCurrent">
                提交润色任务
              </ElButton>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElTabPane>

      <ElTabPane label="辅助工具" name="tools">
        <ElCard shadow="never">
          <template #header>
            <div class="card-title-row">
              <span>文档辅助工具</span>
              <span class="sub-tip">用于自动解析字数和开题字段回填</span>
            </div>
          </template>

          <ElForm label-width="120px">
            <ElFormItem label="字数统计">
              <div class="upload-wrap">
                <div class="upload-action-row">
                  <label class="upload-trigger">
                    <input
                      type="file"
                      accept=".doc,.docx"
                      @change="onFileChange($event, 'toolWordCount')"
                    />
                    <ElButton size="small" :icon="UploadFilled">
                      {{
                        toolWordCountFileName
                          ? '重新上传文档 (.doc/.docx)'
                          : '点击上传文档 (.doc/.docx)'
                      }}
                    </ElButton>
                  </label>
                  <ElButton @click="handleParseWordCount('toolWordCount')">解析字数</ElButton>
                </div>
                <div v-if="toolWordCountFileName" class="upload-file-row">
                  <span class="success-text">已上传：{{ toolWordCountFileName }}</span>
                  <ElButton text type="danger" @click="clearUploadFile('toolWordCount')">
                    清除
                  </ElButton>
                </div>
                <div class="form-tip">仅支持 doc/docx 格式</div>
              </div>
            </ElFormItem>

            <ElFormItem label="开题解析">
              <div class="upload-wrap">
                <div class="upload-action-row">
                  <label class="upload-trigger">
                    <input
                      type="file"
                      accept=".doc,.docx"
                      @change="onFileChange($event, 'toolProposal')"
                    />
                    <ElButton size="small" :icon="UploadFilled">
                      {{
                        toolProposalFileName
                          ? '重新上传文档 (.doc/.docx)'
                          : '点击上传文档 (.doc/.docx)'
                      }}
                    </ElButton>
                  </label>
                  <ElButton @click="handleParseProposal('toolProposal')">解析开题</ElButton>
                </div>
                <div v-if="toolProposalFileName" class="upload-file-row">
                  <span class="success-text">已上传：{{ toolProposalFileName }}</span>
                  <ElButton text type="danger" @click="clearUploadFile('toolProposal')">
                    清除
                  </ElButton>
                </div>
                <div class="form-tip">仅支持 doc/docx 格式</div>
              </div>
            </ElFormItem>

            <ElFormItem label="解析结果">
              <pre class="result-box">{{ toolResultText || '暂无解析结果' }}</pre>
            </ElFormItem>
          </ElForm>
        </ElCard>
      </ElTabPane>
    </ElTabs>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject } from 'vue'
  import { UploadFilled } from '@element-plus/icons-vue'
  import { yylwStoreKey, type YylwPageStore } from '../store'

  const s = inject(yylwStoreKey) as YylwPageStore | undefined
  if (!s) throw new Error('Yylw store missing')

  const dedupMode = s.dedupMode
  const rewriteForm = s.rewriteForm
  const polishForm = s.polishForm
  const toolResultText = s.toolResultText
  const uploadFiles = s.uploadFiles as Record<string, File | null>
  const submitting = s.submitting

  const onFileChange = s.onFileChange as (ev: Event, key: string) => void
  const clearUploadFile = s.clearUploadFile as (key: string) => void
  const handleParseWordCount = s.handleParseWordCount as (fileKey?: string) => Promise<void>
  const handleParseProposal = s.handleParseProposal as (fileKey?: string) => Promise<void>
  const handleSubmitCurrent = s.handleSubmitCurrent as () => Promise<void>

  const rewriteModeOptions = [
    {
      value: 'duplicate',
      label: '降重复率',
      desc: '优先降低重复率，适合查重前处理。'
    },
    {
      value: 'aigc',
      label: '降 AIGC',
      desc: '降低 AI 痕迹，保持原文语义表达。'
    },
    {
      value: 'both',
      label: '双降模式',
      desc: '同时处理重复率与 AIGC，适合最终稿。'
    }
  ]

  const platformOptions = [
    { value: 'cnki', label: '知网' },
    { value: 'vip', label: '维普' },
    { value: 'other', label: '格子达' },
    { value: 'paperyy', label: 'Paper 系列' }
  ]

  const polishQuickOptions = ['改得更学术', '简化语句', '增强逻辑', '修正语法', '表达更正式']
  const CUSTOM_POLISH_REQUIREMENT = '__custom__'

  const rewriteModeDesc = computed(() => {
    const current = rewriteModeOptions.find((item) => item.value === rewriteForm.rewrite_mode)
    return current?.desc || '请选择降重模式'
  })

  const polishRequirementPreset = computed({
    get: () => {
      return polishQuickOptions.includes(polishForm.requirements)
        ? polishForm.requirements
        : CUSTOM_POLISH_REQUIREMENT
    },
    set: (value: string) => {
      if (value === CUSTOM_POLISH_REQUIREMENT) {
        if (polishQuickOptions.includes(polishForm.requirements)) {
          polishForm.requirements = ''
        }
        return
      }
      polishForm.requirements = value
    }
  })

  const rewriteFileName = computed(() => uploadFiles.rewrite?.name || '')
  const polishFileName = computed(() => uploadFiles.polish?.name || '')
  const toolWordCountFileName = computed(() => uploadFiles.toolWordCount?.name || '')
  const toolProposalFileName = computed(() => uploadFiles.toolProposal?.name || '')
</script>

<style scoped lang="scss">
  .dedup-tab {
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

    .mode-card-wrap {
      margin-bottom: 10px;
    }

    .mode-tab-group {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    .mt-12 {
      margin-top: 12px;
    }

    .upload-wrap {
      width: 100%;
      display: flex;
      flex-direction: column;
      gap: 6px;
    }

    .upload-action-row {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px;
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
      font-size: 12px;
      color: var(--el-text-color-secondary);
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

    @media (max-width: 768px) {
      .card-title-row {
        flex-direction: column;
        align-items: flex-start;
      }

      .mode-tab-group {
        width: 100%;
      }
    }
  }
</style>
