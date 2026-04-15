<template>
  <div class="art-card h-53 p-5 pt-3.5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4 class="text-2xl font-medium">{{ data.total.toLocaleString() }}</h4>
        <p>本月较上月 {{ data.monthGrowthPercent.toFixed(2) }}%</p>
      </div>
    </div>

    <ArtRingChart
      :data="ringData"
      :color="['#4C87F3', '#93F1B4', '#8BD8FC', '#F56C6C']"
      :radius="['56%', '76%']"
      height="7rem"
      :showLabel="false"
      :borderRadius="0"
    />
    <div class="mt-2 text-xs text-g-600">
      今日待处理 {{ Number(data.todayPending || 0) }} · 今日异常 {{ Number(data.todayFailed || 0) }}
    </div>
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceTotalOrderVolumeData
  }

  const props = defineProps<Props>()

  const ringData = computed(() => {
    if (Array.isArray(props.data.ring) && props.data.ring.length) {
      return props.data.ring
    }
    return [
      { name: '已完成', value: 0 },
      { name: '进行中', value: 0 },
      { name: '待处理', value: 0 },
      { name: '异常/取消', value: 0 }
    ]
  })
</script>
