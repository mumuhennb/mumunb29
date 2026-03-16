<template>
  <ArtLineChartCard
    class="mb-5 max-sm:mb-4"
    :value="data.value"
    label="购物车转化率"
    :percentage="data.percentage"
    :height="13.5"
    :chartData="chartData"
    :showAreaColor="true"
  />
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceCartConversionRateData
  }

  const props = defineProps<Props>()
  const data = computed(() => props.data)
  const chartData = computed(() =>
    Array.isArray(data.value.chartData) ? data.value.chartData : []
  )
</script>
