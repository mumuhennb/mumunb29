<template>
  <div class="zypz-page" v-loading="tableLoading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm :model="query" class="search-form">
        <ElRow :gutter="12">
          <ElCol :xs="24" :sm="12" :md="10" :lg="8">
            <ElFormItem>
              <ElInput
                v-model.trim="query.keyword"
                clearable
                placeholder="搜索：输入分类名称"
                @keyup.enter="handleSearch"
              />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="12" :sm="6" :md="4" :lg="4">
            <ElFormItem>
              <ElSelect v-model="query.status" clearable placeholder="状态：全部">
                <ElOption label="启用" :value="1" />
                <ElOption label="停用" :value="0" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :sm="24" :md="10" :lg="12" class="action-col">
            <ElSpace wrap class="toolbar-action-space">
              <ElButton type="primary" :icon="Search" @click="handleSearch">搜索</ElButton>
              <ElButton :icon="RefreshRight" @click="handleReset">重置</ElButton>
            </ElSpace>
          </ElCol>
        </ElRow>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card zypz-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">职业配置</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="zypz-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">添加配置</ElButton>
            <ElButton
              type="danger"
              plain
              :icon="Delete"
              :disabled="selectedRows.length === 0"
              @click="handleBatchDelete"
            >
              批量删除 ({{ selectedRows.length }})
            </ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        :loading="tableLoading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无职业配置"
        empty-height="320px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #discountRate="{ row }">
          <span>{{ formatDiscount(row.discountRate) }}</span>
        </template>

        <template #status="{ row }">
          <ElSwitch
            :model-value="Number(row.status) === 1"
            inline-prompt
            active-text="启用"
            inactive-text="停用"
            @change="(value) => handleStatusChange(row, value)"
          />
        </template>

        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable
              icon="ri:user-3-line"
              icon-class="bg-primary/12 text-primary"
              @click="openUsersDialog(row)"
            />
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog v-model="configDialogVisible" :title="isEdit ? '编辑配置' : '添加配置'" width="560px" destroy-on-close>
      <ElForm ref="configFormRef" :model="configForm" :rules="configRules" label-position="top">
        <ElFormItem label="分类" prop="categoryId">
          <ElSelectV2
            v-model="configForm.categoryId"
            class="full-width"
            clearable
            filterable
            :height="320"
            :item-height="34"
            :options="categoryOptions"
            placeholder="请选择分类"
          />
        </ElFormItem>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="金额" prop="amount">
              <ElInput v-model.trim="configForm.amount" placeholder="如 99.99" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="折扣率" prop="discountRate">
              <ElInput v-model.trim="configForm.discountRate" placeholder="0~1，如 0.8" />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElFormItem label="有效天数" prop="days">
          <ElInputNumber v-model="configForm.days" :min="1" :max="36500" class="full-width" />
        </ElFormItem>
      </ElForm>

      <template #footer>
        <ElSpace>
          <ElButton @click="configDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitLoading" @click="handleSaveConfig">保存</ElButton>
        </ElSpace>
      </template>
    </ElDialog>

    <ElDialog v-model="usersDialogVisible" title="职业用户" width="980px" destroy-on-close>
      <div class="users-meta" v-if="currentConfig">
        <ElTag>[{{ currentConfig.categoryName || '-' }}]</ElTag>
        <ElTag type="success">金额 {{ formatAmount(currentConfig.amount) }} 元</ElTag>
        <ElTag type="info">{{ formatDiscount(currentConfig.discountRate) }}</ElTag>
        <ElTag type="warning">{{ currentConfig.days }} 天</ElTag>
      </div>

      <ElTable :data="usersList" border stripe style="width: 100%" max-height="420">
        <ElTableColumn type="index" label="#" width="60" />
        <ElTableColumn prop="id" label="记录ID" width="90" />
        <ElTableColumn prop="user" label="用户名" min-width="120" />
        <ElTableColumn prop="addtime" label="开始时间" width="180" />
        <ElTableColumn prop="endtime" label="结束时间" width="180" />
        <ElTableColumn label="状态" width="120" align="center">
          <template #default="{ row }">
            <ElTag v-if="row.status === 1" type="success">生效中</ElTag>
            <ElTag v-else-if="row.status === 3" type="warning">已退款</ElTag>
            <ElTag v-else>已到期/已取消</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="130" align="center">
          <template #default="{ row }">
            <ArtButtonTable
              v-if="row.status === 1"
              icon="ri:refund-2-line"
              icon-class="bg-warning/12 text-warning"
              @click="handleCancelRecord(row)"
            />
            <span v-else class="muted">无操作</span>
          </template>
        </ElTableColumn>
      </ElTable>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { Delete, Plus, RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    cancelZypzRecord,
    deleteZypzConfigs,
    fetchZypzCategoryList,
    fetchZypzConfigList,
    fetchZypzUsers,
    saveZypzConfig,
    updateZypzConfigStatus,
    type ZypzCategoryItem,
    type ZypzConfigItem,
    type ZypzUserRecordItem
  } from '@/api/xtgl/zypz/zypzapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglZypzZypz' })

  interface ZypzConfigFormModel {
    id: number | null
    categoryId: number | null
    amount: string
    discountRate: string
    days: number
  }

  const tableLoading = ref(false)
  const submitLoading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<ZypzConfigItem[]>([])
  const selectedRows = ref<ZypzConfigItem[]>([])

  const query = reactive({
    keyword: '',
    status: '' as number | ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  function createDefaultColumns(): ColumnOption<ZypzConfigItem>[] {
    return [
      { type: 'selection', width: 48, disabled: true, checked: true, visible: true },
      {
        prop: 'operation',
        label: '操作',
        width: 170,
        useSlot: true,
        align: 'center',
        disabled: true,
        checked: true,
        visible: true
      },
      { type: 'globalIndex', label: '序号', width: 70, disabled: true, checked: true, visible: true },
      { prop: 'id', label: 'ID', width: 80, align: 'center', checked: true, visible: true },
      { prop: 'categoryName', label: '分类名称', minWidth: 160, checked: true, visible: true },
      { prop: 'amount', label: '金额(元)', width: 130, align: 'right', checked: true, visible: true },
      { prop: 'discountRate', label: '折扣', width: 100, useSlot: true, align: 'center', checked: true, visible: true },
      { prop: 'days', label: '天数', width: 100, align: 'center', checked: true, visible: true },
      { prop: 'status', label: '状态', width: 120, useSlot: true, align: 'center', checked: true, visible: true },
      { prop: 'addtime', label: '添加时间', width: 180, align: 'center', checked: true, visible: true }
    ]
  }

  const columnChecks = ref<ColumnOption<ZypzConfigItem>[]>(createDefaultColumns())

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  const categoryList = ref<ZypzCategoryItem[]>([])
  const categoryOptions = computed(() =>
    categoryList.value.map((item) => ({ label: item.name, value: item.id }))
  )

  const configDialogVisible = ref(false)
  const isEdit = ref(false)
  const configFormRef = ref<FormInstance>()
  const configForm = reactive<ZypzConfigFormModel>({
    id: null,
    categoryId: null,
    amount: '',
    discountRate: '',
    days: 30
  })

  const configRules: FormRules<ZypzConfigFormModel> = {
    categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
    amount: [{ required: true, message: '请输入金额', trigger: 'blur' }],
    discountRate: [{ required: true, message: '请输入折扣率', trigger: 'blur' }],
    days: [{ required: true, message: '请输入有效天数', trigger: 'change' }]
  }

  const usersDialogVisible = ref(false)
  const usersList = ref<ZypzUserRecordItem[]>([])
  const currentConfig = ref<ZypzConfigItem | null>(null)

  onMounted(async () => {
    ensureColumns()
    await loadInitialData()
  })

  onActivated(() => {
    ensureColumns()
  })

  function ensureColumns() {
    const defaults = createDefaultColumns()
    if (!Array.isArray(columnChecks.value) || columnChecks.value.length < defaults.length) {
      columnChecks.value = defaults
      return
    }

    const visibleCount = columnChecks.value.filter((item) => {
      const visible = item.visible ?? item.checked
      return visible !== false
    }).length
    if (visibleCount <= 2) {
      columnChecks.value = defaults
    }
  }

  async function loadInitialData() {
    tableLoading.value = true
    try {
      await Promise.all([loadCategories(), loadList(true)])
    } finally {
      tableLoading.value = false
    }
  }

  async function loadCategories() {
    const response = await fetchZypzCategoryList()
    categoryList.value = Array.isArray(response.categories) ? response.categories : []
  }

  async function loadList(resetPage = false) {
    ensureColumns()
    if (resetPage) {
      pagination.current = 1
    }

    tableLoading.value = true
    try {
      const pageData = await fetchZypzConfigList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        status: query.status === '' ? undefined : query.status
      })
      list.value = pageData.records.map((item) => ({
        ...item,
        amount: formatAmount(item.amount),
        status: Number(item.status) === 1 ? 1 : 0
      }))
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '配置加载失败，请稍后重试'))
    } finally {
      tableLoading.value = false
    }
  }

  function handleSelectionChange(rows: ZypzConfigItem[]) {
    selectedRows.value = rows
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.keyword = ''
    query.status = ''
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

  function openCreateDialog() {
    isEdit.value = false
    resetConfigForm()
    configDialogVisible.value = true
  }

  function openEditDialog(row: ZypzConfigItem) {
    isEdit.value = true
    configForm.id = row.id
    configForm.categoryId = Number(row.categoryId)
    configForm.amount = String(row.amount)
    configForm.discountRate = String(row.discountRate)
    configForm.days = Number(row.days || 30)
    configFormRef.value?.clearValidate()
    configDialogVisible.value = true
  }

  function resetConfigForm() {
    configForm.id = null
    configForm.categoryId = null
    configForm.amount = ''
    configForm.discountRate = ''
    configForm.days = 30
    configFormRef.value?.clearValidate()
  }

  async function handleSaveConfig() {
    if (!configFormRef.value) {
      return
    }
    const valid = await configFormRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }

    const amountNumber = Number(configForm.amount)
    const discountNumber = Number(configForm.discountRate)
    if (!Number.isFinite(amountNumber) || amountNumber < 0) {
      ElMessage.warning('金额必须大于等于0')
      return
    }
    if (!Number.isFinite(discountNumber) || discountNumber <= 0 || discountNumber > 1) {
      ElMessage.warning('折扣率需在 (0,1] 之间')
      return
    }

    submitLoading.value = true
    try {
      await saveZypzConfig({
        id: configForm.id || undefined,
        categoryId: Number(configForm.categoryId),
        amount: configForm.amount,
        discountRate: configForm.discountRate,
        days: Number(configForm.days)
      })
      ElMessage.success('保存成功')
      configDialogVisible.value = false
      await loadList(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      submitLoading.value = false
    }
  }

  async function handleDelete(row: ZypzConfigItem) {
    try {
      await ElMessageBox.confirm('确认删除该配置？系统会退款所有生效记录并保留历史记录。', '删除确认', {
        type: 'warning'
      })
      await deleteZypzConfigs([row.id])
      ElMessage.success('删除成功')
      await loadList(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  async function handleBatchDelete() {
    const ids = selectedRows.value.map((item) => Number(item.id)).filter((id) => id > 0)
    if (!ids.length) {
      ElMessage.warning('请选择要删除的配置')
      return
    }
    try {
      await ElMessageBox.confirm('确认批量删除选中配置？系统会退款所有生效记录并保留历史记录。', '批量删除确认', {
        type: 'warning'
      })
      await deleteZypzConfigs(ids)
      ElMessage.success('批量删除成功')
      await loadList(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
    }
  }

  async function handleStatusChange(row: ZypzConfigItem, value: boolean | string | number) {
    const configId = Number(row.id)
    if (!Number.isFinite(configId) || configId <= 0) {
      ElMessage.warning('配置ID无效，无法更新状态')
      await loadList()
      return
    }
    const oldStatus: 0 | 1 = Number(row.status) === 1 ? 1 : 0
    const statusValue: 0 | 1 = value === true || Number(value) === 1 ? 1 : 0
    row.status = statusValue
    try {
      await updateZypzConfigStatus(configId, statusValue)
      ElMessage.success('状态更新成功')
    } catch (error: unknown) {
      row.status = oldStatus
      ElMessage.error(resolveRequestErrorMessage(error, '状态更新失败'))
    }
  }

  async function openUsersDialog(row: ZypzConfigItem) {
    currentConfig.value = row
    usersDialogVisible.value = true
    try {
      const response = await fetchZypzUsers(row.id)
      usersList.value = Array.isArray(response.users) ? response.users : []
    } catch (error: unknown) {
      usersList.value = []
      ElMessage.error(resolveRequestErrorMessage(error, '用户记录加载失败'))
    }
  }

  async function handleCancelRecord(row: ZypzUserRecordItem) {
    try {
      await ElMessageBox.confirm('确认取消该记录？系统将退款并标记为已退款。', '操作确认', {
        type: 'warning'
      })
      await cancelZypzRecord(row.id)
      row.status = 3
      row.endtime = new Date().toLocaleString('zh-CN', { hour12: false }).replace(/\//g, '-')
      ElMessage.success('已退款并保留记录')
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '操作失败'))
    }
  }

  function formatAmount(value: string | number) {
    const numberValue = Number(value)
    if (!Number.isFinite(numberValue)) {
      return '0.00'
    }
    return numberValue.toFixed(2)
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
    const dataMessage =
      typeof error.data === 'object' && error.data !== null && 'msg' in error.data
        ? String((error.data as { msg?: unknown }).msg || '').trim()
        : ''
    if (error.code === 400 && dataMessage) {
      return dataMessage
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '当前账号无权限访问职业配置'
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
  .zypz-page {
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

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
  }

  .users-meta {
    margin-bottom: 12px;
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }

  .full-width {
    width: 100%;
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
        display: flex;
        flex: 1 1 calc(50% - 6px);
      }
    }

    .table-header {
      align-items: flex-start;
      flex-direction: column;
    }

    :deep(.zypz-table-card .art-table-header .flex-wrap) {
      width: 100%;
    }

    :deep(.zypz-table-card .el-pagination) {
      justify-content: center;
      flex-wrap: wrap;
    }

    :deep(.zypz-table-card .custom-pagination) {
      overflow-x: auto;
      justify-content: center;
    }

    :deep(.el-dialog) {
      width: 94vw !important;
      max-width: 94vw;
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

