<template>
  <ArtDataListCard
    class="mb-5 max-sm:mb-4"
    :maxCount="4"
    :list="dataList"
    title="最近操作日志"
    subtitle="最新状态变化"
    :showMoreButton="true"
    @more="handleMore"
  />
</template>

<script setup lang="ts">
  import { useRouter } from 'vue-router'

  interface Props {
    data: Api.Dashboard.EcommerceTransactionListData
  }

  interface TransactionItem {
    title: string
    status: string
    time: string
    class: string
    icon: string
  }

  const props = defineProps<Props>()
  const router = useRouter()

  const dataList = computed<TransactionItem[]>(() => {
    const list = Array.isArray(props.data.list) ? props.data.list : []
    return list.map((item) => ({
      title: item.title || '-',
      status: item.status || '-',
      time: item.time || '-',
      class: item.className || 'bg-info/12 text-info',
      icon: item.icon || 'ri:notification-3-line'
    }))
  })

  const handleMore = (): void => {
    router.push('/grzx/czrz')
  }
</script>
