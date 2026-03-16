<template>
  <div class="ecommerce">
    <ElRow :gutter="20">
      <ElCol :sm="24" :md="24" :lg="16">
        <Banner :data="ecommerceData.banner" />
      </ElCol>
      <ElCol :sm="12" :md="12" :lg="4">
        <TotalOrderVolume :data="ecommerceData.totalOrderVolume" />
      </ElCol>
      <ElCol :sm="12" :md="12" :lg="4">
        <TotalProducts :data="ecommerceData.totalProducts" />
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :sm="12" :md="12" :lg="8">
        <SalesTrend :data="ecommerceData.salesTrend" />
      </ElCol>
      <ElCol :sm="12" :md="12" :lg="8">
        <SalesClassification :data="ecommerceData.salesClassification" />
      </ElCol>
      <ElCol :sm="24" :md="24" :lg="8">
        <ElRow :gutter="20">
          <ElCol :sm="24" :md="12" :lg="12">
            <ProductSales :data="ecommerceData.productSales" />
          </ElCol>
          <ElCol :sm="24" :md="12" :lg="12">
            <SalesGrowth :data="ecommerceData.salesGrowth" />
          </ElCol>
          <ElCol :span="24" class="no-margin-bottom">
            <CartConversionRate :data="ecommerceData.cartConversionRate" />
          </ElCol>
        </ElRow>
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :sm="24" :md="12" :lg="8">
        <HotCommodity :data="ecommerceData.hotCommodity" />
      </ElCol>
      <ElCol :sm="24" :md="12" :lg="8">
        <AnnualSales :data="ecommerceData.annualSales" />
      </ElCol>
      <ElCol :sm="24" :md="24" :lg="8">
        <TransactionList :data="ecommerceData.transactionList" />
      </ElCol>
    </ElRow>

    <ElRow :gutter="20">
      <ElCol :md="24" :lg="8">
        <RecentTransaction :data="ecommerceData.recentTransaction" />
      </ElCol>
      <ElCol :md="24" :lg="16" class="no-margin-bottom">
        <HotProductsList :data="ecommerceData.hotProductsList" />
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import { createEmptyDzswData, getDzswZb, type DzswData } from '@/api/ybp/dzswapi'
  import AnnualSales from './modules/annual-sales.vue'
  import Banner from './modules/banner.vue'
  import CartConversionRate from './modules/cart-conversion-rate.vue'
  import HotCommodity from './modules/hot-commodity.vue'
  import HotProductsList from './modules/hot-products-list.vue'
  import ProductSales from './modules/product-sales.vue'
  import RecentTransaction from './modules/recent-transaction.vue'
  import SalesClassification from './modules/sales-classification.vue'
  import SalesGrowth from './modules/sales-growth.vue'
  import SalesTrend from './modules/sales-trend.vue'
  import TotalOrderVolume from './modules/total-order-volume.vue'
  import TotalProducts from './modules/total-products.vue'
  import TransactionList from './modules/transaction-list.vue'

  defineOptions({ name: 'Dzsw' })

  const ecommerceData = ref<DzswData>(createEmptyDzswData())

  const loadData = async () => {
    try {
      ecommerceData.value = await getDzswZb()
    } catch (error) {
      console.error('[Dzsw] request failed:', error)
      ElMessage.error('电子水务看板数据加载失败')
      ecommerceData.value = createEmptyDzswData()
    }
  }

  onMounted(() => {
    loadData()
  })
</script>
