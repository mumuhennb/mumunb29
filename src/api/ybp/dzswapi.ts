import request from '@/utils/http'

export interface DzswNameValueItem {
  name: string
  value: number
}

export interface DzswBannerData {
  todaySales: number
  todaySalesChangePercent: number
  todayOrders: number
  todayCompleted: number
  todayCompletionRate: number
  scopeLabel: string
}

export interface DzswTotalOrderVolumeData {
  total: number
  monthGrowthPercent: number
  failed: number
  todayPending: number
  todayFailed: number
  ring: DzswNameValueItem[]
}

export interface DzswTotalProductsData {
  total: number
  trend: number[]
  label: string
}

export interface DzswSalesTrendData {
  positive: number[]
  negative: number[]
  xAxis: string[]
  yAxisMin: number
  yAxisMax: number
}

export interface DzswSalesClassificationData {
  ring: DzswNameValueItem[]
  centerText: string
  totalRevenue: number
  netProfit: number
}

export interface DzswProductSalesData {
  value: number
  trend: number[]
}

export interface DzswSalesGrowthData {
  percent: number
  trend: number[]
}

export interface DzswCartConversionRateData {
  value: number
  percentage: number
  chartData: number[]
}

export interface DzswHotCommodityItem {
  title: string
  subtitle: string
  value: string
}

export interface DzswHotCommodityData {
  trend: number[]
  list: DzswHotCommodityItem[]
}

export interface DzswAnnualSalesData {
  bars: number[]
  months: string[]
  totalBars: number[]
  completedBars: number[]
  processingBars: number[]
  onlineSales: number
  offlineSales: number
}

export interface DzswTransactionListItem {
  title: string
  status: string
  time: string
  className: string
  icon: string
}

export interface DzswTransactionListData {
  list: DzswTransactionListItem[]
}

export interface DzswRecentTransactionItem {
  time: string
  status: string
  content: string
  code: string
}

export interface DzswRecentTransactionData {
  list: DzswRecentTransactionItem[]
}

export interface DzswHotProductsListItem {
  name: string
  category: string
  price: number
  stock: number
  sales: number
  completed: number
  processing: number
  percentage: number
  color: string
}

export interface DzswHotProductsListData {
  list: DzswHotProductsListItem[]
}

export interface DzswScopeData {
  adminView: boolean
  uid: number
}

export interface DzswData {
  banner: DzswBannerData
  totalOrderVolume: DzswTotalOrderVolumeData
  totalProducts: DzswTotalProductsData
  salesTrend: DzswSalesTrendData
  salesClassification: DzswSalesClassificationData
  productSales: DzswProductSalesData
  salesGrowth: DzswSalesGrowthData
  cartConversionRate: DzswCartConversionRateData
  hotCommodity: DzswHotCommodityData
  annualSales: DzswAnnualSalesData
  transactionList: DzswTransactionListData
  recentTransaction: DzswRecentTransactionData
  hotProductsList: DzswHotProductsListData
  scope: DzswScopeData
}

const toNum = (value: unknown, fallback = 0) => {
  const num = Number(value)
  return Number.isFinite(num) ? num : fallback
}

const toStr = (value: unknown, fallback = '') => {
  if (value === null || value === undefined) return fallback
  return String(value)
}

const toArray = <T>(value: unknown): T[] => (Array.isArray(value) ? (value as T[]) : [])

const toRecord = (value: unknown): Record<string, any> => {
  if (!value || typeof value !== 'object') return {}
  return value as Record<string, any>
}

const normalizeNameValue = (value: unknown): DzswNameValueItem[] =>
  toArray<Record<string, any>>(value).map((item) => ({
    name: toStr(item?.name, '-'),
    value: toNum(item?.value)
  }))

export function createEmptyDzswData(): DzswData {
  return {
    banner: {
      todaySales: 0,
      todaySalesChangePercent: 0,
      todayOrders: 0,
      todayCompleted: 0,
      todayCompletionRate: 0,
      scopeLabel: ''
    },
    totalOrderVolume: {
      total: 0,
      monthGrowthPercent: 0,
      failed: 0,
      todayPending: 0,
      todayFailed: 0,
      ring: []
    },
    totalProducts: {
      total: 0,
      trend: [],
      label: ''
    },
    salesTrend: {
      positive: [],
      negative: [],
      xAxis: [],
      yAxisMin: -100,
      yAxisMax: 100
    },
    salesClassification: {
      ring: [],
      centerText: '¥0',
      totalRevenue: 0,
      netProfit: 0
    },
    productSales: {
      value: 0,
      trend: []
    },
    salesGrowth: {
      percent: 0,
      trend: []
    },
    cartConversionRate: {
      value: 0,
      percentage: 0,
      chartData: []
    },
    hotCommodity: {
      trend: [],
      list: []
    },
    annualSales: {
      bars: [],
      months: [],
      totalBars: [],
      completedBars: [],
      processingBars: [],
      onlineSales: 0,
      offlineSales: 0
    },
    transactionList: {
      list: []
    },
    recentTransaction: {
      list: []
    },
    hotProductsList: {
      list: []
    },
    scope: {
      adminView: false,
      uid: 0
    }
  }
}

