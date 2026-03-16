<template>
  <div class="yjdj-page" v-loading="loading">
    <ElRow :gutter="12" class="layout-row">
      <ElCol :xs="24" :md="7" :lg="6" class="left-pane">
        <ElCard shadow="never" class="left-card">
          <template #header>
            <div class="card-head">
              <h3>货源配置</h3>
              <ElTag type="success" effect="light">{{ huoyuanList.length }} 条</ElTag>
            </div>
          </template>

          <ElForm label-position="top">
            <ElFormItem label="接口类型">
              <ElSelect
                v-model="interfaceType"
                clearable
                placeholder="请选择接口"
                @change="onInterfaceChange"
              >
                <ElOption
                  v-for="item in interfaceOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </ElSelect>
            </ElFormItem>

            <ElFormItem label="货源选择">
              <ElSelect
                v-model="currentHid"
                clearable
                filterable
                placeholder="请选择货源"
                @change="onHuoyuanChange"
              >
                <ElOption
                  v-for="item in huoyuanList"
                  :key="String(item.hid)"
                  :label="toText(item.name || `货源#${item.hid}`)"
                  :value="Number(item.hid)"
                />
              </ElSelect>
            </ElFormItem>

            <div class="left-actions">
              <ElButton type="primary" :loading="actionLoading.balance" @click="checkBalance">
                查余额
              </ElButton>
            </div>
          </ElForm>

          <div class="ops-inline">
            <h4>关键词更换</h4>
            <ElForm label-position="top" @submit.prevent>
              <ElFormItem label="旧关键词">
                <ElInput v-model.trim="ops.oldKeyword" placeholder="要替换的关键词" />
              </ElFormItem>
              <ElFormItem label="新关键词">
                <ElInput v-model="ops.newKeyword" placeholder="替换为的关键词（可空）" />
              </ElFormItem>
              <ElButton
                type="warning"
                plain
                class="ops-main-btn"
                :loading="actionLoading.replaceKeyword"
                @click="replaceKeyword"
              >
                执行更换
              </ElButton>
            </ElForm>

            <h4 class="ops-title-gap">更新操作</h4>
            <div class="ops-inline-buttons">
              <ElButton type="primary" :loading="actionLoading.updatePrice" @click="updatePrice">
                更新已对接商品价格
              </ElButton>
              <ElButton
                type="primary"
                plain
                :loading="actionLoading.updateContent"
                @click="updateContent"
              >
                更新已对接商品说明
              </ElButton>
              <ElButton
                type="warning"
                plain
                :loading="actionLoading.updateName"
                @click="updateName"
              >
                更新已上架商品名称
              </ElButton>
            </div>
          </div>

          <div class="sync-row">
            <span class="sync-dot" :class="{ active: !!lastCacheAt }"></span>
            <span>上次同步：</span>
            <strong>{{ lastCacheAt || '-' }}</strong>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :md="17" :lg="18" class="right-pane">
        <ElCard shadow="never" class="main-card">
          <template #header>
            <div class="card-head">
              <h3>一键对接</h3>
              <ElTag type="info" effect="light">{{ filteredGoods.length }} 条</ElTag>
            </div>
          </template>

          <ElForm label-position="top" @submit.prevent>
            <div class="grid-4">
              <ElFormItem label="关键词">
                <ElInput
                  v-model.trim="filters.keywords"
                  clearable
                  placeholder="课程名称 / CID"
                  @keyup.enter="search"
                />
              </ElFormItem>

              <ElFormItem v-if="isAdvanced" label="分类（高级）">
                <ElSelect
                  v-model="filters.advCate"
                  clearable
                  filterable
                  placeholder="全部分类"
                  @change="search"
                >
                  <ElOption label="全部分类" value="" />
                  <ElOption
                    v-for="item in advancedCateOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </ElSelect>
              </ElFormItem>

              <ElFormItem v-else label="分类（通用）">
                <ElInput
                  v-model.trim="filters.searchCate"
                  clearable
                  placeholder="请输入分类编号"
                  @keyup.enter="search"
                />
              </ElFormItem>

              <ElFormItem label="CID">
                <ElInput
                  v-model.trim="filters.searchCid"
                  clearable
                  placeholder="输入商品 CID"
                  @keyup.enter="search"
                />
              </ElFormItem>

              <ElFormItem label="对接状态">
                <ElSelect v-model="filters.dockStatus" @change="search">
                  <ElOption label="全部" value="" />
                  <ElOption label="已对接" value="docked" />
                  <ElOption label="未对接" value="undocked" />
                </ElSelect>
              </ElFormItem>
            </div>

            <div class="search-actions">
              <ElButton type="primary" size="small" @click="search">搜索</ElButton>
              <ElButton size="small" @click="resetFilters">重置</ElButton>
              <ElButton
                type="primary"
                size="small"
                :loading="actionLoading.batchAdd"
                @click="batchAdd"
              >
                确认上架
              </ElButton>
              <ElButton plain size="small" :loading="actionLoading.refresh" @click="refreshRemote">
                刷新货源
              </ElButton>
            </div>
          </ElForm>

          <ElForm label-position="top" @submit.prevent>
            <div class="grid-3">
              <ElFormItem label="上架分类">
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

              <ElFormItem label="加价方式">
                <ElSelect v-model="dock.addMode">
                  <ElOption label="加法" value="1" />
                  <ElOption label="乘法" value="2" />
                  <ElOption label="乘后加" value="3" />
                </ElSelect>
              </ElFormItem>

              <ElFormItem label="加价系数">
                <ElInputNumber
                  v-model="dock.addCode"
                  :min="0"
                  :step="0.01"
                  :precision="2"
                  class="w-full"
                />
              </ElFormItem>

              <ElFormItem v-if="dock.addMode === '3'" label="固定加价">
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

          <div class="stat-row">
            <div
              >共计 <b>{{ filteredGoods.length }}</b> 条商品</div
            >
            <div
              >已勾选 <b>{{ selectedCount }}</b> 条</div
            >
            <div
              >当前货源： <b>{{ currentHuoyuanName || '-' }}</b></div
            >
            <div
              >当前接口： <b>{{ interfaceLabel(interfaceType) }}</b></div
            >
          </div>

          <ElTable
            ref="goodsTableRef"
            :data="pageGoods"
            row-key="cid"
            size="small"
            border
            max-height="calc(100vh - 520px)"
            empty-text="暂无商品"
            @selection-change="onGoodsSelectionChange"
          >
            <ElTableColumn
              type="selection"
              width="46"
              align="center"
              :selectable="(row) => !isDocked(row)"
            />

            <ElTableColumn label="一键对接" width="92" align="center">
              <template #default="{ row }">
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
            </ElTableColumn>

            <ElTableColumn prop="cid" label="CID" width="84" align="center" sortable />

            <ElTableColumn label="分类" width="120" align="center">
              <template #default="{ row }">
                {{ row.fenleiname || row.category_name || row.fenlei || '未配置' }}
              </template>
            </ElTableColumn>

            <ElTableColumn label="课程名称" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">
                <div class="name-cell" :title="toText(row.name || '')">{{ row.name || '-' }}</div>
              </template>
            </ElTableColumn>

            <ElTableColumn label="加价价格" width="96" align="center">
              <template #default="{ row }">
                <span class="mono">{{ newPrice(row) }}</span>
              </template>
            </ElTableColumn>

            <ElTableColumn label="当前价格" width="96" align="center">
              <template #default="{ row }">
                <span class="mono">{{ row.localPrice ?? '-' }}</span>
              </template>
            </ElTableColumn>

            <ElTableColumn label="课程价格" width="96" align="center">
              <template #default="{ row }">
                <span class="mono">{{ row.price ?? '-' }}</span>
              </template>
            </ElTableColumn>

            <ElTableColumn label="对接状态" width="96" align="center">
              <template #default="{ row }">
                <ElTag :type="isDocked(row) ? 'success' : 'info'" size="small">
                  {{ isDocked(row) ? '已对接' : '未对接' }}
                </ElTag>
              </template>
            </ElTableColumn>
          </ElTable>

          <div class="pager">
            <ElPagination
              background
              :layout="paginationLayout"
              :total="filteredGoods.length"
              :current-page="page.current"
              :page-size="page.size"
              :page-sizes="pageSizes"
              @current-change="(v) => (page.current = v)"
              @size-change="onSizeChange"
            />
          </div>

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
      </ElCol>
    </ElRow>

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
  </div>
