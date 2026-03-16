<template>
  <div class="xtpz-page" v-loading="pageLoading">
    <ElCard shadow="never" class="art-card-xs">
      <template #header>
        <div class="card-header">
          <div class="title-wrap">
            <h3 class="m-0">督赛事务概览</h3>
            <ElTag type="info" effect="light">提交订单 / 同步进度 / 批量任务 / 货源同步</ElTag>
          </div>
        </div>
      </template>

      <ElRow :gutter="12">
        <ElCol v-for="card in statsCards" :key="card.key" :xs="24" :sm="12" :lg="6">
          <div class="stat-item">
            <div class="stat-title">{{ card.title }}</div>
            <div class="stat-value">{{ card.count }}</div>
            <div class="stat-desc">{{ card.description }}</div>
          </div>
        </ElCol>
      </ElRow>
    </ElCard>

    <ElCard shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="关键词">
          <ElInput v-model="configQuery.keyword" placeholder="任务名称/编码" clearable class="w-220" />
        </ElFormItem>
        <ElFormItem label="任务类型">
          <ElSelect v-model="configQuery.rwlx" placeholder="全部类型" clearable class="w-180">
            <ElOption v-for="opt in TASK_TYPE_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="开关状态">
          <ElSelect v-model="configQuery.sfkq" placeholder="全部状态" clearable class="w-150">
            <ElOption label="已开启" :value="1" />
            <ElOption label="已关闭" :value="0" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElButton type="primary" @click="handleConfigSearch">查询</ElButton>
          <ElButton @click="handleConfigReset">重置</ElButton>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="art-table-card">
      <template #header>
        <div class="card-header">
          <h3 class="m-0">任务配置</h3>
          <ElTag type="success" effect="light">共 {{ pzList.length }} 项</ElTag>
        </div>
      </template>

      <div class="config-tools">
        <ElSpace wrap>
          <ElButton type="primary" @click="openCreateDialog">新增配置</ElButton>
          <ElButton @click="loadPz">刷新</ElButton>
          <ElButton @click="handleExportConfigs">导出配置</ElButton>
          <ElButton @click="openImportDialog">导入配置</ElButton>
          <ElButton type="danger" plain :disabled="selectedIds.length === 0" @click="handleBatchDelete">
            批量删除 ({{ selectedIds.length }})
          </ElButton>
        </ElSpace>
      </div>

      <ElTable :data="pzList" border stripe v-loading="taskLoading" @selection-change="handleSelectionChange">
        <ElTableColumn type="selection" width="46" align="center" />
        <ElTableColumn label="操作" width="250" align="center">
          <template #default="{ row }">
            <ElSpace :size="4" wrap>
              <ElButton size="small" plain @click="handleRun(row)">执行</ElButton>
              <ElButton size="small" plain @click="handleSort(row, 'up')">上移</ElButton>
              <ElButton size="small" plain @click="handleSort(row, 'down')">下移</ElButton>
              <ElButton size="small" type="primary" plain @click="openEditDialog(row)">编辑</ElButton>
              <ElButton size="small" type="danger" plain @click="handleDelete(row)">删除</ElButton>
            </ElSpace>
          </template>
        </ElTableColumn>
        <ElTableColumn label="任务名称" min-width="180">
          <template #default="{ row }">
            {{ row.rwmc || taskTypeText(row.rwlx) }}
          </template>
        </ElTableColumn>
        <ElTableColumn label="任务类型" width="130" align="center">
          <template #default="{ row }">
            <ElTag type="info" effect="plain">{{ taskTypeText(row.rwlx) }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="rwbm" label="任务编码" width="130" align="center" />
        <ElTableColumn prop="zxzq" label="执行周期(秒)" width="120" align="center" />
        <ElTableColumn prop="plsl" label="批量大小" width="110" align="center" />
        <ElTableColumn prop="zdcs" label="重试次数" width="110" align="center" />
        <ElTableColumn prop="px" label="排序值" width="100" align="center" />
        <ElTableColumn prop="gxsj" label="更新时间" min-width="170" />
        <ElTableColumn label="开关" width="120" align="center">
          <template #default="{ row }">
            <ElSwitch
              :model-value="Number(row.sfkq) === 1 ? 1 : 0"
              :active-value="1"
              :inactive-value="0"
              :loading="savingRwbm === row.rwbm"
              inline-prompt
              active-text="开"
              inactive-text="关"
              @change="(val) => handleToggle(row, Number(val) as 0 | 1)"
            />
          </template>
        </ElTableColumn>
      </ElTable>
    </ElCard>

    <ArtSearchBar
      v-model="queryForm"
      :items="searchItems"
      :show-expand="false"
      :default-expanded="true"
      @search="handleSearch"
      @reset="handleReset"
    />

    <ElCard shadow="never" class="art-table-card">
      <template #header>
        <div class="card-header">
          <h3 class="m-0">执行日志</h3>
          <ElTag type="primary" effect="light">共 {{ page.total }} 条</ElTag>
        </div>
      </template>
      <div class="log-tools">
        <ElSpace wrap>
          <ElTag type="info" effect="plain">当前页：{{ page.current }}</ElTag>
          <ElTag type="success" effect="plain">每页：{{ page.size }}</ElTag>
        </ElSpace>
        <ElButton size="small" plain @click="handleReset">重置筛选</ElButton>
      </div>

      <ElTable v-loading="logLoading" :data="rzList" border stripe>
        <ElTableColumn prop="id" label="日志ID" width="90" align="center" />
        <ElTableColumn label="明细" width="90" align="center">
          <template #default="{ row }">
            <ElButton size="small" type="primary" plain @click="openDetail(row)">
              <ElIcon><View /></ElIcon>
              <span class="ml-1">明细</span>
            </ElButton>
          </template>
        </ElTableColumn>
        <ElTableColumn label="任务名称" min-width="160">
          <template #default="{ row }">
            {{ row.rwmc || taskTypeText(row.rwlx) }}
          </template>
        </ElTableColumn>
        <ElTableColumn label="任务类型" width="120" align="center">
          <template #default="{ row }">
            <ElTag type="info" effect="plain">{{ taskTypeText(row.rwlx) }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="rwbm" label="任务编码" width="120" align="center" />
        <ElTableColumn label="执行状态" width="110" align="center">
          <template #default="{ row }">
            <ElTag :type="statusTagType(row.zt)">{{ statusText(row.zt) }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="处理/成功/失败" width="150" align="center">
          <template #default="{ row }">{{ row.clsl }}/{{ row.cgsl }}/{{ row.sbsl }}</template>
        </ElTableColumn>
        <ElTableColumn label="队列快照" width="150" align="center">
          <template #default="{ row }">{{ row.tjdl }}/{{ row.tbdl }}/{{ row.pldl }}</template>
        </ElTableColumn>
        <ElTableColumn prop="hsms" label="耗时(ms)" width="100" align="center" />
        <ElTableColumn label="执行信息" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">{{ normalizeLogText(row.zxxx) }}</template>
        </ElTableColumn>
        <ElTableColumn label="触发方式" width="100" align="center">
          <template #default="{ row }">{{ triggerText(row.cflx) }}</template>
        </ElTableColumn>
        <ElTableColumn prop="cfsj" label="触发时间" width="170" />
        <ElTableColumn prop="jssj" label="结束时间" width="170" />
      </ElTable>

      <div class="pager">
        <ElPagination
          background
          layout="prev, pager, next, jumper, ->, total, sizes"
          :total="page.total"
          :current-page="page.current"
          :page-size="page.size"
          :page-sizes="[20, 50, 100]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </ElCard>

    <ElDialog
      v-model="configDialog.visible"
      :title="configDialog.isEdit ? '编辑督赛事务配置' : '新增督赛事务配置'"
      width="760px"
      destroy-on-close
    >
      <ElForm ref="configFormRef" :model="configForm" :rules="configRules" label-position="top">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="任务编码" prop="rwbm">
              <ElInput v-model.trim="configForm.rwbm" :disabled="configDialog.isEdit" placeholder="如：tjddbm / jdtbbm" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="任务名称" prop="rwmc">
              <ElInput v-model.trim="configForm.rwmc" placeholder="请输入任务名称" />
            </ElFormItem>
          </ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="任务类型" prop="rwlx">
              <ElSelect v-model="configForm.rwlx" placeholder="请选择任务类型" class="w-full">
                <ElOption v-for="opt in TASK_TYPE_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="开关状态" prop="sfkq">
              <ElSwitch v-model="configForm.sfkq" :active-value="1" :inactive-value="0" inline-prompt active-text="开" inactive-text="关" />
            </ElFormItem>
          </ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8">
            <ElFormItem label="执行周期(秒)" prop="zxzq">
              <ElInputNumber v-model="configForm.zxzq" :min="1" :max="86400" controls-position="right" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="批量大小" prop="plsl">
              <ElInputNumber v-model="configForm.plsl" :min="1" :max="10000" controls-position="right" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="重试次数" prop="zdcs">
              <ElInputNumber v-model="configForm.zdcs" :min="0" :max="100" controls-position="right" class="w-full" />
            </ElFormItem>
          </ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8">
            <ElFormItem label="排序值" prop="px">
              <ElInputNumber v-model="configForm.px" :min="0" :max="999999" controls-position="right" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="16">
            <ElFormItem label="扩展参数(JSON)" prop="kzcs">
              <ElInput v-model="configForm.kzcs" type="textarea" :rows="4" placeholder="默认 {}" class="w-full" />
            </ElFormItem>
          </ElCol>
        </ElRow>
      </ElForm>
      <template #footer>
        <ElButton @click="configDialog.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="configDialog.saving" @click="handleSaveConfig">
          {{ configDialog.isEdit ? '保存修改' : '确认新增' }}
        </ElButton>
      </template>
    </ElDialog>

    <ElDialog v-model="importDialog.visible" width="760px" title="导入督赛事务配置" destroy-on-close>
      <ElAlert
        type="info"
        show-icon
        :closable="false"
        class="mb-12"
        description="请输入 JSON 数组。每项至少包含 rwbm/rwmc/rwlx，其他字段可选。"
      />
      <ElInput
        v-model="importDialog.jsonText"
        type="textarea"
        :rows="14"
        placeholder='示例：[{"rwbm":"tjddbm","rwmc":"提交订单","rwlx":"tjdd","sfkq":1}]'
      />
      <template #footer>
        <ElButton @click="importDialog.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="importDialog.saving" @click="handleImportConfigs">开始导入</ElButton>
      </template>
    </ElDialog>

    <ElDialog v-model="detail.visible" width="1080px" title="任务日志明细" destroy-on-close>
      <div v-loading="detail.loading">
        <div class="detail-meta">
          <ElTag type="info">日志ID：{{ detail.data?.rzid || '-' }}</ElTag>
          <ElTag type="primary">任务：{{ detail.data?.rwmc || '-' }}</ElTag>
          <ElTag :type="statusTagType(detail.data?.zt || '')">
            状态：{{ statusText(detail.data?.zt || '') }}
          </ElTag>
          <ElTag type="warning">总数：{{ detail.data?.qbsl || 0 }}</ElTag>
          <ElTag type="success">成功：{{ detail.data?.cgmxsl || 0 }}</ElTag>
          <ElTag type="danger">失败：{{ detail.data?.sbmxsl || 0 }}</ElTag>
        </div>

        <ElTabs v-model="detail.mxzt" @tab-change="handleMxztChange">
          <ElTabPane label="全部明细" name="all" />
          <ElTabPane label="成功明细" name="success" />
          <ElTabPane label="失败明细" name="failed" />
          <ElTabPane label="汇总" name="summary" />
        </ElTabs>

        <ElTable :data="detail.data?.list || []" border max-height="520">
          <ElTableColumn prop="id" label="ID" width="90" align="center" />
          <ElTableColumn prop="ddid" label="订单ID" width="120" align="center" />
          <ElTableColumn label="执行状态" width="110" align="center">
            <template #default="{ row }">
              <ElTag :type="mxStatusTagType(row.mxzt)">{{ mxStatusText(row.mxzt) }}</ElTag>
            </template>
          </ElTableColumn>
          <ElTableColumn label="执行信息" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ normalizeLogText(row.nr) }}</template>
          </ElTableColumn>
          <ElTableColumn label="状态" min-width="150">
            <template #default="{ row }">
              <ElTag :class="['order-status-tag', `order-status-tag--${orderStatusTone(normalizeLogText(row.orderStatus))}`]">
                {{ normalizeLogText(row.orderStatus) || '-' }}
              </ElTag>
            </template>
          </ElTableColumn>
          <ElTableColumn label="进度" min-width="140">
            <template #default="{ row }">{{ normalizeLogText(row.orderProcess) || '-' }}</template>
          </ElTableColumn>
          <ElTableColumn label="日志" min-width="300">
            <template #default="{ row }">
              <div class="mx-remarks">{{ normalizeLogText(row.orderRemarks) || '-' }}</div>
            </template>
          </ElTableColumn>
          <ElTableColumn prop="cjsj" label="记录时间" width="170" />
        </ElTable>
      </div>
      <template #footer>
        <ElButton @click="detail.visible = false">关闭</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
  import { View } from '@element-plus/icons-vue'
  import type { SearchFormItem } from '@/components/core/forms/art-search-bar/index.vue'
  import {
    createDsrwConfig,
    exportDsrwConfigs,
    fetchDsrwQueueStatus,
    fetchDsrwConfigList,
    fetchDsrwLogDetail,
    fetchDsrwLogPage,
    importDsrwConfigs,
    removeDsrwConfigs,
    runDsrwTask,
    sortDsrwConfig,
    updateDsrwConfig,
    updateDsrwEnabled,
    type DsrwDlzt,
    type DsrwPzItem,
    type DsrwPzSavePayload,
    type DsrwRzItem,
    type DsrwRzmxDetail
  } from '@/api/xtgl/jcpz/dsrwapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglJcpzDsrw' })

  const TASK_TYPE_MAP: Record<string, string> = {
    tjdd: '提交订单',
    jdtb: '同步进度',
    pltb: '批量同步',
    plbs: '批量补刷',
    hytb: '货源同步'
  }

  const STATUS_MAP: Record<string, string> = {
    running: '执行中',
    success: '执行成功',
    partial: '部分成功',
    failed: '执行失败',
    skipped: '已跳过'
  }

  const TASK_TYPE_OPTIONS = Object.entries(TASK_TYPE_MAP).map(([value, label]) => ({
    value,
    label
  }))
  const STATUS_OPTIONS = Object.entries(STATUS_MAP).map(([value, label]) => ({ value, label }))

  interface ConfigFormModel {
    id: number | null
    rwbm: string
    rwmc: string
    rwlx: string
    sfkq: 0 | 1
    zxzq: number
    plsl: number
    zdcs: number
    px: number
    kzcs: string
  }

  const pageLoading = ref(false)
  const taskLoading = ref(false)
  const logLoading = ref(false)
  const savingRwbm = ref('')
  const pollTimer = ref<number | null>(null)
  const selectedIds = ref<number[]>([])
  const configFormRef = ref<FormInstance>()

  const pzList = ref<DsrwPzItem[]>([])
  const rzList = ref<DsrwRzItem[]>([])
  const dlzt = reactive<DsrwDlzt>({ tjdl: 0, tbdl: 0, pldl: 0 })
  const configQuery = reactive<{ keyword: string; rwlx: string; sfkq: 0 | 1 | undefined }>({
    keyword: '',
    rwlx: '',
    sfkq: undefined
  })
  const configDialog = reactive({
    visible: false,
    isEdit: false,
    saving: false
  })
  const importDialog = reactive({
    visible: false,
    saving: false,
    jsonText: '[]'
  })
  const configForm = reactive<ConfigFormModel>({
    id: null,
    rwbm: '',
    rwmc: '',
    rwlx: 'tjdd',
    sfkq: 1,
    zxzq: 30,
    plsl: 100,
    zdcs: 3,
    px: 100,
    kzcs: '{}'
  })
  const configRules = reactive<FormRules<ConfigFormModel>>({
    rwbm: [
      { required: true, message: '请输入任务编码', trigger: 'blur' },
      {
        pattern: /^[a-zA-Z0-9_-]{2,64}$/,
        message: '任务编码仅支持字母/数字/_/-，长度 2-64',
        trigger: 'blur'
      }
    ],
    rwmc: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
    rwlx: [{ required: true, message: '请选择任务类型', trigger: 'change' }],
    zxzq: [{ required: true, type: 'number', min: 1, message: '执行周期必须大于 0', trigger: 'change' }],
    plsl: [{ required: true, type: 'number', min: 1, message: '批量大小必须大于 0', trigger: 'change' }],
    zdcs: [{ required: true, type: 'number', min: 0, message: '重试次数不能小于 0', trigger: 'change' }],
    px: [{ required: true, type: 'number', min: 0, message: '排序值不能小于 0', trigger: 'change' }]
  })

  const queryForm = ref<{
    rwbm?: string
    rwlx?: string
    zt?: string
  }>({
    rwbm: undefined,
    rwlx: undefined,
    zt: undefined
  })

  const page = reactive({ current: 1, size: 20, total: 0 })

  const detail = reactive<{
    visible: boolean
    loading: boolean
    rzid: number
    mxzt: 'all' | 'success' | 'failed' | 'summary'
    data: DsrwRzmxDetail | null
  }>({
    visible: false,
    loading: false,
    rzid: 0,
    mxzt: 'all',
    data: null
  })

  const enabledTaskCount = computed(
    () => pzList.value.filter((item) => Number(item.sfkq) === 1).length
  )

  const statsCards = computed(() => [
    {
      key: 'submit',
      title: '提交队列',
      count: Number(dlzt.tjdl || 0),
      description: '提交订单任务队列长度'
    },
    {
      key: 'sync',
      title: '同步队列',
      count: Number(dlzt.tbdl || 0),
      description: '同步进度任务队列长度'
    },
    {
      key: 'repair',
      title: '补刷队列',
      count: Number(dlzt.pldl || 0),
      description: '批量补刷任务队列长度'
    },
    {
      key: 'enabled',
      title: '启用任务',
      count: enabledTaskCount.value,
      description: `共 ${pzList.value.length} 个任务配置`
    }
  ])

  const taskOptions = computed(() =>
    pzList.value.map((item) => ({
      label: `${item.rwmc || taskTypeText(item.rwlx)}（${item.rwbm}）`,
      value: item.rwbm
    }))
  )

  const searchItems = computed<SearchFormItem[]>(() => [
    {
      label: '任务编码',
      key: 'rwbm',
      type: 'select',
      span: 8,
      props: {
        filterable: true,
        clearable: true,
        placeholder: '全部任务',
        options: taskOptions.value
      }
    },
    {
      label: '任务类型',
      key: 'rwlx',
      type: 'select',
      span: 8,
      props: {
        clearable: true,
        placeholder: '全部类型',
        options: TASK_TYPE_OPTIONS
      }
    },
    {
      label: '执行状态',
      key: 'zt',
      type: 'select',
      span: 8,
      props: {
        clearable: true,
        placeholder: '全部状态',
        options: STATUS_OPTIONS
      }
    }
  ])

  onMounted(async () => {
    await refreshAll()

    pollTimer.value = window.setInterval(() => {
      void loadDlzt()
    }, 3000)
  })

  onBeforeUnmount(() => {
    if (pollTimer.value) {
      window.clearInterval(pollTimer.value)
      pollTimer.value = null
    }
  })

  const resolveError = (error: unknown, fallback: string) => {
    if (!isHttpError(error)) return fallback
    if (error.code === 401) return '登录状态已失效，请重新登录'
    if (error.code === 403) return '当前账号没有系统配置权限'
    return fallback
  }

  const taskTypeText = (code?: string) => TASK_TYPE_MAP[String(code || '').trim()] || code || '-'
  const statusText = (code?: string) => STATUS_MAP[String(code || '').trim()] || code || '-'
  const triggerText = (code?: string) =>
    String(code || '').toLowerCase() === 'manual' ? '手动触发' : '自动触发'

  const normalizeLogText = (value?: string) => {
    const text = String(value || '').trim()
    if (!text) return ''
    const key = text.toLowerCase()
    if (key.startsWith('auto-')) return `自动-${text.slice(5)}`
    if (key.startsWith('manual-')) return `手动-${text.slice(7)}`
    const map: Record<string, string> = {
      done: '已完成',
      completed: '已完成',
      'process done': '流程完成',
      'task finished': '任务执行完成',
      'manual run completed': '手动执行完成',
      'manual-trigger': '手动触发',
      'manual trigger': '手动触发',
      auto: '自动触发'
    }
    return map[key] || text
  }

  const statusTagType = (zt: string) => {
    if (zt === 'success') return 'success'
    if (zt === 'failed') return 'danger'
    if (zt === 'partial') return 'warning'
    if (zt === 'running') return 'primary'
    return 'info'
  }

  const mxStatusText = (mxzt?: string) => {
    const code = String(mxzt || '').trim().toLowerCase()
    const map: Record<string, string> = {
      success: '成功',
      failed: '失败',
      skipped: '跳过',
      summary: '汇总'
    }
    return map[code] || (mxzt || '-')
  }

  const mxStatusTagType = (mxzt?: string) => {
    const code = String(mxzt || '').trim().toLowerCase()
    if (code === 'success') return 'success'
    if (code === 'failed') return 'danger'
    if (code === 'skipped') return 'warning'
    if (code === 'summary') return 'info'
    return 'info'
  }

  const orderStatusTone = (status?: string) => {
    const text = String(status || '').trim()
    const map: Record<string, string> = {
      待处理: 'pending',
      待重刷: 'warning',
      待更新: 'warning',
      已提交: 'info',
      进行中: 'running',
      处理中: 'running',
      队列中: 'queue',
      考试中: 'exam',
      平时分: 'normal',
      已完成: 'success',
      补刷中: 'repair',
      优先上号中: 'priority',
      异常: 'danger',
      已取消: 'cancel',
      夜间休息中: 'pause',
      已退款: 'refund'
    }
    return map[text] || 'default'
  }

  const loadPz = async () => {
    taskLoading.value = true
    try {
      const rows = await fetchDsrwConfigList({
        keyword: configQuery.keyword.trim() || undefined,
        rwlx: configQuery.rwlx || undefined,
        sfkq: typeof configQuery.sfkq === 'number' ? configQuery.sfkq : undefined
      })
      pzList.value = Array.isArray(rows) ? rows : []
    } catch (error) {
      ElMessage.error(resolveError(error, '加载任务开关失败'))
    } finally {
      taskLoading.value = false
    }
  }

  const loadDlzt = async () => {
    try {
      const data = await fetchDsrwQueueStatus()
      dlzt.tjdl = Number(data?.tjdl || 0)
      dlzt.tbdl = Number(data?.tbdl || 0)
      dlzt.pldl = Number(data?.pldl || 0)
    } catch {
      // 轮询静默失败，避免频繁提示
    }
  }

  const loadRz = async (resetPage: boolean) => {
    if (resetPage) page.current = 1
    logLoading.value = true
    try {
      const data = await fetchDsrwLogPage({
        page: page.current,
        size: page.size,
        rwbm: queryForm.value.rwbm || undefined,
        rwlx: queryForm.value.rwlx || undefined,
        zt: queryForm.value.zt || undefined
      })
      rzList.value = Array.isArray(data?.list) ? data.list : []
      page.total = Number(data?.total || 0)
      page.current = Number(data?.page || page.current)
      page.size = Number(data?.size || page.size)
    } catch (error) {
      ElMessage.error(resolveError(error, '加载执行日志失败'))
    } finally {
      logLoading.value = false
    }
  }

  const refreshAll = async () => {
    pageLoading.value = true
    try {
      await Promise.all([loadPz(), loadDlzt(), loadRz(true)])
    } finally {
      pageLoading.value = false
    }
  }

  const handleConfigSearch = async () => {
    await loadPz()
  }

  const handleConfigReset = async () => {
    configQuery.keyword = ''
    configQuery.rwlx = ''
    configQuery.sfkq = undefined
    await loadPz()
  }

  const handleSelectionChange = (rows: DsrwPzItem[]) => {
    selectedIds.value = rows.map((item) => Number(item.id || 0)).filter((id) => id > 0)
  }

  const handleSearch = async () => {
    await loadRz(true)
  }

  const handleReset = async () => {
    await loadRz(true)
  }

  const handleToggle = async (row: DsrwPzItem, sfkq: 0 | 1) => {
    const prev = Number(row.sfkq) === 1 ? 1 : 0
    row.sfkq = sfkq
    savingRwbm.value = row.rwbm
    try {
      await updateDsrwEnabled(row.rwbm, sfkq)
      ElMessage.success(`任务「${row.rwmc || taskTypeText(row.rwlx)}」已${sfkq === 1 ? '开启' : '关闭'}`)
    } catch (error) {
      row.sfkq = prev as 0 | 1
      ElMessage.error(resolveError(error, '切换任务开关失败'))
    } finally {
      savingRwbm.value = ''
    }
  }

  const resetConfigForm = () => {
    configForm.id = null
    configForm.rwbm = ''
    configForm.rwmc = ''
    configForm.rwlx = 'tjdd'
    configForm.sfkq = 1
    configForm.zxzq = 30
    configForm.plsl = 100
    configForm.zdcs = 3
    configForm.px = 100
    configForm.kzcs = '{}'
  }

  const openCreateDialog = () => {
    resetConfigForm()
    configDialog.isEdit = false
    configDialog.visible = true
  }

  const openEditDialog = (row: DsrwPzItem) => {
    configForm.id = Number(row.id || 0)
    configForm.rwbm = String(row.rwbm || '')
    configForm.rwmc = String(row.rwmc || '')
    configForm.rwlx = String(row.rwlx || 'tjdd')
    configForm.sfkq = Number(row.sfkq) === 1 ? 1 : 0
    configForm.zxzq = Number(row.zxzq || 30)
    configForm.plsl = Number(row.plsl || 100)
    configForm.zdcs = Number(row.zdcs || 3)
    configForm.px = Number(row.px || 100)
    configForm.kzcs = String(row.kzcs || '{}')
    configDialog.isEdit = true
    configDialog.visible = true
  }

  const buildConfigPayload = (): DsrwPzSavePayload => ({
    rwbm: configForm.rwbm.trim(),
    rwmc: configForm.rwmc.trim(),
    rwlx: configForm.rwlx,
    sfkq: configForm.sfkq,
    zxzq: Number(configForm.zxzq || 30),
    plsl: Number(configForm.plsl || 100),
    zdcs: Number(configForm.zdcs || 3),
    px: Number(configForm.px || 100),
    kzcs: configForm.kzcs?.trim() || '{}'
  })

  const handleSaveConfig = async () => {
    const form = configFormRef.value
    if (!form) return
    const valid = await form.validate().catch(() => false)
    if (!valid) return

    configDialog.saving = true
    try {
      const payload = buildConfigPayload()
      if (configDialog.isEdit && configForm.id) {
        await updateDsrwConfig(configForm.id, payload)
      } else {
        await createDsrwConfig(payload)
      }
      ElMessage.success(configDialog.isEdit ? '配置已更新' : '配置已新增')
      configDialog.visible = false
      await loadPz()
    } catch (error) {
      ElMessage.error(resolveError(error, configDialog.isEdit ? '更新配置失败' : '新增配置失败'))
    } finally {
      configDialog.saving = false
    }
  }

  const handleDelete = async (row: DsrwPzItem) => {
    const id = Number(row.id || 0)
    if (!id) {
      ElMessage.warning('配置ID无效，无法删除')
      return
    }
    try {
      await ElMessageBox.confirm(`确认删除任务「${row.rwmc || row.rwbm}」吗？`, '删除确认', { type: 'warning' })
      await removeDsrwConfigs([id])
      ElMessage.success('删除成功')
      await loadPz()
    } catch (error) {
      if (String((error as Error)?.message || '').includes('cancel')) return
      ElMessage.error(resolveError(error, '删除配置失败'))
    }
  }

  const handleBatchDelete = async () => {
    if (!selectedIds.value.length) {
      ElMessage.warning('请先选择要删除的配置')
      return
    }
    try {
      await ElMessageBox.confirm(`确认删除选中的 ${selectedIds.value.length} 条配置吗？`, '批量删除确认', {
        type: 'warning'
      })
      await removeDsrwConfigs(selectedIds.value)
      ElMessage.success('批量删除成功')
      selectedIds.value = []
      await loadPz()
    } catch (error) {
      if (String((error as Error)?.message || '').includes('cancel')) return
      ElMessage.error(resolveError(error, '批量删除失败'))
    }
  }

  const openImportDialog = () => {
    importDialog.visible = true
    importDialog.jsonText = '[]'
  }

  const downloadJsonFile = (fileName: string, payload: unknown) => {
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(url)
  }

  const handleExportConfigs = async () => {
    try {
      const rows = await exportDsrwConfigs({
        keyword: configQuery.keyword.trim() || undefined,
        rwlx: configQuery.rwlx || undefined,
        sfkq: typeof configQuery.sfkq === 'number' ? configQuery.sfkq : undefined
      })
      const list = Array.isArray(rows) ? rows : []
      const ts = new Date().toISOString().replace(/[-:]/g, '').replace('T', '_').slice(0, 15)
      downloadJsonFile(`dsrw_config_${ts}.json`, list)
      ElMessage.success(`导出成功，共 ${list.length} 条`)
    } catch (error) {
      ElMessage.error(resolveError(error, '导出配置失败'))
    }
  }

  const handleImportConfigs = async () => {
    const text = importDialog.jsonText.trim()
    if (!text) {
      ElMessage.warning('请输入导入数据')
      return
    }

    let parsed: unknown
    try {
      parsed = JSON.parse(text)
    } catch {
      ElMessage.error('JSON 格式不正确')
      return
    }

    if (!Array.isArray(parsed)) {
      ElMessage.warning('导入数据必须是 JSON 数组')
      return
    }

    const rows = parsed.filter((item): item is DsrwPzSavePayload => !!item && typeof item === 'object')
    if (!rows.length) {
      ElMessage.warning('导入数据为空')
      return
    }

    importDialog.saving = true
    try {
      const result = await importDsrwConfigs(rows)
      const success = Number(result?.success || 0)
      const failed = Number(result?.failed || 0)
      ElMessage.success(`导入完成：成功 ${success} 条，失败 ${failed} 条`)
      if (Array.isArray(result?.errors) && result.errors.length > 0) {
        ElMessage.warning(`部分失败：${result.errors[0]}`)
      }
      importDialog.visible = false
      await loadPz()
    } catch (error) {
      ElMessage.error(resolveError(error, '导入配置失败'))
    } finally {
      importDialog.saving = false
    }
  }

  const handleSort = async (row: DsrwPzItem, type: 'up' | 'down') => {
    const id = Number(row.id || 0)
    if (!id) {
      ElMessage.warning('配置ID无效，无法排序')
      return
    }
    try {
      await sortDsrwConfig(id, type)
      ElMessage.success(type === 'up' ? '已上移' : '已下移')
      await loadPz()
    } catch (error) {
      ElMessage.error(resolveError(error, '调整排序失败'))
    }
  }

  const handleRun = async (row: DsrwPzItem) => {
    if (!row.rwbm) {
      ElMessage.warning('任务编码缺失，无法执行')
      return
    }
    try {
      await runDsrwTask(row.rwbm)
      ElMessage.success('已触发手动执行')
      await Promise.all([loadDlzt(), loadRz(true)])
    } catch (error) {
      ElMessage.error(resolveError(error, '手动执行失败'))
    }
  }

  const handlePageChange = async (value: number) => {
    page.current = value
    await loadRz(false)
  }

  const handleSizeChange = async (value: number) => {
    page.size = value
    page.current = 1
    await loadRz(false)
  }

  const openDetail = async (row: DsrwRzItem) => {
    detail.visible = true
    detail.rzid = Number(row.id)
    detail.mxzt = 'all'
    await loadDetail()
  }

  const handleMxztChange = async (value: string | number) => {
    detail.mxzt = String(value) as 'all' | 'success' | 'failed' | 'summary'
    await loadDetail()
  }

  const loadDetail = async () => {
    if (!detail.rzid) return
    detail.loading = true
    try {
      detail.data = await fetchDsrwLogDetail(
        detail.rzid,
        detail.mxzt === 'all' ? undefined : detail.mxzt,
        false
      )
    } catch (error) {
      ElMessage.error(resolveError(error, '加载日志明细失败'))
    } finally {
      detail.loading = false
    }
  }
