<template>
  <div class="art-card h-105 p-4 box-border mb-5 max-sm:mb-4">
    <ArtBarChart
      class="box-border p-2"
      barWidth="50%"
      height="13.7rem"
      :showAxisLine="false"
      :zeroAsEmpty="false"
      :data="xvalShow"
      :xAxisData="xlabShow"
    />
    <div class="ml-1">
      <h3 class="mt-5 text-lg font-medium">订单概览</h3>
      <p class="mt-1 text-sm"
        >完成率：<span class="text-success font-medium">{{ pctShow }}</span></p
      >
      <p class="mt-1 text-sm">今日订单 {{ fmt(ordShow.today) }}，总订单 {{ fmt(ordShow.total) }}</p>
    </div>
    <div class="flex-b mt-2">
      <div class="flex-1" v-for="(it, idx) in statList" :key="idx">
        <p class="text-2xl text-g-900">{{ it.num }}</p>
        <p class="text-xs text-g-500">{{ it.name }}</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  interface GkOrd {
    total: number
    today: number
    done: number
    run: number
    rate: number
  }

  interface GkStat {
    name: string
    num: string
  }

  const props = defineProps<{
    ord?: GkOrd
    xlab?: string[]
    xval?: number[]
  }>()

  const fallbackLabels = [
    '1月',
    '2月',
    '3月',
    '4月',
    '5月',
    '6月',
    '7月',
    '8月',
    '9月',
    '10月',
    '11月',
    '12月'
  ]

  const xlabShow = computed(() => (props.xlab?.length ? props.xlab : fallbackLabels))
  const xvalShow = computed(() => {
    const vals = Array.isArray(props.xval) ? props.xval : []
    return xlabShow.value.map((_, idx) => Number(vals[idx] ?? 0))
  })

  const ordShow = computed<GkOrd>(() => props.ord ?? { total: 0, today: 0, done: 0, run: 0, rate: 0 })
  const pctShow = computed(() => `${Number(ordShow.value.rate || 0).toFixed(2)}%`)

  const fmt = (num: number) => {
    const val = Number(num || 0)
    return Number.isFinite(val) ? val.toLocaleString() : '0'
  }

  const statList = computed<GkStat[]>(() => [
    { name: '总订单', num: fmt(ordShow.value.total) },
    { name: '已完成', num: fmt(ordShow.value.done) },
    { name: '进行中', num: fmt(ordShow.value.run) },
    { name: '完成率', num: pctShow.value }
  ])
</script>
