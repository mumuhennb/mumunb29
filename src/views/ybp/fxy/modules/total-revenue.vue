<template>
  <div class="art-card h-100 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>本月订单/代理</h4>
      </div>
    </div>
    <ArtBarChart
      height="calc(100% - 30px)"
      :data="revenueData"
      :xAxisData="xAxisData"
      :showLegend="true"
      :showAxisLine="false"
      barWidth="40%"
      :loading="loading"
    />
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

  const sliceFrom = computed(() => {
    const total = props.monthLine?.days?.length || 0
    return total > 14 ? total - 14 : 0
  })

  const xAxisData = computed(() => (props.monthLine.days || []).slice(sliceFrom.value))

  const revenueData = computed<BarDataItem[]>(() => {
    const orders = (props.monthLine.orders || []).slice(sliceFrom.value).map((v) => Number(v || 0))
    const agents = (props.monthLine.agents || []).slice(sliceFrom.value).map((v) => Number(v || 0))
    return [
      {
        name: '订单',
        data: orders
      },
      {
        name: '代理新增',
        data: agents
      }
    ]
  })
</script>
