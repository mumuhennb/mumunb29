<template>
  <div class="czjl-page" v-loading="tableLoading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm :model="query" class="search-form">
        <ElRow :gutter="12">
          <ElCol :xs="24" :sm="12" :md="8" :lg="7">
            <ElFormItem>
              <ElInput
                v-model.trim="query.keyword"
                clearable
                :placeholder="TEXT.keywordPlaceholder"
                @keyup.enter="handleSearch"
              />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="12" :sm="6" :md="4" :lg="3">
            <ElFormItem>
              <ElSelect v-model="query.status" clearable :placeholder="TEXT.statusPlaceholder">
                <ElOption
                  v-for="item in statusOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="12" :sm="6" :md="4" :lg="4">
            <ElFormItem>
              <ElSelect v-model="query.paytype" clearable :placeholder="TEXT.payTypePlaceholder">
                <ElOption
                  v-for="item in payTypeOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :sm="24" :md="8" :lg="10" class="action-col">
            <ElSpace wrap class="toolbar-action-space">
              <ElButton type="primary" :icon="Search" @click="handleSearch">
                {{ TEXT.search }}
              </ElButton>
              <ElButton :icon="RefreshRight" @click="handleReset">{{ TEXT.reset }}</ElButton>
            </ElSpace>
          </ElCol>
        </ElRow>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card czjl-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">{{ TEXT.title }}</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} {{ TEXT.totalSuffix }}</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="czjl-table-card"
        @refresh="handleRefresh"
      />

      <ArtTable
        row-key="oid"
        :loading="tableLoading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :empty-text="TEXT.empty"
        empty-height="320px"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #status="{ row }">
          <ElTag v-if="row.status === '1'" type="success">{{ TEXT.paid }}</ElTag>
          <ElTag v-else type="info">{{ TEXT.unpaid }}</ElTag>
        </template>
      </ArtTable>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import { fetchCzjlList, type CzjlItem } from '@/api/xtgl/zjgl/czjlapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglZjglCzjl' })

  const TEXT = {
    keywordPlaceholder:
      '\u5173\u952e\u5b57\uff1a\u8ba2\u5355ID / \u5546\u54c1\u540d\u79f0 / IP / UID',
    statusPlaceholder: '\u72b6\u6001\uff1a\u5168\u90e8',
    payTypePlaceholder: '\u65b9\u5f0f\uff1a\u5168\u90e8',
    search: '\u67e5\u8be2',
    reset: '\u91cd\u7f6e',
    title: '\u5145\u503c\u8bb0\u5f55',
    totalSuffix: '\u6761',
    empty: '\u6682\u65e0\u5145\u503c\u8bb0\u5f55',
    paid: '\u5df2\u652f\u4ed8',
    unpaid: '\u672a\u652f\u4ed8'
  } as const

  const statusOptions = [
    { label: '\u5df2\u652f\u4ed8', value: '1' },
    { label: '\u672a\u652f\u4ed8', value: '0' }
  ]

  const payTypeOptions = [
    { label: '\u652f\u4ed8\u5b9d', value: 'alipay' },
    { label: '\u5fae\u4fe1', value: 'wxpay' },
    { label: 'QQ', value: 'qqpay' },
    { label: 'USDT-TRC20', value: 'usdt' },
    { label: '\u5361\u5bc6', value: 'kami' },
    { label: '\u672a\u77e5', value: 'unknown' }
  ]

  const tableLoading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<CzjlItem[]>([])

  const query = reactive({
    keyword: '',
    status: '',
    paytype: ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const columnChecks = ref<ColumnOption<CzjlItem>[]>([
    { type: 'globalIndex', label: '\u5e8f\u53f7', width: 70, disabled: true },
    { prop: 'oid', label: 'ID', width: 90, align: 'center' },
    { prop: 'out_trade_no', label: '\u8ba2\u5355ID', minWidth: 220 },
    { prop: 'uid', label: '\u7528\u6237UID', width: 100, align: 'center' },
    { prop: 'name', label: '\u5546\u54c1\u540d\u79f0', minWidth: 220 },
    { prop: 'money', label: '\u8ba2\u5355\u91d1\u989d', width: 120, align: 'center' },
    { prop: 'money2', label: '\u5230\u8d26\u91d1\u989d', width: 130, align: 'center' },
    { prop: 'type', label: '\u652f\u4ed8\u65b9\u5f0f', width: 120, align: 'center' },
    { prop: 'addtime', label: '\u8ba2\u5355\u521b\u5efa\u65f6\u95f4', width: 180, align: 'center' },
    { prop: 'endtime', label: '\u652f\u4ed8\u65f6\u95f4', width: 180, align: 'center' },
    { prop: 'ip', label: '\u64cd\u4f5cIP', width: 160, align: 'center' },
    {
      prop: 'status',
      label: '\u652f\u4ed8\u72b6\u6001',
      width: 110,
      useSlot: true,
      align: 'center'
    }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  onMounted(async () => {
    await loadList(true)
  })

  async function loadList(resetPage = false) {
    if (resetPage) {
      pagination.current = 1
    }

    tableLoading.value = true
    try {
      const pageData = await fetchCzjlList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        status: query.status || undefined,
        paytype: query.paytype || undefined
      })
      list.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
    } catch (error: unknown) {
      ElMessage.error(
        resolveRequestErrorMessage(
          error,
          '\u5145\u503c\u8bb0\u5f55\u52a0\u8f7d\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5'
        )
      )
    } finally {
      tableLoading.value = false
    }
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.keyword = ''
    query.status = ''
    query.paytype = ''
    await loadList(true)
  }

  async function handleRefresh() {
    await loadList()
  }

  async function handleCurrentChange(current: number) {
    pagination.current = current
    await loadList()
  }

  async function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    await loadList()
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '\u672a\u767b\u5f55\u6216\u767b\u5f55\u5df2\u8fc7\u671f\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55'
    }
    if (error.code === 403) {
      return '\u5f53\u524d\u8d26\u53f7\u6ca1\u6709\u6743\u9650\u8bbf\u95ee\u5145\u503c\u8bb0\u5f55'
    }
    if (error.code === 404) {
      return '\u63a5\u53e3\u6216\u8bb0\u5f55\u4e0d\u5b58\u5728\uff0c\u8bf7\u786e\u8ba4\u540e\u7aef\u5df2\u66f4\u65b0'
    }
    if (error.code >= 500) {
      return '\u540e\u7aef\u670d\u52a1\u5f02\u5e38\uff0c\u8bf7\u68c0\u67e5\u540e\u7aef\u65e5\u5fd7'
    }
    return fallback
  }
