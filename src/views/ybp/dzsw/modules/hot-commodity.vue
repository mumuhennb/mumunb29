<template>
  <div class="art-card p-5 h-[28.2rem] mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>TOP 课程</h4>
        <p>本周订单排行</p>
      </div>
    </div>
    <ElScrollbar style="height: 21.5rem" class="w-full">
      <div class="space-y-3.5 pr-2">
        <div
          v-for="item in weeklyList"
          :key="`${item.rank}-${item.title}`"
          class="flex-c rounded-lg border border-g-200/80 px-3 py-2.5"
        >
          <div class="mr-3 size-7 flex-cc rounded-full text-sm font-bold" :class="item.rankClass">
            {{ item.rank }}
          </div>
          <div class="min-w-0 flex-1">
            <p class="truncate text-sm font-medium text-g-800">{{ item.title }}</p>
            <p class="truncate text-xs text-g-600">{{ item.subtitle }}</p>
          </div>
          <div class="ml-3 rounded px-2.5 py-1 text-xs font-semibold" :class="item.valueBgClass">
            {{ item.value }}
          </div>
        </div>
        <div
          v-if="!weeklyList.length"
          class="flex-cc h-36 rounded-lg border border-dashed border-g-300 text-sm text-g-500"
        >
          暂无排行数据
        </div>
      </div>
    </ElScrollbar>
  </div>
</template>

<script setup lang="ts">
  interface WeeklyItem {
    rank: number
    title: string
    subtitle: string
    value: string
    rankClass: string
    valueBgClass: string
  }

  interface Props {
    data: Api.Dashboard.EcommerceHotCommodityData
  }

  const props = defineProps<Props>()
  const themeClass = [
    {
      rankClass: 'bg-theme/12 text-theme',
      valueBgClass: 'bg-theme/12 text-theme'
    },
    {
      rankClass: 'bg-success/12 text-success',
      valueBgClass: 'bg-success/12 text-success'
    },
    {
      rankClass: 'bg-error/12 text-error',
      valueBgClass: 'bg-error/12 text-error'
    },
    {
      rankClass: 'bg-info/12 text-info',
      valueBgClass: 'bg-info/12 text-info'
    }
  ]

  const weeklyList = computed<WeeklyItem[]>(() => {
    const list = Array.isArray(props.data.list) ? props.data.list : []
    return list.map((item, index) => ({
      rank: index + 1,
      title: item.title || '-',
      subtitle: item.subtitle || '-',
      value: item.value || '0单',
      rankClass: themeClass[index % themeClass.length].rankClass,
      valueBgClass: themeClass[index % themeClass.length].valueBgClass
    }))
  })
</script>
