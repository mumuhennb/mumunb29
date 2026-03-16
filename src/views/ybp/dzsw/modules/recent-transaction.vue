<template>
  <ArtTimelineListCard
    :list="timelineData"
    title="最近交易"
    subtitle="今日订单动态"
    class="h-[27.8rem] mb-5 max-sm:mb-4"
  />
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceRecentTransactionData
  }

  interface TimelineItem {
    time: string
    status: string
    content: string
    code?: string
  }

  const props = defineProps<Props>()

  const timelineData = computed<TimelineItem[]>(() => {
    const list = Array.isArray(props.data.list) ? props.data.list : []
    return list.map((item) => ({
      time: item.time || '-',
      status: item.status || 'rgb(54, 158, 255)',
      content: item.content || '-',
      code: item.code || ''
    }))
  })
</script>