</script>

<style scoped lang="scss">
  .czjl-page {
    padding-bottom: 8px;
    padding-inline: clamp(4px, 1.2vw, 10px);
  }

  .search-card {
    margin-bottom: 12px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 12px;
  }

  .search-form {
    margin-bottom: 0;

    :deep(.el-form-item) {
      margin-bottom: 12px;
    }

    :deep(.el-form-item__label) {
      padding-bottom: 6px;
      line-height: 1.2;
    }
  }

  .action-col {
    display: flex;
    align-items: center;
    justify-content: flex-end;
  }

  .table-card {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 12px;

    :deep(.el-card__body) {
      padding-top: 12px;
    }
  }

  .table-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .table-title {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
  }

  :deep(.czjl-table-card .art-table-header .flex-wrap) {
    gap: 8px;
  }

  @media (max-width: 768px) {
    .action-col {
      width: 100%;
      justify-content: flex-start;
    }

    .toolbar-action-space {
      width: 100%;

      :deep(.el-space__item) {
        margin-right: 0 !important;
      }

      :deep(.el-button) {
        flex: 1 1 calc(50% - 6px);
      }
    }

    .table-header {
      flex-direction: column;
      align-items: flex-start;
    }

    :deep(.czjl-table-card .art-table-header .flex-wrap) {
      width: 100%;
    }

    :deep(.czjl-table-card .el-pagination) {
      flex-wrap: wrap;
      justify-content: center;
    }

    :deep(.czjl-table-card .custom-pagination) {
      overflow-x: auto;
      justify-content: center;
    }
  }

  @media (max-width: 576px) {
    .toolbar-action-space {
      :deep(.el-button) {
        flex: 1 1 100%;
      }
    }
  }
</style>

