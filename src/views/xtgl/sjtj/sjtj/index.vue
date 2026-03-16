<template>
  <div class="sjtj-page" v-loading="pageLoading">
    <ElRow :gutter="gridGutter" class="section-row">
      <ElCol v-for="card in kpiCards" :key="card.key" :xs="24" :sm="12" :lg="6">
        <ArtStatsCard
          :icon="card.icon"
          :iconStyle="card.iconStyle"
          :boxStyle="card.boxStyle"
          :title="card.title"
          :count="card.value"
          :decimals="card.decimals"
          :description="card.description"
          :textColor="card.textColor"
        />
      </ElCol>
    </ElRow>

    <ElRow :gutter="gridGutter" class="section-row mt-3">
      <ElCol :xs="24" :md="8">
        <ArtLineChartCard
          :value="Number(totalAmount30.toFixed(2))"
          label="近30日成交额"
          :percentage="amountChangePercent"
          :showAreaColor="true"
          :chartData="trendAmountSeries"
          :height="summaryCardHeight"
          date="按自然日汇总"
        />
      </ElCol>
      <ElCol :xs="24" :md="8">
        <ArtBarChartCard
          :value="totalOrders30"
          label="近30日订单量"
          :percentage="orderChangePercent"
          :chartData="trendOrderSeries"
          :height="summaryCardHeight"
          date="按自然日汇总"
          barWidth="38%"
        />
      </ElCol>
      <ElCol :xs="24" :md="8">
        <ArtDonutChartCard
          :value="Number(monthCompletionRate.toFixed(1))"
          title="本月完成率"
          :percentage="monthCompletionRate"
          percentageLabel="当前"
          :data="[monthCompletedOrders, monthPendingOrders]"
          currentValue="已完成"
          previousValue="处理中"
          :height="summaryCardHeight"
        />
      </ElCol>
    </ElRow>

    <ElRow :gutter="gridGutter" class="section-row mt-3">
      <ElCol :xs="24" :lg="16">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">近30日成交趋势</h3>
              <p class="panel-note">成交额与订单量双序列对比</p>
            </div>
          </div>
          <ArtLineChart
            :height="chartHeight"
            :data="trendLineData"
            :xAxisData="trendDays"
            :showLegend="true"
            legendPosition="top"
            symbol="none"
            :showAreaColor="true"
          />
        </div>
      </ElCol>

      <ElCol :xs="24" :lg="8">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">订单状态分布</h3>
              <p class="panel-note">按状态统计数量占比</p>
            </div>
          </div>
          <ArtRingChart
            :height="chartHeight"
            :data="statusPieData"
            :showLegend="!isMobile"
            legendPosition="bottom"
            :radius="['50%', '72%']"
            :borderRadius="6"
            :centerText="statusCenterText"
          />
        </div>
      </ElCol>
    </ElRow>

    <ElRow :gutter="gridGutter" class="section-row mt-3">
      <ElCol :xs="24" :lg="12">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">热销平台 / 货源 Top 10</h3>
              <p class="panel-note">按成交额排序</p>
            </div>
          </div>

          <div v-if="!dataPayload.top_plat?.length" class="empty-wrap">暂无数据</div>

          <ul v-else class="rank-list">
            <li
              v-for="(item, index) in dataPayload.top_plat"
              :key="`${item.ptname}-${index}`"
              class="rank-item"
            >
              <div class="rank-row">
                <div class="rank-main">
                  <span class="rank-index">{{ index + 1 }}</span>
                  <div class="rank-text">
                    <div class="rank-name">{{ item.ptname || '未知平台' }}</div>
                    <div class="rank-meta"
                      >￥{{ formatAmount(item.total_fee) }} ·
                      {{ formatInteger(item.order_cnt) }} 单</div
                    >
                  </div>
                </div>
                <div class="rank-percent">{{ formatRate(platformPercent(item.total_fee)) }}%</div>
              </div>
              <ElProgress
                :percentage="platformPercent(item.total_fee)"
                :show-text="false"
                :stroke-width="6"
                color="var(--el-color-primary)"
              />
            </li>
          </ul>
        </div>
      </ElCol>

      <ElCol :xs="24" :lg="12">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">热门分类 Top 10</h3>
              <p class="panel-note">按订单量排序</p>
            </div>
          </div>

          <div v-if="!dataPayload.top_class?.length" class="empty-wrap">暂无数据</div>

          <ul v-else class="rank-list">
            <li
              v-for="(item, index) in dataPayload.top_class"
              :key="`${item.class_name}-${index}`"
              class="rank-item"
            >
              <div class="rank-row">
                <div class="rank-main">
                  <span class="rank-index">{{ index + 1 }}</span>
                  <div class="rank-text">
                    <div class="rank-name">{{ item.class_name || '未命名分类' }}</div>
                    <div class="rank-meta"
                      >{{ formatInteger(item.order_count) }} 单 · 已完成
                      {{ formatInteger(item.completed_count) }}</div
                    >
                  </div>
                </div>
                <div class="rank-percent">{{ formatRate(item.completion_rate) }}%</div>
              </div>
              <ElProgress
                :percentage="boundPercent(item.completion_rate)"
                :show-text="false"
                :stroke-width="6"
                color="var(--el-color-success)"
              />
            </li>
          </ul>
        </div>
      </ElCol>
    </ElRow>

    <ElRow :gutter="gridGutter" class="section-row mt-3">
      <ElCol :xs="24" :lg="14">
        <div class="art-card panel-card ai-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">DeepSeek 智能运营诊断</h3>
              <p class="panel-note">自动生成亮点、风险与行动建议</p>
            </div>
            <ElTag :type="dataPayload.ai?.ok ? 'success' : 'info'" effect="plain">
              {{ dataPayload.ai?.ok ? '可用' : '不可用' }}
            </ElTag>
          </div>

          <div v-if="dataPayload.ai?.ok && dataPayload.ai?.data" class="ai-body">
            <p class="ai-summary">{{ dataPayload.ai.data.summary || '暂无总结' }}</p>

            <ElRow :gutter="10" class="mt-2 ai-insight-grid">
              <ElCol :xs="24" :md="12">
                <div class="insight-card insight-card-highlight">
                  <div class="insight-card-title">经营亮点</div>
                  <ul class="insight-list">
                    <li
                      v-for="(item, index) in dataPayload.ai.data.highlights"
                      :key="`h-${index}`"
                      class="insight-item insight-item-highlight"
                    >
                      {{ item }}
                    </li>
                    <li v-if="!dataPayload.ai.data.highlights?.length" class="insight-empty"
                      >暂无亮点数据</li
                    >
                  </ul>
                </div>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <div class="insight-card insight-card-risk">
                  <div class="insight-card-title">潜在风险</div>
                  <ul class="insight-list">
                    <li
                      v-for="(item, index) in dataPayload.ai.data.risks"
                      :key="`r-${index}`"
                      class="insight-item insight-item-risk"
                    >
                      {{ item }}
                    </li>
                    <li v-if="!dataPayload.ai.data.risks?.length" class="insight-empty"
                      >暂无风险数据</li
                    >
                  </ul>
                </div>
              </ElCol>
            </ElRow>

            <div class="block-title mt-3">行动建议</div>
            <div
              v-for="(action, index) in dataPayload.ai.data.actions"
              :key="`a-${index}`"
              class="action-item"
              :class="priorityClass(action.priority)"
            >
              <div class="action-top">
                <span class="action-title-text">{{ action.title }}</span>
                <ElTag size="small" effect="plain">{{ action.priority || '中' }}</ElTag>
              </div>
              <p class="action-detail">{{ action.detail }}</p>
            </div>
          </div>

          <ElEmpty v-else description="AI 分析暂不可用">
            <template #default>
              <p class="empty-hint">{{
                dataPayload.ai?.error || '请先配置 ai_deepseek 后重试。'
              }}</p>
            </template>
          </ElEmpty>
        </div>
      </ElCol>

      <ElCol :xs="24" :lg="10">
        <div class="art-card panel-card">
          <div class="panel-head">
            <div>
              <h3 class="panel-title">规则引擎预警</h3>
              <p class="panel-note">异常货源、滞销商品自动识别</p>
            </div>
          </div>

          <div v-if="!allRuleItems.length" class="healthy-wrap">
            <IconifyIconOnline icon="ri:shield-check-line" />
            <span>当前运行健康，未触发预警</span>
          </div>

          <div v-else class="rule-list">
            <div v-for="(item, index) in allRuleItems" :key="`rule-${index}`" class="rule-item">
              <div class="rule-title">{{ item.title }}</div>
              <div class="rule-detail">{{ item.detail }}</div>
            </div>
          </div>
        </div>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import { fetchSjtjOverview, type SjtjOverviewPayload } from '@/api/xtgl/sjtj/sjtj'
  import { isHttpError } from '@/utils/http/error'
  import type { LineDataItem } from '@/types/component/chart'

  defineOptions({ name: 'XtglSjtjOverview' })

  type KpiKey = 'day' | 'week' | 'month' | 'year'

  const emptyPayload: SjtjOverviewPayload = {
    kpi: {
      day: { orders: 0, amount: 0, completed: 0, completion_rate: 0, new_agents: 0 },
      week: { orders: 0, amount: 0, completed: 0, completion_rate: 0, new_agents: 0 },
      month: { orders: 0, amount: 0, completed: 0, completion_rate: 0, new_agents: 0 },
      year: { orders: 0, amount: 0, completed: 0, completion_rate: 0, new_agents: 0 }
    },
    trend: { days: [], amount: [], orders: [] },
    status: { labels: [], counts: [] },
    top_plat: [],
    top_class: [],
    rules: { sources: [], products: [], categories: [] },
    ai: { ok: false, error: '' }
  }

  const viewportWidth = ref(typeof window === 'undefined' ? 1440 : window.innerWidth)

  const isMobile = computed(() => viewportWidth.value < 768)
  const isTablet = computed(() => viewportWidth.value >= 768 && viewportWidth.value < 1200)

  const gridGutter = computed(() => (isMobile.value ? 8 : isTablet.value ? 10 : 12))
  const chartHeight = computed(() =>
    isMobile.value ? '16.5rem' : isTablet.value ? '18rem' : '21rem'
  )
  const summaryCardHeight = computed(() => (isMobile.value ? 12.2 : isTablet.value ? 11 : 10))

  const pageLoading = ref(false)
  const dataPayload = ref<SjtjOverviewPayload>(emptyPayload)

  const kpiCards = computed(() => {
    const cardConfig: Array<{
      key: KpiKey
      title: string
      icon: string
      iconStyle: string
      boxStyle: string
      textColor: string
    }> = [
      {
        key: 'day',
        title: '今日成交额',
        icon: 'ri:sun-line',
        iconStyle: 'bg-theme',
        boxStyle: '!bg-theme/6',
        textColor: 'var(--theme-color)'
      },
      {
        key: 'week',
        title: '本周成交额',
        icon: 'ri:calendar-check-line',
        iconStyle: 'bg-success',
        boxStyle: '!bg-success/8',
        textColor: 'var(--art-success)'
      },
      {
        key: 'month',
        title: '本月成交额',
        icon: 'ri:line-chart-line',
        iconStyle: 'bg-warning',
        boxStyle: '!bg-warning/10',
        textColor: 'var(--art-warning)'
      },
      {
        key: 'year',
        title: '本年成交额',
        icon: 'ri:trophy-line',
        iconStyle: 'bg-secondary',
        boxStyle: '!bg-secondary/8',
        textColor: 'var(--art-secondary)'
      }
    ]

    return cardConfig.map((configItem) => {
      const row = dataPayload.value.kpi[configItem.key]
      return {
        ...configItem,
        value: Number(row.amount || 0),
        decimals: 2,
        description: `订单 ${formatInteger(row.orders)} · 完成率 ${formatRate(row.completion_rate)}% · 新增代理 ${formatInteger(row.new_agents)}`
      }
    })
  })

  const trendDays = computed(() => dataPayload.value.trend.days || [])
  const trendAmountSeries = computed(() =>
    (dataPayload.value.trend.amount || []).map((value) => Number(value || 0))
  )
  const trendOrderSeries = computed(() =>
    (dataPayload.value.trend.orders || []).map((value) => Number(value || 0))
  )

  const trendLineData = computed<LineDataItem[]>(() => {
    return [
      {
        name: '成交额',
        data: trendAmountSeries.value,
        showAreaColor: true,
        smooth: true
      },
      {
        name: '订单数',
        data: trendOrderSeries.value,
        smooth: true,
        symbol: 'none'
      }
    ]
  })

  const totalAmount30 = computed(() => {
    return trendAmountSeries.value.reduce((sum, item) => sum + Number(item || 0), 0)
  })

  const totalOrders30 = computed(() => {
    return trendOrderSeries.value.reduce((sum, item) => sum + Number(item || 0), 0)
  })

  const monthCompletedOrders = computed(() => Number(dataPayload.value.kpi.month.completed || 0))
  const monthPendingOrders = computed(() => {
    const total = Number(dataPayload.value.kpi.month.orders || 0)
    return Math.max(total - monthCompletedOrders.value, 0)
  })

  const monthCompletionRate = computed(() =>
    Number(dataPayload.value.kpi.month.completion_rate || 0)
  )

  const orderChangePercent = computed(() => compareLast7Days(trendOrderSeries.value))
  const amountChangePercent = computed(() => compareLast7Days(trendAmountSeries.value))

  const statusPieData = computed(() => {
    return (dataPayload.value.status.labels || []).map((label, index) => ({
      name: label || '未知状态',
      value: Number(dataPayload.value.status.counts[index] || 0)
    }))
  })

  const statusCenterText = computed(() => {
    return `总订单\n${formatInteger(totalOrders30.value)}`
  })

  const maxPlatformAmount = computed(() => {
    const values = (dataPayload.value.top_plat || []).map((item) => Number(item.total_fee || 0))
    return values.length ? Math.max(...values) : 0
  })

  const allRuleItems = computed(() => {
    const sources = dataPayload.value.rules?.sources || []
    const products = dataPayload.value.rules?.products || []
    const categories = dataPayload.value.rules?.categories || []
    return [...sources, ...products, ...categories]
  })

  function updateViewportWidth() {
    if (typeof window !== 'undefined') {
      viewportWidth.value = window.innerWidth
    }
  }

  onMounted(async () => {
    updateViewportWidth()
    window.addEventListener('resize', updateViewportWidth, { passive: true })
    await refreshAll()
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', updateViewportWidth)
  })
  async function refreshAll() {
    pageLoading.value = true
    try {
      const payload = await fetchSjtjOverview({ refreshAi: false })
      dataPayload.value = payload
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '数据加载失败，请稍后重试'))
    } finally {
      pageLoading.value = false
    }
  }

  function formatAmount(value: number) {
    return Number(value || 0).toLocaleString('zh-CN', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    })
  }

  function formatInteger(value: number) {
    return Number(value || 0).toLocaleString('zh-CN')
  }

  function formatRate(value: number) {
    return Number(value || 0).toFixed(1)
  }

  function compareLast7Days(series: number[]) {
    if (!series.length) {
      return 0
    }

    const current = series.slice(-7).reduce((sum, value) => sum + Number(value || 0), 0)
    const previous = series.slice(-14, -7).reduce((sum, value) => sum + Number(value || 0), 0)

    if (previous <= 0) {
      return current > 0 ? 100 : 0
    }

    return Number((((current - previous) / previous) * 100).toFixed(1))
  }

  function boundPercent(value: number) {
    return Math.max(0, Math.min(100, Number(value || 0)))
  }

  function platformPercent(amount: number) {
    if (maxPlatformAmount.value <= 0) {
      return 0
    }
    return boundPercent((Number(amount || 0) / maxPlatformAmount.value) * 100)
  }

  function priorityClass(priority: string) {
    if (priority === '高') return 'priority-high'
    if (priority === '低') return 'priority-low'
    return 'priority-medium'
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '仅管理员可访问数据统计'
    }
    if (error.code === 404) {
      return '接口不存在，请确认后端已部署 xtgl/sjtj 模块'
    }
    if (error.code >= 500) {
      return '后端服务异常，请检查后端日志'
    }
    return fallback
  }
