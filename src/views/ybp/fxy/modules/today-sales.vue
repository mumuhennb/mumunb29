<template>
  <div class="art-card h-82 p-5 mb-5 overflow-hidden max-lg:h-auto max-sm:mb-4" v-loading="loading">
    <div class="art-card-header pr-0">
      <div class="title">
        <h4>今日核心指标</h4>
        <p>与昨日对比</p>
      </div>
      <div class="text-xs text-g-500">数据来源：订单与操作日志</div>
    </div>

    <div class="mt-2">
      <ElRow :gutter="20">
        <ElCol :span="6" :xs="24" v-for="item in salesData" :key="item.label">
          <div
            class="flex px-5 flex-col justify-center h-55 border border-g-300/85 rounded-xl max-lg:mb-4 max-sm:flex-row max-sm:justify-between max-sm:items-center max-sm:h-40"
          >
            <div class="size-12 rounded-lg flex-cc bg-theme/10">
              <ArtSvgIcon :icon="item.icon" class="text-xl text-theme" />
            </div>

            <div class="max-sm:ml-4 mt-3.5 max-sm:mt-0 max-sm:text-end">
              <ArtCountTo
                class="text-2xl font-medium"
                :target="item.value"
                :duration="1200"
                :decimals="item.decimals"
                :prefix="item.prefix"
              />
              <p class="mt-2 text-base text-g-600 max-sm:mt-1">{{ item.label }}</p>
              <small class="text-g-500 mt-1 max-sm:mt-0.5">
                较昨日
                <span class="font-medium" :class="item.change >= 0 ? 'text-success' : 'text-danger'">
                  {{ formatChange(item.change) }}
                </span>
              </small>
            </div>
          </div>
        </ElCol>
      </ElRow>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { FxyAnalysisCards } from '@/api/ybp/fxyapi'

  interface Props {
    cards: FxyAnalysisCards
    loading?: boolean
  }

  interface SalesDataItem {
    label: string
    value: number
    change: number
    icon: string
    prefix?: string
    decimals?: number
  }

  const props = withDefaults(defineProps<Props>(), {
    loading: false,
    cards: () => ({
      today_orders: 0,
      yesterday_orders: 0,
      today_check: 0,
      yesterday_check: 0,
      today_addtask: 0,
      yesterday_addtask: 0,
      today_invite: 0,
      yesterday_invite: 0,
      week_orders: 0,
      month_orders: 0,
      today_fee: 0,
      yesterday_fee: 0,
      total_fee: 0
    })
  })

  const loading = computed(() => props.loading)

  const calcChangePercent = (current: number, previous: number) => {
    if (Math.abs(previous) < 0.000001) {
      return current > 0 ? 100 : 0
    }
    return ((current - previous) / previous) * 100
  }

  const formatChange = (value: number) => `${value >= 0 ? '+' : ''}${value.toFixed(2)}%`

  const salesData = computed<SalesDataItem[]>(() => {
    const c = props.cards
    const todayOrders = Number(c.today_orders || 0)
    const yesterdayOrders = Number(c.yesterday_orders || 0)
    const todayFee = Number(c.today_fee || 0)
    const yesterdayFee = Number(c.yesterday_fee || 0)
    const todayCheck = Number(c.today_check || 0)
    const yesterdayCheck = Number(c.yesterday_check || 0)
    const todayInvite = Number(c.today_invite || 0)
    const yesterdayInvite = Number(c.yesterday_invite || 0)

    return [
      {
        label: '今日订单',
        value: todayOrders,
        change: calcChangePercent(todayOrders, yesterdayOrders),
        icon: 'ri:file-list-3-line',
        decimals: 0
      },
      {
        label: '今日扣费',
        value: todayFee,
        change: calcChangePercent(todayFee, yesterdayFee),
        icon: 'ri:money-cny-circle-line',
        prefix: '¥',
        decimals: 2
      },
      {
        label: '今日查课',
        value: todayCheck,
        change: calcChangePercent(todayCheck, yesterdayCheck),
        icon: 'ri:search-line',
        decimals: 0
      },
      {
        label: '今日新增代理',
        value: todayInvite,
        change: calcChangePercent(todayInvite, yesterdayInvite),
        icon: 'ri:user-add-line',
        decimals: 0
      }
    ]
  })
</script>
