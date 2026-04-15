<template>
  <div class="art-card h-100 p-5 mb-5 max-sm:mb-4" v-loading="loading">
    <div class="art-card-header">
      <div class="title">
        <h4>本周订单与代理</h4>
      </div>
    </div>
    <ArtBarChart
      height="calc(100% - 30px)"
      :data="revenueData"
      :xAxisData="xAxisData"
      :showLegend="true"
      :showAxisLine="false"
      barWidth="18%"
    />
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisWeekSummary } from '@/api/ybp/fxyapi'
  import type { BarDataItem } from '@/types/component/chart'

  interface Props {
    weekSummary: FxyAnalysisWeekSummary
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    weekSummary: () => ({
      days: [],
      orders: [],
      invites: [],
      fees: []
    })
  })

  const loading = computed(() => props.loading)

  const xAxisData = computed(() => {
    const days = Array.isArray(props.weekSummary.days) ? props.weekSummary.days : []
    return days.length ? days : ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  })

  const revenueData = computed<BarDataItem[]>(() => {
    const len = xAxisData.value.length
    const orders = Array.isArray(props.weekSummary.orders) ? [...props.weekSummary.orders] : []
    const invites = Array.isArray(props.weekSummary.invites) ? [...props.weekSummary.invites] : []
    while (orders.length < len) orders.push(0)
    while (invites.length < len) invites.push(0)
    return [
      {
        name: '订单量',
        data: orders
      },
      {
        name: '新增代理',
        data: invites
      }
    ]
  })
</script>
