<template>
  <div class="art-card p-5 pt-3.5 mb-5 h-46 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4 class="text-2xl">
          <span>{{ data.value.toLocaleString() }}</span>
          <ArtSvgIcon icon="ri:arrow-right-up-line" class="text-success text-lg ml-1" />
        </h4>
        <p>本周订单数</p>
      </div>
    </div>

    <ArtBarChart
      :showAxisLabel="false"
      :showAxisLine="false"
      :showSplitLine="false"
      :data="trendData"
      barWidth="16px"
      height="5.6rem"
    />
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceProductSalesData
  }

  const props = defineProps<Props>()

  const data = computed(() => props.data)
  const trendData = computed(() => (Array.isArray(data.value.trend) ? data.value.trend : []))
</script>
