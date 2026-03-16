<template>
  <div class="mx-auto pt-5 mb-5">
    <div class="space-y-5" v-loading="loading">
      <div
        v-for="item in cardList"
        :key="item.key"
        class="art-card-sm rounded-lg p-6 transition-shadow max-md:p-4 notice-card"
      >
        <span v-if="item.isTop" class="notice-top-badge">置顶</span>

        <h4 class="text-lg font-medium text-g-900 mb-3">{{ item.title }}</h4>

        <ul v-if="item.detail.length" class="space-y-2 mb-4">
          <li v-for="(detail, index) in item.detail" :key="index" class="flex-c gap-2 text-sm text-g-600">
            <span class="mt-0.5">•</span>
            <span class="text-g-700">{{ detail }}</span>
          </li>
        </ul>

        <div v-if="item.remark" class="text-sm text-g-800 bg-g-300/60 rounded p-3 mb-3">
          {{ item.remark }}
        </div>

        <div class="notice-bottom">
          <ElTag v-if="item.isNew" type="warning" size="small">新公告</ElTag>
          <span class="notice-time">{{ item.date }}</span>
        </div>
      </div>
    </div>

    <ElEmpty v-if="!loading && cardList.length === 0" description="暂无公告" />
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { getSsggLatest, type SsggNoticeItem } from '@/api/ybp/ssggapi'

  defineOptions({ name: 'Ssgg' })

  const loading = ref(false)
  const noticeList = ref<SsggNoticeItem[]>([])

  const isNewWithin = (value?: string) => {
    if (!value) return false
    const time = new Date(String(value).replace(/-/g, '/')).getTime()
    if (Number.isNaN(time)) return false
    return Date.now() - time < 3 * 24 * 60 * 60 * 1000
  }

  const splitLines = (content?: string) =>
    String(content || '')
      .replace(/\r\n/g, '\n')
      .split('\n')
      .map((line) => line.trim())
      .filter(Boolean)

  const cardList = computed(() =>
    noticeList.value.map((item) => ({
      key: item.id || item.sort,
      isTop: String(item.top) === '1',
      date: item.addTime || '--',
      title: item.title || '未命名公告',
      detail: splitLines(item.content),
      remark: `作者：${item.author || '系统'}`,
      isNew: isNewWithin(item.addTime)
    }))
  )

  const loadList = async () => {
    loading.value = true
    try {
      noticeList.value = (await getSsggLatest(10)) || []
    } catch {
      ElMessage.error('公告加载失败，请稍后重试')
      noticeList.value = []
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    void loadList()
  })
</script>

<style scoped lang="scss">
  .notice-card {
    position: relative;
    overflow: visible;
  }

  .notice-top-badge {
    position: absolute;
    right: 16px;
    top: 0;
    transform: translateY(-50%);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 22px;
    padding: 0 8px;
    border-radius: 6px;
    background: #2fb34a;
    color: #fff;
    font-size: 12px;
    font-weight: 500;
    line-height: 1;
    box-shadow: 0 4px 10px rgb(47 179 74 / 25%);
  }

  .notice-bottom {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    margin-top: 8px;
  }

  .notice-time {
    margin-left: auto;
    font-size: 13px;
    color: var(--art-text-gray-500, #98a2b3);
  }
</style>
