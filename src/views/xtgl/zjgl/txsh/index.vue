<template>
  <div class="txsh-page" v-loading="loading">
    <ElRow :gutter="12" class="stats-row">
      <ElCol :xs="24" :sm="12" :md="6">
        <ArtLineChartCard
          :isMiniChart="true"
          :value="stats.totalCount"
          label="全部申请"
          date="当前汇总"
          :percentage="approvalRate"
          :height="9.5"
          :chartData="totalChartData"
        />
      </ElCol>
      <ElCol :xs="24" :sm="12" :md="6">
        <ArtBarChartCard
          :isMiniChart="true"
          :value="stats.pendingCount"
          label="待审核"
          date="待审占比"
          :percentage="-pendingRate"
          :height="9.5"
          :barWidth="'42%'"
          :chartData="pendingChartData"
        />
      </ElCol>
      <ElCol :xs="24" :sm="12" :md="6">
        <ArtLineChartCard
          :isMiniChart="true"
          :value="stats.approvedCount"
          label="已通过"
          date="通过占比"
          :percentage="approvalRate"
          :height="9.5"
          color="var(--el-color-success)"
          :showAreaColor="true"
          :chartData="approvedChartData"
        />
      </ElCol>
      <ElCol :xs="24" :sm="12" :md="6">
        <ArtDonutChartCard
          :value="num(stats.approvedAmount)"
          title="通过金额"
          :percentage="approvedAmountRate"
          percentageLabel="金额占比"
          :data="amountDonutData"
          :height="9.5"
          currentValue="通过金额"
          previousValue="待审金额"
          :radius="['58%', '78%']"
        />
      </ElCol>
    </ElRow>

    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="UID">
          <ElInputNumber
            v-model="query.uid"
            :min="1"
            :step="1"
            controls-position="right"
            style="width: 140px"
          />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="query.status" clearable style="width: 140px" placeholder="全部">
            <ElOption
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="类型">
          <ElSelect v-model="query.type" clearable style="width: 140px" placeholder="全部">
            <ElOption
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="关键词">
          <ElInput
            v-model.trim="query.keyword"
            clearable
            style="width: min(280px, 66vw)"
            placeholder="用户/备注/提现账号/ID"
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" @click="handleSearch">
              <ArtSvgIcon icon="ri:search-line" class="mr-1" />
              查询
            </ElButton>
            <ElButton @click="handleReset">
              <ArtSvgIcon icon="ri:restart-line" class="mr-1" />
              重置
            </ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card txsh-table-card">
      <template #header>
        <div class="table-head">
          <h3>申请列表</h3>
          <ElTag type="info">总数 {{ pagination.total }}</ElTag>
        </div>
      </template>

      <div class="table-toolbar">
        <ArtTableHeader
          v-model:columns="columnChecks"
          v-model:showSearchBar="showSearchBar"
          :loading="loading"
          fullClass="txsh-table-card"
          layout="search,refresh,size,fullscreen,columns,settings"
          @refresh="refreshAll"
        />
      </div>

      <ArtTable
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无提现申请"
        empty-height="320px"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #operation="{ row }">
          <div class="row-actions" v-if="isPending(row)">
            <ArtButtonTable
              icon="ri:check-line"
              iconClass="bg-success/12 text-success"
              @click="openProcess(row, 1)"
            />
            <ArtButtonTable
              icon="ri:close-line"
              iconClass="bg-danger/12 text-danger"
              @click="openProcess(row, 2)"
            />
          </div>
          <span v-else class="row-dash">-</span>
        </template>

        <template #userInfo="{ row }">
          {{ row.userName || '-' }} / {{ row.nickName || '-' }}
        </template>

        <template #amount="{ row }">{{ money(row.amount) }}</template>
        <template #feeRate="{ row }">{{ money(row.feeRate) }}</template>
        <template #feeAmount="{ row }">{{ money(row.feeAmount) }}</template>
        <template #netAmount="{ row }">{{ money(row.netAmount) }}</template>

        <template #status="{ row }">
          <ElTag :type="statusType(Number(row.status))">{{ row.statusText }}</ElTag>
        </template>

        <template #operator="{ row }">
          {{ row.operatorUser || '-' }} / {{ row.operatorName || '-' }}
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="processForm.visible"
      width="480px"
      :title="processForm.status === 1 ? '审核通过' : '审核拒绝'"
    >
      <ElForm label-width="84px">
        <ElFormItem label="申请ID">
          <ElInput :model-value="String(processForm.id || '')" readonly />
        </ElFormItem>
        <ElFormItem label="备注">
          <ElInput
            v-model.trim="processForm.remark"
            type="textarea"
            :rows="4"
            maxlength="255"
            show-word-limit
            placeholder="可选，填写审核说明"
          />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="processForm.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="processForm.submitting" @click="submitProcess"
          >确定</ElButton
        >
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchTxshList,
    fetchTxshStats,
    processTxsh,
    type TxshItem
  } from '@/api/xtgl/zjgl/txshapi'

  defineOptions({ name: 'XtglZjglTxsh' })

  const loading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<TxshItem[]>([])

  const statusOptions = [
    { label: '待审核', value: 0 },
    { label: '已通过', value: 1 },
    { label: '已拒绝', value: 2 }
  ]

  const typeOptions = [
    { label: '站内余额', value: 'local' },
    { label: '支付宝', value: 'alipay' }
  ]

  const query = reactive({
    uid: undefined as number | undefined,
    status: undefined as number | undefined,
    type: '',
    keyword: ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const stats = reactive({
    totalCount: 0,
    pendingCount: 0,
    approvedCount: 0,
    rejectedCount: 0,
    pendingAmount: 0,
    approvedAmount: 0,
    rejectedAmount: 0
  })

  const approvalRate = computed(() => toPercent(stats.approvedCount, stats.totalCount))
  const pendingRate = computed(() => toPercent(stats.pendingCount, stats.totalCount))
  const approvedAmountRate = computed(() => {
    const approved = num(stats.approvedAmount)
    const pending = num(stats.pendingAmount)
    return toPercent(approved, approved + pending)
  })

  const totalChartData = computed(() =>
    buildMiniSeries(
      [stats.pendingCount, stats.approvedCount, stats.rejectedCount, stats.totalCount],
      [72, 86, 78, 94, 88, 102, 96]
    )
  )

  const pendingChartData = computed(() =>
    buildMiniSeries(
      [
        stats.pendingCount,
        Math.max(stats.pendingCount - stats.rejectedCount, 0),
        stats.pendingCount + stats.rejectedCount,
        stats.pendingCount
      ],
      [36, 32, 44, 38, 42, 37, 40]
    )
  )

  const approvedChartData = computed(() =>
    buildMiniSeries(
      [
        stats.approvedCount,
        stats.approvedCount + stats.pendingCount * 0.2,
        Math.max(stats.approvedCount - stats.rejectedCount, 0),
        stats.approvedCount + stats.rejectedCount * 0.3
      ],
      [28, 36, 34, 46, 42, 54, 50]
    )
  )

  const amountDonutData = computed<[number, number]>(() => {
    const approved = num(stats.approvedAmount)
    const pending = num(stats.pendingAmount)
    if (approved <= 0 && pending <= 0) return [1, 1]
    return [approved, pending]
  })

  const columnChecks = ref<ColumnOption<TxshItem>[]>([
    {
      prop: 'operation',
      label: '操作',
      width: 108,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { prop: 'id', label: 'ID', width: 90, align: 'center' },
    { prop: 'uid', label: 'UID', width: 90, align: 'center' },
    { prop: 'userInfo', label: '用户', minWidth: 170, useSlot: true, showOverflowTooltip: true },
    { prop: 'amount', label: '申请金额', width: 108, align: 'right', useSlot: true },
    { prop: 'feeRate', label: '费率(%)', width: 90, align: 'right', useSlot: true },
    { prop: 'feeAmount', label: '手续费', width: 108, align: 'right', useSlot: true },
    { prop: 'netAmount', label: '到账金额', width: 108, align: 'right', useSlot: true },
    { prop: 'typeText', label: '类型', width: 98, align: 'center' },
    { prop: 'account', label: '提现账户', minWidth: 180, showOverflowTooltip: true },
    { prop: 'status', label: '状态', width: 90, align: 'center', useSlot: true },
    { prop: 'operator', label: '审核人', minWidth: 140, useSlot: true, showOverflowTooltip: true },
    { prop: 'remark', label: '备注', minWidth: 180, showOverflowTooltip: true },
    { prop: 'createdAt', label: '申请时间', width: 170, align: 'center' },
    { prop: 'processedAt', label: '审核时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  const processForm = reactive({
    visible: false,
    submitting: false,
    id: 0,
    status: 1 as 1 | 2,
    remark: ''
  })

  onMounted(async () => {
    await refreshAll()
  })

  async function refreshAll() {
    loading.value = true
    try {
      await Promise.all([loadList(false, false), loadStats()])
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
      const data = await fetchTxshList({
        page: pagination.current,
        size: pagination.size,
        uid: query.uid,
        status: query.status,
        type: query.type || undefined,
        keyword: query.keyword || undefined
      })
      list.value = Array.isArray(data?.list) ? data.list : []
      pagination.total = Number(data?.total || 0)
      pagination.current = Number(data?.page || pagination.current)
      pagination.size = Number(data?.size || pagination.size)
    } catch (error: any) {
      ElMessage.error(error?.message || '提现列表加载失败')
    } finally {
      if (withLoading) {
        loading.value = false
      }
    }
  }

  async function loadStats() {
    try {
      const data = await fetchTxshStats()
      stats.totalCount = Number(data?.totalCount || 0)
      stats.pendingCount = Number(data?.pendingCount || 0)
      stats.approvedCount = Number(data?.approvedCount || 0)
      stats.rejectedCount = Number(data?.rejectedCount || 0)
      stats.pendingAmount = num(data?.pendingAmount)
      stats.approvedAmount = num(data?.approvedAmount)
      stats.rejectedAmount = num(data?.rejectedAmount)
    } catch (error: any) {
      ElMessage.error(error?.message || '统计加载失败')
    }
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.uid = undefined
    query.status = undefined
    query.type = ''
    query.keyword = ''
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

  function openProcess(row: TxshItem, status: 1 | 2) {
    if (!isPending(row)) {
      ElMessage.warning('仅待审核记录可操作')
      return
    }
    processForm.visible = true
    processForm.submitting = false
    processForm.id = Number(row.id || 0)
    processForm.status = status
    processForm.remark = ''
  }

  async function submitProcess() {
    if (!processForm.id) {
      ElMessage.warning('申请ID无效')
      return
    }
    processForm.submitting = true
    try {
      const res = await processTxsh({
        id: processForm.id,
        status: processForm.status,
        remark: processForm.remark || ''
      })
      ElMessage.success(res?.msg || '审核成功')
      processForm.visible = false
      await Promise.all([loadList(false, false), loadStats()])
    } catch (error: any) {
      ElMessage.error(error?.message || '审核失败')
    } finally {
      processForm.submitting = false
    }
  }

  function normalizeStatus(row: TxshItem) {
    const raw = Number((row as any).status)
    if (raw === 0 || raw === 1 || raw === 2) return raw
    const text = String((row as any).statusText || '').trim()
    if (text.includes('待')) return 0
    if (text.includes('通过')) return 1
    if (text.includes('拒绝')) return 2
    return -1
  }

  function isPending(row: TxshItem) {
    return normalizeStatus(row) === 0
  }

  function statusType(status: number | string) {
    const n = Number(status)
    if (n === 1) return 'success'
    if (n === 2) return 'danger'
    return 'warning'
  }

  function num(value: number | string | undefined) {
    const n = Number(value || 0)
    return Number.isFinite(n) ? n : 0
  }

  function toPercent(part: number | string, total: number | string) {
    const p = num(part)
    const t = num(total)
    if (t <= 0) return 0
    return Number(((p / t) * 100).toFixed(2))
  }

  function buildMiniSeries(values: Array<number | string>, fallback: number[]) {
    const data = values.map((item) => Math.max(0, num(item)))
    if (!data.some((item) => item > 0)) {
      return fallback
    }
    while (data.length < 7) {
      data.push(data[data.length - 1] ?? 0)
    }
    return data.slice(0, 7)
  }

  function money(value: number | string | undefined) {
    return num(value).toFixed(2)
  }
</script>

<style scoped lang="scss">
  .txsh-page {
    padding-bottom: 8px;
    padding-inline: clamp(4px, 1.2vw, 10px);
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .stats-row {
    margin: 0;
    row-gap: 12px;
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
      color: var(--el-text-color-primary);
      font-size: 16px;
      font-weight: 700;
    }
  }

  .table-toolbar {
    margin-bottom: 12px;
  }

  .row-actions {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .row-dash {
    color: var(--el-text-color-placeholder);
  }

  @media (max-width: 768px) {
    .stats-row {
      row-gap: 10px;
    }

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
      flex-direction: column;
      align-items: flex-start;
    }
  }
</style>
