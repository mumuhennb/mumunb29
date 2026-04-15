<template>
  <div class="wkkg-page" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="关键词">
          <ElInput
            v-model.trim="query.keyword"
            class="main-keyword"
            placeholder="CID / 商品名"
            clearable
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="分类">
          <ElSelectV2
            v-model="query.fenlei"
            class="select-wide"
            clearable
            filterable
            :options="fenleiFilterOptions"
            placeholder="全部分类"
          />
        </ElFormItem>
        <ElFormItem label="货源">
          <ElSelectV2
            v-model="query.docking"
            class="select-wide"
            clearable
            filterable
            :options="huoyuanFilterOptions"
            placeholder="全部货源"
          />
        </ElFormItem>
        <ElFormItem v-if="searchExpanded" label="显示">
          <ElSelect v-model="query.status" class="select-mid" clearable>
            <ElOption label="显示" value="1" />
            <ElOption label="隐藏" value="0" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElSpace wrap>
            <ElButton type="primary" @click="handleSearch">
              <ArtSvgIcon icon="ri:search-line" class="mr-1" />
              查询
            </ElButton>
            <ElButton @click="handleReset">
              <ArtSvgIcon icon="ri:restart-line" class="mr-1" />
              重置
            </ElButton>
            <ElButton link type="primary" @click="searchExpanded = !searchExpanded">
              {{ searchExpanded ? '收起筛选' : '展开筛选' }}
            </ElButton>
            <ElButton type="success" plain @click="openQuickDialog">
              <ArtSvgIcon icon="ri:flashlight-line" class="mr-1" />
              快速配置
            </ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard
      shadow="never"
      class="table-card art-table-card wkkg-table-card"
      :style="{ 'margin-top': showSearchBar ? '12px' : '0' }"
    >
      <template #header>
        <div class="table-header">
          <h3 class="table-title">功能开关（按 CID）</h3>
          <ElSpace>
            <ElTag type="info" effect="light">总数 {{ pagination.total }}</ElTag>
            <ElTag type="success" effect="plain">已选 {{ selectedRows.length }}</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="wkkg-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="openQuickDialog">
              <ArtSvgIcon icon="ri:flashlight-line" class="mr-1" />
              快速配置
            </ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <div class="toolbar-row">
        <ElSpace wrap>
          <ElSelect v-model="batchForm.field" class="batch-field-select">
            <ElOption
              v-for="item in CONFIG_FIELDS"
              :key="item.key"
              :label="item.label"
              :value="item.key"
            />
          </ElSelect>
          <ElSelect v-model="batchForm.value" class="batch-value-select">
            <ElOption label="开" :value="1" />
            <ElOption label="关" :value="0" />
          </ElSelect>
          <ElButton type="primary" :disabled="!hasSelectedRows" @click="handleBatchApply">
            <ArtSvgIcon icon="ri:checkbox-circle-line" class="mr-1" />
            批量应用
          </ElButton>
          <span class="toolbar-label">批量特殊开关</span>
          <ElSwitch
            :disabled="!hasSelectedRows"
            :model-value="selectedRowsAllSwitchOn"
            @change="handleBatchAllSwitch"
          />
        </ElSpace>
      </div>

      <ArtTable
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        row-key="cid"
        class="main-table"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #operation="{ row }">
          <div class="op-cell">
            <ElSwitch
              :model-value="isRowAllSwitchOn(row) ? 1 : 0"
              :active-value="1"
              :inactive-value="0"
              @change="(val) => handleRowAll(row, Number(val) as 0 | 1)"
            />
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
          </div>
        </template>

        <template #status="{ row }">
          <ElSwitch
            :model-value="Number(row.status) === 1 ? 1 : 0"
            :active-value="1"
            :inactive-value="0"
            @change="(value) => handleToggle(row, 'status', Number(value) as 0 | 1)"
          />
        </template>

        <template #fenleiName="{ row }">{{ row.fenlei_name || row.fenlei || '-' }}</template>
        <template #dockingName="{ row }">{{ row.docking_name || row.docking || '-' }}</template>

        <template v-for="item in SWITCH_FIELDS" :key="`slot-${item.key}`" #[item.key]="{ row }">
          <ElSwitch
            :model-value="Number(row[item.key]) === 1 ? 1 : 0"
            :active-value="1"
            :inactive-value="0"
            @change="(value) => handleToggle(row, item.key, Number(value) as 0 | 1)"
          />
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="quick.visible"
      title="快速配置（按对象匹配 CID）"
      width="860px"
      top="8vh"
      destroy-on-close
    >
      <div class="quick-dialog" v-loading="quick.loading || quick.matchedLoading">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8">
            <ElFormItem label="匹配模式">
              <ElSelect v-model="quick.mode" class="full-width" @change="handleQuickModeChange">
                <ElOption label="单个商品" value="single_goods" />
                <ElOption label="多个商品" value="multi_goods" />
                <ElOption label="单个分类" value="single_fenlei" />
                <ElOption label="多个分类" value="multi_fenlei" />
                <ElOption label="单个货源" value="single_huoyuan" />
                <ElOption label="多个货源" value="multi_huoyuan" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="16">
            <div class="config-top-actions">
              <span class="toolbar-label">全部开关</span>
              <ElSwitch :model-value="quickAllSwitchOn" @change="handleQuickAllSwitch" />
            </div>
          </ElCol>
        </ElRow>

        <div class="config-panel">
          <div class="panel-title">开关配置（一次性配齐）</div>
          <div class="config-grid">
            <div v-for="item in CONFIG_FIELDS" :key="`cfg-${item.key}`" class="config-item">
              <span class="config-label">{{ item.label }}</span>
              <ElSwitch
                :model-value="quickConfig[item.key]"
                :active-value="1"
                :inactive-value="0"
                @change="(v) => setQuickConfig(item.key, Number(v) as 0 | 1)"
              />
            </div>
          </div>
        </div>
        <template v-if="isGoodsMode">
          <div class="panel-block">
            <div class="panel-title">选择商品（{{ isSingleMode ? '单选' : '多选' }}）</div>
            <ElSpace wrap>
              <ElInput
                v-model.trim="quick.goodsKeyword"
                class="input-keyword"
                placeholder="输入 CID / 商品名"
                clearable
                @keyup.enter="loadQuickGoods(true)"
              />
              <ElSelectV2
                v-model="quick.goodsFenlei"
                class="select-mid"
                clearable
                filterable
                :options="fenleiFilterOptions"
                placeholder="分类筛选"
                @change="loadQuickGoods(true)"
              />
              <ElSelectV2
                v-model="quick.goodsDocking"
                class="select-mid"
                clearable
                filterable
                :options="huoyuanFilterOptions"
                placeholder="货源筛选"
                @change="loadQuickGoods(true)"
              />
              <ElButton type="primary" @click="loadQuickGoods(true)">搜索</ElButton>
            </ElSpace>

            <ElTable :data="quick.goodsRows" border height="300" class="pick-table">
              <ElTableColumn label="选择" width="78" align="center">
                <template #header>
                  <ElCheckbox
                    v-if="!isSingleMode"
                    :model-value="isGoodsPageAllChecked"
                    :indeterminate="isGoodsPageIndeterminate"
                    @change="(val) => toggleGoodsPageAll(Boolean(val))"
                  />
                </template>
                <template #default="{ row }">
                  <ElCheckbox
                    :model-value="isGoodsChecked(Number(row.cid))"
                    @change="(val) => toggleGoodsChecked(Number(row.cid), Boolean(val))"
                  />
                </template>
              </ElTableColumn>
              <ElTableColumn label="序号" width="78" align="center">
                <template #default="scope">{{
                  (quick.goodsPage - 1) * quick.goodsSize + scope.$index + 1
                }}</template>
              </ElTableColumn>
              <ElTableColumn prop="cid" label="ID" width="90" align="center" />
              <ElTableColumn prop="name" label="名称" min-width="300" show-overflow-tooltip />
            </ElTable>

            <div class="picker-footer">
              <span>已选商品：{{ selectedGoodsCount }}</span>
              <ElPagination
                background
                layout="prev, pager, next, sizes, ->, total"
                :total="quick.goodsTotal"
                :current-page="quick.goodsPage"
                :page-size="quick.goodsSize"
                :page-sizes="[10, 20, 50, 100]"
                @current-change="onQuickGoodsPageChange"
                @size-change="onQuickGoodsSizeChange"
              />
            </div>
          </div>
        </template>

        <template v-else>
          <div class="panel-block">
            <div class="panel-title"
              >选择{{ isFenleiMode ? '分类' : '货源' }}（{{ isSingleMode ? '单选' : '多选' }}）</div
            >
            <ElSpace wrap>
              <ElInput
                v-model.trim="quick.sourceKeyword"
                class="input-keyword"
                :placeholder="`输入${isFenleiMode ? '分类' : '货源'}ID/名称`"
                clearable
              />
            </ElSpace>

            <ElTable :data="sourceRowsPaged" border height="260" class="pick-table">
              <ElTableColumn label="选择" width="78" align="center">
                <template #header>
                  <ElCheckbox
                    v-if="!isSingleMode"
                    :model-value="isSourcePageAllChecked"
                    :indeterminate="isSourcePageIndeterminate"
                    @change="(val) => toggleSourcePageAll(Boolean(val))"
                  />
                </template>
                <template #default="{ row }">
                  <ElCheckbox
                    :model-value="isSourceChecked(row.id)"
                    @change="(val) => toggleSourceChecked(row.id, Boolean(val))"
                  />
                </template>
              </ElTableColumn>
              <ElTableColumn label="序号" width="78" align="center">
                <template #default="scope">{{
                  (quick.sourcePage - 1) * quick.sourceSize + scope.$index + 1
                }}</template>
              </ElTableColumn>
              <ElTableColumn prop="id" label="ID" width="90" align="center" />
              <ElTableColumn prop="name" label="名称" min-width="260" show-overflow-tooltip />
            </ElTable>

            <div class="picker-footer">
              <span>已选{{ isFenleiMode ? '分类' : '货源' }}：{{ selectedSourceCount }}</span>
              <ElPagination
                background
                layout="prev, pager, next, sizes, ->, total"
                :total="sourceRowsFiltered.length"
                :current-page="quick.sourcePage"
                :page-size="quick.sourceSize"
                :page-sizes="[10, 20, 50, 100]"
                @current-change="onQuickSourcePageChange"
                @size-change="onQuickSourceSizeChange"
              />
            </div>
          </div>

          <div class="panel-block">
            <div class="panel-title">匹配到的商品 CID（可二次勾选）</div>
            <ElSpace wrap>
              <ElInput
                v-model.trim="quick.matchedKeyword"
                class="input-keyword"
                placeholder="输入 CID / 商品名过滤"
                clearable
              />
              <ElButton @click="selectAllMatchedFiltered">勾选筛选结果</ElButton>
              <ElButton @click="clearAllMatchedSelection">清空勾选</ElButton>
            </ElSpace>

            <ElTable :data="matchedRowsPaged" border height="260" class="pick-table">
              <ElTableColumn label="选择" width="78" align="center">
                <template #header>
                  <ElCheckbox
                    :model-value="isMatchedPageAllChecked"
                    :indeterminate="isMatchedPageIndeterminate"
                    @change="(val) => toggleMatchedPageAll(Boolean(val))"
                  />
                </template>
                <template #default="{ row }">
                  <ElCheckbox
                    :model-value="quick.matchedChecked.includes(Number(row.cid))"
                    @change="(val) => toggleMatchedChecked(Number(row.cid), Boolean(val))"
                  />
                </template>
              </ElTableColumn>
              <ElTableColumn label="序号" width="78" align="center">
                <template #default="scope">{{
                  (quick.matchedPage - 1) * quick.matchedSize + scope.$index + 1
                }}</template>
              </ElTableColumn>
              <ElTableColumn prop="cid" label="ID" width="90" align="center" />
              <ElTableColumn prop="name" label="名称" min-width="320" show-overflow-tooltip />
            </ElTable>

            <div class="picker-footer">
              <span>已选匹配商品：{{ quick.matchedChecked.length }}</span>
              <ElPagination
                background
                layout="prev, pager, next, sizes, ->, total"
                :total="matchedRowsFiltered.length"
                :current-page="quick.matchedPage"
                :page-size="quick.matchedSize"
                :page-sizes="[10, 20, 50, 100]"
                @current-change="onQuickMatchedPageChange"
                @size-change="onQuickMatchedSizeChange"
              />
            </div>
          </div>
        </template>
      </div>

      <template #footer>
        <ElSpace>
          <ElButton @click="quick.visible = false">取消</ElButton>
          <ElButton type="primary" :loading="quick.submitting" @click="submitQuickConfig"
            >确定</ElButton
          >
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog
      v-model="edit.visible"
      width="720px"
      class="edit-dialog"
      title="编辑商品配置"
      destroy-on-close
    >
      <div class="edit-head">
        <div class="edit-meta">CID: {{ edit.cid || '-' }}</div>
        <div class="edit-name">{{ edit.name || '-' }}</div>
      </div>
      <div class="edit-body">
        <div class="edit-grid">
          <div v-for="item in CONFIG_FIELDS" :key="`edit-${item.key}`" class="config-item">
            <span class="config-label">{{ item.label }}</span>
            <ElSwitch
              :model-value="edit.form[item.key]"
              :active-value="1"
              :inactive-value="0"
              @change="(v) => setEditConfig(item.key, Number(v) as 0 | 1)"
            />
          </div>
        </div>
      </div>
      <template #footer>
        <ElSpace>
          <ElButton @click="edit.visible = false">取消</ElButton>
          <ElButton type="primary" :loading="edit.submitting" @click="submitEditConfig"
            >保存</ElButton
          >
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchWkkgBatchUpdate,
    fetchWkkgFenleiOptions,
    fetchWkkgHuoyuanOptions,
    fetchWkkgList,
    fetchWkkgUpdate,
    type WkkgItem,
    type WkkgOption
  } from '@/api/xtgl/sppz/wkkgapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglSppzWkkg' })

  type SwitchKey =
    | 'gaimi'
    | 'zanting'
    | 'rizhi'
    | 'fankui'
    | 'youxian'
    | 'qiehuanxiangmu'
    | 'zdyfskg'
    | 'zdysckg'
    | 'kjxxkg'
    | 'shoudongjiaojuankg'
    | 'anquanmoshikg'
    | 'zhsrzkg'
    | 'kechengzhuanhuankg'
    | 'shichangxiugaikg'
    | 'zhouqixiugaikg'
    | 'yjyxuexijilukg'

  type ConfigFieldKey = 'status' | SwitchKey
  type MatchMode =
    | 'single_goods'
    | 'multi_goods'
    | 'single_fenlei'
    | 'multi_fenlei'
    | 'single_huoyuan'
    | 'multi_huoyuan'

  const SWITCH_FIELDS: Array<{ key: SwitchKey; label: string }> = [
    { key: 'gaimi', label: '改密' },
    { key: 'zanting', label: '暂停' },
    { key: 'rizhi', label: '日志' },
    { key: 'fankui', label: '反馈' },
    { key: 'youxian', label: '优先上号' },
    { key: 'qiehuanxiangmu', label: '切换项目' },
    { key: 'zdyfskg', label: '分数滑块' },
    { key: 'zdysckg', label: '时长滑块' },
    { key: 'kjxxkg', label: '课件休息' },
    { key: 'shoudongjiaojuankg', label: '手动交卷' },
    { key: 'anquanmoshikg', label: '安全模式' },
    { key: 'zhsrzkg', label: '智慧树日志' },
    { key: 'kechengzhuanhuankg', label: '转换课程' },
    { key: 'shichangxiugaikg', label: '改时长' },
    { key: 'zhouqixiugaikg', label: '改周期' },
    { key: 'yjyxuexijilukg', label: '易教育学习记录' }
  ]

  const CONFIG_FIELDS: Array<{ key: ConfigFieldKey; label: string }> = [
    { key: 'status', label: '显示' },
    ...SWITCH_FIELDS
  ]

  const loading = ref(false)
  const showSearchBar = ref(false)
  const searchExpanded = ref(false)
  const list = ref<WkkgItem[]>([])
  const selectedRows = ref<WkkgItem[]>([])
  const fenleiOptions = ref<WkkgOption[]>([])
  const huoyuanOptions = ref<WkkgOption[]>([])

  const query = reactive({
    keyword: '',
    fenlei: undefined as number | undefined,
    docking: undefined as number | undefined,
    status: undefined as string | undefined
  })

  const batchForm = reactive({
    field: 'gaimi' as ConfigFieldKey,
    value: 1 as 0 | 1
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const columnChecks = ref<ColumnOption<WkkgItem>[]>([
    { type: 'selection', width: 46, disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 180,
      align: 'center',
      useSlot: true,
      disabled: true
    },
    { prop: 'cid', label: 'CID', width: 84, align: 'center' },
    { prop: 'name', label: '商品名', minWidth: 260, showOverflowTooltip: true },
    { prop: 'status', label: '显示', width: 88, align: 'center', useSlot: true },
    { prop: 'fenleiName', label: '分类', width: 160, align: 'center', useSlot: true },
    { prop: 'dockingName', label: '货源', width: 160, align: 'center', useSlot: true },
    ...SWITCH_FIELDS.map((item) => ({
      prop: item.key,
      label: item.label,
      width: 110,
      align: 'center' as const,
      useSlot: true
    }))
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  const buildDefaultConfig = (): Record<ConfigFieldKey, 0 | 1> => ({
    status: 1,
    gaimi: 0,
    zanting: 0,
    rizhi: 0,
    fankui: 0,
    youxian: 0,
    qiehuanxiangmu: 0,
    zdyfskg: 0,
    zdysckg: 0,
    kjxxkg: 0,
    shoudongjiaojuankg: 0,
    anquanmoshikg: 0,
    zhsrzkg: 0,
    kechengzhuanhuankg: 0,
    shichangxiugaikg: 0,
    zhouqixiugaikg: 0,
    yjyxuexijilukg: 0
  })

  const quick = reactive({
    visible: false,
    loading: false,
    matchedLoading: false,
    submitting: false,
    mode: 'multi_goods' as MatchMode,

    goodsKeyword: '',
    goodsFenlei: undefined as number | undefined,
    goodsDocking: undefined as number | undefined,
    goodsPage: 1,
    goodsSize: 10,
    goodsTotal: 0,
    goodsRows: [] as WkkgItem[],
    goodsSingleId: null as number | null,
    goodsMultiIds: [] as number[],

    sourceKeyword: '',
    sourcePage: 1,
    sourceSize: 10,
    sourceSingleId: null as number | null,
    sourceMultiIds: [] as number[],

    matchedKeyword: '',
    matchedPage: 1,
    matchedSize: 10,
    matchedRows: [] as WkkgItem[],
    matchedChecked: [] as number[]
  })

  const edit = reactive({
    visible: false,
    submitting: false,
    cid: 0,
    name: '',
    form: buildDefaultConfig() as Record<ConfigFieldKey, 0 | 1>
  })

  const quickConfig = reactive<Record<ConfigFieldKey, 0 | 1>>(buildDefaultConfig())

  const fenleiRows = computed(() =>
    fenleiOptions.value
      .map((item) => ({ id: Number(item.id), name: String(item.name || '') }))
      .filter((item) => item.id > 0)
  )

  const huoyuanRows = computed(() =>
    huoyuanOptions.value
      .map((item) => ({ id: Number(item.hid), name: String(item.name || '') }))
      .filter((item) => item.id > 0)
  )

  const fenleiFilterOptions = computed(() =>
    fenleiRows.value.map((item) => ({ value: item.id, label: `[${item.id}] ${item.name}` }))
  )
  const huoyuanFilterOptions = computed(() =>
    huoyuanRows.value.map((item) => ({ value: item.id, label: `[${item.id}] ${item.name}` }))
  )

  const isGoodsMode = computed(() => quick.mode.endsWith('goods'))
  const isFenleiMode = computed(() => quick.mode.includes('fenlei'))
  const isSingleMode = computed(() => quick.mode.startsWith('single_'))

  const selectedGoodsCount = computed(() =>
    isSingleMode.value ? (quick.goodsSingleId ? 1 : 0) : quick.goodsMultiIds.length
  )

  const sourceRowsCurrent = computed(() =>
    isFenleiMode.value ? fenleiRows.value : huoyuanRows.value
  )
  const sourceRowsFiltered = computed(() => {
    const kw = quick.sourceKeyword.trim().toLowerCase()
    if (!kw) return sourceRowsCurrent.value
    return sourceRowsCurrent.value.filter(
      (item) => `${item.id}`.includes(kw) || item.name.toLowerCase().includes(kw)
    )
  })
  const sourceRowsPaged = computed(() => {
    const start = (quick.sourcePage - 1) * quick.sourceSize
    return sourceRowsFiltered.value.slice(start, start + quick.sourceSize)
  })

  const matchedRowsFiltered = computed(() => {
    const kw = quick.matchedKeyword.trim().toLowerCase()
    if (!kw) return quick.matchedRows
    return quick.matchedRows.filter(
      (item) =>
        `${item.cid}`.includes(kw) ||
        String(item.name || '')
          .toLowerCase()
          .includes(kw)
    )
  })
  const matchedRowsPaged = computed(() => {
    const start = (quick.matchedPage - 1) * quick.matchedSize
    return matchedRowsFiltered.value.slice(start, start + quick.matchedSize)
  })

  const selectedSourceCount = computed(() =>
    isSingleMode.value ? (quick.sourceSingleId ? 1 : 0) : quick.sourceMultiIds.length
  )
  const goodsPageIds = computed(() =>
    quick.goodsRows.map((row) => Number(row.cid)).filter((id) => id > 0)
  )
  const sourcePageIds = computed(() =>
    sourceRowsPaged.value.map((row) => Number(row.id)).filter((id) => id > 0)
  )
  const matchedPageIds = computed(() =>
    matchedRowsPaged.value.map((row) => Number(row.cid)).filter((id) => id > 0)
  )

  const isGoodsPageAllChecked = computed(
    () =>
      goodsPageIds.value.length > 0 &&
      goodsPageIds.value.every((id) => quick.goodsMultiIds.includes(id))
  )
  const isGoodsPageIndeterminate = computed(() => {
    if (!goodsPageIds.value.length) return false
    const checkedCount = goodsPageIds.value.filter((id) => quick.goodsMultiIds.includes(id)).length
    return checkedCount > 0 && checkedCount < goodsPageIds.value.length
  })

  const isSourcePageAllChecked = computed(
    () =>
      sourcePageIds.value.length > 0 &&
      sourcePageIds.value.every((id) => quick.sourceMultiIds.includes(id))
  )
  const isSourcePageIndeterminate = computed(() => {
    if (!sourcePageIds.value.length) return false
    const checkedCount = sourcePageIds.value.filter((id) =>
      quick.sourceMultiIds.includes(id)
    ).length
    return checkedCount > 0 && checkedCount < sourcePageIds.value.length
  })

  const isMatchedPageAllChecked = computed(
    () =>
      matchedPageIds.value.length > 0 &&
      matchedPageIds.value.every((id) => quick.matchedChecked.includes(id))
  )
  const isMatchedPageIndeterminate = computed(() => {
    if (!matchedPageIds.value.length) return false
    const checkedCount = matchedPageIds.value.filter((id) =>
      quick.matchedChecked.includes(id)
    ).length
    return checkedCount > 0 && checkedCount < matchedPageIds.value.length
  })

  const selectedRowsAllSwitchOn = computed(
    () => selectedRows.value.length > 0 && selectedRows.value.every((row) => isRowAllSwitchOn(row))
  )
  const hasSelectedRows = computed(() => selectedRows.value.length > 0)
  const quickAllSwitchOn = computed(() =>
    CONFIG_FIELDS.every((item) => Number(quickConfig[item.key]) === 1)
  )

  let matchedTimer: ReturnType<typeof setTimeout> | null = null

  onMounted(async () => {
    await Promise.all([loadOptions(), loadList()])
  })

  onBeforeUnmount(() => {
    if (matchedTimer) clearTimeout(matchedTimer)
  })

  const resolveErrorMessage = (error: unknown, fallback: string) => {
    if (!isHttpError(error)) return fallback
    if (error.code === 401) return '登录状态失效，请重新登录'
    if (error.code === 403) return '仅超级管理员可操作'
    return fallback
  }

  const allOnPayload = (value: 0 | 1) => {
    const out: Record<string, number> = {}
    SWITCH_FIELDS.forEach((item) => {
      out[item.key] = value
    })
    return out
  }

  const loadOptions = async () => {
    try {
      const [fenlei, huoyuan] = await Promise.all([
        fetchWkkgFenleiOptions(),
        fetchWkkgHuoyuanOptions()
      ])
      fenleiOptions.value = Array.isArray(fenlei) ? fenlei : []
      huoyuanOptions.value = Array.isArray(huoyuan) ? huoyuan : []
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '加载筛选选项失败'))
    }
  }

  const loadList = async (resetPage = false) => {
    if (resetPage) pagination.current = 1
    loading.value = true
    try {
      const data = await fetchWkkgList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        fenlei: query.fenlei,
        docking: query.docking,
        status: query.status ? Number(query.status) : undefined
      })
      const rows = Array.isArray(data.list) ? data.list : []
      list.value = rows.slice().sort((a, b) => Number(a.cid) - Number(b.cid))
      selectedRows.value = []
      pagination.total = Number(data.total || 0)
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '加载配置列表失败'))
    } finally {
      loading.value = false
    }
  }

  const handleSearch = async () => {
    await loadList(true)
  }

  const handleReset = async () => {
    query.keyword = ''
    query.fenlei = undefined
    query.docking = undefined
    query.status = undefined
    await loadList(true)
  }

  const handleRefresh = async () => {
    await loadList()
  }

  const handleSelectionChange = (rows: WkkgItem[]) => {
    selectedRows.value = rows
  }

  const handleCurrentChange = async (page: number) => {
    pagination.current = page
    await loadList()
  }

  const handleSizeChange = async (size: number) => {
    pagination.size = size
    pagination.current = 1
    await loadList()
  }

  const handleToggle = async (row: WkkgItem, field: ConfigFieldKey, value: 0 | 1) => {
    const oldValue = Number((row as any)[field]) === 1 ? 1 : 0
    ;(row as any)[field] = value
    try {
      await fetchWkkgUpdate(Number(row.cid), { [field]: value })
    } catch (error) {
      ;(row as any)[field] = oldValue
      ElMessage.error(resolveErrorMessage(error, '更新失败'))
    }
  }

  const handleRowAll = async (row: WkkgItem, value: 0 | 1) => {
    const payload = allOnPayload(value)
    const snapshot: Record<string, number> = {}
    Object.keys(payload).forEach((key) => {
      snapshot[key] = Number((row as any)[key]) === 1 ? 1 : 0
      ;(row as any)[key] = value
    })
    try {
      await fetchWkkgUpdate(Number(row.cid), payload)
      ElMessage.success(value === 1 ? '该商品特殊开关已全开' : '该商品特殊开关已全关')
    } catch {
      Object.keys(snapshot).forEach((key) => {
        ;(row as any)[key] = snapshot[key]
      })
      ElMessage.error('批量更新失败')
    }
  }

  const isRowAllSwitchOn = (row: WkkgItem) =>
    SWITCH_FIELDS.every((item) => Number((row as any)[item.key]) === 1)

  const handleBatchApply = async () => {
    const ids = selectedRows.value.map((item) => Number(item.cid)).filter((id) => id > 0)
    if (!ids.length) return ElMessage.warning('请先选择商品')
    try {
      await fetchWkkgBatchUpdate(ids, { [batchForm.field]: batchForm.value })
      ElMessage.success('批量设置成功')
      selectedRows.value.forEach((row) => {
        ;(row as any)[batchForm.field] = batchForm.value
      })
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '批量设置失败'))
    }
  }

  const handleBatchAll = async (value: 0 | 1) => {
    const ids = selectedRows.value.map((item) => Number(item.cid)).filter((id) => id > 0)
    if (!ids.length) {
      ElMessage.warning('请先选择商品')
      return false
    }
    const payload = allOnPayload(value)
    try {
      await fetchWkkgBatchUpdate(ids, payload)
      ElMessage.success(value === 1 ? '批量特殊开关已全开' : '批量特殊开关已全关')
      selectedRows.value.forEach((row) => {
        Object.keys(payload).forEach((key) => {
          ;(row as any)[key] = value
        })
      })
      return true
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '批量设置失败'))
      return false
    }
  }

  const handleBatchAllSwitch = async (value: string | number | boolean) => {
    if (!hasSelectedRows.value) return
    const checked = value === true || value === 1 || value === '1'
    await handleBatchAll(checked ? 1 : 0)
  }

  const setEditConfig = (key: ConfigFieldKey, value: 0 | 1) => {
    edit.form[key] = value
  }

  const openEditDialog = (row: WkkgItem) => {
    edit.visible = true
    edit.cid = Number(row.cid || 0)
    edit.name = String(row.name || '')
    CONFIG_FIELDS.forEach((item) => {
      edit.form[item.key] = Number((row as any)[item.key]) === 1 ? 1 : 0
    })
  }

  const submitEditConfig = async () => {
    if (!edit.cid) {
      ElMessage.warning('CID 无效')
      return
    }
    const updates = CONFIG_FIELDS.reduce(
      (acc, item) => {
        acc[item.key] = Number(edit.form[item.key]) === 1 ? 1 : 0
        return acc
      },
      {} as Record<string, number>
    )
    edit.submitting = true
    try {
      await fetchWkkgUpdate(edit.cid, updates)
      ElMessage.success('保存成功')
      edit.visible = false
      await loadList()
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '保存失败'))
    } finally {
      edit.submitting = false
    }
  }

  const setQuickConfig = (key: ConfigFieldKey, value: 0 | 1) => {
    quickConfig[key] = value
  }

  const setQuickConfigAll = (value: 0 | 1) => {
    CONFIG_FIELDS.forEach((item) => {
      quickConfig[item.key] = value
    })
  }

  const handleQuickAllSwitch = (value: string | number | boolean) => {
    const checked = value === true || value === 1 || value === '1'
    setQuickConfigAll(checked ? 1 : 0)
  }

  const resetQuickSelection = () => {
    quick.goodsSingleId = null
    quick.goodsMultiIds = []
    quick.sourceSingleId = null
    quick.sourceMultiIds = []
    quick.matchedRows = []
    quick.matchedChecked = []
    quick.matchedKeyword = ''
    quick.matchedPage = 1
  }

  const openQuickDialog = async () => {
    quick.visible = true
    quick.mode = 'multi_goods'
    quick.goodsKeyword = ''
    quick.goodsFenlei = undefined
    quick.goodsDocking = undefined
    quick.goodsPage = 1
    quick.goodsSize = 10
    quick.sourceKeyword = ''
    quick.sourcePage = 1
    quick.sourceSize = 10
    resetQuickSelection()
    Object.assign(quickConfig, buildDefaultConfig())
    await loadQuickGoods(true)
  }

  const handleQuickModeChange = async () => {
    resetQuickSelection()
    quick.sourceKeyword = ''
    quick.sourcePage = 1
    if (isGoodsMode.value) {
      quick.goodsKeyword = ''
      quick.goodsFenlei = undefined
      quick.goodsDocking = undefined
      quick.goodsPage = 1
      await loadQuickGoods(true)
      return
    }
    queueBuildMatchedRows()
  }

  const queueBuildMatchedRows = () => {
    if (isGoodsMode.value) return
    if (matchedTimer) clearTimeout(matchedTimer)
    matchedTimer = setTimeout(() => {
      void buildMatchedRows(true)
    }, 180)
  }

  const loadQuickGoods = async (resetPage = false) => {
    if (resetPage) quick.goodsPage = 1
    quick.loading = true
    try {
      const data = await fetchWkkgList({
        page: quick.goodsPage,
        size: quick.goodsSize,
        keyword: quick.goodsKeyword || undefined,
        fenlei: quick.goodsFenlei,
        docking: quick.goodsDocking
      })
      quick.goodsRows = Array.isArray(data.list) ? data.list : []
      quick.goodsTotal = Number(data.total || 0)
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '商品列表加载失败'))
    } finally {
      quick.loading = false
    }
  }

  const onQuickGoodsPageChange = async (page: number) => {
    quick.goodsPage = page
    await loadQuickGoods()
  }

  const onQuickGoodsSizeChange = async (size: number) => {
    quick.goodsSize = size
    quick.goodsPage = 1
    await loadQuickGoods()
  }

  const isGoodsChecked = (cid: number) =>
    isSingleMode.value ? quick.goodsSingleId === cid : quick.goodsMultiIds.includes(cid)

  const toggleGoodsChecked = (cid: number, checked: boolean) => {
    if (isSingleMode.value) {
      quick.goodsSingleId = checked ? cid : null
      return
    }
    if (checked) {
      if (!quick.goodsMultiIds.includes(cid)) quick.goodsMultiIds.push(cid)
      return
    }
    quick.goodsMultiIds = quick.goodsMultiIds.filter((id) => id !== cid)
  }

  const toggleGoodsPageAll = (checked: boolean) => {
    if (isSingleMode.value) return
    const set = new Set(quick.goodsMultiIds)
    if (checked) {
      goodsPageIds.value.forEach((id) => set.add(id))
    } else {
      goodsPageIds.value.forEach((id) => set.delete(id))
    }
    quick.goodsMultiIds = Array.from(set)
  }

  const onQuickSourcePageChange = (page: number) => {
    quick.sourcePage = page
  }

  const onQuickSourceSizeChange = (size: number) => {
    quick.sourceSize = size
    quick.sourcePage = 1
  }

  const isSourceChecked = (id: number) =>
    isSingleMode.value ? quick.sourceSingleId === id : quick.sourceMultiIds.includes(id)

  const toggleSourceChecked = (id: number, checked: boolean) => {
    if (isSingleMode.value) {
      quick.sourceSingleId = checked ? id : null
      queueBuildMatchedRows()
      return
    }
    if (checked) {
      if (!quick.sourceMultiIds.includes(id)) quick.sourceMultiIds.push(id)
      queueBuildMatchedRows()
      return
    }
    quick.sourceMultiIds = quick.sourceMultiIds.filter((item) => item !== id)
    queueBuildMatchedRows()
  }

  const toggleSourcePageAll = (checked: boolean) => {
    if (isSingleMode.value) return
    const set = new Set(quick.sourceMultiIds)
    if (checked) {
      sourcePageIds.value.forEach((id) => set.add(id))
    } else {
      sourcePageIds.value.forEach((id) => set.delete(id))
    }
    quick.sourceMultiIds = Array.from(set)
    queueBuildMatchedRows()
  }

  const fetchAllByScope = async (scope: { fenlei?: number; docking?: number }) => {
    const rows: WkkgItem[] = []
    const pageSize = 500
    let page = 1
    let total = 0
    do {
      const data = await fetchWkkgList({
        page,
        size: pageSize,
        fenlei: scope.fenlei,
        docking: scope.docking
      })
      const part = Array.isArray(data.list) ? data.list : []
      total = Number(data.total || 0)
      rows.push(...part)
      if (!part.length) break
      page += 1
    } while ((page - 1) * pageSize < total)
    return rows
  }

  const buildMatchedRows = async (silent = false) => {
    const selectedIds = isSingleMode.value
      ? quick.sourceSingleId
        ? [quick.sourceSingleId]
        : []
      : quick.sourceMultiIds
    if (!selectedIds.length) {
      quick.matchedRows = []
      quick.matchedChecked = []
      quick.matchedPage = 1
      if (!silent) ElMessage.warning(`请先选择${isFenleiMode.value ? '分类' : '货源'}`)
      return
    }

    quick.matchedLoading = true
    try {
      const map = new Map<number, WkkgItem>()
      for (const id of selectedIds) {
        const items = isFenleiMode.value
          ? await fetchAllByScope({ fenlei: id })
          : await fetchAllByScope({ docking: id })
        items.forEach((item) => {
          const cid = Number(item.cid)
          if (!cid || map.has(cid)) return
          map.set(cid, item)
        })
      }
      quick.matchedRows = Array.from(map.values()).sort((a, b) => Number(b.cid) - Number(a.cid))
      quick.matchedChecked = quick.matchedRows.map((item) => Number(item.cid))
      quick.matchedPage = 1
      if (!silent) ElMessage.success(`已匹配到 ${quick.matchedRows.length} 个商品`)
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '匹配商品失败'))
    } finally {
      quick.matchedLoading = false
    }
  }

  const onQuickMatchedPageChange = (page: number) => {
    quick.matchedPage = page
  }

  const onQuickMatchedSizeChange = (size: number) => {
    quick.matchedSize = size
    quick.matchedPage = 1
  }

  const toggleMatchedChecked = (cid: number, checked: boolean) => {
    if (checked) {
      if (!quick.matchedChecked.includes(cid)) quick.matchedChecked.push(cid)
      return
    }
    quick.matchedChecked = quick.matchedChecked.filter((id) => id !== cid)
  }

  const toggleMatchedPageAll = (checked: boolean) => {
    const set = new Set(quick.matchedChecked)
    if (checked) {
      matchedPageIds.value.forEach((id) => set.add(id))
    } else {
      matchedPageIds.value.forEach((id) => set.delete(id))
    }
    quick.matchedChecked = Array.from(set)
  }

  const selectAllMatchedFiltered = () => {
    quick.matchedChecked = matchedRowsFiltered.value.map((item) => Number(item.cid))
  }

  const clearAllMatchedSelection = () => {
    quick.matchedChecked = []
  }

  const collectQuickTargetIds = () => {
    if (isGoodsMode.value) {
      return isSingleMode.value
        ? quick.goodsSingleId
          ? [quick.goodsSingleId]
          : []
        : quick.goodsMultiIds
    }
    return quick.matchedChecked
  }

  const submitQuickConfig = async () => {
    const ids = collectQuickTargetIds()
      .map((id) => Number(id))
      .filter((id) => id > 0)
    if (!ids.length) return ElMessage.warning('请先选择要配置的商品')

    const updates = CONFIG_FIELDS.reduce(
      (acc, item) => {
        acc[item.key] = Number(quickConfig[item.key]) === 1 ? 1 : 0
        return acc
      },
      {} as Record<string, number>
    )

    quick.submitting = true
    try {
      await fetchWkkgBatchUpdate(ids, updates)
      ElMessage.success(`已完成 ${ids.length} 个商品的一次性配置`)
      quick.visible = false
      await loadList()
    } catch (error) {
      ElMessage.error(resolveErrorMessage(error, '批量配置失败'))
    } finally {
      quick.submitting = false
    }
  }
