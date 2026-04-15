<template>
  <div class="art-card h-100 p-5 mb-5 max-sm:mb-4" v-loading="loading">
    <div class="art-card-header">
      <div class="title">
        <h4>订单质量趋势</h4>
      </div>
    </div>
    <ArtLineChart
      height="calc(100% - 30px)"
      :data="chartData"
      :xAxisData="xAxisData"
      :showLegend="true"
      :showAxisLabel="true"
      :showAxisLine="false"
      :showSplitLine="true"
      :showAreaColor="true"
    />
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisWeekQuality } from '@/api/ybp/fxyapi'
  import type { LineDataItem } from '@/types/component/chart'

  interface Props {
    weekQuality: FxyAnalysisWeekQuality
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    weekQuality: () => ({
      days: [],
      completion_rate: [],
      failure_rate: []
    })
  })

  const loading = computed(() => props.loading)

  const xAxisData = computed(() => {
    const days = Array.isArray(props.weekQuality.days) ? props.weekQuality.days : []
    return days.length ? days : ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  })

  const chartData = computed<LineDataItem[]>(() => {
    const len = xAxisData.value.length
    const completion = Array.isArray(props.weekQuality.completion_rate)
      ? [...props.weekQuality.completion_rate]
      : []
    const failure = Array.isArray(props.weekQuality.failure_rate)
      ? [...props.weekQuality.failure_rate]
      : []
    while (completion.length < len) completion.push(0)
    while (failure.length < len) failure.push(0)
    return [
      {
        name: '完成率%',
        data: completion,
        areaStyle: { startOpacity: 0.08, endOpacity: 0 }
      },
      {
        name: '失败率%',
        data: failure,
        areaStyle: { startOpacity: 0.08, endOpacity: 0 }
      }
    ]
  })
</script>
