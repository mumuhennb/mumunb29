<template>
  <ElCard shadow="never" class="ppt-tab">
    <template #header>
      <div class="row-between">
        <span class="title">PPT智能制作</span>
        <ElTag type="danger">价格 ¥{{ money(price('adppt')) }}</ElTag>
      </div>
    </template>

    <div class="steps">
      <button type="button" class="step" :class="{ active: step === 1 }" @click="step = 1">
        1. 输入主题
      </button>
      <button
        type="button"
        class="step"
        :class="{ active: step === 2 }"
        :disabled="!ppt.outline"
        @click="step = 2"
      >
        2. 编辑大纲
      </button>
      <button
        type="button"
        class="step"
        :class="{ active: step === 3 }"
        :disabled="!ppt.outline"
        @click="openTemplateStep"
      >
        3. 选择模板并提交
      </button>
    </div>

    <div v-show="step === 1" class="panel">
      <ElForm label-width="110px">
        <ElFormItem label="PPT标题" required>
          <ElInput v-model.trim="ppt.title" maxlength="120" placeholder="例如：人工智能在教育中的应用" />
        </ElFormItem>
        <ElFormItem label="作者">
          <ElInput v-model.trim="ppt.topic" maxlength="60" placeholder="可选" />
        </ElFormItem>
        <ElFormItem label="章节数量">
          <ElInputNumber v-model="ppt.chapterCount" :min="3" :max="12" />
        </ElFormItem>
        <ElFormItem label="每章小节范围">
          <ElInput v-model.trim="ppt.sectionRange" placeholder="默认 3-6" style="max-width: 240px" />
        </ElFormItem>
        <ElFormItem>
          <ElButton type="primary" :loading="busy.pptOutline" @click="generateOutline">
            生成大纲
          </ElButton>
        </ElFormItem>
      </ElForm>
    </div>

    <div v-show="step === 2" class="panel">
      <div class="tips">支持直接编辑文本大纲；每行会作为一个要点同步提交。</div>
      <ElInput
        v-model="ppt.outline"
        type="textarea"
        :rows="16"
        placeholder="请先生成大纲，或手动填写大纲内容"
      />
      <div class="actions">
        <ElButton @click="step = 1">返回上一步</ElButton>
        <ElButton type="primary" @click="openTemplateStep">下一步：选模板</ElButton>
      </div>
    </div>

    <div v-show="step === 3" class="panel">
      <ElForm inline>
        <ElFormItem label="模板关键词">
          <ElInput
            v-model.trim="ppt.tplName"
            placeholder="输入模板关键词"
            clearable
            style="width: 260px"
            @keyup.enter="loadPptTpl"
          />
        </ElFormItem>
        <ElFormItem>
          <ElButton :loading="busy.pptTpl" @click="loadPptTpl">加载模板</ElButton>
        </ElFormItem>
      </ElForm>

      <div v-loading="busy.pptTpl" class="template-grid">
        <button
          v-for="t in ppt.templates"
          :key="String(t.id || t.template_id || t.name)"
          type="button"
          class="template-card"
          :class="{ selected: isSelected(t) }"
          @click="selectTemplate(t)"
        >
          <div class="cover">
            <img v-if="t.cover || t.image || t.url" :src="String(t.cover || t.image || t.url)" alt="template" />
            <span v-else>模板</span>
          </div>
          <div class="name">{{ tplLabel(t) }}</div>
        </button>
      </div>

      <div class="pager">
        <ElPagination
          background
          layout="prev, pager, next, total"
          :current-page="Number(ppt.templatePage || 1)"
          :page-size="Number(ppt.templateSize || 12)"
          :total="Number(ppt.templateTotal || 0)"
          @current-change="onPptTemplatePageChange"
        />
      </div>

      <div class="actions">
        <ElButton @click="step = 2">返回上一步</ElButton>
        <ElButton type="primary" :loading="busy.pptSubmit" @click="onPptSubmit">
          提交订单
        </ElButton>
      </div>
    </div>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const step = ref(1)
  const ppt = s.ppt
  const busy = s.busy
  const money = s.money
  const price = s.price
  const txt = s.txt
  const tplLabel = s.tplLabel

  const loadPptTpl = s.loadPptTpl
  const onPptOutline = s.onPptOutline
  const onPptSubmit = s.onPptSubmit
  const onPptTemplatePageChange = s.onPptTemplatePageChange

  async function generateOutline() {
    await onPptOutline()
    if (txt(ppt.outline)) step.value = 2
  }

  async function openTemplateStep() {
    if (!txt(ppt.outline)) {
      ElMessage.warning('请先生成或填写大纲')
      return
    }
    step.value = 3
    if (!Array.isArray(ppt.templates) || ppt.templates.length === 0) {
      await loadPptTpl()
    }
  }

  function isSelected(row: Record<string, any>) {
    return txt(row.id, row.template_id) === txt(ppt.templateId)
  }

  function selectTemplate(row: Record<string, any>) {
    ppt.templateId = txt(row.id, row.template_id)
  }
</script>

<style scoped lang="scss">
  .ppt-tab {
    .row-between {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    .title {
      font-weight: 600;
    }

    .steps {
      display: flex;
      gap: 8px;
      margin-bottom: 12px;
      flex-wrap: wrap;
    }

    .step {
      border: 1px solid var(--el-border-color);
      background: #fff;
      border-radius: 8px;
      padding: 6px 10px;
      font-size: 13px;
      color: var(--el-text-color-regular);
      cursor: pointer;
    }

    .step.active {
      color: var(--el-color-primary);
      border-color: var(--el-color-primary);
      background: color-mix(in srgb, var(--el-color-primary) 8%, white);
    }

    .step:disabled {
      opacity: 0.5;
      cursor: not-allowed;
    }

    .panel {
      border: 1px solid var(--el-border-color-lighter);
      border-radius: 10px;
      padding: 12px;
    }

    .tips {
      color: var(--el-text-color-secondary);
      font-size: 12px;
      margin-bottom: 8px;
    }

    .template-grid {
      margin-top: 10px;
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
      gap: 10px;
      min-height: 120px;
    }

    .template-card {
      border: 1px solid var(--el-border-color);
      border-radius: 8px;
      padding: 8px;
      background: #fff;
      cursor: pointer;
      text-align: left;
    }

    .template-card.selected {
      border-color: var(--el-color-primary);
      box-shadow: 0 0 0 1px color-mix(in srgb, var(--el-color-primary) 24%, white);
    }

    .cover {
      height: 90px;
      border-radius: 6px;
      background: var(--el-fill-color-lighter);
      display: flex;
      align-items: center;
      justify-content: center;
      overflow: hidden;
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }

    .cover img {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .name {
      margin-top: 8px;
      font-size: 13px;
      color: var(--el-text-color-primary);
      word-break: break-all;
    }

    .pager {
      margin-top: 10px;
      display: flex;
      justify-content: flex-end;
    }

    .actions {
      margin-top: 10px;
      display: flex;
      justify-content: flex-end;
      gap: 8px;
    }
  }
</style>
