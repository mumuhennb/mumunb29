<template>
  <div class="grzx-zysq-page art-full-height">
    <ElCard shadow="never" class="plan-card art-card-xs">
      <template #header>
        <div class="section-head">
          <div class="title-wrap">
            <ArtSvgIcon icon="ri:apps-2-line" />
            <span>可用质押方案</span>
          </div>
          <ElButton text :loading="loadingPlans || loadingRecords" @click="handleRefresh">
            刷新数据
          </ElButton>
        </div>
      </template>

      <ElEmpty
        v-if="!loadingPlans && plans.length === 0"
        description="暂无可用质押方案"
        :image-size="84"
      />

      <div v-else class="plan-grid" v-loading="loadingPlans">
        <article
          v-for="plan in plans"
          :key="plan.id"
          class="plan-item"
          :class="{ locked: isPlanLocked(plan) }"
        >
          <header class="plan-header">
            <span class="plan-name">{{ plan.category_name || '未命名分类' }}</span>
            <ElTag :type="isPlanLocked(plan) ? 'info' : 'success'" effect="light" size="small">
              {{ isPlanLocked(plan) ? '已存在生效质押' : '可申请' }}
            </ElTag>
          </header>
          <div class="plan-metrics">
            <div class="metric">
              <span>质押金额</span>
              <strong>{{ formatMoney(plan.amount) }} 元</strong>
            </div>
            <div class="metric">
              <span>折扣比例</span>
              <strong>{{ formatDiscount(plan.discount_rate) }}</strong>
            </div>
            <div class="metric">
              <span>质押天数</span>
              <strong>{{ plan.days }} 天</strong>
            </div>
          </div>
          <footer class="plan-footer">
            <div v-if="planCountdownText(plan)" class="plan-countdown">
              <span class="countdown-label">倒计时</span>
              <strong>{{ planCountdownText(plan) }}</strong>
            </div>
            <ElButton
              type="primary"
              size="small"
              :disabled="isPlanLocked(plan)"
              :loading="applyLoadingId === plan.id"
              @click="handleApply(plan)"
            >
              {{ isPlanLocked(plan) ? '暂不可申请' : '立即质押' }}
            </ElButton>
          </footer>
        </article>
      </div>
    </ElCard>

    <ArtSearchBar
      v-show="showSearchBar"
      v-model="searchFormState"
      :items="searchItems"
      :span="6"
      :is-expand="false"
      :show-expand="true"
      :show-reset="true"
      :show-search="true"
      :disabled-search="loadingRecords"
      @search="handleSearch"
      @reset="handleReset"
    />

    <ElCard
      class="art-table-card zysq-record-table-card"
      shadow="never"
      :style="{ 'margin-top': showSearchBar ? '12px' : '0' }"
    >
      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loadingRecords"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="zysq-record-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElTag type="info" effect="plain">总记录 {{ tablePagination.total }}</ElTag>
            <ElTag type="success" effect="light">生效中 {{ activeReminderRows.length }}</ElTag>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        :loading="loadingRecords"
        :data="records"
        :columns="columns"
        :pagination="tablePagination"
        empty-height="320px"
        @pagination:size-change="handleSizeChange"
        @pagination:current-change="handleCurrentChange"
      />
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { computed, h, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox, ElTag } from 'element-plus'
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import { useTableColumns } from '@/hooks/core/useTableColumns'
  import {
    applyGrzxZysq,
    fetchGrzxZysqPlans,
    fetchGrzxZysqRecords,
    redeemGrzxZysq,
    type GrzxZysqPlanItem,
    type GrzxZysqRecordItem
  } from '@/api/grzx/zysqapi'

  defineOptions({ name: 'GrzxZysq' })

  type SearchFormState = {
    categoryId?: number
    status?: number
    dateRange?: string[]
  }

  const loadingPlans = ref(false)
  const loadingRecords = ref(false)
  const showSearchBar = ref(false)
  const applyLoadingId = ref<number | null>(null)
  const redeemLoadingId = ref<number | null>(null)
  const nowMs = ref(Date.now())
  let timerId: ReturnType<typeof setInterval> | null = null

  const plans = ref<GrzxZysqPlanItem[]>([])
  const records = ref<GrzxZysqRecordItem[]>([])
  const activeReminderRows = ref<GrzxZysqRecordItem[]>([])
  const activeConfigIds = ref(new Set<number>())
  const activeCategoryIds = ref(new Set<number>())

  const searchFormState = ref<SearchFormState>({
    categoryId: undefined,
    status: undefined,
    dateRange: []
  })

  const tablePagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const categoryOptions = computed(() => {
    const m = new Map<number, string>()
    for (const item of plans.value) {
      const categoryId = Number(item.category_id)
      if (!Number.isFinite(categoryId) || categoryId <= 0 || m.has(categoryId)) continue
      m.set(categoryId, item.category_name || `分类${categoryId}`)
    }
    return Array.from(m.entries()).map(([value, label]) => ({ value, label }))
  })

  const searchItems = computed(() => [
    {
      label: '分类',
      key: 'categoryId',
      type: 'select',
      props: {
        placeholder: '全部分类',
        options: categoryOptions.value,
        clearable: true
      }
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '全部状态',
        options: [
          { label: '生效中', value: 1 },
          { label: '已到期', value: 0 },
          { label: '已取消', value: 2 },
          { label: '已退款', value: 3 }
        ],
        clearable: true
      }
    },
    {
      label: '申请时间',
      key: 'dateRange',
      type: 'datetimerange',
      props: {
        valueFormat: 'YYYY-MM-DD HH:mm:ss',
        startPlaceholder: '开始时间',
        endPlaceholder: '结束时间',
        clearable: true
      }
    }
  ])

  const parseDateTime = (value: unknown) => {
    const text = String(value || '').trim()
    if (!text) return NaN
    const normalized = text.replace(' ', 'T')
    const stamp = new Date(normalized).getTime()
    if (Number.isFinite(stamp)) return stamp
    return new Date(text.replace(/-/g, '/')).getTime()
  }

  const formatMoney = (value: unknown) => {
    const n = Number(value)
    if (!Number.isFinite(n)) return '0.00'
    return n.toFixed(2)
  }

  const formatDiscount = (value: unknown) => {
    const n = Number(value)
    if (!Number.isFinite(n) || n <= 0) return '-'
    return `${(n * 10).toFixed(1)} 折`
  }

  const statusMeta = (status: unknown) => {
    const code = Number(status)
    if (code === 1) return { text: '生效中', type: 'success' as const }
    if (code === 2) return { text: '已取消', type: 'warning' as const }
    if (code === 3) return { text: '已退款', type: 'info' as const }
    return { text: '已到期', type: 'danger' as const }
  }

  const formatRemain = (targetMs: number) => {
    const diff = Math.max(targetMs - nowMs.value, 0)
    const totalSec = Math.floor(diff / 1000)
    const days = Math.floor(totalSec / 86400)
    const hours = Math.floor((totalSec % 86400) / 3600)
    const minutes = Math.floor((totalSec % 3600) / 60)
    const seconds = totalSec % 60
    if (days > 0) return `${days}天 ${hours}时 ${minutes}分`
    if (hours > 0) return `${hours}时 ${minutes}分 ${seconds}秒`
    return `${minutes}分 ${seconds}秒`
  }

  const pad2 = (num: number) => String(num).padStart(2, '0')

  const formatRemainFull = (targetMs: number) => {
    const diff = Math.max(targetMs - nowMs.value, 0)
    const totalSec = Math.floor(diff / 1000)
    const days = Math.floor(totalSec / 86400)
    const hours = Math.floor((totalSec % 86400) / 3600)
    const minutes = Math.floor((totalSec % 3600) / 60)
    const seconds = totalSec % 60
    return `${days}天 ${pad2(hours)}时 ${pad2(minutes)}分 ${pad2(seconds)}秒`
  }

  const rowRemainText = (row: GrzxZysqRecordItem) => {
    if (Number(row.status) !== 1) return '-'
    const endMs = parseDateTime(row.endtime)
    if (!Number.isFinite(endMs)) return '-'
    if (endMs <= nowMs.value) return '已到期'
    return formatRemain(endMs)
  }

  const activeCountdownByCategory = computed(() => {
    const m = new Map<number, number>()
    for (const item of activeReminderRows.value) {
      if (Number(item.status) !== 1) continue
      const categoryId = Number(item.category_id)
      const endMs = parseDateTime(item.endtime)
      if (categoryId <= 0 || !Number.isFinite(endMs)) continue
      const old = m.get(categoryId)
      if (!old || endMs < old) {
        m.set(categoryId, endMs)
      }
    }
    return m
  })

  const activeCountdownByConfig = computed(() => {
    const m = new Map<number, number>()
    for (const item of activeReminderRows.value) {
      if (Number(item.status) !== 1) continue
      const configId = Number(item.config_id)
      const endMs = parseDateTime(item.endtime)
      if (configId <= 0 || !Number.isFinite(endMs)) continue
      const old = m.get(configId)
      if (!old || endMs < old) {
        m.set(configId, endMs)
      }
    }
    return m
  })

  const planCountdownText = (plan: GrzxZysqPlanItem) => {
    const categoryId = Number(plan.category_id)
    const configId = Number(plan.id)
    const endMs =
      activeCountdownByCategory.value.get(categoryId) || activeCountdownByConfig.value.get(configId) || 0
    if (!endMs) return ''
    if (endMs <= nowMs.value) return '已到期'
    return formatRemainFull(endMs)
  }

  const rebuildActiveStateSet = () => {
    const cfgSet = new Set<number>()
    const categorySet = new Set<number>()
    for (const row of activeReminderRows.value) {
      if (Number(row.status) !== 1) continue
      const cfgId = Number(row.config_id)
      const categoryId = Number(row.category_id)
      if (cfgId > 0) cfgSet.add(cfgId)
      if (categoryId > 0) categorySet.add(categoryId)
    }
    activeConfigIds.value = cfgSet
    activeCategoryIds.value = categorySet
  }

  const isPlanLocked = (plan: GrzxZysqPlanItem) => {
    const categoryId = Number(plan.category_id)
    if (categoryId > 0 && activeCategoryIds.value.has(categoryId)) {
      return true
    }
    return activeConfigIds.value.has(Number(plan.id))
  }

  const canRedeem = (row: GrzxZysqRecordItem) => Number(row.status) === 0

  const { columns, columnChecks } = useTableColumns<GrzxZysqRecordItem>(() => [
    {
      prop: 'category_name',
      label: '分类名称',
      minWidth: 160,
      align: 'center',
      headerAlign: 'center'
    },
    {
      prop: 'money',
      label: '质押金额',
      width: 120,
      align: 'center',
      headerAlign: 'center',
      formatter: (row) => `${formatMoney(row.money)} 元`
    },
    {
      prop: 'discount_rate',
      label: '折扣比例',
      width: 120,
      align: 'center',
      headerAlign: 'center',
      formatter: (row) => formatDiscount(row.discount_rate)
    },
    {
      prop: 'days',
      label: '质押天数',
      width: 100,
      align: 'center',
      headerAlign: 'center',
      formatter: (row) => `${Number(row.days || 0)} 天`
    },
    {
      prop: 'remain',
      label: '剩余时间',
      minWidth: 130,
      align: 'center',
      headerAlign: 'center',
      formatter: (row) => rowRemainText(row)
    },
    {
      prop: 'addtime',
      label: '申请时间',
      minWidth: 170,
      align: 'center',
      headerAlign: 'center'
    },
    {
      prop: 'endtime',
      label: '到期时间',
      minWidth: 170,
      align: 'center',
      headerAlign: 'center'
    },
    {
      prop: 'status',
      label: '状态',
      width: 110,
      align: 'center',
      headerAlign: 'center',
      formatter: (row) =>
        h(ElTag, { type: statusMeta(row.status).type, effect: 'light' }, () => statusMeta(row.status).text)
    },
    {
      prop: 'operation',
      label: '操作',
      width: 88,
      align: 'center',
      headerAlign: 'center',
      formatter: (row) =>
        canRedeem(row)
          ? h(ArtButtonTable, {
              icon: redeemLoadingId.value === row.id ? 'ri:loader-4-line' : 'ri:refund-2-line',
              iconClass:
                redeemLoadingId.value === row.id
                  ? 'bg-warning/12 text-warning animate-spin'
                  : 'bg-warning/12 text-warning',
              onClick: () => handleRedeem(row)
            })
          : '-'
    }
  ])

  const loadPlans = async () => {
    loadingPlans.value = true
    try {
      const res = await fetchGrzxZysqPlans({
        needPage: false,
        status: 1
      })
      plans.value = Array.isArray(res.data) ? res.data : []
    } finally {
      loadingPlans.value = false
    }
  }

  const loadActiveReminders = async () => {
    const res = await fetchGrzxZysqRecords({
      page: 1,
      limit: 100,
      status: 1
    })
    activeReminderRows.value = Array.isArray(res.data) ? res.data : []
    rebuildActiveStateSet()
  }

  const loadRecords = async () => {
    loadingRecords.value = true
    try {
      const [startTime, endTime] = searchFormState.value.dateRange || []
      const res = await fetchGrzxZysqRecords({
        page: tablePagination.current,
        limit: tablePagination.size,
        categoryId: searchFormState.value.categoryId ?? '',
        status: searchFormState.value.status ?? '',
        startTime,
        endTime
      })
      records.value = Array.isArray(res.data) ? res.data : []
      tablePagination.total = Number(res.total || 0)
      tablePagination.current = Number(res.current_page || tablePagination.current)
      tablePagination.size = Number(res.per_page || tablePagination.size)
    } finally {
      loadingRecords.value = false
    }
  }

  const handleSearch = async () => {
    tablePagination.current = 1
    await loadRecords()
  }

  const handleReset = async () => {
    searchFormState.value = {
      categoryId: undefined,
      status: undefined,
      dateRange: []
    }
    tablePagination.current = 1
    await loadRecords()
  }

  const handleCurrentChange = async (page: number) => {
    tablePagination.current = page
    await loadRecords()
  }

  const handleSizeChange = async (size: number) => {
    tablePagination.size = size
    tablePagination.current = 1
    await loadRecords()
  }

  const handleRefresh = async () => {
    await Promise.all([loadPlans(), loadRecords(), loadActiveReminders()])
  }

  const handleApply = async (plan: GrzxZysqPlanItem) => {
    if (isPlanLocked(plan)) {
      ElMessage.warning('该分类已有生效中的质押记录，请到期后再申请')
      return
    }

    try {
      await ElMessageBox.confirm(
        `确认申请该质押方案？\n分类：${plan.category_name || '-'}\n质押金额：${formatMoney(plan.amount)} 元\n折扣比例：${formatDiscount(plan.discount_rate)}\n质押天数：${plan.days} 天`,
        '确认质押',
        { type: 'warning' }
      )
    } catch {
      return
    }

    applyLoadingId.value = plan.id
    try {
      await applyGrzxZysq(plan.id)
      ElMessage.success('质押成功')
      await handleRefresh()
    } finally {
      applyLoadingId.value = null
    }
  }

  const handleRedeem = async (row: GrzxZysqRecordItem) => {
    if (redeemLoadingId.value === row.id) return
    try {
      await ElMessageBox.confirm('确认执行到期赎回？系统将返还当前质押金额。', '赎回确认', {
        type: 'warning'
      })
    } catch {
      return
    }
    redeemLoadingId.value = row.id
    try {
      await redeemGrzxZysq(row.id)
      ElMessage.success('赎回成功')
      await handleRefresh()
    } finally {
      redeemLoadingId.value = null
    }
  }

  onMounted(async () => {
    timerId = setInterval(() => {
      nowMs.value = Date.now()
    }, 1000)
    await handleRefresh()
  })

  onBeforeUnmount(() => {
    if (timerId) {
      clearInterval(timerId)
      timerId = null
    }
  })
