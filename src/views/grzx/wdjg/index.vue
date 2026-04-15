<template>
  <div class="grzx-wdjg-page art-full-height">
    <ArtSearchBar
      v-show="showSearchBar"
      v-model="searchFormState"
      :items="searchItems"
      :span="6"
      :is-expand="false"
      :show-expand="true"
      :show-reset="true"
      :show-search="true"
      @search="handleSearch"
      @reset="handleReset"
    />

    <ElCard class="art-table-card table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">我的价格</h3>
          <ElSpace wrap>
            <ElTag type="info" effect="light">总数 {{ pagination.total }}</ElTag>
            <ElTag type="success" effect="light">上架 {{ onlineCount }}</ElTag>
            <ElTag type="danger" effect="light">下架 {{ offlineCount }}</ElTag>
          </ElSpace>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="table-card"
        @refresh="refreshData"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton plain @click="copyCurrentPage">复制当前页</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        :row-key="rowKey"
        :loading="loading"
        :data="data"
        :columns="columns"
        :pagination="pagination"
        empty-text="暂无我的价格数据"
        empty-height="320px"
        @pagination:size-change="handleSizeChange"
        @pagination:current-change="handleCurrentChange"
      >
        <template #fenlei_name="{ row }">
          {{ row.fenlei_name || row.fenlei || '-' }}
        </template>

        <template #content="{ row }">
          <div class="content-cell">
            <span class="content-text">{{ row.content || '-' }}</span>
            <ElPopover
              v-if="row.content"
              placement="left-start"
              :width="360"
              trigger="hover"
              popper-class="wdjg-content-popper"
            >
              <template #reference>
                <ElButton type="primary" link class="content-detail-btn">详情</ElButton>
              </template>
              <div class="content-popover">{{ row.content }}</div>
            </ElPopover>
          </div>
        </template>

        <template #status="{ row }">
          <ElTag :type="resolveStatusTag(row.status)" effect="light">
            {{ resolveStatusText(row) }}
          </ElTag>
        </template>

        <template #top_price="{ row }">
          <span class="price-top">{{ formatMoney(row.top_price) }}</span>
        </template>

        <template #user_price="{ row }">
          <span class="price-user">{{ formatMoney(row.user_price) }}</span>
        </template>
      </ArtTable>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import type { SearchFormItem } from '@/components/core/forms/art-search-bar/index.vue'
  import {
    fetchWdjgFenleiOptions,
    fetchWdjgPage,
    type WdjgFenleiOption,
    type WdjgPageData,
    type WdjgRow
  } from '@/api/grzx/wdjg'

  defineOptions({ name: 'GrzxWdjg' })

  const showSearchBar = ref(false)
  const fenleiOptions = ref<WdjgFenleiOption[]>([])

  const createDefaultSearchForm = () => ({
    fenleiId: '',
    name: '',
    status: ''
  })

  const searchFormState = ref(createDefaultSearchForm())

  const searchItems = computed<SearchFormItem[]>(() => [
    {
      key: 'fenleiId',
      label: '分类',
      type: 'select',
      options: [
        { label: '全部分类', value: '' },
        ...fenleiOptions.value.map((item) => ({
          label: item.name,
          value: item.id
        }))
      ],
      props: {
        clearable: true,
        filterable: true,
        placeholder: '请选择分类'
      }
    },
    {
      key: 'name',
      label: '平台名称',
      type: 'input',
      props: {
        placeholder: '请输入平台名称关键字',
        clearable: true
      }
    },
    {
      key: 'status',
      label: '上架状态',
      type: 'select',
      options: [
        { label: '全部状态', value: '' },
        { label: '上架', value: '1' },
        { label: '下架', value: '0' }
      ],
      props: {
        clearable: true,
        placeholder: '请选择上架状态'
      }
    }
  ])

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
  } = useTable({
    core: {
      apiFn: (params: {
        current: number
        size: number
        fenleiId?: string
        name?: string
        status?: string
      }) =>
        fetchWdjgPage({
          page: params.current,
          limit: params.size,
          pageSize: params.size,
          fenleiId: normalizeQueryValue(params.fenleiId),
          name: normalizeQueryValue(params.name),
          status: normalizeQueryValue(params.status)
        }) as Promise<WdjgPageData & Api.Common.PaginatedResponse<WdjgRow>>,
      apiParams: {
        current: 1,
        size: 10,
        fenleiId: '',
        name: '',
        status: ''
      },
      columnsFactory: () => [
        { type: 'globalIndex', label: '序号', width: 70, align: 'center', headerAlign: 'center' },
        { prop: 'cid', label: '对接CID', width: 100, align: 'center', headerAlign: 'center' },
        { prop: 'fenlei', label: '分类ID', width: 100, align: 'center', headerAlign: 'center' },
        {
          prop: 'fenlei_name',
          label: '分类名称',
          minWidth: 130,
          align: 'center',
          headerAlign: 'center',
          useSlot: true,
          slotName: 'fenlei_name'
        },
        {
          prop: 'name',
          label: '平台名称',
          minWidth: 180,
          showOverflowTooltip: true
        },
        {
          prop: 'content',
          label: '平台说明',
          minWidth: 280,
          useSlot: true,
          slotName: 'content'
        },
        {
          prop: 'status',
          label: '上架状态',
          width: 110,
          align: 'center',
          headerAlign: 'center',
          useSlot: true
        },
        {
          prop: 'top_price',
          label: '顶级价格',
          width: 110,
          align: 'center',
          headerAlign: 'center',
          useSlot: true
        },
        {
          prop: 'user_price',
          label: '我的价格',
          width: 110,
          align: 'center',
          headerAlign: 'center',
          useSlot: true
        },
        {
          prop: 'addtime',
          label: '上架时间',
          width: 170,
          align: 'center',
          headerAlign: 'center'
        }
      ]
    },
    transform: {
      responseAdapter: (response) => ({
        records: Array.isArray(response?.data) ? response.data : [],
        total: Number(response?.count || 0),
        current: Number(response?.page || 1),
        size: Number(response?.limit || 10)
      })
    }
  })

  const onlineCount = computed(
    () => data.value.filter((row) => Number(row.status) === 1 || row.status_text === '上架').length
  )
  const offlineCount = computed(() => Math.max(data.value.length - onlineCount.value, 0))

  function normalizeQueryValue(value: unknown) {
    return value == null ? '' : String(value).trim()
  }

  function rowKey(row: WdjgRow) {
    return `${row.cid}-${row.sort}-${row.fenlei}`
  }

  function resolveStatusTag(status: WdjgRow['status']) {
    return Number(status) === 1 ? 'success' : 'danger'
  }

  function resolveStatusText(row: WdjgRow) {
    if (row.status_text) return row.status_text
    return Number(row.status) === 1 ? '上架' : '下架'
  }

  function formatMoney(value: unknown) {
    const num = Number(value)
    if (!Number.isFinite(num)) return '0.00'
    return num.toFixed(2)
  }

  async function loadFenleiOptions() {
    try {
      const result = await fetchWdjgFenleiOptions()
      fenleiOptions.value = Array.isArray(result) ? result : []
    } catch (error: any) {
      fenleiOptions.value = []
      ElMessage.error(String(error?.message || '加载分类失败'))
    }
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

  const copyCurrentPage = async () => {
    if (!data.value.length) {
      ElMessage.warning('当前页没有可复制的数据')
      return
    }
    const header = ['分类', '平台', '状态', '顶级价格', '我的价格', '上架时间']
    const rows = data.value.map((row) => [
      String(row.fenlei_name || row.fenlei || '-'),
      String(row.name || '-'),
      resolveStatusText(row),
      formatMoney(row.top_price),
      formatMoney(row.user_price),
      String(row.addtime || '-')
    ])
    const text = [header, ...rows].map((line) => line.join('\t')).join('\n')
    try {
      await copyWithFallback(text)
      ElMessage.success(`已复制当前页 ${rows.length} 条记录`)
    } catch {
      ElMessage.error('复制失败，请重试')
    }
  }

  const handleSearch = () => {
    Object.assign(searchParams, {
      fenleiId: normalizeQueryValue(searchFormState.value.fenleiId),
      name: normalizeQueryValue(searchFormState.value.name),
      status: normalizeQueryValue(searchFormState.value.status)
    })
    getData()
  }

  const handleReset = () => {
    searchFormState.value = createDefaultSearchForm()
    resetSearchParams()
  }

  onMounted(() => {
    loadFenleiOptions()
  })
</script>

<style scoped lang="scss">
  .grzx-wdjg-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-height: 0;
    padding-bottom: 8px;
  }

  .table-card {
    min-height: 0;
    border-radius: 12px;

    :deep(.el-card__body) {
      display: flex;
      flex-direction: column;
      min-height: 0;
    }
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .table-title {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
    line-height: 1.4;
  }

  .content-cell {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
  }

  .content-text {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    color: var(--el-text-color-regular);
  }

  .content-detail-btn {
    padding: 0;
  }

  .content-popover {
    max-height: 260px;
    overflow-y: auto;
    color: var(--el-text-color-regular);
    line-height: 1.65;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .price-top {
    color: #3a5ccc;
    font-weight: 600;
  }

  .price-user {
    color: #179c63;
    font-weight: 700;
  }

  @media (max-width: 768px) {
    .grzx-wdjg-page {
      gap: 10px;
    }

    .table-header {
      flex-direction: column;
      align-items: flex-start;
    }

    .table-title {
      font-size: 16px;
    }
  }
</style>
