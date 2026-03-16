<template>
  <div class="wdjg-page">
    <ArtSearchBar
      v-show="showSearchBar"
      v-model="queryForm"
      :items="searchItems"
      :is-expand="false"
      :show-expand="true"
      :show-reset="true"
      :show-search="true"
      @search="handleSearch"
      @reset="handleReset"
    />

    <ElCard
      class="art-table-card wdjg-table-card"
      shadow="never"
      :style="{ marginTop: showSearchBar ? '12px' : '0' }"
    >
      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="wdjg-table-card"
        @refresh="handleRefresh"
      />

      <ArtTable
        row-key="cid"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无我的价格数据"
        empty-height="340px"
        @pagination:size-change="handleSizeChange"
        @pagination:current-change="handleCurrentChange"
      >
        <template #fenlei_name="{ row }">
          {{ row.fenlei_name || row.fenlei || '-' }}
        </template>

        <template #content="{ row }">
          <div class="desc-cell">
            <div class="desc-text" :class="{ expanded: isContentExpanded(row) }">
              {{ row.content || '-' }}
            </div>
            <ElButton
              v-if="row.content"
              type="primary"
              link
              class="desc-toggle"
              :aria-label="isContentExpanded(row) ? '收起说明' : '展开说明'"
              @click.stop="toggleContent(row)"
            >
              <ElIcon><component :is="isContentExpanded(row) ? ArrowUp : ArrowDown" /></ElIcon>
            </ElButton>
          </div>
        </template>

        <template #status="{ row }">
          <ElTag :type="Number(row.status) === 1 ? 'success' : 'danger'" effect="light">
            {{ Number(row.status) === 1 ? '上架' : '下架' }}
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
  import { ArrowDown, ArrowUp } from '@element-plus/icons-vue'
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import type { SearchFormItem } from '@/components/core/forms/art-search-bar/index.vue'
  import {
    fetchWdjgFenleiOptions,
    fetchWdjgPage,
    type WdjgFenleiOption,
    type WdjgRow
  } from '@/api/grzx/wdjg'

  defineOptions({ name: 'GrzxWdjg' })

  const loading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<WdjgRow[]>([])
  const fenleiOptions = ref<WdjgFenleiOption[]>([])
  const expandedContentMap = ref<Record<string, boolean>>({})

  const queryForm = ref({
    fenleiId: '',
    name: '',
    status: ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const paginationOptions = {
    align: 'center' as const,
    pageSizes: [10, 20, 30, 50, 100]
  }

  const searchItems = computed<SearchFormItem[]>(() => [
    {
      label: '分类名称',
      key: 'fenleiId',
      type: 'select',
      props: {
        clearable: true,
        filterable: true,
        placeholder: '全部分类',
        options: [
          { label: '全部分类', value: '' },
          ...fenleiOptions.value.map((item) => ({
            label: item.name,
            value: item.id
          }))
        ]
      }
    },
    {
      label: '平台名称',
      key: 'name',
      type: 'input',
      placeholder: '请输入平台名称关键字',
      clearable: true
    },
    {
      label: '上架状态',
      key: 'status',
      type: 'select',
      props: {
        clearable: true,
        placeholder: '全部状态',
        options: [
          { label: '全部状态', value: '' },
          { label: '上架', value: '1' },
          { label: '下架', value: '0' }
        ]
      }
    }
  ])

  const columnChecks = ref<ColumnOption<WdjgRow>[]>([
    { prop: 'sort', label: '排序', width: 80, align: 'center' },
    { prop: 'cid', label: '对接CID', width: 104, align: 'center' },
    { prop: 'fenlei', label: '分类ID', width: 90, align: 'center' },
    {
      prop: 'fenlei_name',
      label: '分类名称',
      minWidth: 130,
      useSlot: true,
      align: 'center',
      slotName: 'fenlei_name'
    },
    { prop: 'name', label: '平台名称', minWidth: 180, showOverflowTooltip: true },
    { prop: 'content', label: '平台说明', minWidth: 260, useSlot: true, slotName: 'content' },
    { prop: 'status', label: '上架状态', width: 104, useSlot: true, align: 'center' },
    { prop: 'top_price', label: '顶级价格', width: 110, useSlot: true, align: 'center' },
    { prop: 'user_price', label: '我的价格', width: 110, useSlot: true, align: 'center' },
    { prop: 'addtime', label: '上架时间', width: 172, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((column) => {
      const visible = column.visible ?? column.checked
      return visible !== false
    })
  )

  function rowKey(row: WdjgRow) {
    return `${row.cid}-${row.sort}-${row.fenlei}`
  }

  function isContentExpanded(row: WdjgRow) {
    return !!expandedContentMap.value[rowKey(row)]
  }

  function toggleContent(row: WdjgRow) {
    const key = rowKey(row)
    expandedContentMap.value = {
      ...expandedContentMap.value,
      [key]: !expandedContentMap.value[key]
    }
  }

  function formatMoney(value: unknown) {
    const num = Number(value)
    if (!Number.isFinite(num)) return '0.00'
    return num.toFixed(2)
  }

  function normalizeQueryValue(value: unknown) {
    return value == null ? '' : String(value).trim()
  }

  async function loadFenleiOptions() {
    try {
      fenleiOptions.value = (await fetchWdjgFenleiOptions()) || []
    } catch (error: any) {
      fenleiOptions.value = []
      ElMessage.error(String(error?.message || '加载分类失败'))
    }
  }

  async function loadList() {
    loading.value = true
    try {
      const res = await fetchWdjgPage({
        page: pagination.current,
        limit: pagination.size,
        pageSize: pagination.size,
        fenleiId: normalizeQueryValue(queryForm.value.fenleiId),
        name: normalizeQueryValue(queryForm.value.name),
        status: normalizeQueryValue(queryForm.value.status)
      })

      pagination.total = Number(res.count || 0)
      pagination.current = Number(res.page || pagination.current)
      pagination.size = Number(res.limit || pagination.size)
      list.value = Array.isArray(res.data) ? res.data : []
      expandedContentMap.value = {}
    } catch (error: any) {
      list.value = []
      pagination.total = 0
      ElMessage.error(String(error?.message || '加载我的价格失败'))
    } finally {
      loading.value = false
    }
  }

  async function handleSearch() {
    pagination.current = 1
    await loadList()
  }

  async function handleReset() {
    queryForm.value.fenleiId = ''
    queryForm.value.name = ''
    queryForm.value.status = ''
    pagination.current = 1
    await loadList()
  }

  async function handleRefresh() {
    await loadList()
  }

  async function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    await loadList()
  }

  async function handleCurrentChange(page: number) {
    pagination.current = page
    await loadList()
  }

  onMounted(async () => {
    await loadFenleiOptions()
    await loadList()
  })
</script>

<style scoped lang="scss">
  .wdjg-page {
    display: flex;
    flex-direction: column;
    padding-bottom: 8px;
  }

  .wdjg-table-card {
    :deep(.el-card__body) {
      padding-top: 4px;
    }

    :deep(#art-table-header) {
      margin-bottom: 0;
    }
  }

  .desc-cell {
    display: flex;
    align-items: flex-start;
    gap: 8px;
    width: 100%;
  }

  .desc-text {
    display: -webkit-box;
    flex: 1;
    overflow: hidden;
    color: var(--el-text-color-regular);
    word-break: break-all;
    line-height: 1.6;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  .desc-text.expanded {
    display: block;
    -webkit-line-clamp: unset;
  }

  .desc-toggle {
    flex: 0 0 auto;
    width: 24px;
    min-width: 24px;
    height: 24px;
    margin-top: 2px;
    padding: 0;
  }

  .price-top {
    color: #3a5ccc;
    font-weight: 600;
  }

  .price-user {
    color: #179c63;
    font-weight: 700;
  }
</style>
