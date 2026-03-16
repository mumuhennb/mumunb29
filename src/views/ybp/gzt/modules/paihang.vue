<template>
  <div class="art-card p-5 h-128 overflow-hidden mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>排行榜</h4>
        <p>订单数排行</p>
      </div>
    </div>

    <div class="h-[calc(100%-40px)] overflow-auto mt-2">
      <ElScrollbar>
        <div v-if="!show.length" class="text-g-500 text-sm py-4 text-center">暂无排行数据</div>

        <div v-for="(it, idx) in show" :key="`${it.uid}-${idx}`" class="ph-row">
          <div class="ph-index">{{ idx + 1 }}</div>
          <ElAvatar class="ph-avatar" :size="28" :src="avt(it.qq)">
            <span>{{ ttx(it.name) }}</span>
          </ElAvatar>
          <div class="ph-main">
            <div class="ph-name" :title="dname(it)">{{ dname(it) }}</div>
            <div class="ph-uid">UID {{ it.uid || '-' }}</div>
          </div>
          <div class="ph-count">{{ it.count }}</div>
        </div>
      </ElScrollbar>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { TopRow } from '@/api/ybp/gztapi'

  const props = defineProps<{ list?: TopRow[] }>()
  const show = computed(() => props.list ?? [])

  const dname = (it: TopRow) => it.name || it.qq || '匿名用户'
  const ttx = (name: string) => (name || '匿').slice(0, 1)
  const avt = (qq: string) => {
    const val = String(qq || '').trim()
    if (!/^\d{5,12}$/.test(val)) return ''
    return `https://q2.qlogo.cn/headimg_dl?dst_uin=${val}&spec=100`
  }
</script>

<style lang="scss" scoped>
  .ph-row {
    display: flex;
    padding: 10px 0;
    gap: 10px;
    align-items: center;
    border-bottom: 1px solid var(--art-border-dashed-color);
  }

  .ph-row:last-child {
    border-bottom: 0;
  }

  .ph-index {
    width: 26px;
    color: var(--art-text-gray-900);
    text-align: center;
    font-weight: 700;
    flex-shrink: 0;
  }

  .ph-avatar {
    flex-shrink: 0;
  }

  .ph-main {
    overflow: hidden;
    min-width: 0;
    flex: 1;
  }

  .ph-name {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 14px;
    font-weight: 600;
  }

  .ph-uid {
    margin-top: 2px;
    color: var(--art-gray-600);
    font-size: 12px;
  }

  .ph-count {
    width: 52px;
    color: var(--el-color-primary);
    text-align: right;
    font-weight: 700;
    flex-shrink: 0;
  }
</style>
