<template>
  <div class="zxcz-scjl-page" v-loading="loading">
    <ElRow :gutter="12" class="stats-row">
      <ElCol :xs="12" :sm="12" :md="6">
        <div class="stat-item">
          <div class="stat-meta">
            <span class="label">订单总数</span>
            <span class="stat-icon icon-primary">
              <ArtSvgIcon icon="ri:file-list-3-line" />
            </span>
          </div>
          <div class="value">{{ stats.orderCount }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="6">
        <div class="stat-item">
          <div class="stat-meta">
            <span class="label">今日订单</span>
            <span class="stat-icon icon-warning">
              <ArtSvgIcon icon="ri:calendar-check-line" />
            </span>
          </div>
          <div class="value">{{ stats.todayOrders }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="6">
        <div class="stat-item">
          <div class="stat-meta">
            <span class="label">支付总额</span>
            <span class="stat-icon icon-success">
              <ArtSvgIcon icon="ri:wallet-3-line" />
            </span>
          </div>
          <div class="value money">{{ formatMoney(stats.totalPayAmount) }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="6">
        <div class="stat-item">
          <div class="stat-meta">
            <span class="label">收入总额</span>
            <span class="stat-icon icon-info">
              <ArtSvgIcon icon="ri:money-cny-circle-line" />
            </span>
          </div>
          <div class="value money">{{ formatMoney(stats.totalIncome) }}</div>
        </div>
      </ElCol>
    </ElRow>

    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="关键词">
          <ElInput
            v-model.trim="query.keyword"
            placeholder="订单号/账号/商品名"
            clearable
            style="width: min(280px, 66vw)"
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="query.status" clearable style="width: min(160px, 42vw)">
            <ElOption v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton>
            <ElButton :icon="RefreshRight" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card scjl-table-card">
      <template #header>
        <div class="table-head">
          <h3>订单列表</h3>
          <ElTag type="info">总数 {{ pagination.total }}</ElTag>
        </div>
      </template>

      <div class="table-toolbar">
        <ArtTableHeader
          v-model:columns="columnChecks"
          v-model:showSearchBar="showSearchBar"
          :loading="loading"
          fullClass="scjl-table-card"
          layout="search,refresh,size,fullscreen,columns,settings"
          @refresh="refreshAll"
        />
      </div>

      <ArtTable
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无订单数据"
        empty-height="320px"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #operation="{ row }">
          <div class="row-actions">
            <ElTooltip content="重试同步" placement="top">
              <ElButton
                circle
                type="primary"
                :icon="Refresh"
                :disabled="!row.canRetry"
                @click="handleRetry(row)"
              />
            </ElTooltip>
            <ElTooltip content="手动完成" placement="top">
              <ElButton
                circle
                type="success"
                :icon="CircleCheck"
                :disabled="!row.canManual"
                @click="handleManual(row)"
              />
            </ElTooltip>
          </div>
        </template>

        <template #buyer="{ row }">
          {{ showBuyer(row) }}
        </template>

        <template #payAmount="{ row }">
          {{ formatMoney(row.payAmount) }}
        </template>

        <template #finalIncome="{ row }">
          {{ formatMoney(row.finalIncome) }}
        </template>

        <template #settleMode="{ row }">
          <ElTag :type="row.settleMode === 'platform' ? 'primary' : 'success'" effect="plain">
            {{ row.settleModeText || '-' }}
          </ElTag>
        </template>

        <template #status="{ row }">
          <ElTag :type="statusTagType(row.status)">
            {{ row.statusText || row.status }}
          </ElTag>
        </template>

        <template #payStatus="{ row }">
          <ElTag :type="Number(row.payStatus) === 1 ? 'success' : 'info'" effect="plain">
            {{ Number(row.payStatus) === 1 ? '已支付' : '未支付' }}
          </ElTag>
        </template>
      </ArtTable>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { CircleCheck, Refresh, RefreshRight, Search } from '@element-plus/icons-vue'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchScjlList,
    fetchScjlStats,
    manualCompleteScjl,
    retryScjl,
    type ScjlItem
  } from '@/api/zxcz/scjlapi'

  defineOptions({ name: 'ZxczScjl' })

  const loading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<ScjlItem[]>([])

  const statusOptions = [
    { label: '待支付', value: 'pending' },
    { label: '已支付', value: 'paid' },
    { label: '已完成', value: 'completed' },
    { label: '失败', value: 'failed' },
    { label: '关闭', value: 'closed' }
  ]

  const query = reactive({
    keyword: '',
    status: ''
  })

  const pagination = reactive({
    current: 1,
    size: 20,
    total: 0
  })

  const stats = reactive({
    orderCount: 0,
    todayOrders: 0,
    totalPayAmount: 0,
    totalIncome: 0
  })

  const columnChecks = ref<ColumnOption<ScjlItem>[]>([
    { prop: 'operation', label: '操作', width: 120, useSlot: true, align: 'center', disabled: true },
    { prop: 'id', label: 'ID', width: 80, align: 'center' },
    { prop: 'merchantUid', label: '商户UID', width: 96, align: 'center' },
    { prop: 'outTradeNo', label: '订单编号', minWidth: 190, showOverflowTooltip: true },
    { prop: 'buyer', label: '账号密码', minWidth: 220, useSlot: true, showOverflowTooltip: true },
    { prop: 'courseName', label: '课程名称', minWidth: 180, showOverflowTooltip: true },
    { prop: 'courseCount', label: '数量', width: 70, align: 'center' },
    { prop: 'payAmount', label: '支付金额', width: 108, align: 'right', useSlot: true },
    { prop: 'finalIncome', label: '最终收入', width: 108, align: 'right', useSlot: true },
    { prop: 'settleMode', label: '收款类型', width: 96, align: 'center', useSlot: true },
    { prop: 'status', label: '订单状态', width: 98, align: 'center', useSlot: true },
    { prop: 'payStatus', label: '支付状态', width: 90, align: 'center', useSlot: true },
    { prop: 'payType', label: '支付方式', width: 110, align: 'center' },
    { prop: 'createTime', label: '下单时间', width: 170, align: 'center' },
    { prop: 'completeTime', label: '完成时间', width: 170, align: 'center' },
    { prop: 'errorMsg', label: '错误信息', minWidth: 220, showOverflowTooltip: true }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  onMounted(async () => {
    await refreshAll()
  })

  async function refreshAll() {
    loading.value = true
    try {
      await Promise.all([loadStats(), loadList(false, false)])
    } finally {
      loading.value = false
    }
  }

  async function loadList(resetPage = false, withLoading = true) {
    if (resetPage) {
      pagination.current = 1
    }
    if (withLoading) {
      loading.value = true
    }
    try {
      const data = await fetchScjlList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        status: query.status || undefined
      })
      list.value = Array.isArray(data?.list) ? data.list : []
      pagination.total = Number(data?.total || 0)
    } catch (error: any) {
      ElMessage.error(error?.message || '订单列表加载失败')
    } finally {
      if (withLoading) {
        loading.value = false
      }
    }
  }

  async function loadStats() {
    try {
      const data = await fetchScjlStats()
      stats.orderCount = Number(data?.orderCount || 0)
      stats.todayOrders = Number(data?.todayOrders || 0)
      stats.totalPayAmount = toNum(data?.totalPayAmount)
      stats.totalIncome = toNum(data?.totalIncome)
    } catch (error: any) {
      ElMessage.error(error?.message || '统计加载失败')
    }
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.keyword = ''
    query.status = ''
    await loadList(true)
  }

  async function handleCurrentChange(current: number) {
    pagination.current = current
    await loadList()
  }

  async function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    await loadList()
  }

  async function handleManual(row: ScjlItem) {
    if (!row?.outTradeNo) {
      ElMessage.warning('订单号无效')
      return
    }
    try {
      await ElMessageBox.confirm(`确认手动完成订单 ${row.outTradeNo}？`, '手动完成', { type: 'warning' })
    } catch {
      return
    }
    try {
      const res = await manualCompleteScjl(row.outTradeNo)
      ElMessage.success(res?.msg || '处理成功')
      await Promise.all([loadStats(), loadList(false, false)])
    } catch (error: any) {
      ElMessage.error(error?.message || '手动完成失败')
    }
  }

  async function handleRetry(row: ScjlItem) {
    if (!row?.outTradeNo) {
      ElMessage.warning('订单号无效')
      return
    }
    try {
      const res = await retryScjl(row.outTradeNo)
      if (res?.ok) {
        ElMessage.success(res?.msg || '重试成功')
      } else {
        ElMessage.warning(res?.msg || '未检测到可同步记录')
      }
      await Promise.all([loadStats(), loadList(false, false)])
    } catch (error: any) {
      ElMessage.error(error?.message || '重试失败')
    }
  }

  function showBuyer(row: ScjlItem) {
    const account = String(row?.buyerAccount || '').trim()
    const pwd = String(row?.buyerPassword || '').trim()
    if (!account && !pwd) return '-'
    if (!pwd) return account
    return `${account} ${pwd}`
  }

  function statusTagType(status: string) {
    if (status === 'completed') return 'success'
    if (status === 'failed') return 'danger'
    if (status === 'paid') return 'warning'
    if (status === 'closed') return 'info'
    return undefined
  }

  function toNum(value: number | string | undefined) {
    const num = Number(value || 0)
    return Number.isFinite(num) ? num : 0
  }

  function formatMoney(value: number | string | undefined) {
    return toNum(value).toFixed(2)
  }
</script>

<style scoped lang="scss">
  .zxcz-scjl-page {
    padding-bottom: 8px;
    padding-inline: clamp(4px, 1.2vw, 10px);
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .stats-row {
    margin: 0;
  }

  .stat-item {
    padding: 14px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 12px;
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--el-color-primary) 8%, var(--el-bg-color-overlay) 92%) 0%,
      var(--el-bg-color-overlay) 100%
    );
    box-shadow: var(--el-box-shadow-lighter);

    .stat-meta {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 10px;
    }

    .label {
      color: var(--el-text-color-secondary);
      font-size: 13px;
    }

    .stat-icon {
      width: 28px;
      height: 28px;
      border-radius: 8px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      font-size: 16px;
    }

    .icon-primary {
      color: var(--el-color-primary);
      background: color-mix(in srgb, var(--el-color-primary) 14%, var(--el-bg-color-overlay) 86%);
    }

    .icon-warning {
      color: var(--el-color-warning);
      background: color-mix(in srgb, var(--el-color-warning) 16%, var(--el-bg-color-overlay) 84%);
    }

    .icon-success {
      color: var(--el-color-success);
      background: color-mix(in srgb, var(--el-color-success) 16%, var(--el-bg-color-overlay) 84%);
    }

    .icon-info {
      color: var(--el-color-info);
      background: color-mix(in srgb, var(--el-color-info) 16%, var(--el-bg-color-overlay) 84%);
    }

    .value {
      color: var(--el-text-color-primary);
      font-size: 26px;
      font-weight: 700;
      line-height: 1;
    }

    .money {
      color: var(--el-color-success);
    }
  }

  .search-card,
  .table-card {
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
  }

  .search-form {
    margin-bottom: -8px;
  }

  .table-card {
    :deep(.el-card__body) {
      padding-top: 12px;
    }
  }

  .table-head {
    display: flex;
    align-items: center;
    justify-content: space-between;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      color: var(--el-text-color-primary);
    }
  }

  .table-toolbar {
    margin-bottom: 12px;
  }

  .row-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;

    :deep(.el-button.is-circle) {
      width: 28px;
      height: 28px;
      min-height: 28px;
      padding: 0;
    }
  }

  @media (max-width: 768px) {
    .search-form {
      margin-bottom: 0;
    }

    :deep(.el-form--inline .el-form-item) {
      width: 100%;
      margin-right: 0;
    }

    :deep(.el-form--inline .el-form-item__content) {
      width: 100%;
    }

    .table-head {
      align-items: flex-start;
      flex-direction: column;
    }
  }
</style>
