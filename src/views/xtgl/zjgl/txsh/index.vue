<template>
  <div class="txsh-page" v-loading="loading">
    <ElRow :gutter="12" class="stats-row">
      <ElCol :xs="12" :sm="12" :md="4">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="label">全部申请</div>
            <span class="stat-icon icon-primary"><ArtSvgIcon icon="ri:file-list-3-line" /></span>
          </div>
          <div class="value">{{ stats.totalCount }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="4">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="label">待审核</div>
            <span class="stat-icon icon-warning"><ArtSvgIcon icon="ri:time-line" /></span>
          </div>
          <div class="value warning">{{ stats.pendingCount }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="4">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="label">已通过</div>
            <span class="stat-icon icon-success"><ArtSvgIcon icon="ri:checkbox-circle-line" /></span>
          </div>
          <div class="value success">{{ stats.approvedCount }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="4">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="label">已拒绝</div>
            <span class="stat-icon icon-danger"><ArtSvgIcon icon="ri:close-circle-line" /></span>
          </div>
          <div class="value danger">{{ stats.rejectedCount }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="4">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="label">待审金额</div>
            <span class="stat-icon icon-info"><ArtSvgIcon icon="ri:wallet-2-line" /></span>
          </div>
          <div class="value money">{{ money(stats.pendingAmount) }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :sm="12" :md="4">
        <div class="stat-item">
          <div class="stat-meta">
            <div class="label">通过金额</div>
            <span class="stat-icon icon-info"><ArtSvgIcon icon="ri:money-cny-box-line" /></span>
          </div>
          <div class="value money">{{ money(stats.approvedAmount) }}</div>
        </div>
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
            <ElOption v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="类型">
          <ElSelect v-model="query.type" clearable style="width: 140px" placeholder="全部">
            <ElOption v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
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
            <ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton>
            <ElButton :icon="RefreshRight" @click="handleReset">重置</ElButton>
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
          <div class="row-actions" v-if="Number(row.status) === 0">
            <ElTooltip content="通过" placement="top">
              <ElButton circle type="success" :icon="Check" @click="openProcess(row, 1)" />
            </ElTooltip>
            <ElTooltip content="拒绝" placement="top">
              <ElButton circle type="danger" :icon="CloseBold" @click="openProcess(row, 2)" />
            </ElTooltip>
          </div>
          <span v-else>-</span>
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
        <ElButton type="primary" :loading="processForm.submitting" @click="submitProcess">确定</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Check, CloseBold, RefreshRight, Search } from '@element-plus/icons-vue'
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
    size: 20,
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

  const columnChecks = ref<ColumnOption<TxshItem>[]>([
    { prop: 'operation', label: '操作', width: 108, useSlot: true, align: 'center', disabled: true },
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

  function statusType(status: number) {
    if (status === 1) return 'success'
    if (status === 2) return 'danger'
    return 'warning'
  }

  function num(value: number | string | undefined) {
    const n = Number(value || 0)
    return Number.isFinite(n) ? n : 0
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

    .icon-danger {
      color: var(--el-color-danger);
      background: color-mix(in srgb, var(--el-color-danger) 14%, var(--el-bg-color-overlay) 86%);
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

    .warning {
      color: var(--el-color-warning);
    }

    .success {
      color: var(--el-color-success);
    }

    .danger {
      color: var(--el-color-danger);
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
      flex-direction: column;
      align-items: flex-start;
    }
  }
</style>