</script>

<style scoped lang="scss">
  .sjtj-page {
    padding-inline: clamp(4px, 1.2vw, 12px);
    padding-bottom: clamp(8px, 1vw, 16px);
    overflow-x: hidden;
  }

  .section-row {
    row-gap: clamp(8px, 1.2vw, 14px);
  }

  .panel-card {
    padding: clamp(12px, 1.4vw, 16px);
    border-radius: 12px;
  }

  .panel-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
    flex-wrap: wrap;

    :deep(.el-tag) {
      flex-shrink: 0;
    }
  }

  .panel-title {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
  }

  .panel-note {
    margin: 4px 0 0;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .empty-wrap {
    min-height: 180px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .rank-list {
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .rank-item {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    padding: 10px;
    background: color-mix(in srgb, var(--el-bg-color) 94%, var(--el-color-primary) 6%);
  }

  .rank-row {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 8px;
  }

  .rank-main {
    min-width: 0;
    display: flex;
    align-items: center;
    gap: 10px;
    flex: 1;
  }

  .rank-index {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 24px;
    height: 24px;
    border-radius: 6px;
    color: #fff;
    font-size: 12px;
    font-weight: 600;
    background: linear-gradient(145deg, #2897ff 0%, #1c66f5 100%);
    flex-shrink: 0;
  }

  .rank-text {
    min-width: 0;
  }

  .rank-name {
    font-size: 13px;
    font-weight: 600;
    line-height: 1.35;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .rank-meta {
    margin-top: 2px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .rank-percent {
    font-size: 12px;
    color: var(--el-color-primary);
    font-weight: 600;
    flex-shrink: 0;
  }

  .ai-card {
    border: 1px solid color-mix(in srgb, var(--el-color-success) 35%, var(--el-border-color) 65%);
    background: linear-gradient(180deg, rgb(34 197 94 / 5%) 0%, transparent 38%);
  }

  .ai-body {
    border-radius: 10px;
    padding: 12px;
    background: color-mix(in srgb, var(--el-color-success-light-9) 74%, var(--el-bg-color) 26%);
    overflow: hidden;
  }

  .ai-summary {
    margin: 0;
    line-height: 1.7;
    color: var(--el-text-color-primary);
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .block-title {
    margin-bottom: 8px;
    font-size: 13px;
    font-weight: 600;
  }

  .ai-insight-grid {
    margin-top: 12px;
  }

  .insight-card {
    height: 100%;
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    padding: 10px;
    background: #fff;
    overflow: hidden;
  }

  .insight-card-highlight {
    border-color: color-mix(in srgb, var(--el-color-primary) 30%, var(--el-border-color) 70%);
  }

  .insight-card-risk {
    border-color: color-mix(in srgb, var(--el-color-danger) 30%, var(--el-border-color) 70%);
  }

  .insight-card-title {
    font-size: 13px;
    font-weight: 700;
    margin-bottom: 8px;
  }

  .insight-list {
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .insight-item {
    padding: 8px 10px;
    border-radius: 8px;
    font-size: 13px;
    line-height: 1.55;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .insight-item-highlight {
    color: var(--el-color-primary-dark-2);
    background: color-mix(in srgb, var(--el-color-primary-light-9) 86%, #fff 14%);
    border: 1px solid color-mix(in srgb, var(--el-color-primary) 22%, #fff 78%);
  }

  .insight-item-risk {
    color: var(--el-color-danger-dark-2);
    background: color-mix(in srgb, var(--el-color-danger-light-9) 86%, #fff 14%);
    border: 1px solid color-mix(in srgb, var(--el-color-danger) 22%, #fff 78%);
  }

  .insight-empty {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    padding: 4px 2px;
  }

  .tag-wrap {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;

    :deep(.el-tag) {
      max-width: 100%;
      height: auto;
      min-height: 24px;
      padding-top: 3px;
      padding-bottom: 3px;
      white-space: normal;
    }

    :deep(.el-tag__content) {
      white-space: normal;
      line-height: 1.45;
      overflow-wrap: anywhere;
      word-break: break-word;
    }
  }

  .action-item {
    border-left: 3px solid var(--el-border-color);
    padding: 8px 10px;
    margin-bottom: 8px;
    background: #fff;
    border-radius: 6px;
  }

  .priority-high {
    border-left-color: var(--el-color-danger);
  }

  .priority-medium {
    border-left-color: var(--el-color-warning);
  }

  .priority-low {
    border-left-color: var(--el-color-success);
  }

  .action-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 8px;
    font-size: 13px;
    font-weight: 600;

    :deep(.el-tag) {
      flex-shrink: 0;
    }
  }

  .action-title-text {
    flex: 1;
    min-width: 0;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .action-detail {
    margin: 6px 0 0;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.65;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .empty-hint {
    margin: 10px 0 0;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    overflow-wrap: anywhere;
  }

  .healthy-wrap {
    min-height: 280px;
    border-radius: 12px;
    border: 1px dashed var(--el-color-success);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: var(--el-color-success);
    font-size: 14px;
  }

  .rule-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .rule-item {
    border-left: 3px solid var(--el-color-warning);
    border-radius: 6px;
    padding: 10px;
    background: color-mix(in srgb, var(--el-color-warning-light-9) 70%, var(--el-bg-color) 30%);
  }

  .rule-title {
    font-size: 13px;
    font-weight: 600;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .rule-detail {
    margin-top: 4px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.6;
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  @media (max-width: 992px) {
    .panel-card {
      padding: 14px;
    }
  }

  @media (max-width: 768px) {
    .panel-head {
      margin-bottom: 10px;
    }

    .rank-item {
      padding: 8px;
    }

    .rank-percent {
      min-width: 42px;
      text-align: right;
    }

    .ai-body {
      padding: 10px;
    }

    .insight-card {
      padding: 9px;
    }

    .insight-item {
      padding: 7px 8px;
      font-size: 12px;
    }

    .action-item {
      padding: 8px;
    }

    .healthy-wrap {
      min-height: 180px;
      font-size: 13px;
    }
  }

  @media (max-width: 420px) {
    .sjtj-page {
      padding-inline: 4px;
    }

    .panel-note {
      line-height: 1.45;
    }

    .rank-row {
      gap: 6px;
    }

    .block-title {
      margin-bottom: 6px;
    }
  }
</style>
