<template>
  <div class="mb-5 max-sm:mb-4" v-loading="loading">
    <ElRow :gutter="16">
      <ElCol
        v-for="item in cardItems"
        :key="item.label"
        :xl="8"
        :lg="12"
        :md="12"
        :sm="12"
        :xs="24"
        class="stat-item"
      >
        <div class="art-card p-4 h-35 flex flex-col justify-between max-sm:h-30">
          <div class="flex items-center gap-2">
            <div class="size-9 rounded-lg flex-cc bg-theme/10">
              <ArtSvgIcon :icon="item.icon" class="text-lg text-theme" />
            </div>
            <span class="text-sm text-g-600">{{ item.label }}</span>
          </div>
          <div class="text-2xl font-medium mt-2 text-g-900">
            <ArtCountTo
              :target="item.value"
              :decimals="item.decimals"
              :duration="1200"
              :prefix="item.prefix"
            />
          </div>
        </div>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisCards } from '@/api/ybp/fxyapi'

  interface Props {
    cards: FxyAnalysisCards
    loading?: boolean
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    cards: () => ({
      today_check: 0,
      today_addtask: 0,
      week_orders: 0,
      month_orders: 0,
      today_fee: 0,
      total_fee: 0
    })
  })

  const loading = computed(() => props.loading)

  const cardItems = computed(() => {
    const c = props.cards
    return [
      {
        label: '今日查课',
        value: Number(c.today_check || 0),
        decimals: 0,
        prefix: '',
        icon: 'ri:search-line'
      },
      {
        label: '今日加单',
        value: Number(c.today_addtask || 0),
        decimals: 0,
        prefix: '',
        icon: 'ri:task-line'
      },
      {
        label: '本周订单',
        value: Number(c.week_orders || 0),
        decimals: 0,
        prefix: '',
        icon: 'ri:calendar-check-line'
      },
      {
        label: '本月订单',
        value: Number(c.month_orders || 0),
        decimals: 0,
        prefix: '',
        icon: 'ri:file-list-3-line'
      },
      {
        label: '今日消费',
        value: Number(c.today_fee || 0),
        decimals: 2,
        prefix: '¥',
        icon: 'ri:money-cny-circle-line'
      },
      {
        label: '累计消费',
        value: Number(c.total_fee || 0),
        decimals: 2,
        prefix: '¥',
        icon: 'ri:funds-line'
      }
    ]
  })
</script>

<style scoped>
  .stat-item {
    margin-bottom: 16px;
  }
</style>
