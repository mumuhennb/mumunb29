<template>
  <div class="phb-page" v-loading="pageLoading">
    <ElResult
      v-if="!canAccessPhb"
      class="no-permission-result"
      icon="warning"
      title="无权限访问"
      :sub-title="overviewPayload.forbidden_message || '仅超级管理员（R_SUPER）可访问该页面'"
    />

    <template v-else>
      <div class="art-card switch-card">
        <ElTabs v-model="activeBoard" class="board-tabs">
          <ElTabPane label="周榜" name="weekly" />
          <ElTabPane label="日榜" name="daily" />
        </ElTabs>
      </div>

      <ElRow :gutter="gridGutter" class="section-row mt-3">
        <ElCol
          v-for="rankCard in activeCards"
          :key="`${activeBoard}-${rankCard.type}`"
          :xs="24"
          :md="12"
        >
          <div class="art-card rank-card" :class="`rank-card--${rankCard.type}`">
            <div class="rank-card-head">
              <div class="rank-card-title-wrap">
                <ElIcon class="rank-card-icon">
                  <component :is="resolveCardIcon(rankCard.type)" />
                </ElIcon>
                <div>
                  <h3 class="rank-card-title">{{ rankCard.title }}</h3>
                  <p class="rank-card-note"
                    >{{ rankCard.name_label }} / {{ rankCard.value_label }}</p
                  >
                </div>
              </div>
              <ElTag size="small" effect="plain">Top 10</ElTag>
            </div>

            <div v-if="!rankCard.items.length" class="rank-empty">暂无相关数据</div>

            <div v-else class="rank-list">
              <div
                v-for="(rankItem, index) in rankCard.items"
                :key="`${rankCard.type}-${index}`"
                class="rank-row"
                :class="{ 'rank-self': isCurrentUserRank(rankItem) }"
              >
                <div class="rank-left">
                  <span class="rank-badge" :class="resolveRankBadgeClass(index + 1)">{{
                    index + 1
                  }}</span>
                  <span class="rank-name">{{ rankItem.name }}</span>
                  <ElTag
                    v-if="isCurrentUserRank(rankItem)"
                    size="small"
                    type="success"
                    effect="plain"
                    >我</ElTag
                  >
                </div>
                <div class="rank-value">{{ rankItem.formatted_value }}</div>
              </div>
            </div>
          </div>
        </ElCol>
      </ElRow>
    </template>
  </div>
</template>

<script setup lang="ts">
  import { Money, Reading, Tickets, UserFilled } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import type { Component } from 'vue'
  import {
    fetchPhbOverview,
    type PhbOverviewPayload,
    type PhbRankCard,
    type PhbRankType
  } from '@/api/xtgl/sjtj/phb'
  import { useUserStore } from '@/store/modules/user'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglSjtjPhbPage' })

  const emptyPayload: PhbOverviewPayload = {
    weekly: {
      period: 'this-week',
      cards: []
    },
    daily: {
      date: '',
      cards: []
    },
    meta: {
      generated_at: '',
      period_options: ['this-week', 'last-week', 'total']
    }
  }

  const pageLoading = ref(false)
  const overviewPayload = ref<PhbOverviewPayload>(emptyPayload)
  const userStore = useUserStore()

  const activeBoard = ref<'weekly' | 'daily'>('weekly')

  const viewportWidth = ref(typeof window === 'undefined' ? 1366 : window.innerWidth)
  const isMobile = computed(() => viewportWidth.value < 768)
  const isTablet = computed(() => viewportWidth.value >= 768 && viewportWidth.value < 1200)
  const gridGutter = computed(() => (isMobile.value ? 8 : isTablet.value ? 10 : 12))

  const currentUid = computed(() => {
    const userInfo = (userStore.getUserInfo || {}) as Record<string, unknown>
    const uid = Number(userInfo.uid ?? userStore.getUserInfo?.userId ?? 0)
    return Number.isFinite(uid) ? uid : 0
  })
  const roleKeys = computed(() => {
    const userInfo = (userStore.getUserInfo || {}) as Record<string, unknown>
    const sourceRoles =
      (Array.isArray(userInfo.roles) ? userInfo.roles : Array.isArray(userStore.info?.roles) ? userStore.info?.roles : []) || []
    return sourceRoles.map((item) => String(item || '').trim().toUpperCase())
  })
  const canAccessPhb = computed(() => roleKeys.value.includes('R_SUPER') || roleKeys.value.includes('SUPER'))

  const activeCards = computed<PhbRankCard[]>(() => {
    if (activeBoard.value === 'weekly') {
      return overviewPayload.value.weekly.cards || []
    }
    return overviewPayload.value.daily.cards || []
  })

  onMounted(async () => {
    updateViewportWidth()
    window.addEventListener('resize', updateViewportWidth, { passive: true })

    if (!canAccessPhb.value) {
      overviewPayload.value = {
        ...emptyPayload,
        forbidden: true,
        forbidden_message: '仅超级管理员（R_SUPER）可访问该页面'
      }
      return
    }

    await loadOverview()
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', updateViewportWidth)
  })

  async function loadOverview() {
    if (!canAccessPhb.value) {
      return
    }

    pageLoading.value = true
    try {
      const payload = await fetchPhbOverview({
        period: 'this-week',
        date: formatDate(new Date())
      })
      overviewPayload.value = payload
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '排行榜数据加载失败，请稍后重试'))
    } finally {
      pageLoading.value = false
    }
  }

  function isCurrentUserRank(rankItem: { name: string }) {
    if (!rankItem?.name) {
      return false
    }
    return String(rankItem.name).trim() === String(currentUid.value)
  }

  function updateViewportWidth() {
    if (typeof window !== 'undefined') {
      viewportWidth.value = window.innerWidth
    }
  }

  function resolveCardIcon(rankType: PhbRankType): Component {
    if (rankType === 'recharge') {
      return Money
    }
    if (rankType === 'order') {
      return Tickets
    }
    if (rankType === 'course') {
      return Reading
    }
    return UserFilled
  }

  function resolveRankBadgeClass(rankIndex: number) {
    if (rankIndex === 1) {
      return 'rank-top-one'
    }
    if (rankIndex === 2) {
      return 'rank-top-two'
    }
    if (rankIndex === 3) {
      return 'rank-top-three'
    }
    return 'rank-normal'
  }

  function resolveRequestErrorMessage(error: unknown, fallbackMessage: string) {
    if (!isHttpError(error)) {
      return fallbackMessage
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '仅超级管理员（R_SUPER）可访问该页面'
    }
    if (error.code === 404) {
      return '接口不存在，请确认后端已部署 xtgl/sjtj/phb 模块'
    }
    if (error.code >= 500) {
      return '后端服务异常，请检查后端日志'
    }
    return fallbackMessage
  }

  function formatDate(dateObject: Date) {
    const year = dateObject.getFullYear()
    const month = `${dateObject.getMonth() + 1}`.padStart(2, '0')
    const day = `${dateObject.getDate()}`.padStart(2, '0')
    return `${year}-${month}-${day}`
  }
