<template>
  <div class="appui-page flex flex-col gap-4 pb-5" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="art-card-xs search-card">
      <ElForm inline class="query-form">
        <ElFormItem label="项目">
          <ElSelect
            v-model="query.cid"
            class="search-project-select"
            clearable
            placeholder="全部项目"
          >
            <ElOption label="全部项目" value="" />
            <ElOption
              v-for="item in classList"
              :key="String(item.pid)"
              :label="item.name"
              :value="String(item.pid)"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="账号">
          <ElInput v-model.trim="query.user" class="w-220" placeholder="输入账号关键字" clearable />
        </ElFormItem>
        <ElFormItem label="地址">
          <ElInput
            v-model.trim="query.address"
            class="w-260"
            placeholder="输入地址关键字"
            clearable
          />
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton>
            <ElButton :icon="RefreshLeft" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="art-table-card appui-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">AppUI 打卡订单</h3>
          <ElSpace>
            <ElTag type="success" effect="light">总计 {{ pagination.total }} 条</ElTag>
            <ElTag type="warning" effect="light">余额 {{ formatMoney(balance.money) }}</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="appui-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增任务</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无订单数据"
        empty-height="340px"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #account="{ row }">
          <div class="account-cell">
            <div>{{ row.user || '-' }}</div>
            <div class="muted">{{ row.pass || '-' }}</div>
          </div>
        </template>

        <template #progress="{ row }">
          <span>{{ row.process || 0 }} / {{ row.kcid || 0 }}</span>
        </template>

        <template #status="{ row }">
          <ElTag :type="statusTagType(row.status)">
            {{ row.status || '-' }}
          </ElTag>
        </template>

        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable
              icon="ri:file-list-3-line"
              icon-class="bg-primary/12 text-primary"
              @click="handleViewLog(row)"
            />
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable
              icon="ri:add-circle-line"
              icon-class="bg-warning/12 text-warning"
              @click="handleAddDays(row)"
            />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="createDialogVisible"
      title="新增任务"
      width="1080px"
      top="2vh"
      class="order-dialog"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <div class="order-dialog-body">
        <ElForm
          ref="formRef"
          :model="form"
          :rules="formRules"
          label-width="110px"
          class="order-form-grid"
        >
          <ElFormItem label="项目选择" prop="pid" class="full-row">
            <ElSelect
              v-model="form.pid"
              class="task-project-select"
              filterable
              placeholder="请选择项目"
            >
              <ElOption
                v-for="item in classList"
                :key="String(item.pid)"
                :label="`${item.name} (${formatMoney(resolveClassUnitPrice(item))}/天)`"
                :value="String(item.pid)"
              />
            </ElSelect>
          </ElFormItem>

          <ElFormItem label="周期选择" prop="week" class="full-row">
            <ElCheckboxGroup v-model="form.week">
              <ElCheckbox v-for="item in weekOptions" :key="item.value" :label="item.value">
                {{ item.label }}
              </ElCheckbox>
            </ElCheckboxGroup>
          </ElFormItem>

          <ElFormItem label="报表选择" prop="report" class="full-row">
            <ElCheckboxGroup v-model="form.report">
              <ElCheckbox v-for="item in reportOptions" :key="item.value" :label="item.value">
                {{ item.label }}
              </ElCheckbox>
            </ElCheckboxGroup>
          </ElFormItem>

          <ElFormItem label="节假日打卡">
            <ElSwitch v-model="form.is_holidays" active-text="是" inactive-text="否" />
          </ElFormItem>

          <ElFormItem label="打卡时间" class="full-row">
            <ElSpace wrap>
              <span>上班</span>
              <ElTimePicker
                v-model="form.shangban_time"
                value-format="HH:mm"
                format="HH:mm"
                style="width: 140px"
              />
              <span>下班</span>
              <ElTimePicker
                v-model="form.xiaban_time"
                value-format="HH:mm"
                format="HH:mm"
                style="width: 140px"
              />
            </ElSpace>
          </ElFormItem>

          <ElFormItem label="说明" class="full-row">
            <div class="tips-block">
              <div class="tips-line">{{ currentClass?.content || '无项目说明' }}</div>
              <div class="tips-line">建议打卡时间比真实时间提前 2~5 分钟，留出缓冲。</div>
            </div>
          </ElFormItem>

          <ElFormItem v-if="Number(currentClass?.yes_school || 0) === 1" label="学校" prop="school">
            <ElSelect
              v-if="schoolOptions.length > 0"
              v-model="form.school"
              class="school-select"
              filterable
              clearable
              allow-create
              default-first-option
              :loading="schoolLoading"
              placeholder="请选择或输入学校"
            >
              <ElOption
                v-for="school in schoolOptions"
                :key="school"
                :label="school"
                :value="school"
              />
            </ElSelect>
            <ElInput
              v-else
              v-model.trim="form.school"
              class="school-select"
              :disabled="schoolLoading"
              placeholder="学校接口不可用时，请手动输入学校"
            />
          </ElFormItem>

          <ElFormItem label="账号" prop="user">
            <ElInput v-model.trim="form.user" placeholder="请输入账号" />
          </ElFormItem>

          <ElFormItem label="密码" prop="pass">
            <ElInput v-model.trim="form.pass" show-password placeholder="请输入密码" />
          </ElFormItem>

          <ElFormItem label="快捷查询" class="full-row">
            <ElButton type="primary" plain :loading="queryingAccount" @click="handleQueryAccount">
              查询课程信息
            </ElButton>
          </ElFormItem>

          <ElFormItem label="姓名">
            <ElInput v-model.trim="form.userName" placeholder="查询后自动带入，可手动修改" />
          </ElFormItem>

          <ElFormItem label="签到地址" prop="address">
            <ElInput v-model.trim="form.address" placeholder="请输入签到地址" />
          </ElFormItem>

          <ElFormItem label="天数" prop="days1">
            <ElInputNumber v-model="form.days1" :min="1" :step="1" />
          </ElFormItem>

          <ElFormItem label="预计费用" class="full-row">
            <div class="fee-line">
              单价 {{ unitPriceText }}/天，天数 {{ form.days1 }}，预计 {{ estimateFeeText }}
            </div>
          </ElFormItem>
        </ElForm>
      </div>
      <template #footer>
        <ElSpace>
          <ElButton @click="createDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitting" @click="handleCreateSubmit"
            >立即提交</ElButton
          >
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog
      v-model="editDialogVisible"
      title="编辑订单"
      width="900px"
      top="4vh"
      class="edit-dialog"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <ElForm ref="editFormRef" :model="editForm" :rules="editFormRules" label-width="110px">
        <ElFormItem label="周期选择" prop="week">
          <ElCheckboxGroup v-model="editForm.week">
            <ElCheckbox v-for="item in weekOptions" :key="item.value" :label="item.value">
              {{ item.label }}
            </ElCheckbox>
          </ElCheckboxGroup>
        </ElFormItem>

        <ElFormItem label="报表选择" prop="report">
          <ElCheckboxGroup v-model="editForm.report">
            <ElCheckbox v-for="item in reportOptions" :key="item.value" :label="item.value">
              {{ item.label }}
            </ElCheckbox>
          </ElCheckboxGroup>
        </ElFormItem>

        <ElFormItem label="节假日打卡">
          <ElSwitch v-model="editForm.is_holidays" active-text="是" inactive-text="否" />
        </ElFormItem>

        <ElFormItem label="打卡时间">
          <ElSpace wrap>
            <span>上班</span>
            <ElTimePicker
              v-model="editForm.shangban_time"
              value-format="HH:mm"
              format="HH:mm"
              style="width: 140px"
            />
            <span>下班</span>
            <ElTimePicker
              v-model="editForm.xiaban_time"
              value-format="HH:mm"
              format="HH:mm"
              style="width: 140px"
            />
          </ElSpace>
        </ElFormItem>

        <ElFormItem label="密码" prop="pass">
          <ElInput v-model.trim="editForm.pass" show-password />
        </ElFormItem>

        <ElFormItem label="签到地址" prop="kcname">
          <ElInput v-model.trim="editForm.kcname" type="textarea" :rows="3" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElSpace>
          <ElButton @click="editDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="editSubmitting" @click="handleEditSubmit"
            >保存修改</ElButton
          >
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog v-model="logDialogVisible" title="日志列表" width="1120px" top="4vh" destroy-on-close>
      <ElTable :data="logs" border stripe max-height="520" empty-text="暂无日志">
        <ElTableColumn type="index" label="#" width="56" />
        <ElTableColumn label="操作" width="110" fixed="left">
          <template #default="{ row }">
            <ElButton link type="danger" @click="handleResetLog(row)">重置状态</ElButton>
          </template>
        </ElTableColumn>
        <ElTableColumn label="签到状态" min-width="110">
          <template #default="{ row }">
            <ElTag :type="logStatusTagType(row.qd_status)">{{ row.qd_status || '-' }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="qd_time" label="签到时间" min-width="150" />
        <ElTableColumn prop="qd_msg" label="签到返回" min-width="180" show-overflow-tooltip />
        <ElTableColumn label="签退状态" min-width="110">
          <template #default="{ row }">
            <ElTag :type="logStatusTagType(row.qt_status)">{{ row.qt_status || '-' }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="qt_time" label="签退时间" min-width="150" />
        <ElTableColumn prop="qt_msg" label="签退返回" min-width="180" show-overflow-tooltip />
        <ElTableColumn prop="addtime" label="生成时间" min-width="160" />
      </ElTable>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
  import { Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
  import type { ColumnOption } from '@/types/component'
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import {
    addAppuiDays,
    createAppuiOrder,
    fetchAppuiBalance,
    fetchAppuiClassList,
    fetchAppuiListPage,
    fetchAppuiLogs,
    fetchAppuiSchoolList,
    queryAppuiAccount,
    resetAppuiLog,
    updateAppuiOrder,
    type AppuiClassItem,
    type AppuiOrderItem
  } from '@/api/sxdk/appuiapi'

  defineOptions({ name: 'SxdkAppui' })

  interface OrderFormModel {
    pid: string
    school: string
    user: string
    pass: string
    userName: string
    address: string
    days1: number
    week: number[]
    report: number[]
    is_holidays: boolean
    shangban_time: string
    xiaban_time: string
  }

  interface EditFormModel {
    id: number
    pass: string
    kcname: string
    week: number[]
    report: number[]
    is_holidays: boolean
    shangban_time: string
    xiaban_time: string
  }

  interface AppuiLogRow {
    id?: number
    oid?: string | number
    qd_status?: string
    qd_time?: string
    qd_msg?: string
    qt_status?: string
    qt_time?: string
    qt_msg?: string
    addtime?: string
    [key: string]: any
  }

  const weekOptions = [
    { label: '周一', value: 1 },
    { label: '周二', value: 2 },
    { label: '周三', value: 3 },
    { label: '周四', value: 4 },
    { label: '周五', value: 5 },
    { label: '周六', value: 6 },
    { label: '周日', value: 7 }
  ]

  const reportOptions = [
    { label: '日报', value: 1 },
    { label: '周报', value: 2 },
    { label: '月报', value: 3 }
  ]

  const loading = ref(false)
  const submitting = ref(false)
  const editSubmitting = ref(false)
  const queryingAccount = ref(false)
  const schoolLoading = ref(false)
  const showSearchBar = ref(false)
  const createDialogVisible = ref(false)
  const editDialogVisible = ref(false)
  const logDialogVisible = ref(false)
  const formRef = ref<FormInstance>()
  const editFormRef = ref<FormInstance>()
  const list = ref<AppuiOrderItem[]>([])
  const classList = ref<AppuiClassItem[]>([])
  const schoolOptions = ref<string[]>([])
  const logs = ref<AppuiLogRow[]>([])
  const currentLogOrder = ref<AppuiOrderItem | null>(null)
  const classFactor = ref(5)
  const TIME_TEXT_REG = /^([01]\d|2[0-3]):[0-5]\d$/

  const balance = reactive({
    money: 0,
    addprice: 1,
    factor: 5
  })

  const query = reactive({
    cid: '',
    user: '',
    address: ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const paginationOptions = {
    pageSizes: [10, 20, 50, 100, 200],
    align: 'center' as const,
    layout: 'sizes, prev, pager, next, jumper',
    background: true,
    pagerCount: 7
  }

  const columnChecks = ref<ColumnOption<AppuiOrderItem>[]>([
    {
      prop: 'operation',
      label: '操作',
      width: 140,
      useSlot: true,
      align: 'center',
      fixed: 'left',
      disabled: true
    },
    { type: 'globalIndex', label: '#', width: 64, align: 'center', disabled: true },
    { prop: 'uid', label: 'UID', width: 90, align: 'center' },
    { prop: 'ptname', label: '业务', minWidth: 130, showOverflowTooltip: true },
    { prop: 'name', label: '姓名', width: 110, showOverflowTooltip: true },
    { prop: 'account', label: '账号信息', minWidth: 160, useSlot: true },
    { prop: 'progress', label: '余/总天数', width: 120, useSlot: true, align: 'center' },
    { prop: 'status', label: '订单状态', width: 110, useSlot: true, align: 'center' },
    { prop: 'kcname', label: '签到地址', minWidth: 220, showOverflowTooltip: true },
    { prop: 'addtime', label: '创建时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  function createEmptyForm(): OrderFormModel {
    return {
      pid: '',
      school: '',
      user: '',
      pass: '',
      userName: '',
      address: '',
      days1: 1,
      week: [1, 2, 3, 4, 5, 6, 7],
      report: [1, 2, 3],
      is_holidays: true,
      shangban_time: '07:30',
      xiaban_time: '18:10'
    }
  }

  const form = reactive<OrderFormModel>(createEmptyForm())

  function createEmptyEditForm(): EditFormModel {
    return {
      id: 0,
      pass: '',
      kcname: '',
      week: [1, 2, 3, 4, 5, 6, 7],
      report: [1, 2, 3],
      is_holidays: true,
      shangban_time: '07:30',
      xiaban_time: '18:10'
    }
  }

  const editForm = reactive<EditFormModel>(createEmptyEditForm())

  const formRules: FormRules<OrderFormModel> = {
    pid: [{ required: true, message: '请选择项目', trigger: 'change' }],
    user: [{ required: true, message: '请输入账号', trigger: 'blur' }],
    pass: [{ required: true, message: '请输入密码', trigger: 'blur' }],
    address: [{ required: true, message: '请输入签到地址', trigger: 'blur' }]
  }

  const editFormRules: FormRules<EditFormModel> = {
    pass: [{ required: true, message: '请输入密码', trigger: 'blur' }],
    kcname: [{ required: true, message: '请输入签到地址', trigger: 'blur' }]
  }

  const currentClass = computed(() =>
    classList.value.find((item) => String(item.pid) === String(form.pid))
  )

  const priceFactor = computed(() => {
    const n1 = Number(balance.factor || 0)
    if (Number.isFinite(n1) && n1 > 0) return n1
    const n2 = Number(classFactor.value || 0)
    return Number.isFinite(n2) && n2 > 0 ? n2 : 5
  })

  const unitPrice = computed(() => resolveClassUnitPrice(currentClass.value))
  const unitPriceText = computed(() => formatMoney(unitPrice.value))
  const estimateFeeText = computed(() => formatMoney(unitPrice.value * Number(form.days1 || 0)))

  function resolveClassUnitPrice(item?: AppuiClassItem) {
    if (!item) return 0
    const direct = Number(item.unitPrice)
    if (Number.isFinite(direct) && direct >= 0) return direct
    const source = Number(item.price || 0)
    return Number.isFinite(source) ? source * priceFactor.value : 0
  }

  function statusTagType(status: unknown) {
    const text = String(status || '')
      .trim()
      .toLowerCase()
    if (!text) return 'info'
    if (text.includes('异常') || text.includes('失败') || text.includes('error')) return 'danger'
    if (text.includes('暂停') || text.includes('停')) return 'warning'
    if (
      text.includes('执行') ||
      text.includes('运行') ||
      text.includes('成功') ||
      text.includes('已签')
    )
      return 'success'
    return 'info'
  }

  function logStatusTagType(status: unknown) {
    const text = String(status || '').trim()
    if (text === '待签') return 'info'
    if (text === '已签') return 'success'
    if (text === '异常') return 'danger'
    return 'warning'
  }

  function formatMoney(value: unknown) {
    const n = Number(value || 0)
    if (!Number.isFinite(n)) return '0.00'
    return n.toFixed(2)
  }

  function parseNumberArray(source: unknown) {
    if (Array.isArray(source)) {
      return source
        .map((item) => Number(item))
        .filter((item) => Number.isFinite(item))
        .map((item) => Number(item))
    }
    const text = String(source || '').trim()
    if (!text) return [] as number[]
    return text
      .split(',')
      .map((item) => Number(item.trim()))
      .filter((item) => Number.isFinite(item))
      .map((item) => Number(item))
  }

  function toRecord(source: unknown) {
    return source && typeof source === 'object' ? (source as Record<string, any>) : {}
  }

  function normalizeSchoolName(source: unknown) {
    if (source == null) return ''
    if (typeof source === 'string') return source.trim()
    if (typeof source === 'number') return String(source)
    if (typeof source === 'object') {
      const row = source as Record<string, any>
      return String(row.school || row.name || row.title || row.label || row.value || '').trim()
    }
    return ''
  }

  function parseSchoolOptions(source: unknown) {
    if (!Array.isArray(source)) return [] as string[]
    const set = new Set<string>()
    source.forEach((item) => {
      const school = normalizeSchoolName(item)
      if (school) set.add(school)
    })
    return Array.from(set)
  }

  async function loadSchoolOptions(pid: string) {
    if (!pid) {
      schoolOptions.value = []
      return
    }
    schoolLoading.value = true
    try {
      const data = await fetchAppuiSchoolList(pid)
      schoolOptions.value = parseSchoolOptions(data?.list)
      if (
        schoolOptions.value.length === 0 &&
        String(data?.msg || '')
          .toLowerCase()
          .includes('unavailable')
      ) {
        ElMessage.warning('学校列表接口暂不可用，请手动输入学校')
      }
    } catch {
      schoolOptions.value = []
      ElMessage.warning('学校列表接口请求失败，请手动输入学校')
    } finally {
      schoolLoading.value = false
    }
  }

  function isValidTimeText(source: unknown) {
    return TIME_TEXT_REG.test(String(source || '').trim())
  }

  function ensureClockText(shangbanTime: string, xiabanTime: string) {
    if (!isValidTimeText(shangbanTime) || !isValidTimeText(xiabanTime)) {
      ElMessage.warning('上班/下班时间格式必须为 HH:mm，例如 06:30')
      return false
    }
    return true
  }

  async function loadClassList() {
    const data = await fetchAppuiClassList()
    const rows = Array.isArray(data?.list) ? data.list : []
    classList.value = rows.map((item: Record<string, any>) => ({
      ...item,
      pid: String(item.pid || ''),
      name: String(item.name || ''),
      price: Number(item.price || 0),
      unitPrice: Number(item.unitPrice || 0)
    }))
    classFactor.value = Number(data?.factor || classFactor.value || 5)
    if (!form.pid && classList.value.length > 0) {
      form.pid = String(classList.value[0].pid || '')
    }
  }

  async function loadBalance() {
    const data = await fetchAppuiBalance()
    balance.money = Number(data?.money || 0)
    balance.addprice = Number(data?.addprice || 1)
    balance.factor = Number(data?.factor || classFactor.value || 5)
  }

  async function fetchList() {
    loading.value = true
    try {
      const cid = query.cid ? `9000${query.cid}` : '9000'
      const data = await fetchAppuiListPage({
        page: pagination.current,
        size: pagination.size,
        cid,
        user: query.user,
        address: query.address
      })
      list.value = Array.isArray(data.list) ? data.list : []
      pagination.total = Number(data.total || 0)
      pagination.current = Number(data.page || pagination.current || 1)
      pagination.size = Number(data.size || pagination.size || 10)
    } finally {
      loading.value = false
    }
  }

  function handleSearch() {
    pagination.current = 1
    fetchList()
  }

  function handleReset() {
    query.cid = ''
    query.user = ''
    query.address = ''
    pagination.current = 1
    fetchList()
  }

  function handleRefresh() {
    fetchList()
  }

  function handleCurrentChange(page: number) {
    pagination.current = page
    fetchList()
  }

  function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    fetchList()
  }

  function openCreateDialog() {
    Object.assign(form, createEmptyForm())
    if (classList.value.length > 0) {
      form.pid = String(classList.value[0].pid || '')
    }
    createDialogVisible.value = true
  }

  async function handleQueryAccount() {
    if (!form.pid || !form.user || !form.pass) {
      ElMessage.warning('请先选择项目并填写账号密码')
      return
    }
    if (Number(currentClass.value?.yes_school || 0) === 1 && !form.school.trim()) {
      ElMessage.warning('该项目需要填写学校')
      return
    }
    queryingAccount.value = true
    try {
      const data = await queryAppuiAccount({
        pid: form.pid,
        school: form.school,
        user: form.user,
        pass: form.pass
      })
      const primary = toRecord(data?.data)
      const raw = toRecord(data?.raw)
      const source = Object.keys(primary).length > 0 ? primary : raw
      const userName = String(source.userName || source.name || form.userName || '').trim()
      const address = String(source.address || source.kcname || form.address || '').trim()
      if (userName) form.userName = userName
      if (address) form.address = address
      ElMessage.success(data?.msg || '查询成功')
    } finally {
      queryingAccount.value = false
    }
  }

  async function handleCreateSubmit() {
    if (!formRef.value) return
    await formRef.value.validate()
    if (Number(form.days1 || 0) < 1) {
      ElMessage.warning('下单天数必须大于 0')
      return
    }
    if (Number(currentClass.value?.yes_school || 0) === 1 && !form.school.trim()) {
      ElMessage.warning('该项目需要填写学校')
      return
    }
    if (!ensureClockText(form.shangban_time, form.xiaban_time)) {
      return
    }

    submitting.value = true
    try {
      await createAppuiOrder({
        ...form,
        name: currentClass.value?.name || ''
      })
      ElMessage.success('提交成功')
      createDialogVisible.value = false
      await Promise.all([fetchList(), loadBalance()])
    } finally {
      submitting.value = false
    }
  }

  function openEditDialog(row: AppuiOrderItem) {
    Object.assign(editForm, createEmptyEditForm(), {
      id: Number(row.id || row.oid || 0),
      pass: String(row.pass || ''),
      kcname: String(row.kcname || ''),
      week: parseNumberArray(row.weekList && row.weekList.length > 0 ? row.weekList : row.week),
      report: parseNumberArray(
        row.reportList && row.reportList.length > 0 ? row.reportList : row.report
      ),
      is_holidays: Boolean(row.is_holidays),
      shangban_time: String(row.shangban_time || '07:30'),
      xiaban_time: String(row.xiaban_time || '18:10')
    })
    if (editForm.week.length === 0) editForm.week = [1, 2, 3, 4, 5, 6, 7]
    if (editForm.report.length === 0) editForm.report = [1, 2, 3]
    editDialogVisible.value = true
  }

  async function handleEditSubmit() {
    if (!editFormRef.value) return
    await editFormRef.value.validate()
    if (!editForm.id) {
      ElMessage.warning('订单ID无效，无法提交')
      return
    }
    if (!ensureClockText(editForm.shangban_time, editForm.xiaban_time)) {
      return
    }

    editSubmitting.value = true
    try {
      await updateAppuiOrder({ ...editForm })
      ElMessage.success('修改成功')
      editDialogVisible.value = false
      await fetchList()
    } finally {
      editSubmitting.value = false
    }
  }

  async function handleViewLog(row: AppuiOrderItem) {
    currentLogOrder.value = row
    const data = await fetchAppuiLogs({
      id: Number(row.id || row.oid || 0),
      yid: String(row.yid || '')
    })
    logs.value = Array.isArray(data?.rows) ? data.rows : []
    logDialogVisible.value = true
  }

  async function handleResetLog(logRow: AppuiLogRow) {
    const logId = Number(logRow?.oid || logRow?.id || 0)
    if (!logId) {
      ElMessage.warning('日志ID无效，无法重置')
      return
    }
    await ElMessageBox.confirm('将重置今日打卡状态并重新打卡，是否继续？', '温馨提示', {
      type: 'warning'
    })
    await resetAppuiLog(logId)
    ElMessage.success('重置成功')
    if (currentLogOrder.value) {
      await handleViewLog(currentLogOrder.value)
    }
  }

  async function handleAddDays(row: AppuiOrderItem) {
    const id = Number(row.id || row.oid || 0)
    if (!id) {
      ElMessage.warning('订单ID无效')
      return
    }
    const { value } = await ElMessageBox.prompt(`为账号 ${row.user || ''} 增加天数`, '加天数', {
      inputPattern: /^[1-9]\d*$/,
      inputErrorMessage: '请输入正整数'
    })
    const days = Number(value || 0)
    if (!Number.isFinite(days) || days < 1) {
      ElMessage.warning('请输入正确的天数')
      return
    }
    await addAppuiDays(id, days)
    ElMessage.success('加天数成功')
    await Promise.all([fetchList(), loadBalance()])
  }

  watch(
    () => form.pid,
    async (pid) => {
      const selected = classList.value.find((item) => String(item.pid) === String(pid))
      const needSchool = Number(selected?.yes_school || 0) === 1
      if (!needSchool) {
        schoolOptions.value = []
        form.school = ''
        return
      }
      await loadSchoolOptions(String(pid || ''))
    }
  )

  onMounted(async () => {
    loading.value = true
    try {
      await Promise.all([loadClassList(), loadBalance()])
      await fetchList()
    } finally {
      loading.value = false
    }
  })
</script>

<style scoped lang="scss">
  .appui-page {
    .search-card {
      border-radius: 12px;
    }

    .search-project-select {
      width: 380px;
    }

    .table-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      flex-wrap: wrap;
    }

    .table-title {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: var(--el-text-color-primary);
    }

    .account-cell {
      line-height: 1.4;
    }

    .muted {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }

    .operation-group {
      display: inline-flex;
      align-items: center;
      gap: 6px;
    }

    .order-dialog-body {
      max-height: calc(90vh - 180px);
      overflow: auto;
      padding-right: 8px;
    }

    .order-form-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 0 16px;
    }

    .order-form-grid :deep(.full-row) {
      grid-column: 1 / -1;
    }

    .task-project-select {
      width: 100%;
    }

    .school-select {
      width: 100%;
    }

    .tips-block {
      display: flex;
      flex-direction: column;
      gap: 4px;
      color: var(--el-text-color-regular);
      font-size: 13px;
      line-height: 1.5;
    }

    .tips-line:first-child {
      color: var(--el-color-danger);
    }

    .fee-line {
      color: var(--el-color-primary);
      font-weight: 600;
    }

    @media (max-width: 900px) {
      .search-project-select {
        width: 100%;
      }

      .order-form-grid {
        grid-template-columns: 1fr;
      }
    }
  }
</style>
