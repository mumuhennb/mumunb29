<template>
  <div class="art-card h-128 p-5 mb-5 max-sm:mb-4">
    <div class="art-card-header">
      <div class="title">
        <h4>最近日志</h4>
        <p>最近 {{ show.length }} 条</p>
      </div>
    </div>

    <div class="h-9/10 mt-2 overflow-hidden">
      <ElScrollbar>
        <div v-if="!show.length" class="text-g-500 text-sm py-4 text-center">暂无日志</div>
        <div class="rz-row" v-for="it in show" :key="it.id">
          <span class="text-g-800 font-medium">{{ it.type }}</span>
          <span class="mx-2 text-g-600">{{ it.text }}</span>
          <span class="text-theme">{{ it.time }}</span>
        </div>
      </ElScrollbar>
    </div>
  </div>
</template>

<script setup lang="ts">
  import type { RzRow } from '@/api/ybp/gztapi'

  const props = defineProps<{ list?: RzRow[] }>()

  const show = computed(() => props.list ?? [])
</script>

<style scoped>
  .rz-row {
    height: 70px;
    overflow: hidden;
    border-bottom: 1px solid var(--art-border-dashed-color);
    font-size: 14px;
    line-height: 70px;
  }

  .rz-row:last-child {
    border-bottom: 0;
  }
</style>
