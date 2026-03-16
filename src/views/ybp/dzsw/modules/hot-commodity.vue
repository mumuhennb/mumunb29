<template>
  <div class="art-card p-5 h-[28.2rem] mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>热销商品</h4>
        <p>本周销量排行</p>
      </div>
    </div>
    <ArtLineChart
      :showAxisLabel="false"
      :showAxisLine="false"
      :showSplitLine="false"
      :showAreaColor="true"
      :data="trendData"
      height="9rem"
    />
    <div class="mt-10 space-y-5">
      <div v-for="item in weeklyList" :key="item.title" class="flex-c">
        <div class="size-10.5 flex-cc rounded-lg" :class="item.iconBgClass">
          <ArtSvgIcon :icon="item.icon" class="text-xl" />
        </div>
        <div class="ml-2.5">
          <p class="text-sm font-medium text-g-800">{{ item.title }}</p>
          <span class="text-sm text-g-600">{{ item.subtitle }}</span>
        </div>
        <div class="ml-auto px-3 py-1.5 text-sm text-center rounded" :class="item.valueBgClass">
          <span>+{{ item.value }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  interface WeeklyItem {
    icon: string
    title: string
    subtitle: string
    value: string
    iconBgClass: string
    valueBgClass: string
  }

  interface Props {
    data: Api.Dashboard.EcommerceHotCommodityData
  }

  const props = defineProps<Props>()
  const themeClass = [
    {
      iconBgClass: 'bg-theme/12 text-theme',
      valueBgClass: 'bg-theme/12 text-theme'
    },
    {
      iconBgClass: 'bg-success/12 text-success',
      valueBgClass: 'bg-success/12 text-success'
    },
    {
      iconBgClass: 'bg-error/12 text-error',
      valueBgClass: 'bg-error/12 text-error'
    }
  ]

  const trendData = computed(() => (Array.isArray(props.data.trend) ? props.data.trend : []))

  const weeklyList = computed<WeeklyItem[]>(() => {
    const list = Array.isArray(props.data.list) ? props.data.list : []
    return list.map((item, index) => ({
      icon: 'ri:money-cny-circle-line',
      title: item.title || '-',
      subtitle: item.subtitle || '-',
      value: item.value || '0单',
      iconBgClass: themeClass[index % themeClass.length].iconBgClass,
      valueBgClass: themeClass[index % themeClass.length].valueBgClass
    }))
  })
</script>