</script>

<style scoped lang="scss">
  .wkkg-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }

  .search-form {
    :deep(.el-form-item) {
      margin-bottom: 8px;
    }
  }

  .table-card {
    border: 1px solid #e6ecf5;
    border-radius: 12px;
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  .table-title {
    margin: 0;
    font-size: 16px;
    font-weight: 700;
    color: #223052;
  }

  .toolbar-row {
    margin: 10px 0 12px;
    padding: 10px 12px;
    border: 1px dashed #d8e2f0;
    border-radius: 10px;
    background: #f8fbff;
  }

  .toolbar-label {
    color: #64748b;
    font-size: 13px;
  }

  .pager-wrap {
    margin-top: 14px;
    display: flex;
    justify-content: flex-end;
  }

  .main-table {
    :deep(.el-table__header th.el-table__cell) {
      background: #f8fafc;
    }

    :deep(.el-table__cell) {
      padding-top: 10px;
      padding-bottom: 10px;
    }
  }

  .main-keyword {
    width: min(240px, 56vw);
  }

  .input-keyword {
    width: min(360px, 78vw);
  }

  .select-wide {
    width: min(280px, 66vw);
  }

  .select-mid {
    width: min(180px, 50vw);
  }

  .batch-field-select {
    width: min(260px, 62vw);
  }

  .batch-value-select {
    width: min(150px, 42vw);
  }

  .full-width {
    width: 100%;
  }

  .quick-dialog {
    padding-top: 6px;
    max-height: 62vh;
    overflow: auto;
    padding-right: 4px;
  }

  .op-cell {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
  }

  .edit-head {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin-bottom: 10px;
  }

  .edit-meta {
    color: #64748b;
    font-size: 13px;
  }

  .edit-name {
    color: #1e293b;
    font-size: 20px;
    font-weight: 600;
    line-height: 1.35;
    word-break: break-word;
  }

  .edit-body {
    max-height: 52vh;
    overflow: auto;
    padding-right: 4px;
  }

  .edit-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(260px, 1fr));
    gap: 10px;
  }

  .config-top-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 8px;
    min-height: 56px;
  }

  .config-panel,
  .panel-block {
    margin-top: 10px;
    border: 1px solid #e6ecf5;
    border-radius: 10px;
    padding: 10px 12px;
    background: #fbfdff;
  }

  .panel-title {
    font-weight: 700;
    color: #1f2b45;
    margin-bottom: 10px;
  }

  .config-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(180px, 1fr));
    gap: 10px;
  }

  .config-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 10px;
    border: 1px solid #dce5f2;
    border-radius: 8px;
    background: #fff;
  }

  .config-label {
    color: #334155;
    font-size: 13px;
  }

  .pick-table {
    margin-top: 10px;
  }

  .picker-footer {
    margin-top: 10px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }

  :deep(.edit-dialog .el-dialog__body) {
    padding-top: 8px;
  }

  @media (max-width: 992px) {
    .config-grid {
      grid-template-columns: repeat(2, minmax(160px, 1fr));
    }
  }

  @media (max-width: 768px) {
    .search-form {
      :deep(.el-form-item) {
        width: 100%;
        margin-right: 0;
      }

      :deep(.el-form-item__content) {
        width: 100%;
      }
    }

    .input-keyword,
    .main-keyword,
    .select-wide,
    .select-mid,
    .batch-field-select,
    .batch-value-select {
      width: 100%;
    }

    .config-grid {
      grid-template-columns: 1fr;
    }

    .edit-grid {
      grid-template-columns: 1fr;
    }

    :deep(.el-dialog) {
      width: 96vw !important;
      max-width: 96vw;
    }
  }
</style>
