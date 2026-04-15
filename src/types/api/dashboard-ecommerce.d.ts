declare namespace Api {
  namespace Dashboard {
    interface EcommerceNameValueItem {
      name: string
      value: number
    }

    interface EcommerceBannerData {
      todaySales: number
      todaySalesChangePercent: number
      todayOrders?: number
      todayCompleted?: number
      todayCompletionRate?: number
      scopeLabel?: string
    }

    interface EcommerceTotalOrderVolumeData {
      total: number
      monthGrowthPercent: number
      failed?: number
      todayPending?: number
      todayFailed?: number
      ring: EcommerceNameValueItem[]
    }

    interface EcommerceTotalProductsData {
      total: number
      trend: number[]
      label?: string
    }

    interface EcommerceSalesTrendData {
      positive: number[]
      negative: number[]
      xAxis: string[]
      yAxisMin: number
      yAxisMax: number
    }

    interface EcommerceSalesClassificationData {
      ring: EcommerceNameValueItem[]
      centerText: string
      totalRevenue: number
      netProfit: number
    }

    interface EcommerceProductSalesData {
      value: number
      trend: number[]
    }

    interface EcommerceSalesGrowthData {
      percent: number
      trend: number[]
    }

    interface EcommerceCartConversionRateData {
      value: number
      percentage: number
      chartData: number[]
    }

    interface EcommerceHotCommodityItem {
      title: string
      subtitle: string
      value: string
    }

    interface EcommerceHotCommodityData {
      trend: number[]
      list: EcommerceHotCommodityItem[]
    }

    interface EcommerceAnnualSalesData {
      bars: number[]
      months?: string[]
      totalBars?: number[]
      completedBars?: number[]
      processingBars?: number[]
      onlineSales: number
      offlineSales: number
    }

    interface EcommerceTransactionListItem {
      title: string
      status: string
      time: string
      className: string
      icon: string
    }

    interface EcommerceTransactionListData {
      list: EcommerceTransactionListItem[]
    }

    interface EcommerceRecentTransactionItem {
      time: string
      status: string
      content: string
      code: string
    }

    interface EcommerceRecentTransactionData {
      list: EcommerceRecentTransactionItem[]
    }

    interface EcommerceHotProductsListItem {
      name: string
      category: string
      price: number
      stock: number
      sales: number
      completed?: number
      processing?: number
      percentage: number
      color: string
    }

    interface EcommerceHotProductsListData {
      list: EcommerceHotProductsListItem[]
    }

    interface EcommerceScopeData {
      adminView: boolean
      uid: number
    }

    interface EcommerceData {
      banner: EcommerceBannerData
      totalOrderVolume: EcommerceTotalOrderVolumeData
      totalProducts: EcommerceTotalProductsData
      salesTrend: EcommerceSalesTrendData
      salesClassification: EcommerceSalesClassificationData
      productSales: EcommerceProductSalesData
      salesGrowth: EcommerceSalesGrowthData
      cartConversionRate: EcommerceCartConversionRateData
      hotCommodity: EcommerceHotCommodityData
      annualSales: EcommerceAnnualSalesData
      transactionList: EcommerceTransactionListData
      recentTransaction: EcommerceRecentTransactionData
      hotProductsList: EcommerceHotProductsListData
      scope?: EcommerceScopeData
    }
  }
}
