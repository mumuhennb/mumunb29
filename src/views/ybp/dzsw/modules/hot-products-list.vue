<template>
  <div class="art-card p-5 h-[27.8rem] mb-5 overflow-hidden max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>热销产品</h4>
        <p>本月销售情况</p>
      </div>
    </div>

    <ElScrollbar style="height: 21.55rem" class="w-full">
      <ArtTable
        :data="tableData"
        style="margin-top: 0 !important"
        :border="false"
        :stripe="false"
        :header-cell-style="{ background: 'transparent' }"
      >
        <template #default>
          <ElTableColumn label="产品" prop="product" width="220px">
            <template #default="scope">
              <div class="flex-c">
                <img class="size-12.5 object-cover rounded-md" :src="scope.row.image" />
                <div class="flex flex-col ml-3">
                  <div class="font-medium">{{ scope.row.name }}</div>
                  <div class="text-xs text-slate-500">{{ scope.row.category }}</div>
                </div>
              </div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="价格" prop="price">
            <template #default="scope">
              <span class="font-semibold">¥{{ scope.row.price.toLocaleString() }}</span>
            </template>
          </ElTableColumn>
          <ElTableColumn label="库存" prop="stock">
            <template #default="scope">
              <div
                class="inline-block px-2 py-1 text-xs font-medium rounded"
                :class="getStockClass(scope.row.stock)"
              >
                {{ getStockStatus(scope.row.stock) }}
              </div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="销量" prop="sales" />
          <ElTableColumn label="销售趋势" width="240">
            <template #default="scope">
              <ElProgress :percentage="scope.row.pro" :color="scope.row.color" :stroke-width="4" />
            </template>
          </ElTableColumn>
        </template>
      </ArtTable>
    </ElScrollbar>
  </div>
</template>

<script setup lang="ts">
  import product1 from '@/assets/images/3d/icon1.webp'
  import product2 from '@/assets/images/3d/icon2.webp'
  import product3 from '@/assets/images/3d/icon3.webp'
  import product4 from '@/assets/images/3d/icon4.webp'
  import product5 from '@/assets/images/3d/icon5.webp'
  import product6 from '@/assets/images/3d/icon6.webp'

  interface ProductItem {
    name: string
    category: string
    price: number
    stock: number
    sales: number
    percentage: number
    pro: number
    color: string
    image: string
  }

  interface Props {
    data: Api.Dashboard.EcommerceHotProductsListData
  }

  const ANIMATION_DELAY = 100
  const STOCK_THRESHOLD = {
    LOW: 20,
    MEDIUM: 50
  } as const
  const productImages = [product1, product2, product3, product4, product5, product6]
  const props = defineProps<Props>()
  const tableData = ref<ProductItem[]>([])

  const buildTableData = (list: Api.Dashboard.EcommerceHotProductsListItem[]): ProductItem[] =>
    list.map((item, index) => ({
      name: item.name,
      category: item.category,
      price: item.price,
      stock: item.stock,
      sales: item.sales,
      percentage: item.percentage,
      pro: 0,
      color: item.color,
      image: productImages[index % productImages.length]
    }))

  const addAnimation = (): void => {
    setTimeout(() => {
      tableData.value.forEach((item) => {
        item.pro = item.percentage
      })
    }, ANIMATION_DELAY)
  }

  const refreshTable = () => {
    const list = Array.isArray(props.data.list) ? props.data.list : []
    tableData.value = buildTableData(list)
    addAnimation()
  }

  const getStockStatus = (stock: number): string => {
    if (stock === 0) return '缺货'
    if (stock < STOCK_THRESHOLD.LOW) return '低库存'
    if (stock < STOCK_THRESHOLD.MEDIUM) return '适中'
    return '充足'
  }

  const getStockClass = (stock: number): string => {
    if (stock === 0) return 'text-danger bg-danger/12'
    if (stock < STOCK_THRESHOLD.LOW) return 'text-warning bg-warning/12'
    if (stock < STOCK_THRESHOLD.MEDIUM) return 'text-info bg-info/12'
    return 'text-success bg-success/12'
  }

  watch(
    () => props.data.list,
    () => {
      refreshTable()
    },
    { immediate: true, deep: true }
  )
</script>
