<template>
  <div class="zygl-page" v-loading="tableLoading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm :model="query" class="search-form">
        <ElRow :gutter="12">
          <ElCol :xs="12" :sm="8" :md="6" :lg="5">
            <ElFormItem>
              <ElInput v-model.trim="query.uid" clearable placeholder="UID：用户UID" @keyup.enter="handleSearch" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="12" :sm="8" :md="7" :lg="5">
            <ElFormItem>
              <ElSelect v-model="query.categoryId" clearable placeholder="分类：全部">
                <ElOption v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="12" :sm="8" :md="5" :lg="4">
            <ElFormItem>
              <ElSelect v-model="query.status" clearable placeholder="状态：全部">
                <ElOption label="生效中" :value="1" />
                <ElOption label="已到期/已取消" :value="2" />
                <ElOption label="已退款" :value="3" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :sm="24" :md="6" :lg="10" class="action-col">
            <ElSpace wrap class="toolbar-action-space">
              <ElButton type="primary" :icon="Search" @click="handleSearch">搜索</ElButton>
              <ElButton :icon="RefreshRight" @click="handleReset">重置</ElButton>
            </ElSpace>
          </ElCol>
        </ElRow>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card zygl-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">质押管理</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="zygl-table-card"
        @refresh="handleRefresh"
      />

      <ArtTable
        row-key="id"
        :loading="tableLoading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无职业用户记录"
        empty-height="320px"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #discountRate="{ row }">
          {{ formatDiscount(row.discountRate) }}
        </template>

        <template #status="{ row }">
          <ElTag v-if="row.status === 1" type="success">生效中</ElTag>
          <ElTag v-else-if="row.status === 3" type="warning">已退款</ElTag>
          <ElTag v-else>已到期/已取消</ElTag>
        </template>

        <template #operation="{ row }">
          <ArtButtonTable
            v-if="row.status === 1"
            icon="ri:refund-2-line"
            icon-class="bg-warning/12 text-warning"
            @click="handleCancelRecord(row)"
          />
          <span v-else class="muted">无操作</span>
        </template>
      </ArtTable>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    cancelZyglRecord,
    fetchZyglCategoryList,
    fetchZyglRecordList,
    type ZyglCategoryItem,
    type ZyglRecordItem
  } from '@/api/xtgl/zypz/zyglapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglZypzZygl' })

  const tableLoading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<ZyglRecordItem[]>([])
  const categories = ref<ZyglCategoryItem[]>([])

  const query = reactive({
    uid: '',
    categoryId: undefined as number | undefined,
    status: undefined as number | undefined
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const columnChecks = ref<ColumnOption<ZyglRecordItem>[]>([
    { type: 'globalIndex', label: '序号', width: 70, disabled: true, checked: true, visible: true },
    { prop: 'id', label: '记录ID', width: 90, align: 'center', checked: true, visible: true },
    { prop: 'uid', label: 'UID', width: 90, align: 'center', checked: true, visible: true },
    { prop: 'user', label: '用户名', width: 120, align: 'center', checked: true, visible: true },
    { prop: 'categoryName', label: '分类', minWidth: 150, checked: true, visible: true },
    { prop: 'amount', label: '金额', width: 120, align: 'right', checked: true, visible: true },
    { prop: 'discountRate', label: '折扣', width: 100, useSlot: true, align: 'center', checked: true, visible: true },
    { prop: 'days', label: '天数', width: 90, align: 'center', checked: true, visible: true },
    { prop: 'addtime', label: '开始时间', width: 180, align: 'center', checked: true, visible: true },
    { prop: 'endtime', label: '结束时间', width: 180, align: 'center', checked: true, visible: true },
    { prop: 'status', label: '状态', width: 130, useSlot: true, align: 'center', checked: true, visible: true },
    {
      prop: 'operation',
      label: '操作',
      width: 120,
      useSlot: true,
      align: 'center',
      disabled: true,
      checked: true,
      visible: true
    }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  onMounted(async () => {
    await loadInitialData()
  })

  async function loadInitialData() {
    tableLoading.value = true
    try {
      await Promise.all([loadCategories(), loadList(true)])
    } finally {
      tableLoading.value = false
    }
  }

  async function loadCategories() {
    const response = await fetchZyglCategoryList()
    categories.value = Array.isArray(response.categories) ? response.categories : []
  }

  async function loadList(resetPage = false) {
    if (resetPage) {
      pagination.current = 1
    }

    tableLoading.value = true
    try {
      const uidNumber = query.uid ? Number(query.uid) : undefined
      const pageData = await fetchZyglRecordList({
        page: pagination.current,
        size: pagination.size,
        uid: Number.isFinite(uidNumber as number) ? uidNumber : undefined,
        categoryId: query.categoryId,
        status: query.status
      })
      list.value = pageData.records.map((item) => ({
        ...item,
        amount: Number(item.amount).toFixed(2)
      }))
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '职业用户记录加载失败，请稍后重试'))
    } finally {
      tableLoading.value = false
    }
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.uid = ''
    query.categoryId = undefined
    query.status = undefined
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

  async function handleCancelRecord(row: ZyglRecordItem) {
    try {
      await ElMessageBox.confirm('确认解绑该记录？系统将退款并标记为已退款。', '操作确认', {
        type: 'warning'
      })
      await cancelZyglRecord(row.id)
      ElMessage.success('解绑成功，已退款并保留记录')
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '操作失败'))
    }
  }

  function formatDiscount(value: string | number) {
    const numberValue = Number(value)
    if (!Number.isFinite(numberValue)) {
      return '-'
    }
    return `${(numberValue * 10).toFixed(1)} 折`
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '当前账号无权限访问质押管理'
    }
    if (error.code === 404) {
      return '接口或记录不存在，请确认后端已更新'
    }
    if (error.code >= 500) {
      return '后端服务异常，请检查后端日志'
    }
    return fallback
  }
</script>

<style scoped lang="scss">
  .zygl-page {
    padding-bottom: 8px;
    padding-inline: clamp(4px, 1.2vw, 10px);
  }

  .search-card {
    margin-bottom: 12px;
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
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
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);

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

  .muted {
    color: var(--el-text-color-secondary);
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
      align-items: flex-start;
      flex-direction: column;
    }

    :deep(.zygl-table-card .art-table-header .flex-wrap) {
      width: 100%;
    }

    :deep(.zygl-table-card .el-pagination) {
      justify-content: center;
      flex-wrap: wrap;
    }

    :deep(.zygl-table-card .custom-pagination) {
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

