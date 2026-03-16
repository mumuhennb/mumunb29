<template>
  <ArtDataListCard
    class="mb-5 max-sm:mb-4"
    :maxCount="4"
    :list="dataList"
    title="最近活动"
    subtitle="订单处理状态"
    :showMoreButton="true"
    @more="handleMore"
  />
</template>

<script setup lang="ts">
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
    // reserve
  }
</script>
