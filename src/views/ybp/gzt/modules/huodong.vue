<template>
  <div class="art-card p-5 h-128 overflow-hidden mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>活动中心</h4>
        <p>最近 {{ show.length }} 条</p>
      </div>
      <ElButton link type="primary" class="more-link" @click="doMore">更多</ElButton>
    </div>

    <div class="h-[calc(100%-40px)] overflow-auto mt-2">
      <ElScrollbar>
        <div v-if="!show.length" class="text-g-500 text-sm py-4 text-center">暂无活动数据</div>

        <div v-for="it in show" :key="it.id" class="hd-row">
          <div class="hd-title-row">
            <div class="hd-title" :title="it.title">{{ it.title || '-' }}</div>
            <div class="hd-reward" v-if="it.reward">+{{ it.reward }}</div>
          </div>

          <div class="hd-pg-row">
            <ElProgress :percentage="it.progress" :stroke-width="4" :show-text="false" />
            <span class="hd-pg-text">{{ pct(it.progress) }}%</span>
          </div>

          <div class="hd-meta-row">
            <ElTag :type="tagType(it.status)" size="small">{{ it.status || '进行中' }}</ElTag>
            <span class="text-g-500 text-xs">{{ it.typeText || it.type || '-' }}</span>
          </div>

          <div class="hd-foot">
            <span class="text-g-500 text-xs">{{ it.timeText || '-' }}</span>
            <ElButton link type="primary" size="small" @click="doView(it)">详情</ElButton>
          </div>
        </div>
      </ElScrollbar>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { HdRow } from '@/api/ybp/gztapi'

const emit = defineEmits<{
  view: [row: HdRow]
  more: []
}>()

const props = defineProps<{ list?: HdRow[] }>()

const show = computed(() => props.list ?? [])

const pct = (val: number) => Math.max(0, Math.min(100, Number(val || 0))).toFixed(1)

const tagType = (val: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  if (val === '已完成' || val === '已领取') return 'success'
  if (val === '已结束') return 'info'
  if (val === '未达成') return 'warning'
  return 'primary'
}

const doView = (row: HdRow) => {
  emit('view', row)
}

const doMore = () => {
  emit('more')
}
</script>

<style lang="scss" scoped>
.hd-row {
  padding: 10px 12px;
  margin-bottom: 10px;
  border: 1px solid var(--art-border-dashed-color);
  border-radius: 10px;
  background: var(--art-main-bg-color);
}

.hd-row:last-child {
  margin-bottom: 0;
}

.hd-title-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.hd-title {
  overflow: hidden;
  min-width: 0;
  flex: 1;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
}

.hd-reward {
  color: var(--el-color-danger);
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 700;
}

.hd-pg-row {
  display: flex;
  margin-top: 8px;
  gap: 8px;
  align-items: center;
}

.hd-pg-row :deep(.el-progress) {
  min-width: 0;
  flex: 1;
}

.hd-pg-text {
  min-width: 44px;
  text-align: right;
  color: var(--art-gray-600);
  font-size: 12px;
}

.hd-meta-row {
  display: flex;
  margin-top: 8px;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
}

.hd-foot {
  display: flex;
  margin-top: 6px;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
}

.more-link {
  padding: 0;
  font-weight: 600;
}
</style>