</script>

<style scoped lang="scss">
  .grzx-zysq-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .plan-card {
    border: 1px solid var(--el-border-color-lighter);
  }

  .section-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .title-wrap {
    display: flex;
    align-items: center;
    gap: 7px;
    font-size: 16px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .plan-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
  }

  .plan-item {
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
    background:
      radial-gradient(circle at 78% 12%, var(--el-color-primary-light-9), transparent 46%),
      linear-gradient(
        180deg,
        var(--el-fill-color-blank) 0%,
        var(--el-fill-color-extra-light) 100%
      );
    padding: 12px;
    display: flex;
    flex-direction: column;
    gap: 10px;
    transition: all 0.2s ease;

    &:hover {
      transform: translateY(-1px);
      border-color: var(--el-color-primary-light-5);
      box-shadow: var(--el-box-shadow-light);
    }
  }

  .plan-item.locked {
    opacity: 0.78;
    filter: grayscale(0.08);
  }

  .plan-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .plan-name {
    font-size: 15px;
    font-weight: 700;
    color: var(--el-text-color-primary);
    max-width: 70%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  .plan-metrics {
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .metric {
    display: flex;
    justify-content: space-between;
    align-items: center;
    font-size: 13px;
    color: var(--el-text-color-regular);

    strong {
      color: var(--el-color-primary);
      font-size: 14px;
    }
  }

  .plan-footer {
    margin-top: 2px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 8px;
    min-height: 28px;
  }

  .plan-countdown {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 3px 8px;
    border-radius: 999px;
    border: 1px solid var(--el-border-color);
    background: var(--el-color-primary-light-9);
    white-space: nowrap;

    .countdown-label {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }

    strong {
      font-size: 12px;
      color: var(--el-color-primary);
      font-weight: 700;
    }
  }

  @media (max-width: 1300px) {
    .plan-grid {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }
  }

  @media (max-width: 980px) {
    .plan-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 680px) {
    .plan-grid {
      grid-template-columns: 1fr;
    }

    .plan-footer {
      flex-direction: column;
      align-items: flex-start;

      :deep(.el-button) {
        width: 100%;
      }
    }
  }
</style>
