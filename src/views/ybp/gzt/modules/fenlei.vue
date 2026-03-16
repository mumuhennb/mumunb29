<template>
  <div class="art-card p-5 h-128 overflow-hidden mb-5 max-sm:mb-4">
    <div class="art-card-header fl-head">
      <div class="title">
        <h4>分类统计</h4>
        <p>展示订单分类完成情况</p>
      </div>
      <ElRadioGroup v-model="keyNow" class="fl-switch" size="default">
        <ElRadioButton value="all" label="全部"></ElRadioButton>
        <ElRadioButton value="this_month" label="本月"></ElRadioButton>
        <ElRadioButton value="last_month" label="上月"></ElRadioButton>
        <ElRadioButton value="this_year" label="今年"></ElRadioButton>
      </ElRadioGroup>
    </div>

    <ArtTable
      class="w-full"
      :data="tbRows"
      style="width: 100%"
      size="large"
      :border="false"
      :stripe="false"
      :header-cell-style="{ background: 'transparent' }"
    >
      <template #default>
        <ElTableColumn label="分类" min-width="140">
          <template #default="scope">
            <ElTooltip
              :content="scope.row.className"
              placement="top"
              :disabled="!scope.row.className || scope.row.className.length <= 10"
            >
              <span class="fl-name">{{ scope.row.className }}</span>
            </ElTooltip>
          </template>
        </ElTableColumn>

        <ElTableColumn label="订单数" prop="orderCount" width="88" />
        <ElTableColumn label="已完成" prop="doneCount" width="88" />
        <ElTableColumn label="进行中" prop="runCount" width="88" />

        <ElTableColumn label="进度" :width="pgw">
          <template #default="scope">
            <div class="pg-row">
              <ElProgress
                :percentage="scope.row.pg"
                :stroke-width="4"
                :show-text="false"
                :aria-label="`${scope.row.className} 完成进度: ${scope.row.pg}%`"
              />
              <span class="pg-text">{{ fixPct(scope.row.pg) }}%</span>
            </div>
          </template>
        </ElTableColumn>
      </template>
    </ArtTable>
  </div>
</template>

<script setup lang="ts">
  import type { FltjRow, RqKey } from '@/api/ybp/gztapi'

  type FltjMap = Partial<Record<RqKey, FltjRow[]>>
  type TbRow = FltjRow & { pg: number }

  const props = defineProps<{
    list?: FltjRow[]
    period?: FltjMap
  }>()

  const keyNow = ref<RqKey>('all')
  const tbRows = ref<TbRow[]>([])
  const ww = ref(typeof window !== 'undefined' ? window.innerWidth : 1200)
  const pgw = computed(() => (ww.value < 768 ? 140 : 180))

  const onWin = () => {
    ww.value = window.innerWidth
  }

  const srcRows = computed<FltjRow[]>(() => {
    if (keyNow.value === 'all') {
      return props.period?.all?.length ? props.period.all : (props.list ?? [])
    }
    return props.period?.[keyNow.value] ?? []
  })

  const fixPct = (val: number) => `${Math.max(0, Math.min(100, Number(val || 0))).toFixed(1)}`

  const mkEmpty = () => {
    const txtMap: Record<RqKey, string> = {
      all: '全部暂无数据',
      this_month: '本月暂无数据',
      last_month: '上月暂无数据',
      this_year: '今年暂无数据'
    }
    return [
      {
        className: txtMap[keyNow.value],
        orderCount: 0,
        doneCount: 0,
        runCount: 0,
        rate: 0,
        pg: 0
      }
    ]
  }

  const mkRows = (rows?: FltjRow[]) => {
    const arr = rows?.length ? rows : mkEmpty()
    tbRows.value = arr.map((it) => ({ ...it, pg: 0 }))
    setTimeout(() => {
      tbRows.value = tbRows.value.map((it) => ({ ...it, pg: Math.max(0, Math.min(100, Number(it.rate || 0))) }))
    }, 80)
  }

  watch(
    srcRows,
    (val) => {
      mkRows(val)
    },
    { deep: true, immediate: true }
  )

  onMounted(() => {
    window.addEventListener('resize', onWin)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', onWin)
  })
</script>

<style lang="scss" scoped>
  .fl-head {
    gap: 12px;

    @media (width <= 768px) {
      align-items: flex-start;
      flex-direction: column;
    }
  }

  .fl-switch {
    :deep(.el-radio-button__inner) {
      padding: 0 14px;
    }
  }

  .fl-name {
    display: inline-block;
    overflow: hidden;
    max-width: 100%;
    text-overflow: ellipsis;
    white-space: nowrap;
    vertical-align: middle;
  }

  .pg-row {
    display: flex;
    gap: 8px;
    align-items: center;
  }

  .pg-row :deep(.el-progress) {
    min-width: 0;
    flex: 1;
  }

  .pg-text {
    min-width: 44px;
    flex-shrink: 0;
    color: var(--art-gray-600);
    text-align: right;
    font-size: 12px;
  }

  @media (width <= 768px) {
    .fl-switch {
      width: 100%;
      :deep(.el-radio-button) {
        width: 25%;
      }
      :deep(.el-radio-button__inner) {
        padding: 0;
        width: 100%;
      }
    }
  }
</style>
