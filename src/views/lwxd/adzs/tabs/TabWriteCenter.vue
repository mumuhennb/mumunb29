<template>
  <div class="write-center-page">
    <div class="step-progress">
      <div class="step-progress-bar" :style="{ width: progressPercent + '%' }"></div>
      <button
        v-for="item in stepItems"
        :key="item.step"
        type="button"
        class="step-item"
        :class="{ active: step === item.step, completed: step > item.step }"
        @click="jumpStep(item.step)"
      >
        <span class="step-number">{{ item.step }}</span>
        <span class="step-title">{{ item.title }}</span>
      </button>
    </div>

    <div class="step-mobile">
      <span>{{ step }}/7</span>
      <span>{{ currentStepTitle }}</span>
    </div>

    <div v-show="step === 1" class="step-panel">
      <ElForm label-width="96px">
        <ElFormItem label="论文标题" required>
          <div class="title-row">
            <ElInput
              v-model.trim="paper.title"
              placeholder="请输入论文标题"
              maxlength="100"
              clearable
            />
            <ElButton type="primary" :loading="busy.title" @click="togglePaperTitleSuggest">
              智能推荐
            </ElButton>
          </div>
        </ElFormItem>

        <div v-show="paperTitleSuggestOpen" class="suggest-panel">
          <ElForm label-width="96px">
            <ElFormItem label="研究方向">
              <ElInput
                v-model.trim="paperTitleSuggest.researchInterest"
                maxlength="200"
                placeholder="输入研究方向/关键词"
                clearable
              />
            </ElFormItem>
            <ElFormItem label="研究类型">
              <ElSelect v-model="paperTitleSuggest.titleType" style="width: 220px">
                <ElOption label="实证研究" value="empirical" />
                <ElOption label="理论研究" value="theoretical" />
                <ElOption label="案例研究" value="case" />
                <ElOption label="对比研究" value="comparative" />
                <ElOption label="综述研究" value="review" />
              </ElSelect>
              <ElButton type="primary" text :loading="busy.title" @click="generateTitleSuggestions">
                生成推荐题目
              </ElButton>
            </ElFormItem>
          </ElForm>

          <div class="suggest-list">
            <div v-if="paperTitleSuggestions.length === 0" class="empty-tip">
              填写方向后点击“生成推荐题目”
            </div>
            <button
              v-for="(title, idx) in paperTitleSuggestions"
              :key="title + idx"
              type="button"
              class="suggest-item"
              @click="usePaperTitle(title)"
            >
              {{ title }}
            </button>
          </div>
        </div>
      </ElForm>
    </div>

    <div v-show="step === 2" class="step-panel">
      <ElForm label-width="116px" v-loading="paperFormLoading">
        <ElFormItem
          v-for="field in paperFormFields"
          :key="field.field"
          :label="field.title"
          :required="Boolean(field.required)"
        >
          <ElInput
            v-if="field.widget === 'WidgetInput'"
            v-model="paperFormValues[field.field]"
            :placeholder="field.placeholder || '请输入' + field.title"
            :maxlength="field.maxlength || undefined"
            :disabled="Boolean(field.disabled)"
            clearable
          />

          <ElSelect
            v-else-if="field.widget === 'WidgetSelect'"
            v-model="paperFormValues[field.field]"
            :disabled="Boolean(field.disabled)"
            clearable
            style="width: 100%"
          >
            <ElOption
              v-for="opt in field.options || []"
              :key="String(opt)"
              :label="String(opt)"
              :value="opt"
            />
          </ElSelect>

          <ElRadioGroup
            v-else-if="field.widget === 'WidgetRadio'"
            v-model="paperFormValues[field.field]"
            :disabled="Boolean(field.disabled)"
          >
            <ElRadio v-for="opt in field.options || []" :key="String(opt)" :label="opt">
              {{ opt }}
            </ElRadio>
          </ElRadioGroup>

          <ElInput
            v-else-if="field.widget === 'WidgetTextarea'"
            v-model="paperFormValues[field.field]"
            type="textarea"
            :rows="field.rows || 4"
            :maxlength="field.maxlength || undefined"
            :placeholder="field.placeholder || '请输入' + field.title"
            :disabled="Boolean(field.disabled)"
            show-word-limit
          />

          <ElInput
            v-else
            v-model="paperFormValues[field.field]"
            :placeholder="field.placeholder || '请输入' + field.title"
            :disabled="Boolean(field.disabled)"
            clearable
          />
        </ElFormItem>
      </ElForm>
    </div>

    <div v-show="step === 3" class="step-panel">
      <div class="resource-tip"> 图表资源可粘贴 JSON 数组，或每行填写一个资源名称/链接。 </div>
      <ElInput
        v-model="galleryText"
        type="textarea"
        :rows="12"
        placeholder='示例: [{"name":"折线图A","url":"https://..."}] 或逐行填写'
      />
      <div class="resource-actions">
        <ElButton @click="applyGalleryResources">应用图表资源</ElButton>
        <ElTag type="success">已选 {{ paper.galleryResources.length }} 项</ElTag>
      </div>
    </div>

    <div v-show="step === 4" class="step-panel">
      <ElForm label-width="104px">
        <ElFormItem label="文献范围">
          <ElSelect v-model="paper.wxtype" style="width: 220px">
            <ElOption label="全部文献" value="all" />
            <ElOption label="中文文献" value="zh" />
            <ElOption label="英文文献" value="en" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="文献关键词">
          <div class="title-row">
            <ElInput
              v-model.trim="literatureKeyword"
              placeholder="默认使用研究方向/论文标题"
              clearable
            />
            <ElButton :loading="paperLiteratureLoading" @click="queryLiterature">检索文献</ElButton>
          </div>
        </ElFormItem>
      </ElForm>

      <div v-if="paperLiteratureRows.length > 0" class="literature-box">
        <label
          v-for="row in paperLiteratureRows"
          :key="String(row.id) + String(row.title)"
          class="literature-item"
        >
          <ElCheckbox v-model="row._picked" @change="pickPaperLiteraturesFromRows" />
          <div class="lit-main">
            <div class="lit-title">{{ row.title || '未命名文献' }}</div>
            <div class="lit-sub">
              {{ row.author || '-' }}
              <span v-if="row.year">· {{ row.year }}</span>
              <span v-if="row.source">· {{ row.source }}</span>
            </div>
          </div>
        </label>
      </div>

      <div class="resource-tip mt8">可手动补充文献（支持 JSON 数组或逐行文献名称）</div>
      <ElInput
        v-model="literatureText"
        type="textarea"
        :rows="8"
        placeholder='示例: [{"title":"文献A"}] 或逐行填写文献标题'
      />
      <div class="resource-actions">
        <ElButton @click="applyLiteratures">应用文献资源</ElButton>
        <ElTag type="success">已选 {{ paper.literatures.length }} 条</ElTag>
      </div>
    </div>

    <div v-show="step === 5" class="step-panel">
      <ElForm label-width="110px">
        <ElFormItem label="三级目录">
          <ElSwitch v-model="paper.threeLevel" active-text="开启" inactive-text="关闭" />
        </ElFormItem>
      </ElForm>
      <div class="resource-actions">
        <ElButton :loading="busy.outline" type="primary" @click="generateOutline">
          生成大纲
        </ElButton>
        <ElTag v-if="paper.recordId" type="info">记录ID {{ paper.recordId }}</ElTag>
      </div>
      <ElInput
        v-model="paper.outline"
        type="textarea"
        :rows="16"
        placeholder="大纲内容（支持 JSON 或文本）"
      />
    </div>

    <div v-show="step === 6" class="step-panel">
      <div class="template-switch">
        <ElButton
          :type="paperTemplateQuery.type === 'public' ? 'primary' : 'default'"
          @click="switchPaperTemplateType('public')"
        >
          公共模板
        </ElButton>
        <ElButton
          :type="paperTemplateQuery.type === 'private' ? 'primary' : 'default'"
          @click="switchPaperTemplateType('private')"
        >
          私有模板
        </ElButton>
      </div>

      <div class="title-row mt8">
        <ElInput
          v-model.trim="paperTemplateQuery.keyword"
          placeholder="输入模板名称搜索"
          clearable
          @keyup.enter="searchPaperTemplates"
        />
        <ElButton :loading="paperTemplateLoading" @click="searchPaperTemplates">搜索</ElButton>
      </div>

      <div class="template-grid" v-loading="paperTemplateLoading">
        <button
          v-for="row in paperTemplates"
          :key="templateRowId(row) || String(row.name || row.title)"
          type="button"
          class="template-card"
          :class="{ selected: templateRowId(row) === selectedTemplateId }"
          @click="selectPaperTemplate(row)"
        >
          <div class="template-cover">
            <img
              v-if="row.cover || row.image || row.url"
              :src="String(row.cover || row.image || row.url)"
              alt="template"
            />
            <div v-else class="template-fallback">模板</div>
          </div>
          <div class="template-name">{{ row.name || row.title || '未命名模板' }}</div>
        </button>
      </div>

      <div class="template-page">
        <ElPagination
          layout="total, prev, pager, next"
          :current-page="paperTemplateQuery.page"
          :page-size="paperTemplateQuery.size"
          :total="paperTemplateQuery.total"
          @current-change="onPaperTemplatePageChange"
        />
      </div>
    </div>

    <div v-show="step === 7" class="step-panel">
      <ElForm label-width="120px">
        <ElFormItem label="增值服务">
          <ElSpace wrap>
            <ElSwitch v-model="paper.ktbg" active-text="开题报告" />
            <ElSwitch v-model="paper.rws" active-text="任务书" />
            <ElSwitch v-model="paper.jiangchong" active-text="AIGC降重" />
          </ElSpace>
        </ElFormItem>
      </ElForm>

      <div class="summary-box">
        <div class="summary-row">
          <span>论文标题</span>
          <span>{{ paper.title || '-' }}</span>
        </div>
        <div class="summary-row">
          <span>模板</span>
          <span>{{ selectedTemplateName }}</span>
        </div>
        <div class="summary-row">
          <span>文献数量</span>
          <span>{{ paper.literatures.length }}</span>
        </div>
        <div class="summary-row">
          <span>图表数量</span>
          <span>{{ paper.galleryResources.length }}</span>
        </div>
        <div class="summary-row total">
          <span>应扣金额</span>
          <span>¥{{ money(paperPrice) }}</span>
        </div>
      </div>
    </div>

    <div class="nav-buttons" :class="{ single: step === 1 }">
      <ElButton v-if="step > 1" @click="goPrev">上一步</ElButton>
      <ElButton v-if="step < 7" type="primary" @click="goNext">
        {{ step === 1 ? '开始创作' : '下一步' }}
      </ElButton>
      <ElButton v-else type="primary" :loading="busy.submit" @click="submitOrder"
        >提交订单</ElButton
      >
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed, inject, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const busy = s.busy
  const money = s.money
  const txt = s.txt

  const paper = s.paper
  const stepRef = s.writeCenterStep
  const paperPrice = s.paperPrice

  const paperTitleSuggestOpen = s.paperTitleSuggestOpen
  const paperTitleSuggest = s.paperTitleSuggest
  const paperTitleSuggestions = s.paperTitleSuggestions

  const paperFormLoading = s.paperFormLoading
  const paperFormFields = s.paperFormFields
  const paperFormValues = s.paperFormValues

  const paperTemplateLoading = s.paperTemplateLoading
  const paperTemplates = s.paperTemplates
  const paperTemplateQuery = s.paperTemplateQuery

  const paperLiteratureLoading = s.paperLiteratureLoading
  const paperLiteratureRows = s.paperLiteratureRows

  const onTitle = s.onTitle
  const usePaperTitle = s.usePaperTitle
  const togglePaperTitleSuggest = s.togglePaperTitleSuggest
  const setWriteCenterStep = s.setWriteCenterStep
  const loadPaperFormFields = s.loadPaperFormFields
  const loadPaperTemplates = s.loadPaperTemplates
  const onPaperOutline = s.onPaperOutline
  const onPaperSubmit = s.onPaperSubmit
  const loadPaperLiteratures = s.loadPaperLiteratures
  const pickPaperLiteraturesFromRows = s.pickPaperLiteraturesFromRows
  const setPaperGalleryResources = s.setPaperGalleryResources
  const setPaperLiteratures = s.setPaperLiteratures
  const switchPaperTemplateType = s.switchPaperTemplateType
  const searchPaperTemplates = s.searchPaperTemplates
  const onPaperTemplatePageChange = s.onPaperTemplatePageChange
  const selectPaperTemplate = s.selectPaperTemplate
  const syncPaperFromFormValues = s.syncPaperFromFormValues

  const literatureKeyword = ref('')
  const galleryText = ref('')
  const literatureText = ref('')

  const step = computed(() => Number(stepRef.value || 1))
  const stepItems = [
    { step: 1, title: '输入标题' },
    { step: 2, title: '完善信息' },
    { step: 3, title: '图表资源' },
    { step: 4, title: '文献资源' },
    { step: 5, title: '编辑大纲' },
    { step: 6, title: '选择模板' },
    { step: 7, title: '选择服务' }
  ]

  const progressPercent = computed(() => ((step.value - 1) / (stepItems.length - 1)) * 100)
  const currentStepTitle = computed(
    () => stepItems.find((item) => item.step === step.value)?.title || '输入标题'
  )

  const selectedTemplateId = computed(() => txt(paper.templateId))
  const selectedTemplateName = computed(() => {
    const selectedId = selectedTemplateId.value
    const selected = (paperTemplates.value || []).find(
      (row: any) => templateRowId(row) === selectedId
    )
    return txt(selected?.name, selected?.title, selected?.template_name, '未选择')
  })

  function templateRowId(row: any) {
    return txt(row?.id, row?.template_id, row?.tempId, row?.templateId)
  }

  function jumpStep(target: number) {
    if (target > step.value) {
      for (let i = step.value; i < target; i += 1) {
        if (!validateStep(i)) return
      }
    }
    setWriteCenterStep(target)
  }

  function goPrev() {
    setWriteCenterStep(step.value - 1)
  }

  function goNext() {
    if (!validateStep(step.value)) return
    if (step.value === 3) applyGalleryResources()
    if (step.value === 4) applyLiteratures()
    setWriteCenterStep(step.value + 1)
  }

  function validateStep(current: number) {
    if (current === 1 && !txt(paper.title)) {
      ElMessage.warning('请先输入论文标题')
      return false
    }
    if (current === 2) {
      syncPaperFromFormValues()
      if (Number(paper.wordCount || 0) <= 0) {
        ElMessage.warning('请完善总字数')
        return false
      }
    }
    if (current === 5 && !txt(paper.outline)) {
      ElMessage.warning('请先生成或填写大纲')
      return false
    }
    if (current === 6 && !txt(paper.templateId)) {
      ElMessage.warning('请选择模板')
      return false
    }
    return true
  }

  function applyGalleryResources() {
    setPaperGalleryResources(galleryText.value)
    ElMessage.success('图表资源已应用')
  }

  function applyLiteratures() {
    pickPaperLiteraturesFromRows()
    if (txt(literatureText.value)) {
      const fromPicker = Array.isArray(paper.literatures) ? [...paper.literatures] : []
      setPaperLiteratures(literatureText.value)
      const fromManual = Array.isArray(paper.literatures) ? [...paper.literatures] : []
      const merged = [...fromPicker, ...fromManual]
      const seen = new Set<string>()
      const deduped = merged.filter((row: any, idx: number) => {
        const k = txt(row?.id, row?.title, row?.name, idx + 1)
        if (!k) return false
        if (seen.has(k)) return false
        seen.add(k)
        return true
      })
      setPaperLiteratures(deduped)
    }
    ElMessage.success('文献资源已应用')
  }

  async function queryLiterature() {
    if (txt(literatureKeyword.value)) {
      paperFormValues.literatureKeyword = txt(literatureKeyword.value)
    }
    await loadPaperLiteratures()
  }

  async function generateOutline() {
    applyLiteratures()
    await onPaperOutline()
  }

  async function generateTitleSuggestions() {
    await onTitle()
  }

  async function submitOrder() {
    if (!validateStep(7)) return
    applyGalleryResources()
    applyLiteratures()
    await onPaperSubmit()
  }

  onMounted(() => {
    if (!Array.isArray(paperFormFields.value) || paperFormFields.value.length === 0) {
      void loadPaperFormFields()
    }
    if (!Array.isArray(paperTemplates.value) || paperTemplates.value.length === 0) {
      void loadPaperTemplates(false)
    }
    if (Array.isArray(paper.galleryResources) && paper.galleryResources.length > 0) {
      galleryText.value = JSON.stringify(paper.galleryResources, null, 2)
    }
    if (Array.isArray(paper.literatures) && paper.literatures.length > 0) {
      literatureText.value = JSON.stringify(paper.literatures, null, 2)
    }
  })