</script>

<style scoped lang="scss">
  .xtpz-page {
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding-bottom: 20px;
  }

  .card-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .title-wrap {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }

  .stat-item {
    height: 100%;
    padding: 14px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-fill-color-extra-light);
  }

  .stat-title {
    color: var(--el-text-color-secondary);
    font-size: 13px;
  }

  .stat-value {
    margin-top: 6px;
    font-size: 26px;
    line-height: 1;
    font-weight: 700;
  }

  .stat-desc {
    margin-top: 8px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .search-card {
    :deep(.el-card__body) {
      padding-bottom: 4px;
    }
  }

  .search-form {
    row-gap: 8px;
  }

  .mb-12 {
    margin-bottom: 12px;
  }

  .config-tools {
    margin-bottom: 10px;
    display: flex;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .detail-meta {
    margin-bottom: 12px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .log-tools {
    margin-bottom: 10px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .pager {
    margin-top: 12px;
    display: flex;
    justify-content: flex-end;
  }

  .ml-1 {
    margin-left: 4px;
  }

  .w-150 {
    width: 150px;
  }

  .w-180 {
    width: 180px;
  }

  .w-220 {
    width: 220px;
  }

  .w-full {
    width: 100%;
  }

  .mx-remarks {
    white-space: pre-wrap;
    line-height: 1.35;
    word-break: break-all;
  }

  :deep(.order-status-tag) {
    border: none;
    color: #fff;
  }

  :deep(.order-status-tag--pending) { background: #909399; }
  :deep(.order-status-tag--warning) { background: #e6a23c; }
  :deep(.order-status-tag--info) { background: #6b7785; }
  :deep(.order-status-tag--running) { background: #409eff; }
  :deep(.order-status-tag--queue) { background: #5b8ff9; }
  :deep(.order-status-tag--exam) { background: #7a6ff0; }
  :deep(.order-status-tag--normal) { background: #14b8a6; }
  :deep(.order-status-tag--success) { background: #67c23a; }
  :deep(.order-status-tag--repair) { background: #f59e0b; }
  :deep(.order-status-tag--priority) { background: #6366f1; }
  :deep(.order-status-tag--danger) { background: #f56c6c; }
  :deep(.order-status-tag--cancel) { background: #94a3b8; }
  :deep(.order-status-tag--pause) { background: #64748b; }
  :deep(.order-status-tag--refund) { background: #0ea5e9; }
  :deep(.order-status-tag--default) { background: #9ca3af; }

  @media (max-width: 768px) {
    .pager {
      justify-content: center;
    }
  }
</style>

