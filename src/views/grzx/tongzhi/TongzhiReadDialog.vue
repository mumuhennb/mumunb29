<template>
  <ElDialog
    :model-value="modelValue"
    width="720px"
    :title="title || '公告详情'"
    top="8vh"
    append-to-body
    modal-append-to-body
    :teleported="true"
    lock-scroll
    destroy-on-close
    @update:model-value="handleVisibleChange"
  >
    <div class="tongzhi-meta">
      <ElTag v-if="publishTime" size="small" effect="plain">发布时间：{{ publishTime }}</ElTag>
      <ElTag v-if="author" size="small" effect="plain">发布人：{{ author }}</ElTag>
    </div>

    <div v-if="displayContent" class="tongzhi-content">{{ displayContent }}</div>
    <ElEmpty v-else description="暂无公告内容" />

    <template #footer>
      <ElButton type="primary" @click="handleVisibleChange(false)">关闭</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import { computed } from 'vue'

  defineOptions({ name: 'TongzhiReadDialog' })

  const props = withDefaults(
    defineProps<{
      modelValue: boolean
      title?: string
      content?: string
      publishTime?: string
      author?: string
    }>(),
    {
      title: '',
      content: '',
      publishTime: '',
      author: ''
    }
  )

  const emit = defineEmits<{
    'update:modelValue': [value: boolean]
  }>()

  const displayContent = computed(() => String(props.content || '').trim())

  const handleVisibleChange = (value: boolean) => {
    emit('update:modelValue', value)
  }
</script>

<style scoped lang="scss">
  .tongzhi-meta {
    display: flex;
    gap: 8px;
    margin-bottom: 12px;
    flex-wrap: wrap;
  }

  .tongzhi-content {
    min-height: 120px;
    max-height: 56vh;
    overflow-y: auto;
    line-height: 1.75;
    font-size: 14px;
    color: var(--el-text-color-primary);
    white-space: pre-wrap;
    word-break: break-word;
    padding-right: 4px;
  }
</style>
