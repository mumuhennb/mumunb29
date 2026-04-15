<template>
  <div class="art-card p-5 h-[28.2rem] mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>月度扣费对比</h4>
        <p>近6个月：总扣费 vs 已完成扣费</p>
      </div>
    </div>

    <ArtBarChart
      :showAxisLabel="true"
      :showAxisLine="false"
      :showSplitLine="true"
      :data="barData"
      :xAxisData="xAxisData"
      :showLegend="true"
      legendPosition="top"
      barWidth="18px"
      height="calc(100% - 155px)"
    />
    <div class="flex justify-around mt-10">
      <div class="flex-c">
        <div class="flex-cc size-10.5 mr-2.5 text-theme bg-theme/10 rounded-lg">
          <ArtSvgIcon icon="ri:money-cny-circle-line" class="text-xl" />
        </div>
        <div>
          <p class="text-lg">¥{{ data.onlineSales.toLocaleString() }}</p>
          <span class="text-sm">已完成扣费</span>
        </div>
      </div>
      <div class="flex-c">
        <div class="flex-cc size-10.5 mr-2.5 text-theme bg-theme/10 rounded-lg">
          <ArtSvgIcon icon="ri:heart-3-line" class="text-xl" />
        </div>
        <div>
          <p class="text-lg">¥{{ data.offlineSales.toLocaleString() }}</p>
          <span class="text-sm">未完成扣费</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceAnnualSalesData
  }

  const props = defineProps<Props>()
  const data = computed(() => props.data)
  const xAxisData = computed(() => {
    const months = Array.isArray(data.value.months) ? data.value.months : []
    if (months.length) return months
    return ['-']
  })
  const barData = computed(() => {
    const len = xAxisData.value.length || 1
    const total = Array.isArray(data.value.totalBars) ? [...data.value.totalBars] : []
    const completed = Array.isArray(data.value.completedBars) ? [...data.value.completedBars] : []
    while (total.length < len) total.push(0)
    while (completed.length < len) completed.push(0)
    return [
      { name: '总扣费', data: total },
      { name: '已完成', data: completed }
    ]
  })
</script>
