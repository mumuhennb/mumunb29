<template>
  <div class="baitan-page flex flex-col gap-4 pb-5" v-loading="loading">
    <ElCard v-if="noticeText" shadow="never" class="notice-card">
      <div class="notice">{{ noticeText }}</div>
    </ElCard>

    <ElCard v-show="showSearchBar" shadow="never" class="art-card-xs search-card">
      <ElForm inline class="query-form">
        <ElFormItem label="条件">
          <ElSelect v-model="query.search" class="w-140">
            <ElOption label="账号" value="userName" />
            <ElOption label="姓名" value="nikeName" />
            <ElOption label="平台" value="type" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElInput v-model.trim="query.keyword" placeholder="请输入关键词" class="w-260" clearable />
        </ElFormItem>
        <ElFormItem>
          <ElSpace>
            <ElButton type="primary" :icon="Search" @click="handleSearch">搜索</ElButton>
            <ElButton :icon="RefreshLeft" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="art-table-card baitan-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">摆摊订单</h3>
          <ElSpace>
            <ElTag type="success" effect="light">总计 {{ pagination.total }} 条</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="baitan-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">提交订单</ElButton>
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
        <template #type="{ row }">
          <ElTag type="info" effect="plain">{{ getPlatformLabel(row.type) }}</ElTag>
        </template>

        <template #week="{ row }">
          <span>{{ formatWeekValue(row.week || row.weeks) }}</span>
        </template>

        <template #report="{ row }">
          <span>{{ formatReportValue(row.report) }}</span>
        </template>

        <template #status="{ row }">
          <ElTag :type="String(row.status || '0') === '0' ? 'success' : 'danger'">
            {{ String(row.status || '0') === '0' ? '运行中' : '异常' }}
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
            <ArtButtonTable
              icon="ri:search-eye-line"
              icon-class="bg-info/12 text-info"
              @click="handleQuerySource(row)"
            />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑订单' : '添加订单'"
      width="860px"
      class="order-dialog"
      align-center
      destroy-on-close
      :close-on-click-modal="false"
    >
      <div class="order-dialog-body">
        <ElForm ref="formRef" :model="form" :rules="rules" label-width="110px">
          <ElFormItem label="平台" prop="type">
            <ElSelect v-model="form.type" class="w-full" :disabled="isEdit" filterable>
              <ElOption
                v-for="item in platformDisplayOptions"
                :key="item.value"
                :label="item.displayLabel"
                :value="item.value"
              />
            </ElSelect>
          </ElFormItem>

          <ElFormItem v-if="!isEdit" label="到期时间" prop="endDate">
            <ElDatePicker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
          </ElFormItem>

          <ElFormItem label="账号" prop="userName">
            <ElInput v-model.trim="form.userName" :disabled="isEdit" />
          </ElFormItem>

          <ElFormItem label="密码" prop="passWord">
            <ElInput v-model.trim="form.passWord" show-password />
          </ElFormItem>

          <ElFormItem v-if="!isEdit" label="快捷操作">
            <ElButton @click="handleSearchPhoneInfo" :loading="phoneInfoLoading" :disabled="!form.userName || !form.passWord">
              获取打卡信息
            </ElButton>
            <span class="tips">可先自动拉取详细信息，再补充修改</span>
          </ElFormItem>

          <ElCollapse v-model="advancedPanels" class="advanced-collapse">
            <ElCollapseItem name="advanced">
              <template #title>
                <span class="advanced-title">展开更多信息（可继续填写和修改）</span>
              </template>

              <ElFormItem v-if="needSchoolSelect" label="学校编码" prop="sid">
                <ElSelect v-model="form.sid" class="w-full" filterable placeholder="输入关键词搜索学校">
                  <ElOption v-for="item in schoolOptions" :key="item.id" :label="item.name" :value="item.id" />
                </ElSelect>
              </ElFormItem>

              <ElFormItem label="姓名" prop="nikeName">
                <ElInput v-model.trim="form.nikeName" />
              </ElFormItem>
              <ElFormItem label="岗位名称" prop="prof">
                <ElInput v-model.trim="form.prof" />
              </ElFormItem>
              <ElFormItem label="省" prop="province">
                <ElInput v-model.trim="form.province" />
              </ElFormItem>
              <ElFormItem label="市" prop="market">
                <ElInput v-model.trim="form.market" />
              </ElFormItem>
              <ElFormItem label="区/县" prop="zone">
                <ElInput v-model.trim="form.zone" />
              </ElFormItem>
              <ElFormItem label="打卡地址" prop="address">
                <ElInput v-model.trim="form.address" />
              </ElFormItem>
              <ElFormItem label="公司名称" prop="name">
                <ElInput v-model.trim="form.name" />
              </ElFormItem>
              <ElFormItem label="经度" prop="lon">
                <ElInput v-model.trim="form.lon" placeholder="例如 108.01111" />
              </ElFormItem>
              <ElFormItem label="纬度" prop="lat">
                <ElInput v-model.trim="form.lat" placeholder="例如 34.01111" />
              </ElFormItem>
              <ElFormItem label="上班时间" prop="startTime">
                <ElTimePicker v-model="form.startTime" value-format="HH:mm" format="HH:mm" class="w-full" />
              </ElFormItem>
              <ElFormItem label="下班时间" prop="endTime">
                <ElTimePicker v-model="form.endTime" value-format="HH:mm" format="HH:mm" class="w-full" />
              </ElFormItem>
              <ElFormItem label="周报提交日" prop="weekNum">
                <ElInputNumber v-model="form.weekNum" :min="1" :max="7" />
              </ElFormItem>
              <ElFormItem label="月报提交日" prop="monthNum">
                <ElInputNumber v-model="form.monthNum" :min="1" :max="28" />
              </ElFormItem>
              <ElFormItem label="节假日打卡" prop="km">
                <ElRadioGroup v-model="form.km">
                  <ElRadio :label="0">不打卡</ElRadio>
                  <ElRadio :label="1">打卡</ElRadio>
                </ElRadioGroup>
              </ElFormItem>
            </ElCollapseItem>
          </ElCollapse>

          <ElFormItem label="打卡周期" prop="weeks">
            <ElCheckboxGroup v-model="form.weeks">
              <ElCheckbox :label="1">周一</ElCheckbox>
              <ElCheckbox :label="2">周二</ElCheckbox>
              <ElCheckbox :label="3">周三</ElCheckbox>
              <ElCheckbox :label="4">周四</ElCheckbox>
              <ElCheckbox :label="5">周五</ElCheckbox>
              <ElCheckbox :label="6">周六</ElCheckbox>
              <ElCheckbox :label="7">周日</ElCheckbox>
            </ElCheckboxGroup>
          </ElFormItem>

          <ElFormItem label="报告类型" prop="report">
            <ElCheckboxGroup v-model="form.report">
              <ElCheckbox :label="3">日报</ElCheckbox>
              <ElCheckbox :label="4">周报</ElCheckbox>
              <ElCheckbox :label="5">月报</ElCheckbox>
            </ElCheckboxGroup>
          </ElFormItem>

          <ElFormItem label="费用">
            <div class="fee-line">
              <span>单价 {{ unitPriceText }}/天，{{ estimateDaysNumber }} 天，预估费用 {{ estimateFeeText }}</span>
            </div>
          </ElFormItem>
        </ElForm>
      </div>

      <template #footer>
        <ElSpace>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitting" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '提交订单' }}
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog v-model="logDialogVisible" title="执行日志" width="900px" destroy-on-close>
      <ElTable :data="logs" border stripe max-height="520">
        <ElTableColumn type="index" label="#" width="56" />
        <ElTableColumn label="任务类型" min-width="100">
          <template #default="{ row }">{{ getLogWorkType(row.workType || row.work_type) }}</template>
        </ElTableColumn>
        <ElTableColumn prop="nikeName" label="姓名" min-width="100" />
        <ElTableColumn prop="userName" label="账号" min-width="120" />
        <ElTableColumn label="状态" width="90">
          <template #default="{ row }">
            <ElTag :type="String(row.status) === '0' ? 'success' : 'danger'">
              {{ String(row.status) === '0' ? '成功' : '失败' }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="content" label="内容" min-width="280" />
        <ElTableColumn prop="createTime" label="时间" min-width="170" />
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
    addBaitanDays,
    createBaitanOrder,
    deleteBaitanOrder,
    fetchBaitanDetail,
    fetchBaitanList,
    fetchBaitanLogs,
    fetchBaitanNotice,
    fetchBaitanPrice,
    fetchBaitanSourceOrder,
    searchBaitanPhoneInfo,
    updateBaitanOrder,
    type BaitanOrderItem
  } from '@/api/sxdk/baitanapi'
  import { getSchoolOptionsByType, platformOptions } from './constants/platform-school'

  defineOptions({ name: 'SxdkBaitan' })

  interface OrderFormModel {
    id?: number
    type: string
    sid: string
    endDate: string
    userName: string
    passWord: string
    nikeName: string
    prof: string
    province: string
    market: string
    zone: string
    address: string
    name: string
    lon: string
    lat: string
    startTime: string
    endTime: string
    weeks: number[]
    report: number[]
    weekNum: number
    monthNum: number
    km: number
    version: string
  }

  const loading = ref(false)
  const submitting = ref(false)
  const phoneInfoLoading = ref(false)
  const platformPriceLoading = ref(false)
  const showSearchBar = ref(true)
  const list = ref<BaitanOrderItem[]>([])
  const logs = ref<Record<string, any>[]>([])
  const noticeText = ref('')
  const advancedPanels = ref<string[]>([])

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

  const query = reactive({
    keyword: '',
    search: 'userName'
  })

  const dialogVisible = ref(false)
  const logDialogVisible = ref(false)
  const isEdit = ref(false)
  const formRef = ref<FormInstance>()
  const platformUnitPriceMap = ref<Record<string, number>>({})

  const columnChecks = ref<ColumnOption<BaitanOrderItem>[]>([
    {
      prop: 'operation',
      label: '操作',
      width: 220,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { type: 'globalIndex', label: '#', width: 64, align: 'center', disabled: true },
    { prop: 'type', label: '平台', minWidth: 150, useSlot: true, align: 'center' },
    { prop: 'userName', label: '账号', minWidth: 140, showOverflowTooltip: true },
    { prop: 'nikeName', label: '姓名', minWidth: 100, showOverflowTooltip: true },
    { prop: 'week', label: '打卡周期', minWidth: 130, useSlot: true, align: 'center' },
    { prop: 'report', label: '报告类型', minWidth: 130, useSlot: true, align: 'center' },
    { prop: 'passWord', label: '密码', minWidth: 120, showOverflowTooltip: true },
    { prop: 'endDate', label: '到期时间', minWidth: 165, align: 'center' },
    { prop: 'createTime', label: '创建时间', minWidth: 165, align: 'center' },
    { prop: 'status', label: '状态', width: 90, useSlot: true, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  function createEmptyForm(): OrderFormModel {
    return {
      type: '1',
      sid: '',
      endDate: '',
      userName: '',
      passWord: '',
      nikeName: '',
      prof: '',
      province: '',
      market: '',
      zone: '',
      address: '',
      name: '',
      lon: '',
      lat: '',
      startTime: '',
      endTime: '',
      weeks: [1, 2, 3, 4, 5],
      report: [3, 4, 5],
      weekNum: 6,
      monthNum: 25,
      km: 1,
      version: ''
    }
  }

  const form = reactive<OrderFormModel>(createEmptyForm())

  const needSchoolSelect = computed(() => ['5', '8', '10', '11', '13', '17'].includes(form.type))
  const schoolOptions = computed(() => getSchoolOptionsByType(form.type))

  const estimateDaysNumber = computed(() => {
    if (isEdit.value || !form.endDate) return 0
    const now = Date.now()
    const end = new Date(form.endDate).getTime()
    if (!Number.isFinite(end)) return 0
    const days = Math.ceil((end - now) / (24 * 60 * 60 * 1000))
    return days > 0 ? days : 0
  })

  const estimateFee = ref('0.00')

  const selectedUnitPrice = computed(() => {
    const value = Number(platformUnitPriceMap.value[form.type] ?? 1)
    return Number.isFinite(value) && value > 0 ? value : 1
  })

  const unitPriceText = computed(() => formatCurrency(selectedUnitPrice.value))
  const estimateFeeText = computed(() => formatCurrency(Number(estimateFee.value || 0)))

  const platformDisplayOptions = computed(() =>
    platformOptions.map((item) => {
      const unitPrice = platformUnitPriceMap.value[item.value] ?? 1
      return {
        ...item,
        displayLabel: `${item.label}（${formatPoints(unitPrice)}积分/天）`
      }
    })
  )

  const rules: FormRules<OrderFormModel> = {
    type: [{ required: true, message: '请选择平台', trigger: 'change' }],
    endDate: [{ required: true, message: '请选择到期时间', trigger: 'change' }],
    userName: [{ required: true, message: '请输入账号', trigger: 'blur' }],
    passWord: [{ required: true, message: '请输入密码', trigger: 'blur' }],
    nikeName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
    prof: [{ required: true, message: '请输入岗位名称', trigger: 'blur' }],
    address: [{ required: true, message: '请输入打卡地址', trigger: 'blur' }],
    lon: [
      { required: true, message: '请输入经度', trigger: 'blur' },
      { pattern: /^-?\d+(\.\d{1,8})?$/, message: '经度格式错误', trigger: 'blur' }
    ],
    lat: [
      { required: true, message: '请输入纬度', trigger: 'blur' },
      { pattern: /^-?\d+(\.\d{1,8})?$/, message: '纬度格式错误', trigger: 'blur' }
    ],
    startTime: [{ required: true, message: '请选择上班时间', trigger: 'change' }],
    endTime: [{ required: true, message: '请选择下班时间', trigger: 'change' }],
    weeks: [{ type: 'array', required: true, message: '请选择打卡周期', trigger: 'change' }],
    report: [{ type: 'array', required: true, message: '请选择报告类型', trigger: 'change' }],
    weekNum: [{ type: 'number', required: true, message: '请输入周报提交日', trigger: 'change' }],
    monthNum: [{ type: 'number', required: true, message: '请输入月报提交日', trigger: 'change' }]
  }

  function toNumber(value: unknown, fallback = Number.NaN) {
    const num = Number(value)
    return Number.isFinite(num) ? num : fallback
  }

  function extractPricePayload(source: any) {
    if (source && typeof source === 'object' && source.data && typeof source.data === 'object') {
      return source.data
    }
    return source || {}
  }

  function parseUnitPrice(source: any, days = 1) {
    const payload = extractPricePayload(source)
    const direct = toNumber(payload?.unitPrice ?? payload?.dayPrice ?? payload?.pricePerDay, Number.NaN)
    if (Number.isFinite(direct) && direct > 0) return direct
    const total = toNumber(payload?.totalPrice ?? payload?.total ?? payload?.price ?? payload?.amount, Number.NaN)
    if (Number.isFinite(total) && total >= 0) {
      return days > 0 ? total / days : total
    }
    return 1
  }

  function parseTotalPrice(source: any, days: number) {
    const payload = extractPricePayload(source)
    const total = toNumber(payload?.totalPrice ?? payload?.total ?? payload?.price ?? payload?.amount, Number.NaN)
    if (Number.isFinite(total) && total >= 0) return total
    return parseUnitPrice(source, days) * Math.max(days, 0)
  }

  function formatCurrency(value: number) {
    const normalized = Number.isFinite(value) ? value : 0
    return `¥${normalized.toFixed(2)}`
  }

  function formatPoints(value: number) {
    const normalized = Number.isFinite(value) ? value : 0
    return Number.isInteger(normalized) ? String(normalized) : normalized.toFixed(2).replace(/\.?0+$/, '')
  }

  function formatWeekValue(raw: unknown) {
    const weekMap: Record<number, string> = {
      1: '周一',
      2: '周二',
      3: '周三',
      4: '周四',
      5: '周五',
      6: '周六',
      7: '周日'
    }
    const values = Array.isArray(raw)
      ? raw
      : String(raw || '')
          .split(',')
          .map((item) => item.trim())
          .filter(Boolean)
    const labels = values
      .map((item) => weekMap[Number(item)])
      .filter(Boolean)
    return labels.length > 0 ? labels.join('、') : '-'
  }

  function formatReportValue(raw: unknown) {
    const reportMap: Record<number, string> = {
      3: '日报',
      4: '周报',
      5: '月报'
    }
    const values = Array.isArray(raw)
      ? raw
      : String(raw || '')
          .split(',')
          .map((item) => item.trim())
          .filter(Boolean)
    const labels = values
      .map((item) => reportMap[Number(item)])
      .filter(Boolean)
    return labels.length > 0 ? labels.join('、') : '-'
  }

  async function loadPlatformUnitPrices(force = false) {
    if (platformPriceLoading.value) return
    if (
      !force &&
      platformOptions.length > 0 &&
      platformOptions.every((item) => platformUnitPriceMap.value[item.value] != null)
    ) {
      return
    }
    platformPriceLoading.value = true
    try {
      const results = await Promise.allSettled(
        platformOptions.map(async (item) => {
          const ret = await fetchBaitanPrice(item.value, 1)
          return {
            type: item.value,
            unitPrice: parseUnitPrice(ret, 1)
          }
        })
      )
      const next = { ...platformUnitPriceMap.value }
      results.forEach((item, index) => {
        const type = platformOptions[index]?.value
        if (!type) return
        if (item.status === 'fulfilled') {
          next[type] = item.value.unitPrice
        } else if (next[type] == null) {
          next[type] = 1
        }
      })
      platformUnitPriceMap.value = next
    } finally {
      platformPriceLoading.value = false
    }
  }

  async function fetchList() {
    loading.value = true
    try {
      const res = await fetchBaitanList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        search: query.search
      })
      list.value = res.list || []
      pagination.total = Number(res.total || 0)
      pagination.current = Number(res.page || pagination.current)
      pagination.size = Number(res.size || pagination.size)
    } catch (err: any) {
      ElMessage.error(err?.message || '列表加载失败')
    } finally {
      loading.value = false
    }
  }

  async function fetchNotice() {
    try {
      const res = await fetchBaitanNotice()
      noticeText.value = String(res.notice || res.data || '')
    } catch {
      noticeText.value = ''
    }
  }

  function handleSearch() {
    pagination.current = 1
    fetchList()
  }

  function handleReset() {
    query.keyword = ''
    query.search = 'userName'
    pagination.current = 1
    fetchList()
  }

  function handleRefresh() {
    fetchList()
  }

  function handleCurrentChange(current: number) {
    pagination.current = current
    fetchList()
  }

  function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    fetchList()
  }

  function resetForm() {
    Object.assign(form, createEmptyForm())
    advancedPanels.value = []
    formRef.value?.clearValidate()
  }

  function getPlatformLabel(type: string) {
    return platformOptions.find((item) => item.value === String(type))?.label || `未知(${type || '-'})`
  }

  function toFormModel(source: Record<string, any>) {
    form.id = Number(source.id || source.hid || 0) || undefined
    form.type = String(source.type || '1')
    form.sid = String(source.sid || '')
    form.endDate = String(source.endDate || '').slice(0, 10)
    form.userName = String(source.userName || '')
    form.passWord = String(source.passWord || '')
    form.nikeName = String(source.nikeName || '')
    form.prof = String(source.prof || '')
    form.province = String(source.province || '')
    form.market = String(source.market || '')
    form.zone = String(source.zone || '')
    form.address = String(source.address || '')
    form.name = String(source.name || '')
    form.lon = String(source.lon || '')
    form.lat = String(source.lat || '')
    form.startTime = String(source.startTime || '')
    form.endTime = String(source.endTime || '')
    form.weeks = Array.isArray(source.weeks)
      ? source.weeks.map((n: any) => Number(n)).filter((n: number) => n >= 1 && n <= 7)
      : String(source.week || '')
          .split(',')
          .map((n) => Number(n))
          .filter((n) => n >= 1 && n <= 7)
    form.report = Array.isArray(source.report)
      ? source.report.map((n: any) => Number(n)).filter((n: number) => n >= 3 && n <= 5)
      : String(source.report || '')
          .split(',')
          .map((n) => Number(n))
          .filter((n) => n >= 3 && n <= 5)
    form.weekNum = Number(source.weekNum || 6)
    form.monthNum = Number(source.monthNum || 25)
    form.km = Number(source.km ?? 1)
    form.version = String(source.version || '')
  }

  function openCreateDialog() {
    isEdit.value = false
    resetForm()
    dialogVisible.value = true
    loadPlatformUnitPrices()
  }

  async function openEditDialog(row: BaitanOrderItem) {
    isEdit.value = true
    resetForm()
    try {
      const detail = await fetchBaitanDetail(Number(row.id))
      const merged: Record<string, any> = { ...(detail as Record<string, any>) }
      try {
        const sourceRet = await fetchBaitanSourceOrder(Number(row.id))
        const sourceData = sourceRet?.data
        if (
          Array.isArray(sourceData) &&
          sourceData.length > 0 &&
          sourceData[0] &&
          typeof sourceData[0] === 'object'
        ) {
          Object.assign(merged, sourceData[0] as Record<string, any>)
        } else if (sourceData && typeof sourceData === 'object') {
          Object.assign(merged, sourceData as Record<string, any>)
        }
      } catch {
        // keep local detail when upstream is unavailable
      }
      toFormModel(merged)
      dialogVisible.value = true
      loadPlatformUnitPrices()
    } catch (err: any) {
      ElMessage.error(err?.message || '读取详情失败')
    }
  }

  async function handleSearchPhoneInfo() {
    if (!form.userName || !form.passWord) {
      ElMessage.warning('请先填写账号和密码')
      return
    }
    phoneInfoLoading.value = true
    try {
      const res = await searchBaitanPhoneInfo({ ...form })
      const data = (res?.data || res) as Record<string, any>
      if (data && typeof data === 'object') {
        toFormModel({ ...form, ...data })
      }
      ElMessage.success('拉取成功')
    } catch (err: any) {
      ElMessage.error(err?.message || '拉取失败')
    } finally {
      phoneInfoLoading.value = false
    }
  }

  async function handleSubmit() {
    if (!formRef.value) return
    const valid = await formRef.value.validate().catch(() => {
      advancedPanels.value = ['advanced']
      return false
    })
    if (!valid) return

    submitting.value = true
    try {
      const payload: Record<string, any> = {
        ...form,
        weeks: form.weeks,
        report: form.report,
        days: Number(estimateDaysNumber.value || 0)
      }

      if (isEdit.value) {
        await updateBaitanOrder(payload)
        ElMessage.success('修改成功')
      } else {
        await createBaitanOrder(payload)
        ElMessage.success('添加成功')
      }
      dialogVisible.value = false
      fetchList()
    } catch (err: any) {
      ElMessage.error(err?.message || (isEdit.value ? '修改失败' : '添加失败'))
    } finally {
      submitting.value = false
    }
  }

  async function handleDelete(row: BaitanOrderItem) {
    try {
      await ElMessageBox.confirm(`确认删除账号 ${row.userName} 吗？`, '删除确认', { type: 'warning' })
      await deleteBaitanOrder(Number(row.id))
      ElMessage.success('删除成功')
      fetchList()
    } catch (err: any) {
      if (err === 'cancel' || err === 'close') return
      ElMessage.error(err?.message || '删除失败')
    }
  }

  async function handleAddDays(row: BaitanOrderItem) {
    try {
      const { value } = await ElMessageBox.prompt('请输入增加天数', '增加天数', {
        inputPattern: /^[1-9]\d*$/,
        inputErrorMessage: '请输入正整数'
      })
      const days = Number(value)
      await addBaitanDays(Number(row.id), days)
      ElMessage.success('增加天数成功')
      fetchList()
    } catch (err: any) {
      if (err === 'cancel' || err === 'close') return
      ElMessage.error(err?.message || '增加天数失败')
    }
  }

  async function handleViewLog(row: BaitanOrderItem) {
    try {
      const res = await fetchBaitanLogs(Number(row.id))
      logs.value = Array.isArray(res?.rows) ? res.rows : []
      logDialogVisible.value = true
    } catch (err: any) {
      ElMessage.error(err?.message || '读取日志失败')
    }
  }

  async function handleQuerySource(row: BaitanOrderItem) {
    try {
      await fetchBaitanSourceOrder(Number(row.id))
      ElMessage.success('源台查询成功')
    } catch (err: any) {
      ElMessage.error(err?.message || '源台查询失败')
    }
  }

  function getLogWorkType(source: any) {
    const code = String(source || '')
    if (code === '1') return '签到'
    if (code === '2') return '签退'
    if (code === '3') return '日报'
    if (code === '4') return '周报'
    if (code === '5') return '月报'
    return code || '其他'
  }

  let estimateRequestId = 0
  watch(
    () => [form.type, form.endDate, isEdit.value],
    async () => {
      const requestId = ++estimateRequestId
      if (isEdit.value) {
        estimateFee.value = '0.00'
        return
      }
      const days = Number(estimateDaysNumber.value || 0)
      if (days <= 0) {
        estimateFee.value = '0.00'
        return
      }
      try {
        const ret = await fetchBaitanPrice(form.type, days)
        if (requestId !== estimateRequestId) return
        const total = parseTotalPrice(ret, days)
        estimateFee.value = Number(total || 0).toFixed(2)
        const unitPrice = parseUnitPrice(ret, days)
        platformUnitPriceMap.value = {
          ...platformUnitPriceMap.value,
          [form.type]: unitPrice
        }
      } catch {
        if (requestId === estimateRequestId) {
          estimateFee.value = '0.00'
        }
      }
    },
    { immediate: true }
  )

  watch(
    () => dialogVisible.value,
    (value) => {
      if (value) {
        loadPlatformUnitPrices()
      }
    }
  )

  onMounted(() => {
    fetchList()
    fetchNotice()
    loadPlatformUnitPrices()
  })
</script>

<style scoped lang="scss">
  .baitan-page {
    padding: 8px;
  }

  .notice-card {
    :deep(.el-card__body) {
      padding: 12px 14px;
    }
  }

  .notice {
    border: 1px solid #f3b5b5;
    border-radius: 8px;
    background: #fff4f4;
    color: #8a2626;
    line-height: 1.65;
    padding: 10px 12px;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .search-card {
    :deep(.el-card__body) {
      padding: 12px 14px 4px;
    }
  }

  .query-form {
    :deep(.el-form-item) {
      margin-right: 12px;
      margin-bottom: 10px;
    }
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  .table-title {
    margin: 0;
    font-size: 16px;
    font-weight: 600;
    color: #1f2937;
  }

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .w-140 {
    width: 140px;
  }

  .w-260 {
    width: 260px;
  }

  .w-full {
    width: 100%;
  }

  .order-dialog {
    :deep(.el-dialog) {
      width: min(92vw, 860px) !important;
      max-width: 860px;
    }
  }

  .order-dialog-body {
    max-height: 62vh;
    overflow-y: auto;
    padding-right: 6px;
  }

  .advanced-collapse {
    margin-bottom: 12px;
  }

  .advanced-title {
    color: #2563eb;
    font-weight: 500;
  }

  .fee-line {
    display: flex;
    align-items: center;
    color: #111827;
    font-weight: 500;
  }

  .tips {
    color: #909399;
    font-size: 12px;
    margin-left: 8px;
  }

  @media (max-width: 768px) {
    .w-140,
    .w-260 {
      width: 100%;
    }

    .query-form {
      :deep(.el-form-item) {
        width: 100%;
        margin-right: 0;
      }

      :deep(.el-form-item__content) {
        width: 100%;
      }
    }
  }
</style>
