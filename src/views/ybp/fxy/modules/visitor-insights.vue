<template>
  <div class="art-card h-82 p-5 mb-5 max-sm:mb-4" v-loading="loading">
    <div class="art-card-header">
      <div class="title">
        <h4>月度订单洞察</h4>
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
  import type { FxyAnalysisMonthTrend } from '@/api/ybp/fxyapi'
  import type { LineDataItem } from '@/types/component/chart'

  interface Props {
    monthTrend: FxyAnalysisMonthTrend
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    monthTrend: () => ({
      months: [],
      orders: [],
      invites: []
    })
  })

  const loading = computed(() => props.loading)

  const xAxisData = computed(() => {
    const months = Array.isArray(props.monthTrend.months) ? props.monthTrend.months : []
    return months.length ? months : ['-']
  })

  const chartData = computed<LineDataItem[]>(() => {
    const len = xAxisData.value.length
    const orders = Array.isArray(props.monthTrend.orders) ? [...props.monthTrend.orders] : []
    const invites = Array.isArray(props.monthTrend.invites) ? [...props.monthTrend.invites] : []
    while (orders.length < len) orders.push(0)
    while (invites.length < len) invites.push(0)
    return [
      {
        name: '订单量',
        data: orders,
        areaStyle: { startOpacity: 0.08, endOpacity: 0 }
      },
      {
        name: '新增代理',
        data: invites,
        areaStyle: { startOpacity: 0.08, endOpacity: 0 }
      }
    ]
  })
</script>
