<template>
  <div class="yjdj-page" v-loading="loading">
    <ArtSearchBar
      class="yjdj-search"
      v-show="showSearchBar"
      v-model="searchForm"
      :items="searchItems"
      :span="6"
      :is-expand="false"
      :show-expand="true"
      :search-button-first="true"
      @search="search"
      @reset="resetFilters"
    />

    <ElCard shadow="never" class="main-card art-table-card yjdj-table-card">
      <template #header>
        <div class="card-head">
          <h3>一键对接</h3>
          <ElSpace wrap>
            <ElTag type="success" effect="light">{{ filteredGoods.length }} 条</ElTag>
            <ElTag type="info" effect="plain">已勾选 {{ selectedCount }} 条</ElTag>
            <ElTag type="warning" effect="plain">上次同步 {{ lastCacheAt || '-' }}</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="yjdj-table-card"
        @refresh="refreshRemote"
      >
        <template #left>
          <ElSpace wrap class="toolbar-left-actions">
            <ElButton type="success" :loading="actionLoading.batchAdd" @click="batchAdd">
              确认上架
            </ElButton>
            <ElButton type="primary" plain :loading="actionLoading.balance" @click="checkBalance">
              查余额
            </ElButton>
            <ElButton :loading="actionLoading.refresh" @click="refreshRemote">刷新货源</ElButton>
            <ElDropdown @command="handleQuickCommand">
              <ElButton>
                快捷操作
                <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem command="replaceKeyword">关键词更换</ElDropdownItem>
                  <ElDropdownItem command="updatePrice">更新已对接商品价格</ElDropdownItem>
                  <ElDropdownItem command="updateContent">更新已对接商品说明</ElDropdownItem>
                  <ElDropdownItem command="updateName">更新已上架商品名称</ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <section class="dock-bar">
        <ElForm
          class="dock-form"
          :label-position="isMobile ? 'top' : 'left'"
          :label-width="isMobile ? 'auto' : '74px'"
        >
          <div class="dock-grid">
            <ElFormItem label="上架分类" class="dock-item cate-item">
              <ElSelect
                v-model="dock.cateId"
                clearable
                filterable
                placeholder="请选择分类"
                @change="onCateSelectChange"
              >
                <ElOption label="请选择分类" value="" />
                <ElOption label="+ 添加新分类" :value="CREATE_CATE_SENTINEL" />
                <ElOption
                  v-for="item in localCateList"
                  :key="String(item.id)"
                  :label="toText(item.name || item.id)"
                  :value="String(item.id)"
                />
              </ElSelect>
            </ElFormItem>

            <ElFormItem label="加价方式" class="dock-item mode-item">
              <ElSelect v-model="dock.addMode">
                <ElOption label="加法" value="1" />
                <ElOption label="乘法" value="2" />
                <ElOption label="乘后加" value="3" />
              </ElSelect>
            </ElFormItem>

            <ElFormItem label="加价系数" class="dock-item rate-item">
              <ElInputNumber
                v-model="dock.addCode"
                :min="0"
                :step="0.01"
                :precision="2"
                class="w-full"
              />
            </ElFormItem>

            <ElFormItem
              label="固定加价"
              class="dock-item plus-item"
              :class="{ hidden: dock.addMode !== '3' }"
            >
              <ElInputNumber
                v-model="dock.addPlus"
                :min="0"
                :step="0.01"
                :precision="2"
                class="w-full"
              />
            </ElFormItem>
          </div>
        </ElForm>
      </section>

      <ArtTable
        ref="goodsTableRef"
        row-key="cid"
        :loading="loading"
        :data="pageGoods"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无商品"
        empty-height="360px"
        @selection-change="onGoodsSelectionChange"
        @pagination:current-change="(v) => (page.current = v)"
        @pagination:size-change="onSizeChange"
      >
        <template #operation="{ row }">
          <ElButton
            v-if="!isDocked(row)"
            type="primary"
            text
            size="small"
            :loading="actionLoading.quickCid === goodsCid(row)"
            @click="quickDock(row)"
          >
            一键对接
          </ElButton>
          <ElTag v-else type="success" size="small">已对接</ElTag>
        </template>

        <template #fenleiName="{ row }">
          {{ row.fenleiname || row.category_name || row.fenlei || '未配置' }}
        </template>

        <template #name="{ row }">
          <div class="name-cell" :title="toText(row.name || '')">{{ row.name || '-' }}</div>
        </template>

        <template #newPrice="{ row }">
          <span class="mono">{{ newPrice(row) }}</span>
        </template>

        <template #localPrice="{ row }">
          <span class="mono">{{ row.localPrice ?? '-' }}</span>
        </template>

        <template #price="{ row }">
          <span class="mono">{{ row.price ?? '-' }}</span>
        </template>

        <template #dockStatus="{ row }">
          <ElTag :type="isDocked(row) ? 'success' : 'info'" size="small">
            {{ isDocked(row) ? '已对接' : '未对接' }}
          </ElTag>
        </template>
      </ArtTable>

      <div v-if="taskList.length" class="task-board">
        <div class="task-board-title">批量任务队列</div>
        <div v-for="task in taskList" :key="task.id" class="task-item">
          <div class="task-item-head">
            <div class="task-title"
              >{{ taskActionLabel(task.action) }} #{{ task.id.slice(0, 8) }}</div
            >
            <ElTag :type="taskStatusType(task.status)" size="small">{{ task.status }}</ElTag>
          </div>
          <ElProgress
            :percentage="Number(task.progress || 0)"
            :status="
              task.status === 'failed'
                ? 'exception'
                : task.status === 'success'
                  ? 'success'
                  : undefined
            "
            :stroke-width="8"
          />
          <div class="task-meta">
            处理 {{ task.processed || 0 }}/{{ task.total || 0 }}，成功
            {{ task.successCount || 0 }}，失败
            {{ task.failCount || 0 }}
          </div>
          <div class="task-actions">
            <ElButton
              v-if="task.retryable"
              text
              type="danger"
              size="small"
              @click="retryTask(task)"
            >
              重试失败项
            </ElButton>
            <span class="task-msg">{{ task.message || '-' }}</span>
          </div>
        </div>
      </div>
    </ElCard>

    <ElDialog
      v-model="createCateVisible"
      title="新建分类"
      width="420px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <ElForm label-position="top" @submit.prevent>
        <ElFormItem label="分类名称">
          <ElInput
            v-model.trim="createCateName"
            maxlength="11"
            show-word-limit
            placeholder="请输入分类名称（最多11字）"
            @keyup.enter="submitCreateCate"
          />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="createCateVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="actionLoading.createCate" @click="submitCreateCate">
          确认新建
        </ElButton>
      </template>
    </ElDialog>

    <ElDialog
      v-model="replaceDialogVisible"
      title="关键词更换"
      width="460px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <ElForm label-position="top" @submit.prevent>
        <ElFormItem label="旧关键词">
          <ElInput v-model.trim="ops.oldKeyword" placeholder="要替换的关键词" />
        </ElFormItem>
        <ElFormItem label="新关键词">
          <ElInput v-model="ops.newKeyword" placeholder="替换为的关键词（可空）" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="replaceDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="actionLoading.replaceKeyword" @click="replaceKeyword">
          执行更换
        </ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { ArrowDown } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchYjdjAddClass,
    fetchYjdjCreateTask,
    fetchYjdjCheckBalance,
    fetchYjdjCreateFenlei,
    fetchYjdjFenleiList,
    fetchYjdjGoods,
    fetchYjdjHuoyuanList,
    fetchYjdjPreviewAddClass,
    fetchYjdjRefreshRemote,
    fetchYjdjReplaceKeyword,
    fetchYjdjTaskList,
    fetchYjdjTaskRetry,
    fetchYjdjUpdateName,
    type YjdjFenleiItem,
    type YjdjGoodsItem,
    type YjdjHuoyuanItem,
    type YjdjTaskItem
  } from '@/api/xtgl/sppz/yjdjapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Yjdj' })

  const interfaceOptions = [
    { value: '1', label: '通用接口' },
    { value: '2', label: '高级接口' },
    { value: '3', label: '海贼王接口' },
    { value: '4', label: '爱学习接口' },
    { value: '5', label: '学妹接口' },
    { value: '6', label: 'Benz接口' }
  ]

  const loadingCount = ref(0)
  const loading = computed(() => loadingCount.value > 0)
  const isMobile = ref((window.innerWidth || document.documentElement.clientWidth) <= 768)
  const pageVisible = ref(document.visibilityState !== 'hidden')
  const showSearchBar = ref(true)

  const actionLoading = reactive({
    balance: false,
    refresh: false,
    batchAdd: false,
    quickCid: '',
    createCate: false,
    taskPolling: false,
    replaceKeyword: false,
    updatePrice: false,
    updateContent: false,
    updateName: false
  })
  const searchForm = reactive({
    interfaceType: '',
    currentHid: undefined as number | undefined,
    keywords: '',
    searchCate: '',
    searchCid: '',
    advCate: '',
    dockStatus: ''
  })
  const interfaceType = computed({
    get: () => String(searchForm.interfaceType || ''),
    set: (value: string) => {
      searchForm.interfaceType = String(value || '')
    }
  })
  const currentHid = computed<number | null>({
    get: () => {
      const n = Number(searchForm.currentHid)
      return Number.isFinite(n) && n > 0 ? n : null
    },
    set: (value) => {
      searchForm.currentHid = value == null ? undefined : Number(value)
    }
  })
  const currentHuoyuanName = ref('')
  const lastCacheAt = ref('')

  const huoyuanList = ref<YjdjHuoyuanItem[]>([])
  const localCateList = ref<YjdjFenleiItem[]>([])
  const allGoods = ref<YjdjGoodsItem[]>([])
  const remoteCate = ref<Array<Record<string, any>>>([])

  const dock = reactive({
    cateId: '',
    addMode: '2',
    addCode: 5,
    addPlus: 0
  })

  const page = reactive({
    current: 1,
    size: 10
  })
  const CREATE_CATE_SENTINEL = '__create_fenlei__'

  const pageSizes = computed(() => [10, 50, 100, 200, 500, 1000, 2000, 5000])
  const paginationOptions = computed(() => ({
    pageSizes: pageSizes.value,
    align: 'center' as const,
    layout: isMobile.value ? 'prev, pager, next' : 'total, prev, pager, next, sizes, jumper'
  }))
  const goodsTableRef = ref<any>()
  const selectedCidSet = ref<Set<string>>(new Set())
  const taskList = ref<YjdjTaskItem[]>([])
  let taskTimer: number | null = null
  const notifiedTaskStatus = new Map<string, string>()

  const ops = reactive({
    oldKeyword: '',
    newKeyword: ''
  })
  const createCateVisible = ref(false)
  const replaceDialogVisible = ref(false)
  const createCateName = ref('')

  const isAdvanced = computed(() =>
    ['2', '3', '4', '5', '6'].includes(String(interfaceType.value || ''))
  )

  const advancedCateOptions = computed(() => {
    if (!isAdvanced.value) {
      return [] as Array<{ value: string; label: string }>
    }

    const map = new Map<string, string>()
    const t = String(interfaceType.value || '')

    if ((t === '3' || t === '4') && remoteCate.value.length) {
      remoteCate.value.forEach((item) => {
        const id = toText(item?.id ?? item?.fenlei).trim()
        if (!id) return
        map.set(id, toText(item?.name ?? item?.fenleiname ?? id).trim() || id)
      })
    } else {
      allGoods.value.forEach((item) => {
        const id = toText(item?.fenlei).trim()
        if (!id) return
        map.set(id, toText(item?.fenleiname ?? item?.category_name ?? id).trim() || id)
      })
    }

    return Array.from(map.entries())
      .map(([value, label]) => ({ value, label }))
      .sort((a, b) => {
        const na = Number(a.value)
        const nb = Number(b.value)
        if (Number.isFinite(na) && Number.isFinite(nb)) {
          return na - nb
        }
        return a.value.localeCompare(b.value)
      })
  })

  const huoyuanOptions = computed(() =>
    huoyuanList.value.map((item) => ({
      label: toText(item.name || `货源#${item.hid}`),
      value: Number(item.hid)
    }))
  )

  const searchItems = computed(() => [
    {
      key: 'interfaceType',
      label: '接口类型',
      type: 'select',
      props: {
        clearable: true,
        placeholder: '请选择接口',
        options: interfaceOptions.map((item) => ({ label: item.label, value: item.value }))
      }
    },
    {
      key: 'currentHid',
      label: '货源选择',
      type: 'select',
      props: {
        clearable: true,
        filterable: true,
        placeholder: '请选择货源',
        options: huoyuanOptions.value
      }
    },
    {
      key: 'keywords',
      label: '关键词',
      type: 'input',
      props: {
        clearable: true,
        placeholder: '课程名称 / CID'
      }
    },
    {
      key: 'advCate',
      label: '分类',
      type: 'select',
      hidden: !isAdvanced.value,
      props: {
        clearable: true,
        filterable: true,
        placeholder: '全部分类',
        options: [{ label: '全部分类', value: '' }, ...advancedCateOptions.value]
      }
    },
    {
      key: 'searchCate',
      label: '分类',
      type: 'input',
      hidden: isAdvanced.value,
      props: {
        clearable: true,
        placeholder: '请输入分类编号'
      }
    },
    {
      key: 'searchCid',
      label: 'CID',
      type: 'input',
      props: {
        clearable: true,
        placeholder: '输入商品 CID'
      }
    },
    {
      key: 'dockStatus',
      label: '对接状态',
      type: 'select',
      props: {
        options: [
          { label: '全部', value: '' },
          { label: '已对接', value: 'docked' },
          { label: '未对接', value: 'undocked' }
        ]
      }
    }
  ])

  const columnChecks = ref<ColumnOption<YjdjGoodsItem>[]>([
    { type: 'selection', width: 46, align: 'center', disabled: true },
    {
      prop: 'operation',
      label: '一键对接',
      width: 98,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { prop: 'cid', label: 'CID', width: 84, align: 'center', sortable: true },
    { prop: 'fenleiName', label: '分类', width: 120, useSlot: true, align: 'center' },
    { prop: 'name', label: '课程名称', minWidth: 190, useSlot: true },
    { prop: 'newPrice', label: '加价价格', width: 100, useSlot: true, align: 'center' },
    { prop: 'localPrice', label: '当前价格', width: 100, useSlot: true, align: 'center' },
    { prop: 'price', label: '课程价格', width: 100, useSlot: true, align: 'center' },
    { prop: 'dockStatus', label: '对接状态', width: 100, useSlot: true, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  const filteredGoods = computed(() => {
    const kw = searchForm.keywords.trim().toLowerCase()
    const commonCate = searchForm.searchCate.trim()
    const cid = searchForm.searchCid.trim()
    const advCate = searchForm.advCate.trim()
    const dockStatus = searchForm.dockStatus
    return allGoods.value.filter((item) => {
      if (kw) {
        const name = toText(item.name).toLowerCase()
        const rowCid = goodsCid(item).toLowerCase()
        if (!name.includes(kw) && !rowCid.includes(kw)) return false
      }
      if (isAdvanced.value) {
        if (advCate && toText(item.fenlei).trim() !== advCate) return false
      } else if (commonCate && toText(item.fenlei).trim() !== commonCate) {
        return false
      }
      if (cid && goodsCid(item) !== cid) return false
      if (dockStatus === 'docked' && !isDocked(item)) return false
      if (dockStatus === 'undocked' && isDocked(item)) return false
      return true
    })
  })

  const pageGoods = computed(() => {
    const start = (page.current - 1) * page.size
    return filteredGoods.value.slice(start, start + page.size)
  })

  const pagination = computed(() => ({
    current: page.current,
    size: page.size,
    total: filteredGoods.value.length
  }))

  const selectedCount = computed(() => {
    const allowSet = new Set(filteredGoods.value.filter((item) => !isDocked(item)).map(goodsCid))
    let count = 0
    selectedCidSet.value.forEach((cid) => {
      if (allowSet.has(cid)) count++
    })
    return count
  })

  onMounted(async () => {
    window.addEventListener('resize', onResize, { passive: true })
    document.addEventListener('visibilitychange', onVisibilityChange)
    page.size = 10
    startTaskPolling()
    await Promise.all([loadHuoyuan(), loadFenlei()])
  })

  onUnmounted(() => {
    window.removeEventListener('resize', onResize)
    document.removeEventListener('visibilitychange', onVisibilityChange)
    stopTaskPolling()
  })

  watch(
    () => searchForm.interfaceType,
    (value, oldValue) => {
      if (value === oldValue) return
      onInterfaceChange()
    }
  )

  watch(
    () => searchForm.currentHid,
    (value, oldValue) => {
      if (value === oldValue) return
      onHuoyuanChange(value == null ? null : Number(value))
    }
  )

  watch(
    () => filteredGoods.value.length,
    () => {
      const maxPage = Math.max(1, Math.ceil(filteredGoods.value.length / page.size))
      if (page.current > maxPage) page.current = maxPage
      nextTick(syncSelection)
    }
  )

  watch(
    () => [page.current, page.size],
    () => nextTick(syncSelection)
  )

  watch(
    () => isMobile.value,
    () => {
      if (!pageSizes.value.includes(page.size)) {
        page.size = 10
        page.current = 1
      }
    }
  )

  function onResize() {
    isMobile.value = (window.innerWidth || document.documentElement.clientWidth) <= 768
  }

  function onVisibilityChange() {
    pageVisible.value = document.visibilityState !== 'hidden'
    if (pageVisible.value) {
      void loadTaskList(true)
    }
  }

  function toText(v: unknown) {
    return v == null ? '' : String(v)
  }

  function goodsCid(row: YjdjGoodsItem) {
    return toText(row?.cid).trim()
  }

  function isDocked(row: YjdjGoodsItem) {
    const value = (row as Record<string, unknown>)?.has
    if (value === true || value === 1 || value === '1') return true
    if (typeof value === 'string') {
      const text = value.trim().toLowerCase()
      return text === 'true' || text === 'yes'
    }
    return false
  }

  function newPrice(row: YjdjGoodsItem) {
    const price = Number(row.price)
    if (!Number.isFinite(price)) return '-'
    const mode = toText(dock.addMode || '2')
    const code = Number(dock.addCode)
    const plus = Number(dock.addPlus)
    if (!Number.isFinite(code) || code <= 0) return price.toFixed(2)
    if (mode === '1') return (price + code).toFixed(2)
    if (mode === '3') return (price * code + (Number.isFinite(plus) ? plus : 0)).toFixed(2)
    return (price * code).toFixed(2)
  }

  function buildPricingPayload() {
    return {
      addMode: dock.addMode,
      addCode: Number(dock.addCode || 0),
      addPlus: Number(dock.addPlus || 0)
    }
  }

  function normalizeGoods(item: YjdjGoodsItem) {
    const row = { ...item, has: isDocked(item) }
    if (
      isDocked(row) &&
      (row.localPrice === null || row.localPrice === undefined || row.localPrice === '')
    ) {
      row.localPrice = newPrice(row)
    }
    return row
  }

  function resolveErr(error: unknown, fallback: string) {
    if (!isHttpError(error)) return fallback
    const raw = error as { message?: string; data?: { msg?: string; message?: string } }
    const msg = toText(raw?.message).trim()
    const backendMsg = toText(raw?.data?.msg || raw?.data?.message).trim()
    const finalMsg = backendMsg || msg
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号无权限，仅管理员可操作'
    if (error.code === 404) return '接口不存在，请确认后端已更新'
    if (finalMsg.toLowerCase().includes('no static resource')) {
      return '接口不存在，请确认后端已更新并重启'
    }
    if (error.code >= 400 && error.code < 500 && finalMsg) return finalMsg
    if (error.code >= 500) return '后端服务异常，请稍后重试'
    return fallback
  }

  async function withLoading<T>(fn: () => Promise<T>) {
    loadingCount.value++
    try {
      return await fn()
    } finally {
      loadingCount.value = Math.max(0, loadingCount.value - 1)
    }
  }

  function pruneSelected() {
    const allowSet = new Set(allGoods.value.filter((item) => !isDocked(item)).map(goodsCid))
    const next = new Set<string>()
    selectedCidSet.value.forEach((cid) => {
      if (allowSet.has(cid)) next.add(cid)
    })
    selectedCidSet.value = next
  }

  function syncSelection() {
    const table = goodsTableRef.value?.elTableRef
    if (!table) return
    table.clearSelection()
    pageGoods.value.forEach((row) => {
      if (!isDocked(row) && selectedCidSet.value.has(goodsCid(row))) {
        table.toggleRowSelection(row, true)
      }
    })
  }

  async function loadHuoyuan() {
    try {
      const list = await withLoading(() => fetchYjdjHuoyuanList())
      huoyuanList.value = Array.isArray(list) ? list : []
      refreshCurrentHuoyuanName()
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '获取货源失败'))
    }
  }

  async function loadFenlei() {
    try {
      const list = await withLoading(() => fetchYjdjFenleiList())
      localCateList.value = Array.isArray(list) ? list : []
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '获取分类失败'))
    }
  }

  async function loadGoods() {
    if (!currentHid.value) {
      ElMessage.warning('请先选择货源')
      return
    }
    if (!interfaceType.value) {
      ElMessage.warning('请先选择接口类型')
      return
    }

    try {
      await loadFenlei()
      const data = await withLoading(() =>
        fetchYjdjGoods({
          hid: currentHid.value as number,
          interfaceType: interfaceType.value
        })
      )
      allGoods.value = (data?.data || []).map(normalizeGoods)
      remoteCate.value = data?.remoteCate || []
      lastCacheAt.value = toText(data?.lastCacheAt || '')
      page.current = 1
      pruneSelected()
      nextTick(syncSelection)
      ElMessage.success(`已获取 ${allGoods.value.length} 条商品`)
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '获取商品列表失败'))
    }
  }

  function onInterfaceChange() {
    searchForm.advCate = ''
    searchForm.searchCate = ''
    page.current = 1
    if (!interfaceType.value) {
      allGoods.value = []
      remoteCate.value = []
      selectedCidSet.value = new Set()
      return
    }
    if (currentHid.value) {
      void loadGoods()
    }
  }

  function refreshCurrentHuoyuanName() {
    const hid = Number(currentHid.value)
    if (!Number.isFinite(hid) || hid <= 0) {
      currentHuoyuanName.value = ''
      return
    }
    const hit = huoyuanList.value.find((row) => Number(row.hid) === hid)
    currentHuoyuanName.value = hit ? toText(hit.name || `货源#${hit.hid}`) : ''
  }

  function onHuoyuanChange(value: number | string | null) {
    const hid = Number(value)
    if (!Number.isFinite(hid) || hid <= 0) {
      currentHid.value = null
      currentHuoyuanName.value = ''
      allGoods.value = []
      remoteCate.value = []
      selectedCidSet.value = new Set()
      lastCacheAt.value = ''
      return
    }
    currentHid.value = hid
    refreshCurrentHuoyuanName()
    selectedCidSet.value = new Set()
    page.current = 1
    if (!interfaceType.value) {
      ElMessage.warning('请先选择接口类型')
      return
    }
    void loadGoods()
  }

  function onCateSelectChange(value: string | number) {
    const safeValue = String(value || '').trim()
    if (safeValue !== CREATE_CATE_SENTINEL) {
      return
    }
    dock.cateId = ''
    openCreateCateDialog()
  }

  function onGoodsSelectionChange(rows: YjdjGoodsItem[]) {
    const next = new Set(selectedCidSet.value)
    pageGoods.value.forEach((row) => next.delete(goodsCid(row)))
    rows.forEach((row) => {
      if (!isDocked(row)) next.add(goodsCid(row))
    })
    selectedCidSet.value = next
  }

  function search() {
    page.current = 1
    nextTick(syncSelection)
  }

  function resetFilters() {
    searchForm.interfaceType = ''
    searchForm.currentHid = undefined
    searchForm.keywords = ''
    searchForm.searchCate = ''
    searchForm.searchCid = ''
    searchForm.advCate = ''
    searchForm.dockStatus = ''
    page.current = 1
    nextTick(syncSelection)
  }

  function onSizeChange(size: number) {
    page.size = size
    page.current = 1
  }

  function handleQuickCommand(command: string | number) {
    const cmd = String(command || '')
    if (cmd === 'replaceKeyword') {
      replaceDialogVisible.value = true
      return
    }
    if (cmd === 'updatePrice') {
      void updatePrice()
      return
    }
    if (cmd === 'updateContent') {
      void updateContent()
      return
    }
    if (cmd === 'updateName') {
      void updateName()
    }
  }

  function taskActionLabel(action: string) {
    if (action === 'addClass') return '批量上架'
    if (action === 'updatePrice') return '更新价格'
    if (action === 'updateContent') return '更新说明'
    return action || '任务'
  }

  function taskStatusType(status: string) {
    if (status === 'success') return 'success'
    if (status === 'failed') return 'danger'
    if (status === 'running') return 'warning'
    return 'info'
  }

  function startTaskPolling() {
    if (taskTimer != null) return
    if (pageVisible.value) {
      void loadTaskList(true)
    }
    taskTimer = window.setInterval(() => {
      if (!pageVisible.value) return
      void loadTaskList()
    }, 2500)
  }

  function stopTaskPolling() {
    if (taskTimer != null) {
      window.clearInterval(taskTimer)
      taskTimer = null
    }
  }

  async function loadTaskList(force = false) {
    if (!force && !pageVisible.value) return
    if (actionLoading.taskPolling) return
    actionLoading.taskPolling = true
    try {
      const list = await fetchYjdjTaskList({ limit: 12 })
      taskList.value = Array.isArray(list) ? list : []
      handleTaskNotifications(taskList.value)
    } catch {
      // 任务面板失败不打断主流程
    } finally {
      actionLoading.taskPolling = false
    }
  }

  function handleTaskNotifications(list: YjdjTaskItem[]) {
    list.forEach((task) => {
      const key = task.id
      const prev = notifiedTaskStatus.get(key)
      if (prev === task.status) return
      notifiedTaskStatus.set(key, task.status)
      if (task.status === 'success') {
        ElMessage.success(`${taskActionLabel(task.action)}任务完成`)
        if (currentHid.value) {
          void loadGoods()
        }
      } else if (task.status === 'failed') {
        ElMessage.warning(`${taskActionLabel(task.action)}任务有失败项，可重试`)
      }
    })
  }

  async function retryTask(task: YjdjTaskItem) {
    if (!task?.id) return
    try {
      const ret = await fetchYjdjTaskRetry({ taskId: task.id })
      ElMessage.success(`已创建重试任务：${ret.taskId}`)
      await loadTaskList()
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '重试任务创建失败'))
    }
  }

  function openCreateCateDialog() {
    createCateName.value = ''
    createCateVisible.value = true
  }

  async function submitCreateCate() {
    const name = createCateName.value.trim()
    if (!name) return ElMessage.warning('请输入分类名称')
    if (name.length > 11) return ElMessage.warning('分类名称长度不能超过11')

    actionLoading.createCate = true
    try {
      const ret = await fetchYjdjCreateFenlei({ name })
      await loadFenlei()
      const newId = toText(ret?.id).trim()
      if (newId) {
        dock.cateId = newId
      }
      createCateVisible.value = false
      ElMessage.success(`分类已新建：${name}`)
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '新建分类失败'))
    } finally {
      actionLoading.createCate = false
    }
  }

  async function quickDock(row: YjdjGoodsItem) {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')
    if (!interfaceType.value) return ElMessage.warning('请先选择接口类型')
    if (!dock.cateId) return ElMessage.warning('请选择上架分类')

    const cid = goodsCid(row)
    if (!cid) return ElMessage.warning('商品 CID 无效')

    actionLoading.quickCid = cid
    try {
      const ret = await fetchYjdjAddClass({
        hid: currentHid.value,
        cateId: dock.cateId,
        ...buildPricingPayload(),
        interfaceType: interfaceType.value,
        list: [cid]
      })
      ElMessage.success(
        `上架成功：新增 ${Number(ret.okNum || 0)}，失败 ${Number(ret.errorNum || 0)}`
      )
      allGoods.value = allGoods.value.map((item) =>
        goodsCid(item) === cid ? { ...item, has: true, localPrice: newPrice(item) } : item
      )
      const next = new Set(selectedCidSet.value)
      next.delete(cid)
      selectedCidSet.value = next
      nextTick(syncSelection)
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '上架失败'))
    } finally {
      actionLoading.quickCid = ''
    }
  }

  async function batchAdd() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')
    if (!interfaceType.value) return ElMessage.warning('请先选择接口类型')
    if (!dock.cateId) return ElMessage.warning('请选择上架分类')

    const cids = Array.from(selectedCidSet.value)
    if (!cids.length) return ElMessage.warning('请勾选未对接商品')

    actionLoading.batchAdd = true
    try {
      const preview = await fetchYjdjPreviewAddClass({
        hid: currentHid.value,
        cateId: dock.cateId,
        ...buildPricingPayload(),
        interfaceType: interfaceType.value,
        list: cids
      })
      const previewLines = [
        `本次勾选：${preview.selectedCount}`,
        `可新增：${preview.willAddCount}`,
        `已存在：${preview.existsCount}`,
        `上游缺失：${preview.missingCount}`
      ]
      if (preview.missingSample?.length) {
        previewLines.push(`缺失示例：${preview.missingSample.slice(0, 8).join('、')}`)
      }

      if (preview.willAddCount <= 0) {
        ElMessage.warning('预检结果：没有可新增商品')
        return
      }

      await ElMessageBox.confirm(previewLines.join('\n'), '上架前预检', {
        type: 'warning',
        confirmButtonText: '确认提交任务',
        cancelButtonText: '取消'
      })

      const task = await fetchYjdjCreateTask({
        action: 'addClass',
        payload: {
          hid: currentHid.value,
          cateId: dock.cateId,
          ...buildPricingPayload(),
          interfaceType: interfaceType.value,
          list: cids
        }
      })
      ElMessage.success(`已创建上架任务：${task.taskId}`)
      selectedCidSet.value = new Set()
      nextTick(syncSelection)
      await loadTaskList()
    } catch (error: unknown) {
      if (toText((error as { message?: string })?.message).includes('cancel')) return
      ElMessage.error(resolveErr(error, '上架失败'))
    } finally {
      actionLoading.batchAdd = false
    }
  }

  async function refreshRemote() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')
    if (!interfaceType.value) return ElMessage.warning('请先选择接口类型')

    actionLoading.refresh = true
    try {
      const ret = await fetchYjdjRefreshRemote({
        hid: currentHid.value,
        interfaceType: interfaceType.value
      })
      lastCacheAt.value = toText(ret.lastCacheAt || '')
      ElMessage.success(ret.msg || '刷新货源成功')
      await loadGoods()
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '刷新失败'))
    } finally {
      actionLoading.refresh = false
    }
  }

  async function checkBalance() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')

    actionLoading.balance = true
    try {
      const ret = await fetchYjdjCheckBalance({ hid: currentHid.value })
      ElMessage.info(`当前货源 ${ret.name || ''} 剩余 ${ret.balance || 0} 积分（已写入数据库）`)
      await loadHuoyuan()
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '查询余额失败'))
    } finally {
      actionLoading.balance = false
    }
  }

  async function replaceKeyword() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')

    const oldKeyword = ops.oldKeyword.trim()
    if (!oldKeyword) return ElMessage.warning('请输入旧关键词')

    actionLoading.replaceKeyword = true
    try {
      await fetchYjdjReplaceKeyword({
        hid: currentHid.value,
        oldKeyword,
        newKeyword: ops.newKeyword
      })
      ElMessage.success('替换关键词成功')
      replaceDialogVisible.value = false
      allGoods.value = allGoods.value.map((item) => {
        const oldName = toText(item.name)
        return oldName.includes(oldKeyword)
          ? { ...item, name: oldName.split(oldKeyword).join(ops.newKeyword) }
          : item
      })
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '关键词更换失败'))
    } finally {
      actionLoading.replaceKeyword = false
    }
  }

  async function updatePrice() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')

    actionLoading.updatePrice = true
    try {
      const task = await fetchYjdjCreateTask({
        action: 'updatePrice',
        payload: {
          hid: currentHid.value,
          ...buildPricingPayload(),
          interfaceType: interfaceType.value || '1'
        }
      })
      ElMessage.success(`已创建价格更新任务：${task.taskId}`)
      await loadTaskList()
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '更新价格失败'))
    } finally {
      actionLoading.updatePrice = false
    }
  }

  async function updateContent() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')

    actionLoading.updateContent = true
    try {
      const task = await fetchYjdjCreateTask({
        action: 'updateContent',
        payload: {
          hid: currentHid.value,
          interfaceType: interfaceType.value || '1'
        }
      })
      ElMessage.success(`已创建说明更新任务：${task.taskId}`)
      await loadTaskList()
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '更新说明失败'))
    } finally {
      actionLoading.updateContent = false
    }
  }

  async function updateName() {
    if (!currentHid.value) return ElMessage.warning('请先选择货源')

    actionLoading.updateName = true
    try {
      const ret = await fetchYjdjUpdateName({
        hid: currentHid.value,
        interfaceType: interfaceType.value || '1'
      })
      ElMessage.success(`更新名称成功：更新 ${Number(ret.updatedCount || 0)} 条`)
    } catch (error: unknown) {
      ElMessage.error(resolveErr(error, '更新名称失败'))
    } finally {
      actionLoading.updateName = false
    }
  }
