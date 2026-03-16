<template>
  <ArtSearchBar
    ref="searchBarRef"
    v-model="formData"
    :items="formItems"
    :showExpand="false"
    @reset="handleReset"
    @search="handleSearch"
  />
</template>

<script setup lang="ts">
  import type { DlglAgentListParams } from '@/api/grzx/dlglapi'

  interface Props {
    modelValue: DlglAgentListParams
  }

  interface Emits {
    (e: 'update:modelValue', value: DlglAgentListParams): void
    (e: 'search', params: DlglAgentListParams): void
    (e: 'reset'): void
  }

  const props = defineProps<Props>()
  const emit = defineEmits<Emits>()
  const searchBarRef = ref()

  const formData = computed({
    get: () => props.modelValue,
    set: (val) => emit('update:modelValue', val)
  })

  const typeOptions = [
    { label: 'UID', value: 1 },
    { label: '账号', value: 2 },
    { label: '邀请码', value: 3 },
    { label: '昵称', value: 4 },
    { label: '费率', value: 5 },
    { label: '余额', value: 6 },
    { label: '最后在线', value: 7 }
  ]

  const statusOptions = [
    { label: '全部', value: '' },
    { label: '正常', value: '1' },
    { label: '封禁', value: '0' }
  ]

  const formItems = computed(() => [
    {
      label: '字段',
      key: 'type',
      type: 'select',
      span: 5,
      props: {
        options: typeOptions,
        clearable: false
      }
    },
    {
      label: '内容',
      key: 'qq',
      type: 'input',
      span: 7,
      placeholder: '请输入关键词'
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      span: 5,
      props: {
        options: statusOptions,
        clearable: false
      }
    }
  ])

  const handleReset = () => {
    emit('reset')
  }

  const handleSearch = async () => {
    await searchBarRef.value.validate()
    emit('search', formData.value)
  }
</script>
