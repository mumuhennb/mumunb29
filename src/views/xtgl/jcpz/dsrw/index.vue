<template>
  <div class="xtpz-page art-full-height" v-loading="pageLoading">
    <ElTabs v-model="activeTab" class="task-tabs">
      <ElTabPane label="定时任务" name="config">
        <ElCard v-show="showConfigSearchBar" shadow="never" class="search-card">
          <ElForm inline class="search-form">
            <ElFormItem label="关键词">
              <ElInput
                v-model="configQuery.keyword"
                placeholder="任务名称/编码"
                clearable
                class="w-220"
              />
            </ElFormItem>
            <ElFormItem label="任务类型">
              <ElSelect v-model="configQuery.rwlx" placeholder="全部类型" clearable class="w-180">
                <ElOption
                  v-for="opt in TASK_TYPE_OPTIONS"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </ElSelect>
            </ElFormItem>
            <ElFormItem label="开关状态">
              <ElSelect v-model="configQuery.sfkq" placeholder="全部状态" clearable class="w-150">
                <ElOption label="已开启" :value="1" />
                <ElOption label="已关闭" :value="0" />
              </ElSelect>
            </ElFormItem>
            <ElFormItem>
              <ElButton type="primary" :icon="Refresh" @click="handleConfigSearch">查询</ElButton>
              <ElButton @click="handleConfigReset">重置</ElButton>
            </ElFormItem>
          </ElForm>
        </ElCard>

        <ElCard shadow="never" class="art-table-card dsrw-config-table-card">
          <template #header>
            <div class="card-header">
              <h3 class="m-0">任务配置</h3>
              <ElTag type="success" effect="light">共 {{ configPagination.total }} 项</ElTag>
            </div>
            <p class="task-text-desc">
              任务说明：用于统一调度提交订单、同步进度、批量任务、货源同步。当前队列：提交
              {{ Number(dlzt.tjdl || 0) }}，同步 {{ Number(dlzt.tbdl || 0) }}，补刷
              {{ Number(dlzt.pldl || 0) }}；已启用 {{ enabledTaskCount }}/{{ pzList.length }} 个任务。
            </p>
          </template>
          <ArtTableHeader
            v-model:columns="configColumnChecks"
            v-model:showSearchBar="showConfigSearchBar"
            :loading="taskLoading"
            fullClass="dsrw-config-table-card"
            @refresh="loadPz(false)"
          >
            <template #left>
              <ElSpace wrap>
                <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增配置</ElButton>
                <ElButton :icon="Download" @click="handleExportConfigs">导出配置</ElButton>
                <ElButton :icon="Upload" @click="openImportDialog">导入配置</ElButton>
                <ElButton
                  type="danger"
                  plain
                  :icon="Delete"
                  :disabled="selectedIds.length === 0"
                  @click="handleBatchDelete"
                >
                  批量删除 ({{ selectedIds.length }})
                </ElButton>
              </ElSpace>
            </template>
          </ArtTableHeader>

          <ArtTable
            row-key="id"
            :loading="taskLoading"
            :data="configPageData"
            :columns="configTableColumns"
            :pagination="configPagination"
            empty-text="暂无任务配置"
            empty-height="320px"
            @selection-change="handleSelectionChange"
            @pagination:current-change="handleConfigPageChange"
            @pagination:size-change="handleConfigSizeChange"
          >
            <template #operation="{ row }">
              <div class="operation-group">
                <ArtButtonTable
                  icon="ri:play-circle-line"
                  icon-class="bg-success/12 text-success"
                  @click="handleRun(row)"
                />
                <ArtButtonTable type="edit" @click="openEditDialog(row)" />
                <ArtButtonTable type="delete" @click="handleDelete(row)" />
              </div>
            </template>
            <template #rwmc="{ row }">{{ row.rwmc || taskTypeText(row.rwlx) }}</template>
            <template #rwlx="{ row }"
              ><ElTag type="info" effect="plain">{{ taskTypeText(row.rwlx) }}</ElTag></template
            >
            <template #sfkq="{ row }">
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
          </ArtTable>
        </ElCard>
      </ElTabPane>
      <ElTabPane label="任务明细" name="detail">
        <ElCard v-show="showLogSearchBar" shadow="never" class="search-card">
          <ElForm inline class="search-form">
            <ElFormItem label="任务编码">
              <ElSelect v-model="queryForm.rwbm" placeholder="全部任务" clearable class="w-220">
                <ElOption
                  v-for="opt in taskOptions"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </ElSelect>
            </ElFormItem>
            <ElFormItem label="任务类型">
              <ElSelect v-model="queryForm.rwlx" placeholder="全部类型" clearable class="w-180">
                <ElOption
                  v-for="opt in TASK_TYPE_OPTIONS"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </ElSelect>
            </ElFormItem>
            <ElFormItem label="执行状态">
              <ElSelect v-model="queryForm.zt" placeholder="全部状态" clearable class="w-180">
                <ElOption
                  v-for="opt in STATUS_OPTIONS"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value"
                />
              </ElSelect>
            </ElFormItem>
            <ElFormItem>
              <ElButton type="primary" :icon="Refresh" @click="handleSearch">查询</ElButton>
              <ElButton @click="handleReset">重置</ElButton>
            </ElFormItem>
          </ElForm>
        </ElCard>

        <ElCard shadow="never" class="art-table-card dsrw-log-table-card">
          <template #header>
            <div class="card-header">
              <h3 class="m-0">任务执行日志</h3>
              <ElTag type="primary" effect="light">共 {{ page.total }} 条</ElTag>
            </div>
          </template>
          <ArtTableHeader
            v-model:columns="logColumnChecks"
            v-model:showSearchBar="showLogSearchBar"
            :loading="logLoading"
            fullClass="dsrw-log-table-card"
            @refresh="loadRz(false)"
          >
            <template #left>
              <ElSpace wrap>
                <ElButton type="warning" plain :loading="cleanupLoading" @click="handleLogCleanup">
                  清理过期日志
                </ElButton>
                <ElButton :icon="Refresh" @click="handleReset">重置筛选</ElButton>
              </ElSpace>
            </template>
          </ArtTableHeader>

          <ArtTable
            :loading="logLoading"
            :data="rzList"
            :columns="logTableColumns"
            :pagination="page"
            empty-text="暂无执行日志"
            empty-height="360px"
            @pagination:current-change="handlePageChange"
            @pagination:size-change="handleSizeChange"
          >
            <template #operation="{ row }"
              ><div class="operation-group"
                ><ArtButtonTable type="view" @click="openDetail(row)" /></div
            ></template>
            <template #rwmc="{ row }">{{ row.rwmc || taskTypeText(row.rwlx) }}</template>
            <template #rwlx="{ row }"
              ><ElTag type="info" effect="plain">{{ taskTypeText(row.rwlx) }}</ElTag></template
            >
            <template #zt="{ row }"
              ><ElTag :type="statusTagType(row.zt)">{{ statusText(row.zt) }}</ElTag></template
            >
            <template #summary="{ row }">{{ row.clsl }}/{{ row.cgsl }}/{{ row.sbsl }}</template>
            <template #queueSummary="{ row }"
              >{{ row.tjdl }}/{{ row.tbdl }}/{{ row.pldl }}</template
            >
            <template #zxxx="{ row }">{{ normalizeLogText(row.zxxx) }}</template>
            <template #cflx="{ row }">{{ triggerText(row.cflx) }}</template>
          </ArtTable>
        </ElCard>
      </ElTabPane>
    </ElTabs>

    <ElDialog
      v-model="configDialog.visible"
      :title="configDialog.isEdit ? '编辑定时任务配置' : '新增定时任务配置'"
      width="760px"
      destroy-on-close
    >
      <ElForm ref="configFormRef" :model="configForm" :rules="configRules" label-position="top">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="任务编码" prop="rwbm"
              ><ElInput
                v-model.trim="configForm.rwbm"
                :disabled="configDialog.isEdit"
                placeholder="如：tjddbm / jdtbbm" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="任务名称" prop="rwmc"
              ><ElInput v-model.trim="configForm.rwmc" placeholder="请输入任务名称" /></ElFormItem
          ></ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="任务类型" prop="rwlx"
              ><ElSelect v-model="configForm.rwlx" placeholder="请选择任务类型" class="w-full"
                ><ElOption
                  v-for="opt in TASK_TYPE_OPTIONS"
                  :key="opt.value"
                  :label="opt.label"
                  :value="opt.value" /></ElSelect></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="12"
            ><ElFormItem label="开关状态" prop="sfkq"
              ><ElSwitch
                v-model="configForm.sfkq"
                :active-value="1"
                :inactive-value="0"
                inline-prompt
                active-text="开"
                inactive-text="关" /></ElFormItem
          ></ElCol>
        </ElRow>
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="执行周期(秒)" prop="zxzq"
              ><ElInputNumber
                v-model="configForm.zxzq"
                :min="1"
                :max="86400"
                controls-position="right"
                class="w-full" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="批量大小" prop="plsl"
              ><ElInputNumber
                v-model="configForm.plsl"
                :min="1"
                :max="10000"
                controls-position="right"
                class="w-full" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="重试次数" prop="zdcs"
              ><ElInputNumber
                v-model="configForm.zdcs"
                :min="0"
                :max="100"
                controls-position="right"
                class="w-full" /></ElFormItem
          ></ElCol>
        </ElRow>
        <ElAlert
          type="info"
          :closable="false"
          show-icon
          class="mb-12"
          description="执行周期越小，轮询越频繁（更实时但更耗资源）；重试次数越大，失败后重试更积极（成功率更高但会增加对异常货源的请求压力）。"
        />
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8"
            ><ElFormItem label="排序值" prop="px"
              ><ElInputNumber
                v-model="configForm.px"
                :min="0"
                :max="999999"
                controls-position="right"
                class="w-full" /></ElFormItem
          ></ElCol>
          <ElCol :xs="24" :md="16"
            ><ElFormItem label="扩展参数(JSON)" prop="kzcs"
              ><ElInput
                v-model="configForm.kzcs"
                type="textarea"
                :rows="4"
                placeholder="默认 {}"
                class="w-full" /></ElFormItem
          ></ElCol>
        </ElRow>
      </ElForm>
      <template #footer>
        <ElButton @click="configDialog.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="configDialog.saving" @click="handleSaveConfig">{{
          configDialog.isEdit ? '保存修改' : '确认新增'
        }}</ElButton>
      </template>
    </ElDialog>
    <ElDialog
      v-model="importDialog.visible"
      width="760px"
      title="导入定时任务配置"
      destroy-on-close
    >
      <ElAlert
        type="info"
        show-icon
        :closable="false"
        class="mb-12"
        description="请输入 JSON 数组。每项至少包含 rwbm/rwmc/rwlx，其它字段可选。"
      />
      <ElInput
        v-model="importDialog.jsonText"
        type="textarea"
        :rows="14"
        placeholder='示例：[{"rwbm":"tjddbm","rwmc":"提交订单","rwlx":"tjdd","sfkq":1}]'
      />
      <template #footer>
        <ElButton @click="importDialog.visible = false">取消</ElButton>
        <ElButton type="primary" :loading="importDialog.saving" @click="handleImportConfigs"
          >开始导入</ElButton
        >
      </template>
    </ElDialog>

    <ElDialog v-model="detail.visible" width="1080px" title="任务日志明细" destroy-on-close>
      <div v-loading="detail.loading">
        <div class="detail-meta">
          <ElTag type="info">日志ID：{{ detail.data?.rzid || '-' }}</ElTag>
          <ElTag type="primary">任务：{{ detail.data?.rwmc || '-' }}</ElTag>
          <ElTag :type="statusTagType(detail.data?.zt || '')"
            >状态：{{ statusText(detail.data?.zt || '') }}</ElTag
          >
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
          <ElTableColumn label="执行状态" width="110" align="center"
            ><template #default="{ row }"
              ><ElTag :type="mxStatusTagType(row.mxzt)">{{
                mxStatusText(row.mxzt)
              }}</ElTag></template
            ></ElTableColumn
          >
          <ElTableColumn label="执行信息" min-width="220" show-overflow-tooltip
            ><template #default="{ row }">{{ normalizeLogText(row.nr) }}</template></ElTableColumn
          >
          <ElTableColumn label="状态" min-width="150"
            ><template #default="{ row }"
              ><ElTag
                :class="[
                  'order-status-tag',
                  `order-status-tag--${orderStatusTone(normalizeLogText(row.orderStatus))}`
                ]"
                >{{ normalizeLogText(row.orderStatus) || '-' }}</ElTag
              ></template
            ></ElTableColumn
          >
          <ElTableColumn label="进度" min-width="140"
            ><template #default="{ row }">{{
              normalizeLogText(row.orderProcess) || '-'
            }}</template></ElTableColumn
          >
          <ElTableColumn label="日志" min-width="300"
            ><template #default="{ row }"
              ><div class="mx-remarks">{{
                normalizeLogText(row.orderRemarks) || '-'
              }}</div></template
            ></ElTableColumn
          >
          <ElTableColumn prop="cjsj" label="记录时间" width="170" />
        </ElTable>
        <div class="detail-pager">
          <ElPagination
            background
            layout="prev, pager, next, jumper, ->, total, sizes"
            :total="detail.total"
            :current-page="detail.page"
            :page-size="detail.size"
            :page-sizes="[50, 100, 200, 500]"
            @current-change="handleDetailPageChange"
            @size-change="handleDetailSizeChange"
          />
        </div>
      </div>
      <template #footer><ElButton @click="detail.visible = false">关闭</ElButton></template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { Delete, Download, Plus, Refresh, Upload } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    createDsrwConfig,
    exportDsrwConfigs,
    fetchDsrwQueueStatus,
    fetchDsrwConfigList,
    fetchDsrwLogDetail,
    fetchDsrwLogPage,
    importDsrwConfigs,
    removeDsrwConfigs,
    runDsrwLogCleanup,
    runDsrwTask,
    updateDsrwConfig,
    updateDsrwEnabled,
    type DsrwDlzt,
    type DsrwLogCleanupResult,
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
    dktb: '打卡同步',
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

  const activeTab = ref<'config' | 'detail'>('config')
  const pageLoading = ref(false)
  const taskLoading = ref(false)
  const logLoading = ref(false)
  const cleanupLoading = ref(false)
  const savingRwbm = ref('')
  const pollTimer = ref<number | null>(null)
  const dlztLoading = ref(false)
  const logInitialized = ref(false)
  const selectedIds = ref<number[]>([])
  const configFormRef = ref<FormInstance>()

  const showConfigSearchBar = ref(false)
  const showLogSearchBar = ref(false)

  const pzList = ref<DsrwPzItem[]>([])
  const rzList = ref<DsrwRzItem[]>([])
  const dlzt = reactive<DsrwDlzt>({ tjdl: 0, tbdl: 0, pldl: 0 })
  const configQuery = reactive<{ keyword: string; rwlx: string; sfkq: 0 | 1 | undefined }>({
    keyword: '',
    rwlx: '',
    sfkq: undefined
  })
  const configDialog = reactive({ visible: false, isEdit: false, saving: false })
  const importDialog = reactive({ visible: false, saving: false, jsonText: '[]' })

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
    zxzq: [
      { required: true, type: 'number', min: 1, message: '执行周期必须大于 0', trigger: 'change' }
    ],
    plsl: [
      { required: true, type: 'number', min: 1, message: '批量大小必须大于 0', trigger: 'change' }
    ],
    zdcs: [
      { required: true, type: 'number', min: 0, message: '重试次数不能小于 0', trigger: 'change' }
    ],
    px: [{ required: true, type: 'number', min: 0, message: '排序值不能小于 0', trigger: 'change' }]
  })

  const queryForm = reactive<{ rwbm?: string; rwlx?: string; zt?: string }>({
    rwbm: undefined,
    rwlx: undefined,
    zt: undefined
  })
  const page = reactive({ current: 1, size: 10, total: 0 })
  const configPagination = reactive({ current: 1, size: 10, total: 0 })

  const detail = reactive<{
    visible: boolean
    loading: boolean
    rzid: number
    mxzt: 'all' | 'success' | 'failed' | 'summary'
    page: number
    size: number
    total: number
    data: DsrwRzmxDetail | null
  }>({
    visible: false,
    loading: false,
    rzid: 0,
    mxzt: 'all',
    page: 1,
    size: 100,
    total: 0,
    data: null
  })

  const configColumnChecks = ref<ColumnOption<DsrwPzItem>[]>([
    { type: 'selection', width: 48, align: 'center', disabled: true, checked: true, visible: true },
    {
      prop: 'operation',
      label: '操作',
      width: 150,
      useSlot: true,
      align: 'center',
      disabled: true,
      checked: true,
      visible: true
    },
    {
      prop: 'sfkq',
      label: '开关',
      width: 120,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    { prop: 'rwmc', label: '任务名称', minWidth: 180, useSlot: true, checked: true, visible: true },
    {
      prop: 'rwlx',
      label: '任务类型',
      width: 130,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    { prop: 'rwbm', label: '任务编码', width: 140, align: 'center', checked: true, visible: true },
    {
      prop: 'zxzq',
      label: '执行周期(秒)',
      width: 120,
      align: 'center',
      checked: true,
      visible: true
    },
    { prop: 'plsl', label: '批量大小', width: 110, align: 'center', checked: true, visible: true },
    { prop: 'zdcs', label: '重试次数', width: 110, align: 'center', checked: true, visible: true },
    { prop: 'px', label: '排序值', width: 100, align: 'center', checked: true, visible: true },
    { prop: 'gxsj', label: '更新时间', minWidth: 170, checked: true, visible: true }
  ])

  const logColumnChecks = ref<ColumnOption<DsrwRzItem>[]>([
    {
      prop: 'operation',
      label: '操作',
      width: 80,
      useSlot: true,
      align: 'center',
      disabled: true,
      checked: true,
      visible: true
    },
    { prop: 'id', label: '日志ID', width: 90, align: 'center', checked: true, visible: true },
    { prop: 'rwmc', label: '任务名称', minWidth: 160, useSlot: true, checked: true, visible: true },
    {
      prop: 'rwlx',
      label: '任务类型',
      width: 120,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    { prop: 'rwbm', label: '任务编码', width: 120, align: 'center', checked: true, visible: true },
    {
      prop: 'zt',
      label: '执行状态',
      width: 110,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    {
      prop: 'summary',
      label: '处理/成功/失败',
      width: 150,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    {
      prop: 'queueSummary',
      label: '队列快照',
      width: 150,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    { prop: 'hsms', label: '耗时(ms)', width: 100, align: 'center', checked: true, visible: true },
    {
      prop: 'zxxx',
      label: '执行信息',
      minWidth: 260,
      useSlot: true,
      showOverflowTooltip: true,
      checked: true,
      visible: true
    },
    {
      prop: 'cflx',
      label: '触发方式',
      width: 100,
      useSlot: true,
      align: 'center',
      checked: true,
      visible: true
    },
    { prop: 'cfsj', label: '触发时间', width: 170, checked: true, visible: true },
    { prop: 'jssj', label: '结束时间', width: 170, checked: true, visible: true }
  ])

  const configTableColumns = computed(() =>
    configColumnChecks.value.filter((column) => (column.visible ?? column.checked) !== false)
  )
  const logTableColumns = computed(() =>
    logColumnChecks.value.filter((column) => (column.visible ?? column.checked) !== false)
  )

  const configPageData = computed(() => {
    const start = (configPagination.current - 1) * configPagination.size
    return pzList.value.slice(start, start + configPagination.size)
  })

  const enabledTaskCount = computed(
    () => pzList.value.filter((item) => Number(item.sfkq) === 1).length
  )
  const taskOptions = computed(() =>
    pzList.value.map((item) => ({
      label: `${item.rwmc || taskTypeText(item.rwlx)}（${item.rwbm}）`,
      value: item.rwbm
    }))
  )

  watch(
    () => pzList.value.length,
    (length) => {
      configPagination.total = length
      const totalPage = Math.max(1, Math.ceil(length / configPagination.size))
      if (configPagination.current > totalPage) configPagination.current = totalPage
    },
    { immediate: true }
  )

  const startDlztPolling = () => {
    if (pollTimer.value) {
      window.clearInterval(pollTimer.value)
      pollTimer.value = null
    }
    const interval = document.hidden ? 15000 : 3000
    pollTimer.value = window.setInterval(() => {
      void loadDlzt()
    }, interval)
  }
  const handleVisibilityChange = () => {
    startDlztPolling()
    if (!document.hidden) {
      void loadDlzt()
    }
  }

  onMounted(async () => {
    await Promise.all([loadPz(true), loadDlzt()])
    startDlztPolling()
    document.addEventListener('visibilitychange', handleVisibilityChange)
  })

  onBeforeUnmount(() => {
    if (pollTimer.value) {
      window.clearInterval(pollTimer.value)
      pollTimer.value = null
    }
    document.removeEventListener('visibilitychange', handleVisibilityChange)
  })

  watch(
    () => activeTab.value,
    async (value) => {
      if (value === 'detail' && !logInitialized.value) {
        await loadRz(true)
        logInitialized.value = true
      }
    }
  )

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

  const statusTagType = (zt: string) =>
    zt === 'success'
      ? 'success'
      : zt === 'failed'
        ? 'danger'
        : zt === 'partial'
          ? 'warning'
          : zt === 'running'
            ? 'primary'
            : 'info'
  const mxStatusText = (mxzt?: string) =>
    ({ success: '成功', failed: '失败', skipped: '跳过', summary: '汇总' })[
      String(mxzt || '')
        .trim()
        .toLowerCase()
    ] ||
    mxzt ||
    '-'
  const mxStatusTagType = (mxzt?: string) => {
    const code = String(mxzt || '')
      .trim()
      .toLowerCase()
    if (code === 'success') return 'success'
    if (code === 'failed') return 'danger'
    if (code === 'skipped') return 'warning'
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
      平时刷: 'normal',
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

  const loadPz = async (resetPage: boolean) => {
    if (resetPage) configPagination.current = 1
    taskLoading.value = true
    try {
      const rows = await fetchDsrwConfigList({
        keyword: configQuery.keyword.trim() || undefined,
        rwlx: configQuery.rwlx || undefined,
        sfkq: typeof configQuery.sfkq === 'number' ? configQuery.sfkq : undefined
      })
      pzList.value = Array.isArray(rows) ? rows : []
      selectedIds.value = []
    } catch (error) {
      ElMessage.error(resolveError(error, '加载任务配置失败'))
    } finally {
      taskLoading.value = false
    }
  }

  const loadDlzt = async () => {
    if (dlztLoading.value) return
    dlztLoading.value = true
    try {
      const data = await fetchDsrwQueueStatus()
      dlzt.tjdl = Number(data?.tjdl || 0)
      dlzt.tbdl = Number(data?.tbdl || 0)
      dlzt.pldl = Number(data?.pldl || 0)
    } catch {
      // ignore polling errors
    } finally {
      dlztLoading.value = false
    }
  }

  const loadRz = async (resetPage: boolean) => {
    if (resetPage) page.current = 1
    logLoading.value = true
    try {
      const data = await fetchDsrwLogPage({
        page: page.current,
        size: page.size,
        rwbm: queryForm.rwbm || undefined,
        rwlx: queryForm.rwlx || undefined,
        zt: queryForm.zt || undefined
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
      const tasks: Promise<unknown>[] = [loadPz(true), loadDlzt()]
      if (activeTab.value === 'detail' || logInitialized.value) {
        tasks.push(loadRz(true))
        logInitialized.value = true
      }
      await Promise.all(tasks)
    } finally {
      pageLoading.value = false
    }
  }

  const handleConfigSearch = async () => loadPz(true)
  const handleConfigReset = async () => {
    configQuery.keyword = ''
    configQuery.rwlx = ''
    configQuery.sfkq = undefined
    await loadPz(true)
  }
  const handleConfigPageChange = (value: number) => {
    configPagination.current = value
    selectedIds.value = []
  }
  const handleConfigSizeChange = (value: number) => {
    configPagination.size = value
    configPagination.current = 1
    selectedIds.value = []
  }
  const handleSelectionChange = (rows: DsrwPzItem[]) => {
    selectedIds.value = rows.map((item) => Number(item.id || 0)).filter((id) => id > 0)
  }

  const handleSearch = async () => loadRz(true)
  const handleReset = async () => {
    queryForm.rwbm = undefined
    queryForm.rwlx = undefined
    queryForm.zt = undefined
    await loadRz(true)
  }

  const cleanupResultMessage = (result?: DsrwLogCleanupResult) => {
    const deletedLogs = Number(result?.deletedLogs || 0)
    const deletedDetails = Number(result?.deletedDetails || 0)
    const rounds = Number(result?.rounds || 0)
    return `清理完成：日志 ${deletedLogs} 条，明细 ${deletedDetails} 条，轮次 ${rounds}`
  }

  const handleLogCleanup = async () => {
    if (cleanupLoading.value) return
    cleanupLoading.value = true
    try {
      const result = await runDsrwLogCleanup()
      const reason = String(result?.reason || '').toLowerCase()
      if (reason === 'locked') {
        ElMessage.warning('清理任务正在运行中，请稍后重试')
        return
      }
      if (reason === 'failed') {
        ElMessage.error('清理任务执行失败，请稍后重试')
        return
      }
      ElMessage.success(cleanupResultMessage(result))
      await loadRz(true)
    } catch (error) {
      ElMessage.error(resolveError(error, '执行日志清理失败'))
    } finally {
      cleanupLoading.value = false
    }
  }

  const handleToggle = async (row: DsrwPzItem, sfkq: 0 | 1) => {
    const prev = Number(row.sfkq) === 1 ? 1 : 0
    row.sfkq = sfkq
    savingRwbm.value = row.rwbm
    try {
      await updateDsrwEnabled(row.rwbm, sfkq)
      ElMessage.success(
        `任务「${row.rwmc || taskTypeText(row.rwlx)}」已${sfkq === 1 ? '开启' : '关闭'}`
      )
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
      if (configDialog.isEdit && configForm.id) await updateDsrwConfig(configForm.id, payload)
      else await createDsrwConfig(payload)
      ElMessage.success(configDialog.isEdit ? '配置已更新' : '配置已新增')
      configDialog.visible = false
      await loadPz(false)
    } catch (error) {
      ElMessage.error(resolveError(error, configDialog.isEdit ? '更新配置失败' : '新增配置失败'))
    } finally {
      configDialog.saving = false
    }
  }

  const handleDelete = async (row: DsrwPzItem) => {
    const id = Number(row.id || 0)
    if (!id) return ElMessage.warning('配置ID无效，无法删除')
    try {
      await ElMessageBox.confirm(`确认删除任务「${row.rwmc || row.rwbm}」吗？`, '删除确认', {
        type: 'warning'
      })
      await removeDsrwConfigs([id])
      ElMessage.success('删除成功')
      await loadPz(false)
    } catch (error) {
      if (String((error as Error)?.message || '').includes('cancel')) return
      ElMessage.error(resolveError(error, '删除配置失败'))
    }
  }

  const handleBatchDelete = async () => {
    if (!selectedIds.value.length) return ElMessage.warning('请先选择要删除的配置')
    try {
      await ElMessageBox.confirm(
        `确认删除选中的 ${selectedIds.value.length} 条配置吗？`,
        '批量删除确认',
        { type: 'warning' }
      )
      await removeDsrwConfigs(selectedIds.value)
      ElMessage.success('批量删除成功')
      selectedIds.value = []
      await loadPz(false)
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
    const blob = new Blob([JSON.stringify(payload, null, 2)], {
      type: 'application/json;charset=utf-8'
    })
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
    if (!text) return ElMessage.warning('请输入导入数据')
    let parsed: unknown
    try {
      parsed = JSON.parse(text)
    } catch {
      return ElMessage.error('JSON 格式不正确')
    }
    if (!Array.isArray(parsed)) return ElMessage.warning('导入数据必须是 JSON 数组')
    const rows = parsed.filter(
      (item): item is DsrwPzSavePayload => !!item && typeof item === 'object'
    )
    if (!rows.length) return ElMessage.warning('导入数据为空')

    importDialog.saving = true
    try {
      const result = await importDsrwConfigs(rows)
      ElMessage.success(
        `导入完成：成功 ${Number(result?.success || 0)} 条，失败 ${Number(result?.failed || 0)} 条`
      )
      if (Array.isArray(result?.errors) && result.errors.length > 0)
        ElMessage.warning(`部分失败：${result.errors[0]}`)
      importDialog.visible = false
      await loadPz(true)
    } catch (error) {
      ElMessage.error(resolveError(error, '导入配置失败'))
    } finally {
      importDialog.saving = false
    }
  }

  const handleRun = async (row: DsrwPzItem) => {
    if (!row.rwbm) return ElMessage.warning('任务编码缺失，无法执行')
    try {
      await runDsrwTask(row.rwbm)
      ElMessage.success('已触发手动执行')
      await Promise.all([loadDlzt(), loadRz(true)])
      logInitialized.value = true
      activeTab.value = 'detail'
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
    detail.page = 1
    detail.size = 100
    detail.total = 0
    await loadDetail()
  }

  const handleMxztChange = async (value: string | number) => {
    detail.mxzt = String(value) as 'all' | 'success' | 'failed' | 'summary'
    detail.page = 1
    await loadDetail()
  }

  const handleDetailPageChange = async (value: number) => {
    detail.page = Number(value || 1)
    await loadDetail()
  }
  const handleDetailSizeChange = async (value: number) => {
    detail.size = Number(value || 100)
    detail.page = 1
    await loadDetail()
  }

  const loadDetail = async () => {
    if (!detail.rzid) return
    detail.loading = true
    try {
      detail.data = await fetchDsrwLogDetail(
        detail.rzid,
        detail.mxzt === 'all' ? undefined : detail.mxzt,
        false,
        detail.page,
        detail.size
      )
      detail.total = Number(detail.data?.detailTotal ?? detail.data?.list?.length ?? 0)
      detail.page = Number(detail.data?.detailPage || detail.page || 1)
      detail.size = Number(detail.data?.detailSize || detail.size || 100)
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
  .task-tabs {
    margin-top: 0;
  }
  :deep(.task-tabs .el-tabs__header) {
    margin-bottom: 8px;
  }
  .task-text-desc {
    margin: 6px 0 0;
    color: var(--el-text-color-primary);
    font-size: 13px;
    line-height: 1.7;
  }
  .search-card {
    margin-bottom: 12px;
    :deep(.el-card__body) {
      padding-bottom: 4px;
    }
  }
  .search-form {
    row-gap: 8px;
  }
  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .detail-meta {
    margin-bottom: 12px;
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .detail-pager {
    margin-top: 12px;
    display: flex;
    justify-content: flex-end;
  }
  .mb-12 {
    margin-bottom: 12px;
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
  :deep(.order-status-tag--pending) {
    background: #909399;
  }
  :deep(.order-status-tag--warning) {
    background: #e6a23c;
  }
  :deep(.order-status-tag--info) {
    background: #6b7785;
  }
  :deep(.order-status-tag--running) {
    background: #409eff;
  }
  :deep(.order-status-tag--queue) {
    background: #5b8ff9;
  }
  :deep(.order-status-tag--exam) {
    background: #7a6ff0;
  }
  :deep(.order-status-tag--normal) {
    background: #14b8a6;
  }
  :deep(.order-status-tag--success) {
    background: #67c23a;
  }
  :deep(.order-status-tag--repair) {
    background: #f59e0b;
  }
  :deep(.order-status-tag--priority) {
    background: #6366f1;
  }
  :deep(.order-status-tag--danger) {
    background: #f56c6c;
  }
  :deep(.order-status-tag--cancel) {
    background: #94a3b8;
  }
  :deep(.order-status-tag--pause) {
    background: #64748b;
  }
  :deep(.order-status-tag--refund) {
    background: #0ea5e9;
  }
  :deep(.order-status-tag--default) {
    background: #9ca3af;
  }
</style>
