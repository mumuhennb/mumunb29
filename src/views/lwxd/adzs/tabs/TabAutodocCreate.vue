<template>
  <ElCard shadow="never" class="autodoc-create-tab">
    <template #header>
      <div class="row-between">
        <span class="title">制作新模板</span>
        <ElTag type="info">旧版 createautodoc 核心流程</ElTag>
      </div>
    </template>

    <ElAlert type="warning" :closable="false" show-icon>
      当前页面先对齐旧版的“模板创建主流程”（模板元信息 + 配置JSON保存）。
      复杂样式编辑器与素材上传将继续在后续迭代补齐。
    </ElAlert>

    <ElForm label-width="110px" class="form">
      <ElFormItem label="模板名称" required>
        <ElInput v-model.trim="autodocForm.name" maxlength="120" placeholder="例如：本科论文标准模板A" />
      </ElFormItem>
      <ElFormItem label="模板标题">
        <ElInput v-model.trim="autodocForm.title" maxlength="180" placeholder="可选" />
      </ElFormItem>
      <ElFormItem label="模板说明">
        <ElInput v-model.trim="autodocForm.description" type="textarea" :rows="3" placeholder="可选：模板适用范围、格式特点等" />
      </ElFormItem>

      <ElFormItem label="配置JSON">
        <ElInput
          v-model="autodocForm.configText"
          type="textarea"
          :rows="14"
          placeholder='示例：{"sections":[{"name":"摘要"},{"name":"正文"}],"format":{"font":"宋体","size":"小四"}}'
        />
      </ElFormItem>

      <ElFormItem>
        <ElSpace>
          <ElButton @click="fillExample">填充示例</ElButton>
          <ElButton @click="resetAutodocForm">重置</ElButton>
          <ElButton type="primary" :loading="busy.autodocCreate" @click="onAutodocCreate">
            创建模板
          </ElButton>
        </ElSpace>
      </ElFormItem>
    </ElForm>
  </ElCard>
</template>

<script setup lang="ts">
  import { inject } from 'vue'
  import { adzsStoreKey, type AdzsPageStore } from '../store'

  const s = inject(adzsStoreKey) as AdzsPageStore | undefined
  if (!s) throw new Error('Adzs store missing')

  const autodocForm = s.autodocForm
  const busy = s.busy
  const onAutodocCreate = s.onAutodocCreate
  const resetAutodocForm = s.resetAutodocForm

  function fillExample() {
    autodocForm.configText = JSON.stringify(
      {
        sections: [
          { name: '摘要', required: true },
          { name: '关键词', required: true },
          { name: '目录', required: true },
          { name: '正文', required: true },
          { name: '参考文献', required: true }
        ],
        format: {
          font: '宋体',
          fontSize: '小四',
          lineSpacing: '1.5'
        }
      },
      null,
      2
    )
  }
</script>

<style scoped lang="scss">
  .autodoc-create-tab {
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

    .form {
      margin-top: 12px;
    }
  }
</style>
