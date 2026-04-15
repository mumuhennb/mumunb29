<!-- 布局容器 -->
<template>
  <div class="app-layout">
    <aside id="app-sidebar">
      <ArtSidebarMenu />
    </aside>

    <main id="app-main">
      <div id="app-header">
        <ArtHeaderBar />
      </div>
      <div id="app-content">
        <ArtPageContent />
      </div>
    </main>

    <div id="app-global">
      <ArtGlobalComponent />
    </div>

    <ElDialog
      v-model="ggVisible"
      title="公告"
      width="min(560px, 92vw)"
      :close-on-click-modal="false"
      :destroy-on-close="false"
      @closed="onGgClosed"
    >
      <div class="gg-content">{{ tcgonggao }}</div>

      <template #footer>
        <div class="gg-footer">
          <ElCheckbox v-model="noMoreToday">今日不再提示</ElCheckbox>
          <div class="gg-right">
            <span class="gg-time">{{ countdown }}s 后自动关闭</span>
            <ElButton type="primary" @click="closeGg">知道了</ElButton>
          </div>
        </div>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { useCfpzStore } from '@/store/modules/cfpz'

  defineOptions({ name: 'AppLayout' })

  const cfpzStore = useCfpzStore()
  const ggVisible = ref(false)
  const noMoreToday = ref(false)
  const countdown = ref(5)
  let timer: ReturnType<typeof setInterval> | null = null

  const tcgonggao = computed(() => cfpzStore.q('tcgonggao', ''))
  const tcggkgOpen = computed(() => {
    const val = cfpzStore.q('tcggkg', '')
    if (!val) return true
    return !['0', 'false', 'off', 'close'].includes(val.toLowerCase())
  })

  const todayKey = () => {
    const now = new Date()
    const y = now.getFullYear()
    const m = String(now.getMonth() + 1).padStart(2, '0')
    const d = String(now.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
  }

  const hideKey = computed(() => `tcgg_hide_${todayKey()}`)

  const shouldShowGg = computed(() => {
    const text = tcgonggao.value.trim()
    return tcggkgOpen.value && text !== '' && text !== '0'
  })

  const startTimer = () => {
    stopTimer()
    countdown.value = 5
    timer = setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0) {
        closeGg()
      }
    }, 1000)
  }

  const stopTimer = () => {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
  }

  const closeGg = () => {
    ggVisible.value = false
  }

  const onGgClosed = () => {
    stopTimer()
    if (noMoreToday.value) {
      localStorage.setItem(hideKey.value, '1')
    }
  }

  const openGgIfNeed = async () => {
    if (!cfpzStore.loaded) {
      try {
        await cfpzStore.load()
      } catch (error) {
        console.warn('[AppLayout] 加载系统配置失败', error)
      }
    }

    if (!shouldShowGg.value) return
    if (localStorage.getItem(hideKey.value) === '1') return

    noMoreToday.value = false
    ggVisible.value = true
    startTimer()
  }

  onMounted(() => {
    openGgIfNeed()
  })

  onUnmounted(() => {
    stopTimer()
  })
</script>

<style lang="scss" scoped>
  @use './style';

  .gg-content {
    max-height: 55vh;
    overflow-y: auto;
    line-height: 1.75;
    word-break: break-word;
    white-space: pre-wrap;
  }

  .gg-footer {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .gg-right {
    display: flex;
    align-items: center;
    gap: 12px;
  }

  .gg-time {
    color: var(--art-gray-600);
    font-size: 13px;
  }
</style>
