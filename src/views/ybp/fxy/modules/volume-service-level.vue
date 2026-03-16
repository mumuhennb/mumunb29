<template>
  <div class="art-card h-82 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>近7日趋势</h4>
      </div>
    </div>

    <ArtBarChart
      v-if="hasData"
      class="mt-6"
      height="14.3rem"
      :data="volumeServiceData"
      :xAxisData="serviceCategories"
      :showLegend="true"
      :showAxisLine="false"
      :stack="true"
      barWidth="28%"
      :loading="loading"
    />
    <div v-else class="analysis-empty">近7日暂无订单/代理趋势数据</div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisMonthLine } from '@/api/ybp/fxyapi'
  import type { BarDataItem } from '@/types/component/chart'

  interface Props {
    monthLine: FxyAnalysisMonthLine
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    monthLine: () => ({
      days: [],
      orders: [],
      agents: []
    })
  })

  const loading = computed(() => props.loading)

  const recentStart = computed(() => {
    const total = props.monthLine?.days?.length || 0
    return total > 7 ? total - 7 : 0
  })

  const serviceCategories = computed(() => (props.monthLine.days || []).slice(recentStart.value))

  const volumeServiceData = computed<BarDataItem[]>(() => [
    {
      name: '订单',
      data: (props.monthLine.orders || []).slice(recentStart.value).map((v) => Number(v || 0)),
      stack: 'total'
    },
    {
      name: '代理',
      data: (props.monthLine.agents || []).slice(recentStart.value).map((v) => Number(v || 0)),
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