</template>

<script setup lang="ts">
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { TableInstance } from 'element-plus'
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
  const interfaceType = ref('')
  const currentHid = ref<number | null>(null)
  const currentHuoyuanName = ref('')
  const lastCacheAt = ref('')

  const huoyuanList = ref<YjdjHuoyuanItem[]>([])
  const localCateList = ref<YjdjFenleiItem[]>([])
  const allGoods = ref<YjdjGoodsItem[]>([])
  const remoteCate = ref<Array<Record<string, any>>>([])

  const filters = reactive({
    keywords: '',
    searchCate: '',
    searchCid: '',
    advCate: '',
    dockStatus: ''
  })

  const dock = reactive({
    cateId: '',
    addMode: '2',
    addCode: 5,
    addPlus: 0
  })

  const page = reactive({
    current: 1,
    size: 100
  })
  const CREATE_CATE_SENTINEL = '__create_fenlei__'

  const paginationLayout = computed(() =>
    isMobile.value ? 'prev, pager, next' : 'prev, pager, next, jumper, ->, total, sizes'
  )
  const pageSizes = computed(() =>
    isMobile.value ? [30, 50, 100, 200] : [50, 100, 200, 500, 1000]
  )
  const goodsTableRef = ref<TableInstance>()
  const selectedCidSet = ref<Set<string>>(new Set())
  const taskList = ref<YjdjTaskItem[]>([])
  let taskTimer: number | null = null
  const notifiedTaskStatus = new Map<string, string>()

  const ops = reactive({
    oldKeyword: '',
    newKeyword: ''
  })
  const createCateVisible = ref(false)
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

  const filteredGoods = computed(() => {
    const kw = filters.keywords.trim().toLowerCase()
    const commonCate = filters.searchCate.trim()
    const cid = filters.searchCid.trim()
    const advCate = filters.advCate.trim()
    const dockStatus = filters.dockStatus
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
    page.size = isMobile.value ? 30 : 100
    startTaskPolling()
    await Promise.all([loadHuoyuan(), loadFenlei()])
  })

  onUnmounted(() => {
    window.removeEventListener('resize', onResize)
    document.removeEventListener('visibilitychange', onVisibilityChange)
    stopTaskPolling()
  })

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
        page.size = isMobile.value ? 30 : 100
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

  function interfaceLabel(v: string | number) {
    return interfaceOptions.find((item) => item.value === String(v || ''))?.label || '-'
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
    const table = goodsTableRef.value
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
    filters.advCate = ''
    filters.searchCate = ''
    page.current = 1
    if (currentHid.value) {
      loadGoods()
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
    loadGoods()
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
    filters.keywords = ''
    filters.searchCate = ''
    filters.searchCid = ''
    filters.advCate = ''
    filters.dockStatus = ''
    page.current = 1
    nextTick(syncSelection)
  }

  function onSizeChange(size: number) {
    page.size = size
    page.current = 1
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
      const html = [
        `本次勾选：<b>${preview.selectedCount}</b>`,
        `可新增：<b style="color:var(--el-color-success)">${preview.willAddCount}</b>`,
        `已存在：<b>${preview.existsCount}</b>`,
        `上游缺失：<b>${preview.missingCount}</b>`
      ]
      if (preview.missingSample?.length) {
        html.push(`缺失示例：${preview.missingSample.slice(0, 8).join('、')}`)
      }

      if (preview.willAddCount <= 0) {
        ElMessage.warning('预检结果：没有可新增商品')
        return
      }

      await ElMessageBox.confirm(html.join('<br/>'), '上架前预检', {
        type: 'warning',
        confirmButtonText: '确认提交任务',
        cancelButtonText: '取消',
        dangerouslyUseHTMLString: true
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
    --line: var(--el-border-color-light);
    --soft: var(--el-fill-color-light);
    --soft-strong: color-mix(in srgb, var(--el-color-primary-light-9) 65%, var(--el-fill-color-light));
    --surface-card: var(--el-bg-color-overlay);
    --text-muted: var(--el-text-color-secondary);
    --text-brand: var(--el-color-primary);
    --dot-idle: var(--el-text-color-placeholder);
    --dot-active: var(--el-color-success);
    --dot-active-glow: color-mix(in srgb, var(--el-color-success) 22%, transparent);
    padding-bottom: 8px;
    background: radial-gradient(
      circle at 0 0,
      color-mix(in srgb, var(--el-color-primary-light-9) 35%, var(--el-bg-color-page)) 0,
      var(--el-bg-color-page) 55%,
      color-mix(in srgb, var(--el-bg-color-page) 75%, var(--el-fill-color)) 100%
    );
    border-radius: 12px;
  }

  .left-card,
  .main-card {
    border: 1px solid var(--line);

    :deep(.el-card__header) {
      padding: 9px 12px;
      border-bottom: 1px solid var(--line);
      background: linear-gradient(90deg, var(--soft-strong), var(--surface-card));
    }

    :deep(.el-card__body) {
      padding: 10px;
    }
  }

  .card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    min-height: 24px;
    flex-wrap: wrap;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 700;
      line-height: 1.2;
    }
  }

  .left-actions :deep(.el-button) {
    height: 34px;
    font-size: 14px;
    width: 100%;
    margin-left: 0;
  }

  .left-actions {
    display: block;
    margin-bottom: 10px;
  }

  .sync-row {
    margin-top: 10px;
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    color: var(--text-muted);
  }

  .sync-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--dot-idle);
  }

  .sync-dot.active {
    background: var(--dot-active);
    box-shadow: 0 0 0 3px var(--dot-active-glow);
  }

  .grid-4,
  .grid-3 {
    display: grid;
    gap: 8px;
  }

  .grid-4 {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }

  .grid-3 {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .search-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: stretch;
    gap: 6px;
    margin-bottom: 6px;

    :deep(.el-button) {
      min-width: 90px;
      height: 34px;
      padding: 0 12px;
      margin-left: 0;
    }

    :deep(.el-button + .el-button) {
      margin-left: 0;
    }
  }

  .stat-row {
    margin-bottom: 10px;
    padding: 8px 10px;
    border-radius: 10px;
    border: 1px dashed var(--line);
    background: var(--surface-card);
    display: flex;
    flex-wrap: wrap;
    gap: 12px;
    font-size: 13px;

    b {
      color: var(--text-brand);
    }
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

  .ellipsis {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .pager {
    margin-top: 10px;
    display: flex;
    justify-content: flex-end;
  }

  .task-board {
    margin-top: 12px;
    border: 1px solid var(--line);
    border-radius: 10px;
    background: var(--surface-card);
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
    border-top: 1px dashed var(--line);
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
    color: var(--text-muted);
  }

  .task-actions {
    margin-top: 4px;
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .task-msg {
    font-size: 12px;
    color: var(--text-muted);
  }

  .ops-inline {
    margin-top: 2px;
    border: 1px solid var(--line);
    border-radius: 10px;
    background: var(--surface-card);
    padding: 8px;

    h4 {
      margin: 0 0 8px;
      font-size: 14px;
      font-weight: 600;
      line-height: 1.2;
    }
  }

  .ops-title-gap {
    margin-top: 8px !important;
  }

  .ops-main-btn {
    width: 100%;
    height: 34px;
    font-size: 13px;
  }

  .ops-inline-buttons {
    display: grid;
    grid-template-columns: 1fr;
    gap: 8px;

    :deep(.el-button) {
      width: 100%;
      height: 34px;
      margin-left: 0;
      font-size: 13px;
    }
  }

  .w-full {
    width: 100%;
  }

  :deep(.el-table .cell) {
    padding-left: 6px;
    padding-right: 6px;
  }

  :deep(.el-form-item) {
    margin-bottom: 10px;
  }

  :deep(.el-form-item__label) {
    padding-bottom: 4px;
    line-height: 1.2;
  }

  @media (max-width: 1200px) {
    .grid-4 {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 900px) {
    .grid-3 {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 991px) {
    .left-pane {
      margin-bottom: 12px;
    }
  }

  @media (max-width: 768px) {
    .left-pane {
      margin-bottom: 14px;
    }

    .left-card,
    .main-card {
      :deep(.el-card__header) {
        padding: 8px 10px;
      }

      :deep(.el-card__body) {
        padding: 8px;
      }
    }

    .left-actions,
    .grid-4,
    .grid-3 {
      grid-template-columns: 1fr;
    }

    .search-actions {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 6px;
      margin-bottom: 4px;

      :deep(.el-button) {
        width: 100%;
        min-width: 0;
        height: 34px;
      }
    }

    .card-head {
      align-items: center;

      h3 {
        font-size: 14px;
      }
    }

    :deep(.el-form-item) {
      margin-bottom: 8px;
    }

    :deep(.el-form-item__label) {
      padding-bottom: 2px;
    }

    .pager {
      justify-content: center;
    }
  }
</style>
