<template>
  <div class="art-card h-105 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>订单趋势</h4>
        <p>近一年订单量趋势</p>
      </div>
    </div>
    <ArtLineChart
      height="calc(100% - 56px)"
      :data="xvalShow"
      :xAxisData="xlabShow"
      :showAreaColor="true"
      :showAxisLine="false"
      :zeroAsEmpty="false"
    />
  </div>
</template>

<script setup lang="ts">
  const props = defineProps<{
    xlab?: string[]
    xval?: number[]
  }>()

  const fallbackLabels = [
    '1月',
    '2月',
    '3月',
    '4月',
    '5月',
    '6月',
    '7月',
    '8月',
    '9月',
    '10月',
    '11月',
    '12月'
  ]

  const xlabShow = computed(() => (props.xlab?.length ? props.xlab : fallbackLabels))
  const xvalShow = computed(() => {
    const vals = Array.isArray(props.xval) ? props.xval : []
    return xlabShow.value.map((_, idx) => Number(vals[idx] ?? 0))
  })
</script>
