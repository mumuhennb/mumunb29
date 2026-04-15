<template>
  <div class="art-card p-5 mb-5 h-105 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>订单趋势</h4>
        <p>近5个月：总订单 vs 已完成</p>
      </div>
    </div>

    <ArtDualBarCompareChart
      :positiveData="positiveData"
      :negativeData="negativeData"
      :xAxisData="xAxisData"
      :yAxisMin="data.yAxisMin"
      :yAxisMax="data.yAxisMax"
      height="19rem"
    />
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceSalesTrendData
  }

  const props = defineProps<Props>()
  const data = computed(() => props.data)

  const positiveData = computed(() =>
    Array.isArray(data.value.positive) ? data.value.positive : []
  )
  const negativeData = computed(() =>
    Array.isArray(data.value.negative) ? data.value.negative : []
  )
  const xAxisData = computed(() => (Array.isArray(data.value.xAxis) ? data.value.xAxis : []))
</script>
