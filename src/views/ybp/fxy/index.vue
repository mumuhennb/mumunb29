<template>
  <div>
    <ElRow :gutter="20">
      <ElCol :xl="14" :lg="15" :xs="24">
        <TodaySales :cards="cards" :loading="loading" />
      </ElCol>
      <ElCol :xl="10" :lg="9" :xs="24">
        <VisitorInsights :month-trend="monthTrend" :loading="loading" />
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :xl="10" :lg="10" :xs="24">
        <TotalRevenue :week-summary="weekSummary" :loading="loading" />
      </ElCol>
      <ElCol :xl="7" :lg="7" :xs="24">
        <CustomerSatisfaction :week-quality="weekQuality" :loading="loading" />
      </ElCol>
      <ElCol :xl="7" :lg="7" :xs="24">
        <TargetVsReality :month-compare="monthCompare" :loading="loading" />
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :xl="10" :lg="10" :xs="24">
        <TopProducts :hot-orders="hotOrders" :loading="loading" />
      </ElCol>
      <ElCol :xl="7" :lg="7" :xs="24">
        <SalesMappingByCountry :geo="geo" :loading="loading" />
      </ElCol>
      <ElCol :xl="7" :lg="7" :xs="24">
        <VolumeServiceLevel :week-summary="weekSummary" :week-logs="weekLogs" :loading="loading" />
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import { createEmptyFxyAnalysis, getFxyAnalysis, type FxyAnalysisData } from '@/api/ybp/fxyapi'
  import CustomerSatisfaction from './modules/customer-satisfaction.vue'
  import SalesMappingByCountry from './modules/sales-mapping-by-country.vue'
  import TargetVsReality from './modules/target-vs-reality.vue'
  import TodaySales from './modules/today-sales.vue'
  import TopProducts from './modules/top-products.vue'
  import TotalRevenue from './modules/total-revenue.vue'
  import VisitorInsights from './modules/visitor-insights.vue'
  import VolumeServiceLevel from './modules/volume-service-level.vue'

  defineOptions({ name: 'Fxy' })

  const loading = ref(false)
  const analysisData = ref<FxyAnalysisData>(createEmptyFxyAnalysis())

  const cards = computed(() => analysisData.value.cards)
  const weekLogs = computed(() => analysisData.value.week_logs)
  const monthTrend = computed(() => analysisData.value.month_trend)
  const weekSummary = computed(() => analysisData.value.week_summary)
  const weekQuality = computed(() => analysisData.value.week_quality)
  const monthCompare = computed(() => analysisData.value.month_compare)
  const hotOrders = computed(() => analysisData.value.hot_orders)
  const geo = computed(() => analysisData.value.geo)

  const loadData = async () => {
    loading.value = true
    try {
      analysisData.value = await getFxyAnalysis()
    } catch (error) {
      console.error('[Fxy] analysis request failed:', error)
      ElMessage.error('分析数据接口异常')
      analysisData.value = createEmptyFxyAnalysis()
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadData()
  })
</script>
