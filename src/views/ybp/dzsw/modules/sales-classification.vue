<template>
  <div class="art-card p-5 mb-5 h-105 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>来源分布</h4>
        <p>按课程/平台名称聚合</p>
      </div>
    </div>

    <ArtRingChart
      :data="ringData"
      :color="['#4C87F3', '#EDF2FF', '#8BD8FC']"
      :radius="['70%', '80%']"
      height="16.5rem"
      :showLabel="false"
      :borderRadius="0"
      :centerText="data.centerText"
    />
    <div class="flex justify-around">
      <div class="flex-c">
        <div class="flex-cc size-10.5 mr-2.5 text-theme bg-theme/10 rounded-lg">
          <ArtSvgIcon icon="ri:money-cny-circle-line" class="text-xl" />
        </div>
        <div>
          <p class="text-lg">¥{{ data.totalRevenue.toLocaleString() }}</p>
          <span class="text-sm">累计扣费</span>
        </div>
      </div>
      <div class="flex-c">
        <div class="flex-cc size-10.5 mr-2.5 text-theme bg-theme/10 rounded-lg">
          <ArtSvgIcon icon="ri:heart-3-line" class="text-xl" />
        </div>
        <div>
          <p class="text-lg">¥{{ data.netProfit.toLocaleString() }}</p>
          <span class="text-sm">已完成扣费</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  interface Props {
    data: Api.Dashboard.EcommerceSalesClassificationData
  }

  const props = defineProps<Props>()
  const data = computed(() => props.data)

  const ringData = computed(() => {
    if (Array.isArray(data.value.ring) && data.value.ring.length) {
      return data.value.ring
    }
    return [
      { name: '默认分类1', value: 0 },
      { name: '默认分类2', value: 0 },
      { name: '默认分类3', value: 0 }
    ]
  })
</script>