</script>

<style scoped lang="scss">
  .write-center-page {
    padding: 2px 0 0;

    .step-progress {
      position: relative;
      display: grid;
      grid-template-columns: repeat(7, minmax(0, 1fr));
      gap: 8px;
      margin-bottom: 14px;
      padding: 8px;
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 10px;
      background: linear-gradient(90deg, #f8fbff 0%, #ffffff 100%);

      .step-progress-bar {
        position: absolute;
        left: 0;
        right: 0;
        top: 30px;
        height: 2px;
        background: linear-gradient(90deg, var(--el-color-primary), #5dc2ff);
        transform-origin: left;
        z-index: 0;
      }

      .step-item {
        position: relative;
        z-index: 1;
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 4px;
        border: none;
        background: transparent;
        cursor: pointer;
        padding: 4px 2px;

        .step-number {
          width: 22px;
          height: 22px;
          border-radius: 50%;
          background: #dfe8f5;
          color: #4c5a73;
          font-size: 12px;
          line-height: 22px;
          text-align: center;
          font-weight: 600;
        }

        .step-title {
          font-size: 12px;
          color: #607087;
          white-space: nowrap;
        }

        &.active .step-number,
        &.completed .step-number {
          background: var(--el-color-primary);
          color: #fff;
        }

        &.active .step-title,
        &.completed .step-title {
          color: var(--el-color-primary);
          font-weight: 600;
        }
      }
    }

    .step-mobile {
      display: none;
      margin-bottom: 10px;
      font-size: 13px;
      color: var(--el-text-color-secondary);
      justify-content: space-between;
    }

    .step-panel {
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 10px;
      padding: 14px;
      background: #fff;
    }

    .title-row {
      display: grid;
      grid-template-columns: 1fr auto;
      gap: 8px;
      width: 100%;
      align-items: center;
    }

    .suggest-panel {
      border: 1px dashed var(--el-border-color);
      border-radius: 8px;
      padding: 10px;
      margin: 0 0 14px;
      background: #f8fbff;
    }

    .suggest-list {
      display: grid;
      gap: 8px;

      .empty-tip {
        color: var(--el-text-color-secondary);
        font-size: 12px;
      }

      .suggest-item {
        text-align: left;
        border: 1px solid var(--el-border-color);
        border-radius: 8px;
        background: #fff;
        cursor: pointer;
        padding: 8px 10px;
        color: var(--el-text-color-primary);
      }

      .suggest-item:hover {
        border-color: var(--el-color-primary);
        color: var(--el-color-primary);
      }
    }

    .resource-tip {
      margin-bottom: 8px;
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }

    .mt8 {
      margin-top: 8px;
    }

    .resource-actions {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 10px;
      flex-wrap: wrap;
    }

    .literature-box {
      max-height: 320px;
      overflow: auto;
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 8px;
      padding: 8px;
      margin-bottom: 8px;

      .literature-item {
        display: grid;
        grid-template-columns: auto 1fr;
        gap: 10px;
        align-items: start;
        border: 1px solid var(--el-border-color-lighter);
        border-radius: 8px;
        padding: 8px;
        margin-bottom: 8px;
      }

      .lit-title {
        font-size: 13px;
        color: var(--el-text-color-primary);
      }

      .lit-sub {
        margin-top: 2px;
        color: var(--el-text-color-secondary);
        font-size: 12px;
      }
    }

    .template-switch {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
    }

    .template-grid {
      margin-top: 12px;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
      gap: 10px;

      .template-card {
        border: 1px solid var(--el-border-color);
        border-radius: 8px;
        background: #fff;
        padding: 8px;
        text-align: left;
        cursor: pointer;
      }

      .template-card.selected {
        border-color: var(--el-color-primary);
        box-shadow: 0 0 0 1px color-mix(in srgb, var(--el-color-primary) 30%, white);
      }

      .template-cover {
        height: 90px;
        border-radius: 6px;
        background: #f5f7fa;
        overflow: hidden;
        display: flex;
        align-items: center;
        justify-content: center;

        img {
          width: 100%;
          height: 100%;
          object-fit: cover;
        }
      }

      .template-fallback {
        color: var(--el-text-color-secondary);
        font-size: 12px;
      }

      .template-name {
        margin-top: 8px;
        font-size: 13px;
        color: var(--el-text-color-primary);
      }
    }

    .template-page {
      margin-top: 10px;
      display: flex;
      justify-content: flex-end;
    }

    .summary-box {
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 8px;
      padding: 12px;
      background: #fcfdff;

      .summary-row {
        display: flex;
        justify-content: space-between;
        gap: 10px;
        padding: 6px 0;
        font-size: 13px;
        color: var(--el-text-color-primary);
      }

      .summary-row.total {
        border-top: 1px dashed var(--el-border-color);
        margin-top: 6px;
        padding-top: 10px;
        font-weight: 700;
      }
    }

    .nav-buttons {
      margin-top: 12px;
      display: flex;
      justify-content: space-between;
      gap: 8px;
    }

    .nav-buttons.single {
      justify-content: flex-end;
    }

    @media (max-width: 992px) {
      .step-progress {
        display: none;
      }

      .step-mobile {
        display: flex;
      }

      .title-row {
        grid-template-columns: 1fr;
      }

      .template-page {
        justify-content: center;
      }
    }
  }
</style>