</script>

<style scoped lang="scss">
  .phb-page {
    padding-inline: clamp(4px, 1.2vw, 12px);
    padding-bottom: clamp(10px, 1.4vw, 16px);
    overflow-x: hidden;
  }

  .switch-card {
    padding: clamp(12px, 1.6vw, 16px);
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color-overlay);
    box-shadow: var(--el-box-shadow-lighter);
  }

  :deep(.board-tabs .el-tabs__header) {
    margin: 0;
  }

  .section-row {
    row-gap: clamp(8px, 1.2vw, 14px);
  }

  .rank-card {
    padding: clamp(12px, 1.6vw, 16px);
    border-radius: 12px;
    height: 100%;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color-overlay);
    box-shadow: var(--el-box-shadow-lighter);
  }

  .rank-card--recharge {
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--el-color-warning) 10%, var(--el-bg-color-overlay) 90%) 0%,
      var(--el-bg-color-overlay) 100%
    );
  }

  .rank-card--order {
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--el-color-primary) 10%, var(--el-bg-color-overlay) 90%) 0%,
      var(--el-bg-color-overlay) 100%
    );
  }

  .rank-card-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 10px;
  }

  .rank-card-title-wrap {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
  }

  .rank-card-icon {
    width: 34px;
    height: 34px;
    border-radius: 9px;
    background: color-mix(in srgb, var(--el-color-primary) 15%, var(--el-bg-color-overlay) 85%);
    color: var(--el-color-primary);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }

  .rank-card-title {
    margin: 0;
    font-size: 15px;
    font-weight: 700;
    color: var(--el-text-color-primary);
    line-height: 1.3;
  }

  .rank-card-note {
    margin: 3px 0 0;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    line-height: 1.45;
  }

  .rank-empty {
    min-height: 180px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .rank-list {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }

  .rank-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 9px 10px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-fill-color-extra-light);
  }

  .rank-self {
    border-color: color-mix(in srgb, var(--el-color-success) 45%, var(--el-bg-color-overlay) 55%);
    background: color-mix(in srgb, var(--el-color-success) 10%, var(--el-bg-color-overlay) 90%);
  }

  .rank-left {
    min-width: 0;
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .rank-badge {
    width: 24px;
    height: 24px;
    border-radius: 999px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: var(--el-color-white);
    font-size: 12px;
    font-weight: 700;
    flex-shrink: 0;
  }

  .rank-top-one {
    background: var(--el-color-danger);
  }

  .rank-top-two {
    background: var(--el-color-warning);
  }

  .rank-top-three {
    background: var(--el-color-primary);
  }

  .rank-normal {
    background: color-mix(in srgb, var(--el-text-color-secondary) 65%, transparent 35%);
  }

  .rank-card--recharge .rank-value {
    color: var(--el-color-warning);
  }

  .rank-card--order .rank-value {
    color: var(--el-color-primary);
  }

  .rank-name {
    font-size: 13px;
    color: var(--el-text-color-primary);
    overflow-wrap: anywhere;
    word-break: break-word;
  }

  .rank-value {
    font-size: 13px;
    color: var(--el-text-color-primary);
    font-weight: 700;
    flex-shrink: 0;
    text-align: right;
  }

  @media (max-width: 768px) {
    .phb-page {
      padding-inline: 4px;
    }

    .switch-card,
    .rank-card {
      padding: 12px;
    }

    .rank-row {
      padding: 8px 9px;
    }
  }
</style>
