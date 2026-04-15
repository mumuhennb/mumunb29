<template>
  <div class="grzx-czrz-page art-full-height">
    <ArtSearchBar
      v-show="showSearchBar"
      ref="searchBarRef"
      v-model="searchFormState"
      :items="searchItems"
      :span="6"
      :is-expand="false"
      :show-expand="true"
      :show-reset="true"
      :show-search="true"
      :disabled-search="false"
      @search="handleSearch"
      @reset="handleReset"
    />

    <ElCard class="art-table-card table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">操作日志列表</h3>
          <ElTag type="info" effect="light">共 {{ pagination.total }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading || exporting"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="table-card"
        @refresh="refreshData"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="success" plain :loading="exporting" @click="handleExportLogs"
              >导出日志</ElButton
            >
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        class="czrz-table"
        :loading="loading || exporting"
        :data="data"
        :columns="columns"
        :pagination="pagination"
        empty-height="320px"
        @pagination:size-change="handleSizeChange"
        @pagination:current-change="handleCurrentChange"
      />
    </ElCard>
  </div>

  <ElDialog v-model="detailDialogVisible" width="700px" title="日志详情" destroy-on-close>
    <ElDescriptions v-if="detailRow" :column="2" border>
      <ElDescriptionsItem label="日志ID">{{ detailRow.id }}</ElDescriptionsItem>
      <ElDescriptionsItem v-if="isManager" label="用户UID">{{ detailRow.uid }}</ElDescriptionsItem>
      <ElDescriptionsItem label="操作类型">
        <ElTag :type="detailTypeTag" effect="light">{{ detailRow.type || '-' }}</ElTag>
      </ElDescriptionsItem>
      <ElDescriptionsItem label="状态">
        <ElTag :type="detailStatus.tag" effect="light">{{ detailStatus.text }}</ElTag>
      </ElDescriptionsItem>
      <ElDescriptionsItem label="积分变动">{{ detailRow.money || '0' }}</ElDescriptionsItem>
      <ElDescriptionsItem label="操作后余额">{{ detailRow.smoney || '-' }}</ElDescriptionsItem>
      <ElDescriptionsItem v-if="isManager" label="IP">{{ detailRow.ip || '-' }}</ElDescriptionsItem>
      <ElDescriptionsItem v-if="isManager" label="城市">{{
        detailRow.city || '-'
      }}</ElDescriptionsItem>
      <ElDescriptionsItem label="操作时间" :span="2">{{
        detailRow.addtime || '-'
      }}</ElDescriptionsItem>
      <ElDescriptionsItem label="操作内容" :span="2">{{
        detailRow.text || '-'
      }}</ElDescriptionsItem>
      <ElDescriptionsItem v-if="isManager" label="地址" :span="2">{{
        detailRow.address || '-'
      }}</ElDescriptionsItem>
    </ElDescriptions>

    <template #footer>
      <ElButton @click="detailDialogVisible = false">关闭</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import { computed, h, ref } from 'vue'
  import { ElMessage, ElTag } from 'element-plus'
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import { useTable } from '@/hooks/core/useTable'
  import { exportCzrzLogs, fetchCzrzDetail, fetchCzrzList, type CzrzItem } from '@/api/grzx/czrzapi'
  import { useUserStore } from '@/store/modules/user'

  defineOptions({ name: 'GrzxCzrz' })

  type TagType = 'success' | 'warning' | 'info' | 'danger' | 'primary'
  const userStore = useUserStore()
  const roleKeys = computed(() =>
    Array.isArray(userStore.info?.roles)
      ? userStore.info.roles.map((item) =>
          String(item || '')
            .trim()
            .toUpperCase()
        )
      : []
  )
  const isManager = computed(
    () =>
      roleKeys.value.includes('R_SUPER') ||
      roleKeys.value.includes('R_ADMIN') ||
      roleKeys.value.includes('SUPER') ||
      roleKeys.value.includes('ADMIN')
  )
  const SENSITIVE_LOG_TYPE = '对接重试'
  const isSensitiveLogType = (type?: string) => String(type || '').trim() === SENSITIVE_LOG_TYPE
  const sanitizeLogRows = (rows: CzrzItem[] | null | undefined) =>
    Array.isArray(rows) ? rows.filter((row) => !isSensitiveLogType(row?.type)) : []

  const typeTagMap: Record<string, TagType> = {
    登录: 'primary',
    退出登录: 'info',
    添加任务: 'warning',
    同步进度: 'primary',
    申请补刷: 'warning',
    暂停执行: 'warning',
    优先处理: 'primary',
    提交反馈: 'warning',
    修改密码: 'danger',
    对接重试: 'warning',
    查看网课日志: 'info',
    查看跑单日志: 'info',
    提交工单: 'warning',
    上级充值: 'success',
    代理充值: 'success',
    跨户充值: 'success',
    新增代理: 'warning',
    代理扣费: 'danger',
    余额扣减: 'danger',
    修改费率: 'warning',
    开通Key: 'primary',
    关闭Key: 'info',
    设置邀请码: 'primary',
    在线充值权限: 'warning',
    重置密码: 'danger',
    账号状态: 'warning',
    删除代理: 'danger',
    在线充值: 'success',
    卡密充值: 'success',
    活动赠送: 'warning',
    每日签到: 'success',
    质押申请: 'warning',
    质押赎回: 'success',
    质押退款: 'success',
    质押配置新增: 'primary',
    质押配置修改: 'warning',
    质押配置状态: 'info',
    质押配置删除: 'danger',
    质押记录取消: 'danger',
    手动补单: 'warning',
    查课: 'primary',
    订单退款: 'warning',
    API查课: 'primary',
    API添加任务: 'warning',
    优先上号: 'primary',
    补刷订单: 'danger',
    上级迁移: 'warning',
    下级迁移: 'warning',
    接收下级: 'success'
  }

  const createDefaultSearchFormState = () => ({
    types: '',
    qq: '',
    dateRange: [] as string[]
  })

  const searchBarRef = ref()
  const showSearchBar = ref(false)
  const searchFormState = ref(createDefaultSearchFormState())
  const searchItems = computed(() => [
    {
      key: 'types',
      label: '字段筛选',
      type: 'select',
      options: [
        { label: '全部字段', value: '' },
        { label: '用户 UID', value: '1' },
        { label: '操作内容', value: '2' },
        { label: '积分变动', value: '3' },
        { label: '操作时间', value: '4' }
      ]
    },
    {
      key: 'qq',
      label: '关键字',
      type: 'input',
      props: {
        placeholder: '请输入关键字（可留空）',
        clearable: true
      }
    },
    {
      key: 'dateRange',
      label: '时间范围',
      type: 'datetimerange',
      props: {
        type: 'datetimerange',
        unlinkPanels: true,
        startPlaceholder: '开始时间',
        endPlaceholder: '结束时间',
        valueFormat: 'YYYY-MM-DD HH:mm:ss',
        clearable: true
      }
    }
  ])

  const detailDialogVisible = ref(false)
  const detailRow = ref<CzrzItem | null>(null)
  const exporting = ref(false)

  type CzrzTableParams = {
    current: number
    size: number
    type?: string
    types?: string
    qq?: string
    startTime?: string
    endTime?: string
  }

  const fetchCzrzTable = (
    params: CzrzTableParams
  ): Promise<Api.Common.PaginatedResponse<CzrzItem>> =>
    fetchCzrzList({
      current: params.current,
      size: params.size,
      page: params.current,
      limit: params.size,
      type: params.type || '',
      types: params.types || '',
      qq: params.qq || '',
      startTime: params.startTime || '',
      endTime: params.endTime || ''
    }).then((res) => ({
      records: sanitizeLogRows(res?.records),
      total: Number(res?.total || 0),
      current: Number(res?.current || params.current || 1),
      size: Number(res?.size || params.size || 10)
    }))

  const {
    columns,
    columnChecks,
    data,
    loading,
    pagination,
    getData,
    searchParams,
    resetSearchParams,
    handleSizeChange,
    handleCurrentChange,
    refreshData
  } = useTable<typeof fetchCzrzTable>({
    core: {
      apiFn: fetchCzrzTable,
      apiParams: {
        current: 1,
        size: 10,
        type: '',
        types: '',
        qq: '',
        startTime: '',
        endTime: ''
      },
      columnsFactory: () => {
        const adminUidColumn = isManager.value
          ? [
              {
                prop: 'uid',
                label: '用户UID',
                minWidth: 120,
                sortable: true,
                align: 'center',
                headerAlign: 'center',
                showOverflowTooltip: true
              }
            ]
          : []
        const adminRightColumns = isManager.value
          ? [
              { prop: 'ip', label: 'IP', minWidth: 140, showOverflowTooltip: true },
              { prop: 'city', label: '城市', minWidth: 120, showOverflowTooltip: true },
              { prop: 'address', label: '地址', minWidth: 220, showOverflowTooltip: true }
            ]
          : []

        return [
          {
            prop: 'operation',
            label: '操作',
            minWidth: 168,
            align: 'center',
            headerAlign: 'center',
            formatter: (row: CzrzItem) =>
              h('div', { class: 'table-op-cell' }, [
                h(ArtButtonTable, {
                  type: 'view',
                  onClick: () => openDetail(row)
                }),
                h(ArtButtonTable, {
                  icon: 'ri:file-copy-line',
                  buttonBgColor: 'var(--el-color-primary-light-9)',
                  iconColor: 'var(--el-color-primary)',
                  onClick: () => copyRowInfo(row)
                })
              ])
          },
          ...adminUidColumn,
          {
            prop: 'type',
            label: '操作类型',
            minWidth: 140,
            align: 'center',
            headerAlign: 'center',
            showOverflowTooltip: true,
            formatter: (row: CzrzItem) => {
              const tagType = resolveTypeTag(row.type)
              return h(ElTag, { type: tagType, effect: 'light' }, () => row.type || '-')
            }
          },
          {
            prop: 'status',
            label: '状态',
            width: 98,
            align: 'center',
            headerAlign: 'center',
            formatter: (row: CzrzItem) => {
              const status = resolveMoneyStatus(row.money)
              return h(ElTag, { type: status.tag, effect: 'light' }, () => status.text)
            }
          },
          {
            prop: 'money',
            label: '积分变动',
            width: 110,
            align: 'center',
            headerAlign: 'center',
            formatter: (row: CzrzItem) => {
              const money = Number(row.money || 0)
              const color =
                money > 0
                  ? 'var(--el-color-success)'
                  : money < 0
                    ? 'var(--el-color-danger)'
                    : 'var(--el-text-color-secondary)'
              return h('span', { style: { color, fontWeight: 600 } }, String(row.money || '0'))
            }
          },
          {
            prop: 'smoney',
            label: '操作后余额',
            width: 128,
            align: 'center',
            headerAlign: 'center'
          },
          {
            prop: 'text',
            label: '操作内容',
            minWidth: 360,
            className: 'operation-text-col',
            formatter: (row: CzrzItem) =>
              h('span', { class: 'operation-text-cell' }, String(row.text || '-'))
          },
          { prop: 'addtime', label: '操作时间', width: 170, sortable: true },
          ...adminRightColumns
        ]
      }
    }
  })

  const detailStatus = computed(() => resolveMoneyStatus(detailRow.value?.money))
  const detailTypeTag = computed(() => resolveTypeTag(detailRow.value?.type))

  function resolveTypeTag(type?: string): TagType {
    return typeTagMap[type || ''] || 'primary'
  }

  function resolveMoneyStatus(money?: string | number) {
    const amount = Number(money || 0)
    if (amount > 0) {
      return { text: '增加', tag: 'success' as TagType }
    }
    if (amount < 0) {
      return { text: '扣减', tag: 'danger' as TagType }
    }
    return { text: '无变化', tag: 'info' as TagType }
  }

  function normalizeDateRange(dateRange: string[] | undefined) {
    if (!Array.isArray(dateRange) || dateRange.length !== 2) {
      return { startTime: '', endTime: '' }
    }
    const startTime = String(dateRange[0] || '').trim()
    const endTime = String(dateRange[1] || '').trim()
    return { startTime, endTime }
  }

  const handleSearch = () => {
    const { startTime, endTime } = normalizeDateRange(searchFormState.value.dateRange)
    Object.assign(searchParams, {
      type: '',
      types: searchFormState.value.types || '',
      qq: searchFormState.value.qq || '',
      startTime,
      endTime
    })
    getData()
  }

  const handleReset = () => {
    searchFormState.value = createDefaultSearchFormState()
    resetSearchParams()
  }

  const buildFilterPayload = () => {
    const type = String(searchParams.type || '').trim()
    const types = String(searchParams.types || '').trim()
    const qq = String(searchParams.qq || '').trim()
    const startTime = String(searchParams.startTime || '').trim()
    const endTime = String(searchParams.endTime || '').trim()

    return {
      type,
      types,
      qq,
      startTime,
      endTime
    }
  }

  const handleExportLogs = async () => {
    exporting.value = true
    try {
      const payload = buildFilterPayload()
      const result = await exportCzrzLogs({
        ...payload,
        limit: 5000
      })
      const records = sanitizeLogRows(result?.records)
      if (!records.length) {
        ElMessage.warning('暂无可导出的日志')
        return
      }
      exportAsCsv(records)
      ElMessage.success(`已导出 ${records.length} 条日志`)
    } finally {
      exporting.value = false
    }
  }

  const openDetail = async (row: CzrzItem) => {
    if (isSensitiveLogType(row?.type)) {
      ElMessage.warning('该日志已屏蔽')
      return
    }
    const id = Number(row.id || 0)
    if (!id) {
      ElMessage.warning('日志ID无效，无法查看详情')
      return
    }
    const detail = await fetchCzrzDetail(id)
    if (isSensitiveLogType(detail?.type)) {
      ElMessage.warning('该日志已屏蔽')
      return
    }
    detailRow.value = detail || row
    detailDialogVisible.value = true
  }

  const buildCopyText = (row: CzrzItem) => {
    const statusText = resolveMoneyStatus(row.money).text
    const headText = isManager.value ? `用户UID：${String(row.uid ?? '')}；` : ''
    return [
      `${headText}操作类型：${String(row.type || '-')}；状态：${statusText}；积分变动：${String(row.money ?? '0')}；操作后余额：${String(row.smoney ?? '-')}；操作内容：${String(row.text || '-')}`,
      `操作时间：${String(row.addtime || '-')}`
    ].join('\n')
  }

  const copyWithFallback = async (text: string) => {
    if (navigator?.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      return
    }
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.left = '-9999px'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
  }

  const copyRowInfo = async (row: CzrzItem) => {
    try {
      await copyWithFallback(buildCopyText(row))
      ElMessage.success('日志信息已复制')
    } catch {
      ElMessage.error('复制失败，请重试')
    }
  }

  const exportAsCsv = (rows: CzrzItem[]) => {
    const headers = [
      ['id', '日志ID'],
      ['type', '操作类型'],
      ['status', '状态'],
      ['money', '积分变动'],
      ['smoney', '操作后余额'],
      ['text', '操作内容'],
      ['addtime', '操作时间']
    ] as const
    const adminHeaders = isManager.value
      ? ([
          ['uid', '用户UID'],
          ['ip', 'IP'],
          ['city', '城市'],
          ['address', '地址']
        ] as const)
      : []
    const finalHeaders = [...headers.slice(0, 1), ...adminHeaders, ...headers.slice(1)]

    const lines = [finalHeaders.map(([, label]) => escapeCsv(label)).join(',')]
    for (const row of rows) {
      const status = resolveMoneyStatus(row.money).text
      const line = finalHeaders
        .map(([key]) => {
          if (key === 'status') return escapeCsv(status)
          return escapeCsv(readCsvCell(row, key))
        })
        .join(',')
      lines.push(line)
    }

    const csvContent = '\uFEFF' + lines.join('\n')
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
    const now = new Date()
    const fileName = `操作日志_${formatDate(now)}.csv`

    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    link.click()
    URL.revokeObjectURL(url)
  }

  const readCsvCell = (row: CzrzItem, key: string) => {
    switch (key) {
      case 'id':
        return String(row.id ?? '')
      case 'uid':
        return String(row.uid ?? '')
      case 'type':
        return String(row.type ?? '')
      case 'money':
        return String(row.money ?? '')
      case 'smoney':
        return String(row.smoney ?? '')
      case 'text':
        return String(row.text ?? '')
      case 'addtime':
        return String(row.addtime ?? '')
      case 'ip':
        return String(row.ip ?? '')
      case 'city':
        return String(row.city ?? '')
      case 'address':
        return String(row.address ?? '')
      default:
        return ''
    }
  }

  const escapeCsv = (value: string) => {
    const out = value.replaceAll('"', '""')
    return `"${out}"`
  }

  const formatDate = (date: Date) => {
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    const hh = String(date.getHours()).padStart(2, '0')
    const mm = String(date.getMinutes()).padStart(2, '0')
    const ss = String(date.getSeconds()).padStart(2, '0')
    return `${y}${m}${d}_${hh}${mm}${ss}`
  }
</script>

<style scoped lang="scss">
  .grzx-czrz-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-height: 0;
    padding-bottom: 8px;
  }

  .table-card {
    border-radius: 12px;
    min-height: 0;

    :deep(.el-card__body) {
      display: flex;
      flex-direction: column;
      flex: 1;
      min-height: 0;
    }
  }

  .table-op-cell {
    display: flex;
    justify-content: center;
    align-items: center;
    white-space: nowrap;
  }

  .table-op-cell :deep(div:last-child) {
    margin-right: 0;
  }

  .operation-text-cell {
    display: block;
    white-space: normal;
    overflow: visible;
    text-overflow: clip;
    word-break: break-all;
    line-height: 1.5;
  }

  :deep(.operation-text-col .cell) {
    white-space: normal !important;
    overflow: visible;
    text-overflow: clip;
    line-height: 1.5;
  }

  :deep(.czrz-table) {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-height: 0;
    height: 100%;
  }

  :deep(.czrz-table .el-table) {
    flex: 1;
    min-height: 0;
  }

  :deep(.czrz-table .custom-pagination) {
    margin-top: auto;
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .table-title {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
    line-height: 1.4;
  }

  .czrz-table {
    min-height: 0;
  }

  @media (max-width: 768px) {
    .grzx-czrz-page {
      gap: 10px;
    }

    .table-header {
      align-items: flex-start;
      flex-direction: column;
    }

    .table-title {
      font-size: 16px;
    }
  }
</style>
