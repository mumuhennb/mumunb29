<template>
  <div class="art-card h-82 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>业务量与服务水平</h4>
      </div>
    </div>

    <ArtBarChart
      v-if="hasData"
      class="mt-6"
      height="14.3rem"
      :data="volumeServiceData"
      :xAxisData="xAxisData"
      :showLegend="true"
      :showAxisLine="false"
      :stack="true"
      barWidth="22%"
      :loading="loading"
    />
    <div v-else class="analysis-empty">近7日暂无业务趋势数据</div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisWeekSummary, FxyAnalysisWeekLogs } from '@/api/ybp/fxyapi'
  import type { BarDataItem } from '@/types/component/chart'

  interface Props {
    weekSummary: FxyAnalysisWeekSummary
    weekLogs: FxyAnalysisWeekLogs
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    weekSummary: () => ({
      days: [],
      orders: [],
      invites: [],
      fees: []
    }),
    weekLogs: () => ({
      ck: [],
      add: []
    })
  })

  const loading = computed(() => props.loading)

  const xAxisData = computed(() => {
    const days = Array.isArray(props.weekSummary.days) ? props.weekSummary.days : []
    return days.length ? days : ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  })

  const volumeServiceData = computed<BarDataItem[]>(() => [
    {
      name: '查课',
      data: (props.weekLogs.ck || []).map((v) => Number(v || 0)),
      stack: 'total'
    },
    {
      name: '添加任务',
      data: (props.weekLogs.add || []).map((v) => Number(v || 0)),
      stack: 'total'
    }
  ])

  const hasData = computed(() => {
    return volumeServiceData.value.some((series) => series.data.some((val) => Number(val || 0) > 0))
  })
</script>

<style scoped>
  .analysis-empty {
    height: 14.3rem;
    margin-top: 1.5rem;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--art-gray-500, #909399);
    font-size: 13px;
  }
</style>
