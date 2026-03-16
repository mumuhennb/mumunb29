<template>
  <div class="art-card h-100 p-5 mb-5 max-sm:mb-4" v-loading="loading">
    <div class="art-card-header">
      <div class="title">
        <h4>订单完成度</h4>
      </div>
    </div>

    <div class="mt-6">
      <div class="text-4xl font-semibold text-theme">{{ completionRate.toFixed(2) }}%</div>
      <p class="text-g-500 mt-2">完成率（已完成 / 全部）</p>
    </div>

    <div class="mt-8">
      <div class="mb-4">
        <div class="flex justify-between text-sm mb-2">
          <span>已完成</span>
          <span>{{ completed }}</span>
        </div>
        <ElProgress :percentage="completedPercent" :show-text="false" :stroke-width="8" />
      </div>

      <div>
        <div class="flex justify-between text-sm mb-2">
          <span>进行中</span>
          <span>{{ processing }}</span>
        </div>
        <ElProgress
          :percentage="processingPercent"
          :show-text="false"
          :stroke-width="8"
          color="#f59e0b"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisOrderPie } from '@/api/ybp/fxyapi'

  interface Props {
    orderPie: FxyAnalysisOrderPie
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    orderPie: () => ({
      total: 0,
      completed: 0,
      processing: 0,
      completion_rate: 0
    })
  })

  const loading = computed(() => props.loading)
  const total = computed(() => Number(props.orderPie.total || 0))
  const completed = computed(() => Number(props.orderPie.completed || 0))
  const processing = computed(() => Number(props.orderPie.processing || 0))
  const completionRate = computed(() => Number(props.orderPie.completion_rate || 0))

  const completedPercent = computed(() => {
    if (total.value <= 0) return 0
    return Math.min(100, Math.max(0, Number(((completed.value / total.value) * 100).toFixed(2))))
  })

  const processingPercent = computed(() => {
    if (total.value <= 0) return 0
    return Math.min(100, Math.max(0, Number(((processing.value / total.value) * 100).toFixed(2))))
  })
</script>
