<template>
  <ArtLineChartCard
    class="mb-5 max-sm:mb-4"
    :value="data.value"
    label="本月订单完成率"
    :percentage="data.percentage"
    :height="13.5"
    :chartData="chartData"
    :showAreaColor="true"
    :zeroAsEmpty="false"
  />
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceCartConversionRateData
  }

  const props = defineProps<Props>()
  const data = computed(() => props.data)
  const chartData = computed(() => {
    const list = Array.isArray(data.value.chartData) ? data.value.chartData : []
    if (list.length > 0) return list
    const fallback = Number(data.value.value || 0)
    return [fallback, fallback]
  })
</script>
