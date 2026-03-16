<template>
  <ElRow :gutter="20" class="flex">
    <ElCol v-for="(it, idx) in show" :key="idx" :sm="12" :md="6" :lg="6">
      <div class="art-card card-box">
        <span class="card-title">{{ it.title }}</span>
        <ArtCountTo class="card-num" :target="it.val" :duration="1200" />
        <div class="card-foot">
          <span class="card-tip">{{ it.tip }}</span>
          <span class="card-tag" :class="[it.up ? 'up' : 'down']">{{ it.tag }}</span>
        </div>
        <div class="card-icon">
          <ArtSvgIcon :icon="it.icon" class="text-xl text-theme" />
        </div>
      </div>
    </ElCol>
  </ElRow>
</template>

<script setup lang="ts">
  interface KapianRow {
    title: string
    val: number
    tip: string
    tag: string
    icon: string
    up: boolean
  }

  const props = defineProps<{ list?: KapianRow[] }>()

  const defList: KapianRow[] = [
    { title: '今日订单', val: 0, tip: '总订单', tag: '0', icon: 'ri:pie-chart-line', up: true },
    { title: '账户余额', val: 0, tip: '总充值', tag: '0', icon: 'ri:money-cny-circle-line', up: true },
    { title: '进行中', val: 0, tip: '完成率', tag: '0%', icon: 'ri:timer-line', up: true },
    { title: '新增代理', val: 0, tip: '总代理', tag: '0', icon: 'ri:group-line', up: true }
  ]

  const show = computed(() => (props.list?.length ? props.list : defList))
</script>

<style lang="scss" scoped>
  .card-box {
    position: relative;
    display: flex;
    flex-direction: column;
    justify-content: center;
    height: 140px;
    padding: 0 20px;
    margin-bottom: 20px;
  }

  .card-title {
    font-size: 14px;
    color: var(--art-gray-700);
  }

  .card-num {
    margin-top: 8px;
    font-size: 26px;
    font-weight: 600;
  }

  .card-foot {
    display: flex;
    align-items: center;
    margin-top: 4px;
    font-size: 12px;
  }

  .card-tip {
    color: var(--art-gray-600);
  }

  .card-tag {
    margin-left: 6px;
    font-weight: 600;
  }

  .card-tag.up {
    color: var(--el-color-success);
  }

  .card-tag.down {
    color: var(--el-color-danger);
  }

  .card-icon {
    position: absolute;
    top: 0;
    right: 20px;
    bottom: 0;
    display: flex;
    width: 50px;
    height: 50px;
    margin: auto;
    background: rgb(64 158 255 / 10%);
    border-radius: 12px;
    align-items: center;
    justify-content: center;
  }
</style>