export function normalizeDzswData(raw: unknown): DzswData {
  const empty = createEmptyDzswData()
  const first = toRecord(raw)
  const root = toRecord(first.data ?? raw)

  const banner = toRecord(root.banner)
  const totalOrderVolume = toRecord(root.totalOrderVolume)
  const totalProducts = toRecord(root.totalProducts)
  const salesTrend = toRecord(root.salesTrend)
  const salesClassification = toRecord(root.salesClassification)
  const productSales = toRecord(root.productSales)
  const salesGrowth = toRecord(root.salesGrowth)
  const cartConversionRate = toRecord(root.cartConversionRate)
  const hotCommodity = toRecord(root.hotCommodity)
  const annualSales = toRecord(root.annualSales)
  const transactionList = toRecord(root.transactionList)
  const recentTransaction = toRecord(root.recentTransaction)
  const hotProductsList = toRecord(root.hotProductsList)
  const scope = toRecord(root.scope)

  return {
    banner: {
      todaySales: toNum(banner.todaySales),
      todaySalesChangePercent: toNum(banner.todaySalesChangePercent),
      todayOrders: toNum(banner.todayOrders),
      todayCompleted: toNum(banner.todayCompleted),
      todayCompletionRate: toNum(banner.todayCompletionRate),
      scopeLabel: toStr(banner.scopeLabel)
    },
    totalOrderVolume: {
      total: toNum(totalOrderVolume.total),
      monthGrowthPercent: toNum(totalOrderVolume.monthGrowthPercent),
      failed: toNum(totalOrderVolume.failed),
      todayPending: toNum(totalOrderVolume.todayPending),
      todayFailed: toNum(totalOrderVolume.todayFailed),
      ring: normalizeNameValue(totalOrderVolume.ring)
    },
    totalProducts: {
      total: toNum(totalProducts.total),
      trend: toArray<unknown>(totalProducts.trend).map((item) => toNum(item)),
      label: toStr(totalProducts.label)
    },
    salesTrend: {
      positive: toArray<unknown>(salesTrend.positive).map((item) => toNum(item)),
      negative: toArray<unknown>(salesTrend.negative).map((item) => toNum(item)),
      xAxis: toArray<unknown>(salesTrend.xAxis).map((item) => toStr(item)),
      yAxisMin: toNum(salesTrend.yAxisMin, empty.salesTrend.yAxisMin),
      yAxisMax: toNum(salesTrend.yAxisMax, empty.salesTrend.yAxisMax)
    },
    salesClassification: {
      ring: normalizeNameValue(salesClassification.ring),
      centerText: toStr(salesClassification.centerText, empty.salesClassification.centerText),
      totalRevenue: toNum(salesClassification.totalRevenue),
      netProfit: toNum(salesClassification.netProfit)
    },
    productSales: {
      value: toNum(productSales.value),
      trend: toArray<unknown>(productSales.trend).map((item) => toNum(item))
    },
    salesGrowth: {
      percent: toNum(salesGrowth.percent),
      trend: toArray<unknown>(salesGrowth.trend).map((item) => toNum(item))
    },
    cartConversionRate: {
      value: toNum(cartConversionRate.value),
      percentage: toNum(cartConversionRate.percentage),
      chartData: toArray<unknown>(cartConversionRate.chartData).map((item) => toNum(item))
    },
    hotCommodity: {
      trend: toArray<unknown>(hotCommodity.trend).map((item) => toNum(item)),
      list: toArray<Record<string, any>>(hotCommodity.list).map((item) => ({
        title: toStr(item?.title, '-'),
        subtitle: toStr(item?.subtitle, '-'),
        value: toStr(item?.value, '0单')
      }))
    },
    annualSales: {
      bars: toArray<unknown>(annualSales.bars).map((item) => toNum(item)),
      months: toArray<unknown>(annualSales.months).map((item) => toStr(item)),
      totalBars: toArray<unknown>(annualSales.totalBars).map((item) => toNum(item)),
      completedBars: toArray<unknown>(annualSales.completedBars).map((item) => toNum(item)),
      processingBars: toArray<unknown>(annualSales.processingBars).map((item) => toNum(item)),
      onlineSales: toNum(annualSales.onlineSales),
      offlineSales: toNum(annualSales.offlineSales)
    },
    transactionList: {
      list: toArray<Record<string, any>>(transactionList.list).map((item) => ({
        title: toStr(item?.title, '-'),
        status: toStr(item?.status, '-'),
        time: toStr(item?.time, '-'),
        className: toStr(item?.className, 'bg-info/12 text-info'),
        icon: toStr(item?.icon, 'ri:notification-3-line')
      }))
    },
    recentTransaction: {
      list: toArray<Record<string, any>>(recentTransaction.list).map((item) => ({
        time: toStr(item?.time, '-'),
        status: toStr(item?.status, 'rgb(54, 158, 255)'),
        content: toStr(item?.content, '-'),
        code: toStr(item?.code)
      }))
    },
    hotProductsList: {
      list: toArray<Record<string, any>>(hotProductsList.list).map((item) => ({
        name: toStr(item?.name, '-'),
        category: toStr(item?.category, '-'),
        price: toNum(item?.price),
        stock: toNum(item?.stock),
        sales: toNum(item?.sales),
        completed: toNum(item?.completed),
        processing: toNum(item?.processing),
        percentage: toNum(item?.percentage),
        color: toStr(item?.color, 'var(--art-primary)')
      }))
    },
    scope: {
      adminView: Boolean(scope.adminView),
      uid: toNum(scope.uid)
    }
  }
}

export async function getDzswZb(): Promise<DzswData> {
  const raw = await request.get<any>({
    url: '/api/ybp/dzsw/zb',
    params: {}
  })
  return normalizeDzswData(raw)
}
