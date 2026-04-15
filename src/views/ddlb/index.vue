<template>
  <div class="ddlb-page flex flex-col gap-4 pb-5">
    <ArtSearchBar
      v-show="showSearchBar"
      v-model="query"
      :items="searchItems"
      :span="6"
      :is-expand="false"
      :show-expand="true"
      :search-button-first="true"
      :search-button-icon="Search"
      :reset-button-icon="RefreshRight"
      @search="handleSearch"
      @reset="handleReset"
    >
      <template #actions="{ isExpanded }">
        <template v-if="isExpanded">
          <ElButton :icon="Download" @click="exportOrders">导出</ElButton>
        </template>
      </template>
    </ArtSearchBar>

    <ElCard shadow="never" class="table-card art-table-card ddlb-table-card" style="margin-top: 0">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">订单列表</h3>
          <ElSpace>
            <ElTag type="success" effect="light">总计 {{ pagination.total }} 条</ElTag>
            <ElTag type="info" effect="plain">已选 {{ selectedRows.length }} 条</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="ddlb-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton v-if="isMobile && !showSearchBar" type="primary" :icon="Search" @click="showSearchBar = true">
              显示搜索
            </ElButton>

            <ElDropdown v-if="isAdmin" @command="applyTaskStatus">
              <ElButton>
                修改状态<ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem
                    v-for="item in taskStatusBatchOptions"
                    :key="`task-${item}`"
                    :command="item"
                  >
                    {{ item }}
                  </ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>

            <ElDropdown v-if="isAdmin" @command="applyDockStatus">
              <ElButton>
                对接状态<ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem
                    v-for="item in dockOptions"
                    :key="`dock-batch-${item.value}`"
                    :command="item.value"
                  >
                    {{ item.label }}
                  </ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>

            <ElDropdown @command="triggerBatchAction">
              <ElButton type="primary">
                批量操作<ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem command="sync">批量同步</ElDropdownItem>
                  <ElDropdownItem command="resubmit">批量补刷</ElDropdownItem>
                  <ElDropdownItem v-if="isAdmin" command="delete">批量删除</ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="oid"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无数据"
        empty-height="360px"
        @selection-change="onSelectionChange"
        @pagination:current-change="onPageChange"
        @pagination:size-change="onSizeChange"
      >
        <template #operation="{ row }">
          <div class="operation-cell">
            <ArtButtonTable
              icon="ri:refresh-line"
              icon-class="bg-primary/12 text-primary"
              @click="handleRowCommand(row, 'sync')"
            />
            <ArtButtonTable
              icon="ri:loop-right-line"
              icon-class="bg-warning/12 text-warning"
              @click="handleRowCommand(row, 'resubmit')"
            />
            <ElDropdown
              size="small"
              trigger="click"
              @command="(cmd) => handleRowCommand(row, String(cmd))"
            >
              <ElButton type="primary" link class="more-trigger">
                更多
                <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem command="orderTrace">跑单日志</ElDropdownItem>
                  <ElDropdownItem command="ticket">提交工单</ElDropdownItem>
                  <ElDropdownItem v-if="canYouxian(row)" command="youxian">优先处理</ElDropdownItem>
                  <ElDropdownItem v-if="canFeedback(row)" command="fankui">提交反馈</ElDropdownItem>
                  <ElDropdownItem v-if="canShowLogWk(row)" command="runlog">网课日志</ElDropdownItem>
                  <ElDropdownItem v-if="canShowLog(row)" command="zhslog">智慧树日志</ElDropdownItem>
                  <ElDropdownItem v-if="canShowYjyLog(row)" command="yjylog">易教育学习记录</ElDropdownItem>
                  <ElDropdownItem v-if="canSwitchProject(row)" command="switchProject">切换项目</ElDropdownItem>
                  <ElDropdownItem v-if="canStop(row)" command="stop">暂停执行</ElDropdownItem>
                  <ElDropdownItem v-if="canChangePwd(row)" command="gaimi">修改密码</ElDropdownItem>
                  <ElDropdownItem v-if="isAdmin" command="duijie">对接重试</ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
          </div>
        </template>

        <template #accountCell="{ row }">
          <div class="account-cell">
            <span>{{ normalizeText(row.school) || '-' }}</span>
            <span>{{ normalizeText(row.user) || '-' }}</span>
            <span>{{ normalizeText(row.pass) || '-' }}</span>
            <ElButton
              link
              type="primary"
              size="small"
              class="inline-copy-btn"
              @click.stop="copyAccountText(row)"
            >
              <ElIcon><CopyDocument /></ElIcon>
            </ElButton>
          </div>
        </template>

        <template #statusCell="{ row }">
          <ElTag
            :type="getStatusMeta(row.status).type"
            :class="['status-badge', getStatusMeta(row.status).className]"
            effect="light"
            size="small"
            >{{ getStatusMeta(row.status).text }}</ElTag
          >
        </template>

        <template #platformCell="{ row }">
          <div class="platform-cell">{{ row.ptname || '-' }}</div>
        </template>

        <template #progressCell="{ row }">
          <div class="progress-cell-wrap">
            <ElProgress
              class="ddlb-progress"
              type="dashboard"
              :percentage="progressPercent(row.process)"
              :color="progressColors"
              :stroke-width="5"
              :width="60"
            />
          </div>
        </template>

        <template #dockCell="{ row }">
          <ElTag :type="getDockMeta(row.dockstatus).type" effect="light" size="small">{{
            getDockMeta(row.dockstatus).text
          }}</ElTag>
        </template>

        <template #remarksCell="{ row }">
          <div class="remarks-cell">
            <span class="remarks-text">{{ normalizeText(row.remarks) || '-' }}</span>
            <ElButton
              v-if="normalizeText(row.remarks)"
              link
              type="primary"
              size="small"
              class="inline-copy-btn remarks-copy-btn"
              @click.stop="copyText(normalizeText(row.remarks), '日志')"
            >
              <ElIcon><CopyDocument /></ElIcon>
            </ElButton>
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog v-model="orderTraceVisible" title="跑单日志" width="980px" destroy-on-close>
      <ElTable
        :data="orderTraceLogs"
        border
        size="small"
        max-height="62vh"
        empty-text="暂无跑单日志"
      >
        <ElTableColumn prop="account" label="账号" min-width="220" />
        <ElTableColumn prop="status" label="状态" min-width="140">
          <template #default="{ row }">
            <ElTag
              :type="getStatusMeta(row.status).type"
              :class="['status-badge', getStatusMeta(row.status).className]"
              effect="light"
              size="small"
            >
              {{ getStatusMeta(row.status).text }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="process" label="进度" min-width="140" />
        <ElTableColumn prop="remarks" label="日志" min-width="320" />
        <ElTableColumn prop="time" label="时间" width="180" />
      </ElTable>
    </ElDialog>

    <ElDialog v-model="runLogVisible" title="网课日志" width="760px" destroy-on-close>
      <ElTable :data="runLogs" border size="small" max-height="60vh" empty-text="暂无日志">
        <ElTableColumn prop="text" label="内容" min-width="680" />
      </ElTable>
    </ElDialog>

    <ElDialog v-model="zhsLogVisible" title="智慧树日志详情" width="920px" destroy-on-close>
      <div class="zhs-wrap">
        <ElCard v-if="zhsLog.kcArr?.length" shadow="never">
          <template #header>课程时间信息</template>
          <ElTable :data="zhsLog.kcArr" border size="small" max-height="220">
            <ElTableColumn prop="courseName" label="课程名" min-width="180" />
            <ElTableColumn prop="courseStartTimeStr" label="课程开始" width="160" />
            <ElTableColumn prop="courseEndTimeStr" label="课程结束" width="160" />
            <ElTableColumn prop="examStartDateStr" label="考试开始" width="160" />
            <ElTableColumn prop="examEndTimeStr" label="考试结束" width="160" />
            <ElTableColumn prop="info" label="信息" min-width="160" />
          </ElTable>
        </ElCard>
        <ElCard v-if="zhsLog.data?.length" shadow="never">
          <template #header>章节学习进度</template>
          <ElTable :data="zhsLog.data" border size="small" max-height="220">
            <ElTableColumn prop="lessonName" label="章节" min-width="220" />
            <ElTableColumn prop="percent" label="进度" width="100" />
            <ElTableColumn prop="lastViewTime" label="最后学习时间" width="180" />
            <ElTableColumn prop="videoLen" label="视频时长" width="120" />
            <ElTableColumn prop="studyTotalTime" label="学习时长" width="120" />
          </ElTable>
        </ElCard>
        <ElEmpty v-if="!hasZhsContent" description="暂无日志数据" />
      </div>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { useWindowSize } from '@vueuse/core'
  import { ArrowDown, CopyDocument, Download, RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { useUserStore } from '@/store/modules/user'
  import type { ColumnOption } from '@/types/component'
  import type { SearchFormItem } from '@/components/core/forms/art-search-bar/index.vue'
  import {
    batchDeleteDdlbOrders,
    batchResubmitDdlbOrders,
    batchSyncDdlbOrders,
    resubmitDdlbOrder,
    fetchDdlbRunLog,
    fetchDdlbYjyStudyLog,
    fetchDdlbZhsLog,
    fetchDdlbClassOptions,
    retryDdlbDock,
    submitDdlbFeedback,
    changeDdlbPassword,
    fetchDdlbOrderList,
    fetchDdlbOrderTrace,
    updateDdlbStatus,
    stopDdlbOrder,
    fetchDdlbProjectOptions,
    switchDdlbProject,
    syncDdlbOrder,
    prioritizeDdlbOrder,
    type DdlbOrderRow
  } from '@/api/ddlb/ddlbapi'
  import { createDdfkTicket } from '@/api/djbz/ddfkapi'

  defineOptions({ name: 'DdlbIndex' })

  const rowActionPending = ref(false)
  const userStore = useUserStore()
  const showSearchBar = ref(true)
  const { width } = useWindowSize()
  const isMobile = computed(() => width.value <= 768)
  const list = ref<DdlbOrderRow[]>([])
  const selectedRows = ref<DdlbOrderRow[]>([])
  const classOptions = ref<Array<{ cid: number; name: string }>>([])
  const classKeyword = ref('')
  const classVisibleCount = ref(100)
  const classDropdownOpened = ref(false)
  let classDropdownScrollWrap: HTMLElement | null = null
  const currentUid = ref(0)
  const route = useRoute()

  const query = reactive({
    cid: '',
    status: '',
    dock: '',
    limit: '20',
    oid: '',
    qq: '',
    pass: '',
    kcname: '',
    school: ''
  })
  const roleKeys = computed(() =>
    Array.isArray(userStore.info?.roles)
      ? userStore.info.roles.map((item) =>
          String(item || '')
            .trim()
            .toUpperCase()
        )
      : []
  )
  const isAdmin = computed(
    () =>
      roleKeys.value.includes('R_SUPER') ||
      roleKeys.value.includes('R_ADMIN') ||
      roleKeys.value.includes('SUPER') ||
      roleKeys.value.includes('ADMIN')
  )
  const fenleiId = computed(() => {
    const raw = route.query?.id ?? route.params?.id
    return String(raw ?? '').trim()
  })
  const pagination = reactive({ current: 1, size: 10, total: 0 })
  const paginationOptions = { pageSizes: [10, 20, 50, 100, 200, 500, 1000], align: 'center' as const }

  const statusOptions = ['待处理', '处理中', '进行中', '已完成', '补刷中', '失败', '暂停中', '已取消']
  const taskStatusBatchOptions = ['待处理', '处理中', '进行中', '已完成', '补刷中', '已取消']
  const dockOptions = [
    { value: '0', label: '等待处理' },
    { value: '1', label: '对接成功' },
    { value: '2', label: '对接失败' },
    { value: '3', label: '重复订单' },
    { value: '4', label: '取消订单' },
    { value: '99', label: '未知状态' }
  ]

  const CLASS_BATCH_SIZE = 100
  const classFilteredOptions = computed(() => {
    const keyword = classKeyword.value.trim().toLowerCase()
    if (!keyword) return classOptions.value
    return classOptions.value.filter((item) => {
      const name = String(item.name || '').toLowerCase()
      const cid = String(item.cid || '')
      return name.includes(keyword) || cid.includes(keyword)
    })
  })
  const classRenderedOptions = computed(() =>
    classFilteredOptions.value.slice(0, Math.max(CLASS_BATCH_SIZE, classVisibleCount.value))
  )
  const classSelectOptions = computed(() => {
    const selectedCid = String(query.cid || '').trim()
    const list = classRenderedOptions.value.map((item) => ({
      label: item.name,
      value: String(item.cid)
    }))

    if (selectedCid && !list.some((item) => item.value === selectedCid)) {
      const selected = classOptions.value.find((item) => String(item.cid) === selectedCid)
      if (selected) list.unshift({ label: selected.name, value: String(selected.cid) })
    }

    const dedup = new Map<string, { label: string; value: string }>()
    list.forEach((item) => {
      if (!dedup.has(item.value)) dedup.set(item.value, item)
    })
    return [{ label: '全部分类', value: '' }, ...Array.from(dedup.values())]
  })

  function unbindClassDropdownScroll() {
    if (!classDropdownScrollWrap) return
    classDropdownScrollWrap.removeEventListener('scroll', handleClassDropdownScroll)
    classDropdownScrollWrap = null
  }
  function handleClassDropdownScroll() {
    if (!classDropdownScrollWrap) return
    const remain =
      classDropdownScrollWrap.scrollHeight -
      (classDropdownScrollWrap.scrollTop + classDropdownScrollWrap.clientHeight)
    if (remain > 28) return
    if (classVisibleCount.value >= classFilteredOptions.value.length) return
    classVisibleCount.value += CLASS_BATCH_SIZE
  }
  function bindClassDropdownScroll() {
    unbindClassDropdownScroll()
    const wrap = document.querySelector(
      '.ddlb-cid-popper .el-scrollbar__wrap, .ddlb-cid-popper .el-select-dropdown__wrap'
    ) as HTMLElement | null
    if (!wrap) return
    classDropdownScrollWrap = wrap
    classDropdownScrollWrap.addEventListener('scroll', handleClassDropdownScroll, { passive: true })
  }
  function handleClassFilter(keyword: string) {
    classKeyword.value = String(keyword || '')
    classVisibleCount.value = CLASS_BATCH_SIZE
    if (classDropdownOpened.value) nextTick(() => bindClassDropdownScroll())
  }
  function handleClassVisibleChange(visible: boolean) {
    classDropdownOpened.value = visible
    if (visible) {
      classVisibleCount.value = CLASS_BATCH_SIZE
      nextTick(() => bindClassDropdownScroll())
    } else {
      unbindClassDropdownScroll()
    }
  }

  const searchItems = computed<SearchFormItem[]>(() => [
    {
      label: '分类',
      key: 'cid',
      type: 'select',
      props: {
        options: classSelectOptions.value,
        clearable: true,
        filterable: true,
        filterMethod: handleClassFilter,
        fitInputWidth: true,
        popperClass: 'ddlb-cid-popper',
        onVisibleChange: handleClassVisibleChange,
        onClear: () => handleClassFilter(''),
        placeholder: '全部分类'
      }
    },
    {
      label: '订单状态',
      key: 'status',
      type: 'select',
      props: {
        options: [{ label: '全部状态', value: '' }, ...statusOptions.map((item) => ({ label: item, value: item }))],
        clearable: true,
        placeholder: '全部状态'
      }
    },
    {
      label: '账号',
      key: 'qq',
      type: 'input',
      props: { clearable: true, placeholder: '请输入账号' }
    },
    {
      label: '对接状态',
      key: 'dock',
      type: 'select',
      hidden: !isAdmin.value,
      props: {
        options: [{ label: '全部对接状态', value: '' }, ...dockOptions.map((item) => ({ label: item.label, value: item.value }))],
        clearable: true,
        placeholder: '全部对接状态'
      }
    },
    {
      label: '订单ID',
      key: 'oid',
      type: 'input',
      props: { clearable: true, placeholder: '请输入订单ID' }
    },
    {
      label: '密码',
      key: 'pass',
      type: 'input',
      props: { clearable: true, placeholder: '请输入密码' }
    },
    {
      label: '课程名称',
      key: 'kcname',
      type: 'input',
      props: { clearable: true, placeholder: '请输入课程名称' }
    },
    {
      label: '学校',
      key: 'school',
      type: 'input',
      props: { clearable: true, placeholder: '请输入学校' }
    }
  ])

  const orderTraceVisible = ref(false)
  const orderTraceLogs = ref<Array<Record<string, any>>>([])
  const orderTraceCache = ref(new Map<number, Array<Record<string, any>>>())

  const runLogVisible = ref(false)
  const runLogs = ref<Array<{ text: string }>>([])
  const zhsLogVisible = ref(false)
  const zhsLog = ref<Record<string, any>>({})
  const hasZhsContent = computed(() => {
    const d = zhsLog.value || {}
    return Boolean(
      (d.kcArr?.length || 0) +
        (d.cjArr?.length || 0) +
        (d.data?.length || 0) +
        (d.data2?.length || 0) +
        (d.list?.length || 0)
    )
  })

  const progressColors = [
    { color: '#f56c6c', percentage: 10 },
    { color: '#f88b57', percentage: 20 },
    { color: '#e6a23c', percentage: 30 },
    { color: '#d8b94b', percentage: 40 },
    { color: '#8ccf58', percentage: 50 },
    { color: '#5cb87a', percentage: 60 },
    { color: '#43b8a6', percentage: 70 },
    { color: '#1989fa', percentage: 80 },
    { color: '#5572ff', percentage: 90 },
    { color: '#6f7ad3', percentage: 100 }
  ]

  const columnChecks = ref<ColumnOption<DdlbOrderRow>[]>([
    { type: 'selection', width: 48, disabled: true },
    { prop: 'oid', label: 'ID', width: 92, align: 'center', disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 190,
      useSlot: true,
      slotName: 'operation',
      align: 'center',
      disabled: true
    },
    { prop: 'ptname', label: '商品名称', minWidth: 160, useSlot: true, slotName: 'platformCell' },
    {
      prop: 'account',
      label: '学校/账号/密码',
      minWidth: 220,
      useSlot: true,
      slotName: 'accountCell'
    },
    { prop: 'kcname', label: '课程名称', minWidth: 220, showOverflowTooltip: false },
    {
      prop: 'status',
      label: '状态',
      width: 130,
      align: 'center',
      useSlot: true,
      slotName: 'statusCell'
    },
    {
      prop: 'process',
      label: '进度',
      width: 110,
      align: 'center',
      useSlot: true,
      slotName: 'progressCell'
    },
    {
      prop: 'remarks',
      label: '日志',
      minWidth: 260,
      showOverflowTooltip: false,
      useSlot: true,
      slotName: 'remarksCell'
    },
    { prop: 'addtime', label: '下单时间', width: 170, align: 'center' },
    { prop: 'fees', label: '扣费', width: 86, align: 'center' },
    { prop: 'uid', label: 'UID', width: 86, align: 'center' },
    {
      prop: 'dockstatus',
      label: '对接状态',
      width: 130,
      align: 'center',
      useSlot: true,
      slotName: 'dockCell'
    }
  ])

  const tableColumns = computed(() =>
    columnChecks.value
      .map((col) => {
        if (col.prop === 'uid' || col.prop === 'dockstatus') {
          return { ...col, visible: isAdmin.value }
        }
        return col
      })
      .filter((col) => {
        const visible = col.visible ?? col.checked
        return visible !== false
      })
  )

  watch(
    isMobile,
    (mobile) => {
      if (mobile) showSearchBar.value = true
    },
    { immediate: true }
  )

  onMounted(async () => {
    await loadList(true)
    void loadClassOptions()
  })
  onBeforeUnmount(() => unbindClassDropdownScroll())

  async function loadClassOptions() {
    try {
      classOptions.value = (await fetchDdlbClassOptions()) || []
    } catch {
      classOptions.value = []
    }
  }

  async function loadList(resetPage = false) {
    if (resetPage) pagination.current = 1
    try {
      const raw = await fetchDdlbOrderList({
        page: pagination.current,
        cx: {
          ...query,
          id: fenleiId.value,
          status_text: query.status,
          limit: String(pagination.size)
        }
      })
      const res = normalizeListPayload(raw)
      list.value = res.list
      pagination.current = res.current
      pagination.size = res.size
      pagination.total = res.total
      currentUid.value = res.uid
      selectedRows.value = []
    } catch (error: any) {
      list.value = []
      pagination.total = 0
      const msg = String(error?.message || '').trim()
      ElMessage.error(msg || '订单列表加载失败，请稍后重试')
    }
  }

  function normalizeListPayload(raw: any) {
    const root = raw && typeof raw === 'object' ? raw : {}
    const payload =
      root?.data && typeof root.data === 'object' && !Array.isArray(root.data) ? root.data : root

    const rows = Array.isArray(payload?.data)
      ? payload.data
      : Array.isArray(payload?.list)
        ? payload.list
        : Array.isArray(payload?.records)
          ? payload.records
          : []

    const current = Number(payload?.current_page ?? payload?.page ?? (pagination.current || 1))
    const size = Number(payload?.pagesize ?? payload?.size ?? (pagination.size || 10))
    const total = Number(payload?.count ?? payload?.total ?? (rows.length || 0))
    const uid = Number(payload?.uid ?? (currentUid.value || 0))

    return {
      list: rows as DdlbOrderRow[],
      current: Number.isFinite(current) && current > 0 ? current : 1,
      size: Number.isFinite(size) && size > 0 ? size : 10,
      total: Number.isFinite(total) && total >= 0 ? total : 0,
      uid: Number.isFinite(uid) && uid > 0 ? uid : 0
    }
  }

  function progressPercent(value: string) {
    const n = Number(
      String(value || '')
        .replace('%', '')
        .trim()
    )
    if (!Number.isFinite(n)) return 0
    return Math.max(0, Math.min(100, n))
  }

  type TagType = 'primary' | 'success' | 'warning' | 'info' | 'danger'
  type TagMeta = { text: string; type?: TagType; className?: string }

  function normalizeStatusKey(val: string | number) {
    const source = String(val ?? '').trim()
    const lower = source.toLowerCase()
    const aliasMap: Record<string, string> = {
      '0': 'processing',
      '1': 'done',
      pending: 'pending',
      processing: 'processing',
      running: 'running',
      done: 'done',
      retrying: 'retrying',
      failed: 'failed',
      paused: 'paused',
      cancelled: 'cancelled',
      queued: 'queued',
      review: 'review',
      待处理: 'pending',
      处理中: 'processing',
      进行中: 'running',
      已完成: 'done',
      重试中: 'retrying',
      失败: 'failed',
      已暂停: 'paused',
      已取消: 'cancelled',
      排队中: 'queued',
      待审核: 'review'
    }
    return aliasMap[source] || aliasMap[lower] || source
  }

  function getStatusMeta(val: string | number): TagMeta {
    const source = String(val ?? '').trim()
    const key = normalizeStatusKey(val)
    const map: Record<string, TagMeta> = {
      pending: { text: '待处理', type: 'info', className: 'status-badge--pending' },
      processing: { text: '处理中', type: 'warning', className: 'status-badge--processing' },
      running: { text: '进行中', type: 'primary', className: 'status-badge--running' },
      done: { text: '已完成', type: 'success', className: 'status-badge--done' },
      retrying: { text: '重试中', type: 'warning', className: 'status-badge--retrying' },
      failed: { text: '失败', type: 'danger', className: 'status-badge--failed' },
      paused: { text: '已暂停', type: 'warning', className: 'status-badge--paused' },
      cancelled: { text: '已取消', type: 'info', className: 'status-badge--cancelled' },
      queued: { text: '排队中', type: 'primary', className: 'status-badge--queued' },
      review: { text: '待审核', type: 'danger', className: 'status-badge--review' }
    }
    return map[key] || { text: source || '-', type: 'info', className: 'status-badge--other' }
  }

  function getDockMeta(val: string | number): TagMeta {
    const map: Record<string, TagMeta> = {
      '0': { text: '等待处理', type: 'warning' },
      '1': { text: '对接成功', type: 'success' },
      '2': { text: '对接失败', type: 'danger' },
      '3': { text: '重复订单', type: 'info' },
      '4': { text: '取消订单', type: 'info' },
      '99': { text: '未知状态', type: 'info' }
    }
    return map[String(val ?? '')] || { text: String(val ?? '-') }
  }

  function normalizeText(value: unknown) {
    return String(value ?? '').trim()
  }

  function resolveActionMessage(result: unknown, fallback: string) {
    if (!result || typeof result !== 'object') return fallback
    const payload = result as Record<string, any>
    const msg = payload.msg ?? payload.message ?? payload?.data?.msg ?? payload?.data?.message
    const text = String(msg ?? '').trim()
    return text || fallback
  }

  function showPendingActionMessage(text: string) {
    return ElMessage({
      type: 'info',
      duration: 0,
      showClose: true,
      message: text
    })
  }

  function fallbackCopyText(text: string) {
    const input = document.createElement('textarea')
    input.value = text
    input.style.position = 'fixed'
    input.style.opacity = '0'
    input.style.pointerEvents = 'none'
    document.body.appendChild(input)
    input.focus()
    input.select()
    document.execCommand('copy')
    document.body.removeChild(input)
  }

  async function copyText(text: string, label = '内容') {
    const value = normalizeText(text)
    if (!value) {
      ElMessage.warning(`暂无${label}可复制`)
      return
    }
    try {
      if (navigator?.clipboard?.writeText) {
        await navigator.clipboard.writeText(value)
      } else {
        fallbackCopyText(value)
      }
      ElMessage.success(`${label}已复制`)
    } catch {
      try {
        fallbackCopyText(value)
        ElMessage.success(`${label}已复制`)
      } catch {
        ElMessage.error(`${label}复制失败`)
      }
    }
  }

  function copyAccountText(row: DdlbOrderRow) {
    const accountText = [row.school, row.user, row.pass]
      .map((item) => normalizeText(item))
      .filter(Boolean)
      .join(' ')
    void copyText(accountText, '学校/账号/密码')
  }

  function idsFromSelected() {
    return selectedRows.value.map((r) => Number(r.oid)).filter((n) => Number.isFinite(n) && n > 0)
  }

  async function applyTaskStatus(status: string) {
    const ids = idsFromSelected()
    if (!ids.length) return ElMessage.warning('请先选择订单')
    await updateDdlbStatus({ a: status, sex: ids, type: 1 })
    ElMessage.success('批量状态修改成功')
    await loadList()
  }

  async function applyDockStatus(dock: string) {
    const ids = idsFromSelected()
    if (!ids.length) return ElMessage.warning('请先选择订单')
    const res = await updateDdlbStatus({ a: dock, sex: ids, type: 2 })
    const fallback = dock === '4' ? '批量取消订单处理完成' : '批量对接状态修改成功'
    ElMessage.success(resolveActionMessage(res, fallback))
    await loadList()
  }

  async function triggerBatchAction(action: string) {
    const ids = idsFromSelected()
    if (!ids.length) return ElMessage.warning('请先选择订单')
    if (action === 'delete' && !isAdmin.value) return ElMessage.warning('仅管理员可执行批量删除')
    if (action === 'sync') {
      await batchSyncDdlbOrders({ sex: ids })
      ElMessage.success('批量同步请求已提交')
    } else if (action === 'resubmit') {
      await batchResubmitDdlbOrders({ sex: ids })
      ElMessage.success('批量补刷请求已提交')
    } else if (action === 'delete') {
      await ElMessageBox.confirm(`确定删除已选 ${ids.length} 条订单吗？`, '提示', {
        type: 'warning'
      })
      await batchDeleteDdlbOrders({ sex: ids })
      ElMessage.success('批量删除成功')
    }
    await loadList()
  }

  const flagOn = (value: unknown) => Number(value) === 1
  const canYouxian = (row: DdlbOrderRow) => flagOn(row.youxian)
  const canFeedback = (row: DdlbOrderRow) => flagOn(row.fankui)
  const canShowLogWk = (row: DdlbOrderRow) => flagOn(row.rizhi)
  const canShowLog = (row: DdlbOrderRow) => flagOn(row.zhsrzkg)
  const canShowYjyLog = (row: DdlbOrderRow) => flagOn(row.yjyxuexijilukg)
  const canSwitchProject = (row: DdlbOrderRow) => flagOn(row.qiehuanxiangmu)
  const canStop = (row: DdlbOrderRow) => flagOn(row.zanting)
  const canChangePwd = (row: DdlbOrderRow) => flagOn(row.gaimi)

  async function handleRowCommand(row: DdlbOrderRow, command: string) {
    const oid = Number(row.oid)
    if (command === 'sync') {
      if (rowActionPending.value) return
      rowActionPending.value = true
      const pending = showPendingActionMessage('同步中，请稍候...')
      try {
        const res = await syncDdlbOrder(oid)
        await loadList()
        pending.close()
        ElMessage.success(resolveActionMessage(res, '同步成功'))
      } catch (error: any) {
        pending.close()
        ElMessage.error(String(error?.message || '同步失败'))
      } finally {
        rowActionPending.value = false
      }
      return
    }
    if (command === 'resubmit') {
      if (rowActionPending.value) return
      rowActionPending.value = true
      const pending = showPendingActionMessage('补刷中，请稍候...')
      try {
        const res = await resubmitDdlbOrder(oid)
        await loadList()
        pending.close()
        ElMessage.success(resolveActionMessage(res, '补刷成功'))
      } catch (error: any) {
        pending.close()
        ElMessage.error(String(error?.message || '补刷失败'))
      } finally {
        rowActionPending.value = false
      }
      return
    }
    if (command === 'youxian') {
      await prioritizeDdlbOrder(oid)
      ElMessage.success('优先处理请求已提交')
      await loadList()
      return
    }
    if (command === 'stop') {
      await stopDdlbOrder(oid)
      ElMessage.success('暂停请求已提交')
      await loadList()
      return
    }
    if (command === 'duijie') {
      await retryDdlbDock(oid)
      ElMessage.success('对接重试请求已提交')
      await loadList()
      return
    }
    if (command === 'orderTrace') {
      const cached = orderTraceCache.value.get(oid)
      if (cached && cached.length) {
        orderTraceLogs.value = cached
        orderTraceVisible.value = true
      }
      const res = await fetchDdlbOrderTrace(oid)
      const raw = (res as any)?.data?.data ?? (res as any)?.data ?? []
      orderTraceLogs.value = Array.isArray(raw) ? raw : []
      orderTraceCache.value.set(oid, orderTraceLogs.value)
      orderTraceVisible.value = true
      return
    }

    if (command === 'runlog') {
      const res = await fetchDdlbRunLog(oid)
      const raw = ((res as any)?.data ?? res) as Array<{ text: string }>
      runLogs.value = (raw || []).map((x) => ({
        text: String(x.text || '')
      }))
      runLogVisible.value = true
      return
    }
    if (command === 'zhslog') {
      const res = await fetchDdlbZhsLog(oid)
      zhsLog.value = ((res as any)?.data ?? res) as Record<string, any>
      zhsLogVisible.value = true
      return
    }
    if (command === 'yjylog') {
      const res = await fetchDdlbYjyStudyLog(oid)
      const payload = (res as any)?.data ?? res
      const text = JSON.stringify(payload ?? {}, null, 2)
      await ElMessageBox.alert(text, '易教育学习记录', {
        confirmButtonText: '关闭'
      })
      return
    }
    if (command === 'switchProject') {
      const optionsResp = await fetchDdlbProjectOptions(oid)
      const root = (optionsResp as any)?.data ?? optionsResp
      const options = Array.isArray(root?.data) ? root.data : Array.isArray(root) ? root : []
      if (!Array.isArray(options) || !options.length) {
        ElMessage.warning('当前订单暂无可切换项目')
        return
      }
      const hint = options
        .slice(0, 20)
        .map((item) => `${String(item.value ?? '')} - ${String(item.label ?? '')}`)
        .join('\n')
      const { value } = await ElMessageBox.prompt(
        `可选项目（输入 Value）：\n${hint}`,
        '切换项目',
        {
          inputPlaceholder: '请输入项目 Value'
        }
      )
      const nameid = String(value || '').trim()
      if (!nameid) {
        ElMessage.warning('项目 Value 不能为空')
        return
      }
      await switchDdlbProject({ oid, nameid })
      ElMessage.success('切换项目请求已提交')
      await loadList()
      return
    }
    if (command === 'fankui') {
      const { value } = await ElMessageBox.prompt('请输入反馈内容', '提交反馈', {
        inputType: 'textarea'
      })
      await submitDdlbFeedback({ oid, fankui: value })
      ElMessage.success('反馈已提交')
      return
    }
    if (command === 'gaimi') {
      const { value } = await ElMessageBox.prompt('请输入新密码', '修改密码')
      const preview = await changeDdlbPassword({ oid, newPwd: value })
      await ElMessageBox.confirm(String((preview as any)?.msg || '确认执行改密？'), '改密确认', {
        type: 'warning'
      })
      await changeDdlbPassword({ oid, newPwd: value, type: 1 })
      ElMessage.success('改密请求已提交')
      await loadList()
      return
    }
    if (command === 'ticket') {
      const { value } = await ElMessageBox.prompt('请输入工单内容', '提交工单', {
        inputType: 'textarea'
      })
      const content = String(value || '').trim()
      if (!content) {
        ElMessage.warning('工单内容不能为空')
        return
      }
      const ticketTitle = '订单问题'
      const ticketRegion = '订单问题'
      const ticketPriority = '中'
      const ticketContent = [
        `标题：${ticketTitle}`,
        `分类：${ticketRegion}`,
        `优先级：${ticketPriority}`,
        `订单号：${oid}`,
        `内容：${content}`
      ].join('\n')
      await createDdfkTicket({
        title: ticketTitle,
        region: ticketRegion,
        priority: ticketPriority,
        oid: String(oid),
        content: ticketContent
      })
      ElMessage.success('工单已提交')
    }
  }

  function exportOrders() {
    const sourceRows = selectedRows.value.length ? selectedRows.value : list.value
    if (!sourceRows.length) {
      ElMessage.warning('当前页暂无可导出数据')
      return
    }

    const headers = [
      '订单ID',
      '商品名称',
      '学校',
      '账号',
      '密码',
      '课程名称',
      '状态',
      '进度',
      '日志',
      '下单时间',
      '扣费'
    ]
    const rows = sourceRows.map((r) => [
      r.oid,
      r.ptname,
      r.school,
      r.user,
      r.pass,
      r.kcname,
      r.status,
      r.process,
      r.remarks,
      r.addtime,
      r.fees
    ])
    const content = [headers, ...rows]
      .map((arr) => arr.map((cell) => `"${String(cell ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\n')
    const blob = new Blob(['\ufeff' + content], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `订单列表_${selectedRows.value.length ? '选中订单' : '当前页'}_${Date.now()}.csv`
    a.click()
    URL.revokeObjectURL(url)
  }

  function handleSearch() {
    void loadList(true)
  }
  function handleReset() {
    query.cid = ''
    query.status = ''
    query.dock = ''
    query.limit = '20'
    query.oid = ''
    query.qq = ''
    query.pass = ''
    query.kcname = ''
    query.school = ''
    pagination.size = 10
    void loadList(true)
  }
  function handleRefresh() {
    void loadList()
  }
  function onSelectionChange(rows: DdlbOrderRow[]) {
    selectedRows.value = rows
  }
  function onPageChange(page: number) {
    pagination.current = page
    void loadList()
  }
  function onSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    query.limit = String(size)
    void loadList()
  }
</script>

<style scoped lang="scss">
  .ddlb-page {
    .table-card {
      border-radius: 14px;
    }
    .table-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
    }
    .table-title {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
    }
    .operation-cell {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 2px;
    }
    .more-trigger {
      padding: 0 2px;
      font-size: 12px;
    }
    .account-cell {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 4px;
      line-height: 1.45;
      white-space: normal;
      word-break: break-all;
    }
    .remarks-cell {
      line-height: 1.45;
      white-space: normal;
      word-break: break-all;
    }
    .remarks-text {
      white-space: normal;
      word-break: break-all;
    }
    .inline-copy-btn {
      padding: 0;
      min-height: auto;
      line-height: 1;
      display: inline-flex;
      vertical-align: baseline;
    }
    .remarks-copy-btn {
      margin-left: 4px;
    }
    .platform-cell {
      line-height: 1.45;
      white-space: normal;
      word-break: break-all;
    }
    .progress-cell-wrap {
      min-height: 44px;
      display: flex;
      align-items: center;
      justify-content: center;
    }
    .ddlb-progress {
      transform: translateY(3px);
    }
    .zhs-wrap {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
  }

  :deep(.ddlb-cid-popper .el-select-dropdown__item) {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
  }

  :deep(.status-badge) {
    border-color: var(--badge-border, #dcdfe6) !important;
    background: var(--badge-bg, #f4f4f5) !important;
    color: var(--badge-color, #606266) !important;
  }

  :deep(.status-badge.status-badge--pending) {
    --badge-bg: #eff6ff;
    --badge-border: #bfdbfe;
    --badge-color: #1d4ed8;
  }

  :deep(.status-badge.status-badge--processing) {
    --badge-bg: #fff7ed;
    --badge-border: #fed7aa;
    --badge-color: #c2410c;
  }

  :deep(.status-badge.status-badge--running) {
    --badge-bg: #ecfeff;
    --badge-border: #a5f3fc;
    --badge-color: #0e7490;
  }

  :deep(.status-badge.status-badge--done) {
    --badge-bg: #ecfdf5;
    --badge-border: #a7f3d0;
    --badge-color: #047857;
  }

  :deep(.status-badge.status-badge--retrying) {
    --badge-bg: #f5f3ff;
    --badge-border: #ddd6fe;
    --badge-color: #6d28d9;
  }

  :deep(.status-badge.status-badge--failed) {
    --badge-bg: #fef2f2;
    --badge-border: #fecaca;
    --badge-color: #b91c1c;
  }

  :deep(.status-badge.status-badge--paused) {
    --badge-bg: #fffbeb;
    --badge-border: #fde68a;
    --badge-color: #a16207;
  }

  :deep(.status-badge.status-badge--cancelled) {
    --badge-bg: #f1f5f9;
    --badge-border: #cbd5e1;
    --badge-color: #334155;
  }

  :deep(.status-badge.status-badge--queued) {
    --badge-bg: #eef2ff;
    --badge-border: #c7d2fe;
    --badge-color: #4338ca;
  }

  :deep(.status-badge.status-badge--review) {
    --badge-bg: #fff1f2;
    --badge-border: #fecdd3;
    --badge-color: #be123c;
  }

  :deep(.status-badge.status-badge--other) {
    --badge-bg: #f8fafc;
    --badge-border: #e2e8f0;
    --badge-color: #475569;
  }
</style>






