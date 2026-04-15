<template>
  <div class="art-card p-5 pt-3.5 mb-5 h-46 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4 class="text-2xl">
          <span>{{ data.percent }}%</span>
          <ArtSvgIcon
            :icon="isPositive ? 'ri:arrow-right-up-line' : 'ri:arrow-right-down-line'"
            class="text-lg ml-1"
            :class="isPositive ? 'text-success' : 'text-danger'"
          />
        </h4>
        <p>本周扣费增长</p>
      </div>
    </div>

    <ArtLineChart
      :showAreaColor="true"
      :showAxisLabel="false"
      :showAxisLine="false"
      :showSplitLine="false"
      :data="trendData"
      barWidth="16px"
      height="5rem"
    />
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceSalesGrowthData
  }

  const props = defineProps<Props>()
  const data = computed(() => props.data)
  const trendData = computed(() => (Array.isArray(data.value.trend) ? data.value.trend : []))
  const isPositive = computed(() => data.value.percent >= 0)
</script>
