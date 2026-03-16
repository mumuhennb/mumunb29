<template>
  <ArtBasicBanner
    class="justify-center !h-53 mb-5 max-sm:!pt-8 max-sm:!h-48 max-sm:mb-4"
    :title="`欢迎回来 ${userInfo.userName}`"
    boxStyle="!bg-theme/10"
    titleColor="var(--art-gray-900)"
    :decoration="false"
    :meteorConfig="{
      enabled: true,
      count: 10
    }"
    :buttonConfig="{
      show: false,
      text: ''
    }"
    :imageConfig="{
      src: bannerCover,
      width: '18rem',
      bottom: '-7.5rem'
    }"
    @click="handleBannerClick"
  >
    <div class="flex mt-6">
      <div class="mr-8 pr-8 border-r border-g-400 dark:border-g-300/60">
        <p class="text-3xl">
          <ArtCountTo
            class="number box-title"
            :target="data.todaySales"
            :duration="1500"
            prefix="¥"
            separator=","
          />
          <ArtSvgIcon
            :icon="isGrowthPositive ? 'ri:arrow-right-up-line' : 'ri:arrow-right-down-line'"
            class="text-xl relative -top-2"
            :class="isGrowthPositive ? 'text-success' : 'text-danger'"
          />
        </p>
        <p class="mt-1 text-sm text-g-700">今日销售额</p>
      </div>
      <div class="mr-8">
        <p class="text-3xl">
          <ArtCountTo
            class="number box-title"
            :target="data.todaySalesChangePercent"
            :duration="1500"
            suffix="%"
          />
          <ArtSvgIcon
            :icon="isGrowthPositive ? 'ri:arrow-right-up-line' : 'ri:arrow-right-down-line'"
            class="text-xl relative -top-2"
            :class="isGrowthPositive ? 'text-success' : 'text-danger'"
          />
        </p>
        <p class="mt-1 text-sm text-g-700">较昨日</p>
      </div>
    </div>
  </ArtBasicBanner>
</template>

<script setup lang="ts">
  import bannerCover from '@imgs/login/lf_icon2.webp'
  import { useUserStore } from '@/store/modules/user'

  interface Props {
    data: Api.Dashboard.EcommerceBannerData
  }

  const props = defineProps<Props>()

  const userStore = useUserStore()
  const userInfo = computed(() => userStore.getUserInfo)
  const data = computed(() => props.data)
  const isGrowthPositive = computed(() => data.value.todaySalesChangePercent >= 0)

  const handleBannerClick = (): void => {
    // reserve
  }
</script>
