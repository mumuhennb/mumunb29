<template>
  <div class="hdlq-page flex flex-col gap-4 pb-5" v-loading="loading">
    <div v-if="!loading && !activities.length" class="empty-wrap">
      <ElEmpty description="暂无活动数据" />
    </div>

    <ElRow v-else :gutter="16">
      <ElCol v-for="item in activities" :key="item.hid" :xs="24" :sm="12" :lg="8" class="mb-4">
        <div class="activity-card">
          <div class="activity-head">
            <div class="activity-title" :title="item.title">{{ item.title || '-' }}</div>
            <ElTag size="small" :type="statusMeta(item).tag">{{ statusMeta(item).text }}</ElTag>
          </div>

          <div class="activity-type">{{ item.typeText || item.type || '-' }}</div>

          <div class="activity-progress">
            <ElProgress :percentage="safePercent(item.progressPercent)" :stroke-width="6" />
            <div class="progress-text"
              >{{ item.progressValue || '0' }} / {{ item.requireValue || '0' }}</div
            >
          </div>

          <div class="activity-meta">
            <div
              ><span class="k">奖励</span
              ><span class="v danger">+{{ item.reward || '0' }}</span></div
            >
            <div
              ><span class="k">时间</span><span class="v">{{ item.timeText || '-' }}</span></div
            >
            <div
              ><span class="k">说明</span><span class="v">{{ item.content || '-' }}</span></div
            >
          </div>

          <div class="activity-actions">
            <ElButton
              type="primary"
              size="small"
              :loading="Boolean(receiveLoading[item.hid])"
              :disabled="item.canReceive !== 1 || Boolean(receiveLoading[item.hid])"
              @click="handleReceive(item)"
            >
              立即领取
            </ElButton>
          </div>
        </div>
      </ElCol>
    </ElRow>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import { fetchHdpzUserList, receiveHdpzReward } from '@/api/xtgl/hdpz/hdpzapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'GrzxHdlq' })

  interface UserActivityItem {
    hid: number
    title: string
    type: string
    typeText: string
    content: string
    requireValue: string
    reward: string
    progressValue: string
    progressPercent: number
    receiveStatus: string
    canReceive: number
    received: number
    timeText: string
  }

  const PAGE_SIZE = 200

  const loading = ref(false)
  const activities = ref<UserActivityItem[]>([])
  const receiveLoading = reactive<Record<number, boolean>>({})

  onMounted(() => {
    void loadAllActivities()
  })

  function toNum(value: unknown, fallback = 0) {
    const n = Number(value)
    return Number.isFinite(n) ? n : fallback
  }

  function toText(value: unknown) {
    return value == null ? '' : String(value)
  }

  function safePercent(value: unknown) {
    const n = toNum(value)
    return Math.max(0, Math.min(100, n))
  }

  function normalizeActivity(raw: Record<string, unknown>): UserActivityItem {
    return {
      hid: toNum(raw.hid, 0),
      title: toText(raw.title),
      type: toText(raw.type),
      typeText: toText(raw.typeText),
      content: toText(raw.content),
      requireValue: toText(raw.requireValue || '0'),
      reward: toText(raw.reward || '0'),
      progressValue: toText(raw.progressValue || '0'),
      progressPercent: safePercent(raw.progressPercent),
      receiveStatus: toText(raw.receiveStatus),
      canReceive: toNum(raw.canReceive, 0),
      received: toNum(raw.received, 0),
      timeText: toText(raw.timeText)
    }
  }

  async function loadAllActivities() {
    loading.value = true
    try {
      const all: UserActivityItem[] = []
      let page = 1
      let total = 0

      while (true) {
        const resp = (await fetchHdpzUserList({ page, size: PAGE_SIZE })) as unknown as {
          total?: number
          list?: Record<string, unknown>[]
        }
        const list = Array.isArray(resp?.list) ? resp.list : []
        total = toNum(resp?.total, list.length)
        all.push(...list.map((item) => normalizeActivity(item)))

        if (!list.length || all.length >= total) {
          break
        }
        page += 1
        if (page > 100) {
          break
        }
      }

      activities.value = all.sort((a, b) => {
        if (a.canReceive !== b.canReceive) return b.canReceive - a.canReceive
        return a.hid - b.hid
      })
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '活动列表加载失败，请稍后重试'))
    } finally {
      loading.value = false
    }
  }

  async function handleReceive(item: UserActivityItem) {
    if (item.canReceive !== 1 || !item.hid) {
      ElMessage.warning('当前活动暂不可领取')
      return
    }
    receiveLoading[item.hid] = true
    try {
      await receiveHdpzReward(item.hid)
      ElMessage.success('领取成功')
      await loadAllActivities()
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '领取失败，请稍后重试'))
    } finally {
      receiveLoading[item.hid] = false
    }
  }

  function statusMeta(item: UserActivityItem): {
    text: string
    tag: 'success' | 'warning' | 'info' | 'primary' | 'danger'
  } {
    if (item.receiveStatus === 'claimable') {
      return { text: '可领取', tag: 'success' }
    }
    if (item.receiveStatus === 'received') {
      return { text: '已领取', tag: 'info' }
    }
    if (item.receiveStatus === 'ended') {
      return { text: '已结束', tag: 'danger' }
    }
    return { text: '未达成', tag: 'warning' }
  }

  function resolveErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号无权限访问活动领取'
    if (error.code === 404) return '活动不存在或已失效'
    if (error.code >= 500) return '后端服务异常，请稍后再试'
    return fallback
  }
</script>

<style scoped lang="scss">
  .hdlq-page {
    --surface-border: var(--el-border-color);
    --surface-soft: color-mix(in srgb, var(--el-fill-color-extra-light) 65%, var(--el-bg-color));
  }

  .empty-wrap {
    border: 1px dashed var(--surface-border);
    border-radius: 12px;
    padding: 20px 0;
    background: var(--surface-soft);
  }

  .activity-card {
    height: 100%;
    border: 1px solid var(--surface-border);
    border-radius: 12px;
    padding: 12px;
    background: var(--el-bg-color);
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .activity-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 8px;
  }

  .activity-title {
    font-size: 15px;
    font-weight: 700;
    color: var(--el-text-color-primary);
    line-height: 1.3;
  }

  .activity-type {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .activity-progress .progress-text {
    margin-top: 6px;
    text-align: right;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .activity-meta {
    display: flex;
    flex-direction: column;
    gap: 6px;
    font-size: 12px;
  }

  .activity-meta .k {
    color: var(--el-text-color-secondary);
    margin-right: 8px;
  }

  .activity-meta .v {
    color: var(--el-text-color-primary);
  }

  .activity-meta .v.danger {
    color: var(--el-color-danger);
    font-weight: 600;
  }

  .activity-actions {
    margin-top: auto;
    display: flex;
    justify-content: flex-end;
  }
</style>
