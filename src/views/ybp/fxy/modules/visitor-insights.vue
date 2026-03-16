<template>
  <div class="art-card h-82 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>本周操作趋势</h4>
      </div>
    </div>
    <ArtLineChart
      v-if="hasData"
      height="calc(100% - 30px)"
      :data="chartData"
      :xAxisData="xAxisData"
      :showLegend="true"
      :showAxisLabel="true"
      :showAxisLine="false"
      :showSplitLine="true"
      :loading="loading"
    />
    <div v-else class="analysis-empty">本周暂无操作数据</div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisWeekLogs } from '@/api/ybp/fxyapi'
  import type { LineDataItem } from '@/types/component/chart'

  interface Props {
    weekLogs: FxyAnalysisWeekLogs
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    weekLogs: () => ({
      ck: [0, 0, 0, 0, 0, 0, 0],
      add: [0, 0, 0, 0, 0, 0, 0]
    })
  })

  const xAxisData = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  const loading = computed(() => props.loading)

  const normalize = (list: number[] | undefined) => {
    const safe = Array.isArray(list) ? list.slice(0, 7) : []
    while (safe.length < 7) safe.push(0)
    return safe.map((v) => Number(v || 0))
  }

  const chartData = computed<LineDataItem[]>(() => [
    {
      name: '查课',
      data: normalize(props.weekLogs?.ck)
    },
    {
      name: '添加任务',
      data: normalize(props.weekLogs?.add)
    }
  ])

  const hasData = computed(() => {
    return chartData.value.some((item) => item.data.some((val) => val > 0))
  })
</script>

<style scoped>
  .analysis-empty {
    height: calc(100% - 30px);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--art-gray-500, #909399);
    font-size: 13px;
  }
</style>