</script>

<style scoped lang="scss">
  .yjdj-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding-bottom: 8px;
  }

  .yjdj-search {
    :deep(.el-form-item) {
      margin-bottom: 12px;
    }

    :deep(.el-form-item__label) {
      padding-bottom: 6px;
      line-height: 1.2;
    }

    :deep(.el-input__wrapper),
    :deep(.el-select__wrapper),
    :deep(.el-input-number .el-input__wrapper) {
      min-height: 36px;
    }

    :deep(.action-buttons-wrapper .el-button) {
      min-width: 92px;
      height: 34px;
    }

    :deep(.action-buttons-wrapper) {
      display: flex;
      align-items: center;
      gap: 10px;
      margin-bottom: 12px;
    }
  }

  .yjdj-table-card {
    border: 1px solid var(--el-border-color-lighter);

    :deep(.el-card__header) {
      padding: 12px 14px;
      border-bottom: 1px solid var(--el-border-color-lighter);
    }

    :deep(.el-card__body) {
      padding: 12px;
    }
  }

  .card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;

    h3 {
      margin: 0;
      font-size: 18px;
      font-weight: 700;
    }
  }

  .toolbar-left-actions {
    :deep(.el-button) {
      min-width: 92px;
      height: 34px;
    }
  }

  .dock-bar {
    margin-top: 10px;
    margin-bottom: 12px;
    padding: 0;
  }

  .dock-grid {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    gap: 10px 14px;
  }

  .dock-form {
    :deep(.el-form-item) {
      margin-bottom: 0;
    }

    :deep(.el-form-item__content) {
      min-width: 0;
    }
  }

  .dock-item {
    :deep(.el-form-item__label) {
      font-size: 13px;
      color: var(--el-text-color-secondary);
      line-height: 34px;
    }

    :deep(.el-input__wrapper),
    :deep(.el-select__wrapper),
    :deep(.el-input-number .el-input__wrapper) {
      min-height: 34px;
    }
  }

  .cate-item {
    width: 320px;
  }

  .mode-item {
    width: 220px;
  }

  .rate-item {
    width: 188px;
  }

  .plus-item {
    width: 188px;
  }

  .hidden {
    display: none;
  }

  .name-cell {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    line-height: 1.35;
  }

  .mono {
    font-family: Menlo, Monaco, Consolas, 'Courier New', monospace;
    font-variant-numeric: tabular-nums;
  }

  .task-board {
    margin-top: 12px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 10px;
    background: var(--el-bg-color-overlay);
    padding: 10px;
  }

  .task-board-title {
    font-size: 13px;
    font-weight: 700;
    margin-bottom: 8px;
  }

  .task-item + .task-item {
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px dashed var(--el-border-color-light);
  }

  .task-item-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 6px;
  }

  .task-title {
    font-size: 12px;
    font-weight: 600;
  }

  .task-meta {
    margin-top: 4px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .task-actions {
    margin-top: 4px;
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .task-msg {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .w-full {
    width: 100%;
  }

  :deep(.el-table .cell) {
    padding-left: 8px;
    padding-right: 8px;
  }

  @media (max-width: 1200px) {
    .cate-item {
      width: 280px;
    }

    .mode-item {
      width: 210px;
    }

    .rate-item,
    .plus-item {
      width: 176px;
    }
  }

  @media (max-width: 768px) {
    .yjdj-table-card {
      :deep(.el-card__header) {
        padding: 10px 12px;
      }

      :deep(.el-card__body) {
        padding: 10px;
      }
    }

    .cate-item,
    .mode-item,
    .rate-item,
    .plus-item {
      width: 100%;
    }

    .card-head {
      h3 {
        font-size: 16px;
      }
    }

    .dock-form {
      :deep(.el-form-item) {
        margin-bottom: 8px;
      }
    }
  }
</style>
