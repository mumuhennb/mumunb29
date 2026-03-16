<template>
  <div class="art-card h-82 p-5 mb-5 max-sm:mb-4" v-loading="loading">
    <div class="art-card-header">
      <div class="title">
        <h4>地区分布</h4>
      </div>
    </div>

    <ArtRingChart
      v-if="hasData"
      :data="ringData"
      :color="['#4C87F3', '#22C55E', '#F59E0B', '#F97316', '#EC4899', '#A855F7']"
      :radius="['46%', '60%']"
      :showTooltip="true"
    />
    <div v-else class="analysis-empty">近30天暂无地区分布数据</div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisGeo } from '@/api/ybp/fxyapi'

  interface Props {
    geo: FxyAnalysisGeo
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    geo: () => ({
      provinces: [],
      top: []
    })
  })

  const loading = computed(() => props.loading)

  const ringData = computed(() => {
    const top = props.geo?.top || []
    if (top.length > 0) {
      return top.map((item) => ({
        name: item.name || '-',
        value: Number(item.count || 0)
      }))
    }
    return []
  })

  const hasData = computed(() => ringData.value.some((item) => Number(item.value || 0) > 0))
</script>

<style scoped>
  .analysis-empty {
    height: calc(100% - 30px);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--art-gray-500, #909399);
    font-size: 13px;
  }
</style>
