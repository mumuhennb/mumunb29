<template>
  <div class="art-card h-128 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>异常订单</h4>
        <p
          >共 <span class="text-danger">{{ show.length }}</span> 条</p
        >
      </div>
    </div>

    <div class="h-[calc(100%-40px)] overflow-auto">
      <ElScrollbar>
        <div v-if="!show.length" class="text-g-500 text-sm py-4 text-center">暂无异常订单</div>
        <div class="yc-row" v-for="it in show" :key="it.id">
          <div>
            <p class="text-sm">{{ it.user || it.pt || '未知平台' }}</p>
            <p class="text-g-500 mt-1">{{ it.status || '--' }}</p>
          </div>
          <div class="text-xs text-danger">P{{ it.level }}</div>
        </div>
      </ElScrollbar>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { BadRow } from '@/api/ybp/gztapi'

  const props = defineProps<{ list?: BadRow[] }>()

  const show = computed(() => props.list ?? [])
</script>

<style scoped>
  .yc-row {
    display: flex;
    height: 70px;
    border-bottom: 1px solid var(--art-border-dashed-color);
    align-items: center;
    justify-content: space-between;
    font-size: 14px;
  }

  .yc-row:last-child {
    border-bottom: 0;
  }
</style>
