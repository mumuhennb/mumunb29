<template>
  <div class="xlph-page" v-loading="pageLoading">
    <ElAlert
      v-if="errorMessage"
      class="mb-3"
      type="warning"
      :title="errorMessage"
      :closable="false"
      show-icon
    />

    <ElRow :gutter="12" class="board-row">
      <ElCol v-for="board in boards" :key="board.type" :xs="24" :sm="12" :md="12" :lg="6" :xl="6">
        <div class="hot-card">
          <div class="hot-card-header">{{ board.title }}</div>
          <div class="hot-card-body">
            <div v-if="board.loading" class="muted">加载中...</div>
            <div v-else-if="board.list.length === 0" class="empty">暂无数据</div>
            <ul v-else class="hot-list">
              <li
                v-for="(item, index) in board.list"
                :key="`${board.type}-${index}`"
                class="hot-item"
                :class="{ 'self-item': isCurrentUser(board.type, item) }"
              >
                <div class="rank">{{ item.rank || index + 1 }}</div>
                <div class="name-wrap">
                  <div class="name" :title="formatName(board.type, item)">
                    {{ formatName(board.type, item) }}
                  </div>
                </div>
                <div class="badge">
                  <ElIcon
                    v-if="index < 3"
                    class="ico-top"
                    :class="{
                      top1: index === 0,
                      top2: index === 1,
                      top3: index === 2
                    }"
                  >
                    <component :is="resolveTopIcon(index)" />
                  </ElIcon>
                  <span v-else>{{ item.rank || index + 1 }}</span>
                </div>
              </li>
            </ul>
          </div>
        </div>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { GoldMedal, Promotion, StarFilled } from '@element-plus/icons-vue'
  import type { Component } from 'vue'
  import { useUserStore } from '@/store/modules/user'
  import { fetchXlphRankList, type XlphRankRow, type XlphBoardType } from '@/api/djbz/xlph'

  defineOptions({ name: 'DjbzXlphPage' })

  interface BoardItem {
    type: XlphBoardType
    title: string
    loading: boolean
    list: XlphRankRow[]
  }

  const pageLoading = ref(false)
  const errorMessage = ref('')
  const userStore = useUserStore()

  const boards = ref<BoardItem[]>([
    { type: 'daili', title: '代理热力榜', loading: true, list: [] },
    { type: 'today', title: '今日热力榜', loading: true, list: [] },
    { type: 'week', title: '本周热力榜', loading: true, list: [] },
    { type: 'all', title: '总热力榜', loading: true, list: [] }
  ])

  const currentUid = computed(() => {
    const userInfo = (userStore.getUserInfo || {}) as Record<string, unknown>
    const profile = ((userInfo.profile as Record<string, unknown>) || {}) as Record<string, unknown>
    const uid = Number(profile.uid ?? userInfo.uid ?? userInfo.userId ?? 0)
    return Number.isFinite(uid) ? uid : 0
  })

  onMounted(async () => {
    await loadAllBoards()
  })

  async function loadAllBoards() {
    pageLoading.value = true
    errorMessage.value = ''
    boards.value.forEach((board) => {
      board.loading = true
    })

    try {
      const results = await Promise.allSettled(
        boards.value.map((board) =>
          fetchXlphRankList({
            type: board.type,
            page: 1,
            size: 10
          })
        )
      )

      let hasFailure = false
      results.forEach((result, index) => {
        const board = boards.value[index]
        board.loading = false
        if (result.status === 'fulfilled') {
          board.list = result.value.records || []
          return
        }
        hasFailure = true
        board.list = []
      })

      if (hasFailure) {
        errorMessage.value = '部分榜单加载失败，请稍后重试'
      }
    } catch (error: unknown) {
      console.error('加载热力榜失败', error)
      errorMessage.value = '热力榜加载失败，请稍后重试'
    } finally {
      pageLoading.value = false
      boards.value.forEach((board) => {
        board.loading = false
      })
    }
  }

  function formatName(type: XlphBoardType, item: XlphRankRow) {
    if (type === 'daili') {
      const uidText = item.uid ?? '--'
      const accountText = item.name || '--'
      return `UID:${uidText} 账号:${accountText}`
    }
    return item.name || '--'
  }

  function resolveTopIcon(index: number): Component {
    if (index === 0) {
      return Promotion
    }
    if (index === 1) {
      return StarFilled
    }
    return GoldMedal
  }

  function isCurrentUser(type: XlphBoardType, item: XlphRankRow) {
    if (type !== 'daili') {
      return false
    }
    return Number(item.uid || 0) > 0 && Number(item.uid) === currentUid.value
  }
</script>

<style scoped lang="scss">
  .xlph-page {
    padding: 4px;
  }

  .board-row {
    row-gap: 12px;
  }

  .hot-card {
    background: var(--el-bg-color-overlay);
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    overflow: hidden;
    box-shadow: var(--el-box-shadow-light);
    transition: box-shadow 0.2s ease;
    min-height: 360px;
    display: flex;
    flex-direction: column;
  }

  .hot-card:hover {
    box-shadow: var(--el-box-shadow);
  }

  .hot-card-header {
    background: linear-gradient(
      135deg,
      var(--el-color-primary),
      var(--el-color-primary-light-3)
    );
    color: var(--el-color-white);
    font-weight: 600;
    text-align: center;
    padding: 10px 12px;
    font-size: 16px;
  }

  .hot-card-body {
    padding: 8px 0;
    flex: 1;
  }

  .hot-list {
    list-style: none;
    margin: 0;
    padding: 0;
  }

  .hot-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 14px;
    border-bottom: 1px solid var(--el-border-color-lighter);
    cursor: default;
  }

  .hot-item:hover {
    background: var(--el-fill-color-light);
  }

  .hot-item.self-item {
    background: var(--el-color-primary-light-9);
  }

  .rank {
    width: 28px;
    text-align: center;
    font-weight: 700;
    color: var(--el-text-color-secondary);
    flex-shrink: 0;
  }

  .name-wrap {
    flex: 1;
    min-width: 0;
  }

  .name {
    color: var(--el-text-color-primary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: 13px;
  }

  .badge {
    min-width: 42px;
    text-align: right;
    color: var(--el-text-color-regular);
    flex-shrink: 0;
  }

  .muted {
    color: var(--el-text-color-secondary);
    padding: 12px;
    text-align: center;
    font-size: 13px;
  }

  .empty {
    color: var(--el-text-color-placeholder);
    padding: 28px 10px;
    text-align: center;
    font-size: 13px;
  }

  .ico-top {
    font-size: 13px;
  }

  .ico-top.top1 {
    color: var(--el-color-danger);
  }

  .ico-top.top2 {
    color: var(--el-color-warning);
  }

  .ico-top.top3 {
    color: var(--el-color-primary);
  }
</style>
