<template>
  <div class="art-card h-82 p-5 mb-5 overflow-hidden max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>热门平台</h4>
      </div>
    </div>
    <div class="overflow-auto h-full" v-loading="loading">
      <div v-if="rows.length === 0" class="analysis-empty">近30天暂无平台订单数据</div>
      <ArtTable
        v-else
        :data="rows"
        style="width: 100%"
        size="large"
        :border="false"
        :stripe="false"
        :header-cell-style="{ background: 'transparent' }"
      >
        <ElTableColumn prop="name" label="平台" min-width="180" show-overflow-tooltip />
        <ElTableColumn prop="percent" label="占比" min-width="140">
          <template #default="scope">
            <ElProgress
              :percentage="scope.row.percent"
              :color="getColor(scope.row.percent)"
              :stroke-width="6"
              :show-text="false"
            />
          </template>
        </ElTableColumn>
        <ElTableColumn prop="value" label="订单数" width="90" align="right">
          <template #default="scope">
            <span
              :style="{
                color: getColor(scope.row.percent),
                backgroundColor: `rgba(${hexToRgb(getColor(scope.row.percent))}, 0.08)`,
                border: '1px solid',
                padding: '3px 6px',
                borderRadius: '4px',
                fontSize: '12px'
              }"
              >{{ scope.row.value }}</span
            >
          </template>
        </ElTableColumn>
      </ArtTable>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisNameValueItem } from '@/api/ybp/fxyapi'
  import { hexToRgb } from '@/utils/ui'

  interface Props {
    hotOrders: FxyAnalysisNameValueItem[]
    loading?: boolean
  }

  interface ProductRow {
    name: string
    value: number
    percent: number
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    hotOrders: () => []
  })

  const loading = computed(() => props.loading)

  const COLOR_THRESHOLDS = {
    LOW: 25,
    MEDIUM: 50,
    HIGH: 75
  } as const

  const POPULARITY_COLORS = {
    LOW: '#00E096',
    MEDIUM: '#0095FF',
    HIGH: '#F59E0B',
    VERY_HIGH: '#F43F5E'
  } as const

  const rows = computed<ProductRow[]>(() => {
    const list = props.hotOrders || []
    const max = Math.max(...list.map((item) => Number(item.value || 0)), 0)
    return list.map((item) => {
      const value = Number(item.value || 0)
      const percent = max > 0 ? Number(((value / max) * 100).toFixed(2)) : 0
      return {
        name: item.name || '-',
        value,
        percent
      }
    })
  })

  const getColor = (percentage: number): string => {
    if (percentage < COLOR_THRESHOLDS.LOW) return POPULARITY_COLORS.LOW
    if (percentage < COLOR_THRESHOLDS.MEDIUM) return POPULARITY_COLORS.MEDIUM
    if (percentage < COLOR_THRESHOLDS.HIGH) return POPULARITY_COLORS.HIGH
    return POPULARITY_COLORS.VERY_HIGH
  }
</script>

<style scoped>
  .analysis-empty {
    height: calc(100% - 8px);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--art-gray-500, #909399);
    font-size: 13px;
  }
</style>
