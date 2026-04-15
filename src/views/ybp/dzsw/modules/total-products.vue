<template>
  <div class="art-card h-53 p-5 pt-3.5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4 class="text-2xl font-medium">{{ data.total.toLocaleString() }}</h4>
        <p>{{ data.label || '近30天活跃课程' }}</p>
      </div>
    </div>

    <ArtBarChart
      :showAxisLabel="false"
      :showAxisLine="false"
      :showSplitLine="false"
      :data="trendData"
      height="7rem"
      barWidth="18px"
    />
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceTotalProductsData
  }

  const props = defineProps<Props>()

  const trendData = computed(() => {
    const list = Array.isArray(props.data.trend) ? [...props.data.trend] : []
    while (list.length < 6) {
      list.push(0)
    }
    return list.slice(0, 6)
  })
</script>
