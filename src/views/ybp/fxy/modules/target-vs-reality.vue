<template>
  <div class="art-card h-100 p-5 mb-5 max-sm:mb-4" v-loading="loading">
    <div class="art-card-header">
      <div class="title">
        <h4>本月与上月对比</h4>
      </div>
    </div>

    <ArtBarChart
      class="p-5"
      height="12rem"
      :data="revenueData"
      :xAxisData="['订单']"
      :showAxisLine="false"
      :showLegend="true"
      barWidth="28%"
    />

    <div class="px-5 mt-4">
      <div v-for="item in totalItems" :key="item.label" class="flex-c mb-5 last:mb-0">
        <div class="flex-c justify-start w-3/5 text-sm">
          <div class="w-10 h-10 mr-3 text-lg rounded-md flex-cc" :class="item.iconClass">
            <ArtSvgIcon :icon="item.icon" />
          </div>

          <div class="flex flex-col items-start">
            <span class="text-base text-g-800">{{ item.label }}</span>
            <span class="mt-1 text-xs text-g-500">{{ item.subLabel }}</span>
          </div>
        </div>
        <div class="text-lg font-normal" :class="item.valueClass">{{ item.value }}</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisMonthCompare } from '@/api/ybp/fxyapi'
  import type { BarDataItem } from '@/types/component/chart'

  interface Props {
    monthCompare: FxyAnalysisMonthCompare
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    monthCompare: () => ({
      month_orders: 0,
      last_month_orders: 0,
      month_completion_rate: 0,
      last_month_completion_rate: 0
    })
  })

  const loading = computed(() => props.loading)

  const revenueData = computed<BarDataItem[]>(() => [
    {
      name: '本月',
      data: [Number(props.monthCompare.month_orders || 0)]
    },
    {
      name: '上月',
      data: [Number(props.monthCompare.last_month_orders || 0)]
    }
  ])

  const totalItems = computed(() => [
    {
      icon: 'ri:line-chart-line',
      iconClass: 'text-theme bg-theme/12',
      label: '本月完成率',
      subLabel: '当前自然月',
      value: `${Number(props.monthCompare.month_completion_rate || 0).toFixed(2)}%`,
      valueClass: 'text-theme'
    },
    {
      icon: 'ri:history-line',
      iconClass: 'text-success bg-success/12',
      label: '上月完成率',
      subLabel: '上一自然月',
      value: `${Number(props.monthCompare.last_month_completion_rate || 0).toFixed(2)}%`,
      valueClass: 'text-success'
    }
  ])
</script>
