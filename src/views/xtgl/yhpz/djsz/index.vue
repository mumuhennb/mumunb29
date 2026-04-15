<template>
  <div class="djsz-page" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="等级名称" class="search-item keyword-item">
          <ElInput
            v-model.trim="query.keyword"
            class="search-keyword"
            placeholder="请输入等级名称关键字"
            clearable
            @keyup.enter="handleSearch"
          />
        </ElFormItem>

        <ElFormItem label="状态" class="search-item status-item">
          <ElSelect v-model="query.enabled" class="search-select">
            <ElOption label="全部" value="" />
            <ElOption label="启用" :value="1" />
            <ElOption label="关闭" :value="0" />
          </ElSelect>
        </ElFormItem>

        <ElFormItem class="search-item search-actions">
          <ElSpace wrap class="search-action-space">
            <ElButton type="primary" :icon="Search" @click="handleSearch">查询</ElButton>
            <ElButton :icon="RefreshLeft" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card djsz-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">等级设置</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条数据</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="djsz-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap class="toolbar-action-space">
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增等级</ElButton>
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
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无等级数据"
        empty-height="320px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>

        <template #addAgentFeeEnabled="{ row }">
          <ElTag :type="row.addAgentFeeEnabled === 1 ? 'success' : 'info'" effect="light">
            {{ row.addAgentFeeEnabled === 1 ? '打开' : '关闭' }}
          </ElTag>
        </template>

        <template #priceChangeFeeEnabled="{ row }">
          <ElTag :type="row.priceChangeFeeEnabled === 1 ? 'success' : 'info'" effect="light">
            {{ row.priceChangeFeeEnabled === 1 ? '打开' : '关闭' }}
          </ElTag>
        </template>

        <template #enabled="{ row }">
          <ElSwitch
            :model-value="row.enabled === 1"
            inline-prompt
            active-text="启"
            inactive-text="停"
            @change="(value) => handleToggleEnabled(row, value)"
          />
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑等级' : '新增等级'"
      width="min(680px, 96vw)"
      class="djsz-dialog"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <ElForm ref="formRef" :model="form" :rules="rules" label-position="top">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8">
            <ElFormItem label="排序" prop="sortOrder">
              <ElInputNumber v-model="form.sortOrder" :min="0" :step="1" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="16">
            <ElFormItem label="等级名称" prop="levelName">
              <ElInput
                v-model.trim="form.levelName"
                maxlength="32"
                show-word-limit
                placeholder="请输入等级名称"
              />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="等级费率" prop="levelRate">
              <ElInput v-model.trim="form.levelRate" placeholder="例如：0.80" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="开通价格" prop="openPrice">
              <ElInput v-model.trim="form.openPrice" placeholder="例如：100.00" />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="8">
            <ElFormItem label="添加扣费" prop="addAgentFeeEnabled">
              <ElSelect v-model="form.addAgentFeeEnabled">
                <ElOption label="打开" :value="1" />
                <ElOption label="关闭" :value="0" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="改价扣费" prop="priceChangeFeeEnabled">
              <ElSelect v-model="form.priceChangeFeeEnabled">
                <ElOption label="打开" :value="1" />
                <ElOption label="关闭" :value="0" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="状态" prop="enabled">
              <ElSelect v-model="form.enabled">
                <ElOption label="启用" :value="1" />
                <ElOption label="关闭" :value="0" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
        </ElRow>
      </ElForm>

      <template #footer>
        <ElSpace>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="saving" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认新增' }}
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { Delete, Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    createDjszLevel,
    deleteDjszLevel,
    fetchDjszLevelList,
    updateDjszLevel,
    type DjszLevelItem
  } from '@/api/xtgl/yhpz/djszapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglYhpzDjsz' })

  interface DjszForm {
    sortOrder: number
    levelName: string
    levelRate: string
    openPrice: string
    addAgentFeeEnabled: 0 | 1
    priceChangeFeeEnabled: 0 | 1
    enabled: 0 | 1
  }

  type EnabledFilter = '' | 0 | 1

  const loading = ref(false)
  const saving = ref(false)
  const showSearchBar = ref(false)
  const list = ref<DjszLevelItem[]>([])
  const selectedRows = ref<DjszLevelItem[]>([])
  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editingId = ref<number | null>(null)

  const query = reactive({
    keyword: '',
    enabled: '' as EnabledFilter
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const paginationOptions = {
    pageSizes: [10, 25, 50, 100],
    align: 'center' as const
  }

  const columnChecks = ref<ColumnOption<DjszLevelItem>[]>([
    { type: 'selection', width: 48, disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 120,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { type: 'globalIndex', label: '序号', width: 70, disabled: true },
    { prop: 'sortOrder', label: '排序', width: 90, align: 'center', sortable: true },
    { prop: 'levelName', label: '等级名称', minWidth: 160, showOverflowTooltip: true },
    { prop: 'levelRate', label: '等级费率', width: 120, align: 'center' },
    { prop: 'openPrice', label: '开通价格', width: 120, align: 'center' },
    { prop: 'addAgentFeeEnabled', label: '添加扣费', width: 120, useSlot: true, align: 'center' },
    {
      prop: 'priceChangeFeeEnabled',
      label: '改价扣费',
      width: 120,
      useSlot: true,
      align: 'center'
    },
    { prop: 'enabled', label: '状态', width: 120, useSlot: true, align: 'center' },
    { prop: 'createdAt', label: '添加时间', minWidth: 140, align: 'center' },
    { prop: 'id', label: 'ID', width: 90, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnOption) => {
      const visible = columnOption.visible ?? columnOption.checked
      return visible !== false
    })
  )

  const formRef = ref<FormInstance>()
  const form = reactive<DjszForm>({
    sortOrder: 1,
    levelName: '',
    levelRate: '0.80',
    openPrice: '0.00',
    addAgentFeeEnabled: 1,
    priceChangeFeeEnabled: 1,
    enabled: 1
  })

  const decimalValidator = (_: unknown, value: string, callback: (error?: Error) => void) => {
    if (value === null || value === undefined || String(value).trim() === '') {
      callback(new Error('该字段不能为空'))
      return
    }
    const numericValue = Number(value)
    if (!Number.isFinite(numericValue)) {
      callback(new Error('请输入有效数字'))
      return
    }
    callback()
  }

  const rules: FormRules<DjszForm> = {
    sortOrder: [{ required: true, message: '请输入排序值', trigger: 'change' }],
    levelName: [{ required: true, message: '请输入等级名称', trigger: 'blur' }],
    levelRate: [{ validator: decimalValidator, trigger: 'blur' }],
    openPrice: [{ validator: decimalValidator, trigger: 'blur' }],
    addAgentFeeEnabled: [{ required: true, message: '请选择添加扣费状态', trigger: 'change' }],
    priceChangeFeeEnabled: [{ required: true, message: '请选择改价扣费状态', trigger: 'change' }],
    enabled: [{ required: true, message: '请选择状态', trigger: 'change' }]
  }

  onMounted(async () => {
    await loadList()
  })

  const resolveRequestErrorMessage = (error: unknown, fallbackMessage: string) => {
    if (!isHttpError(error)) {
      return fallbackMessage
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '当前账号没有权限，只有超级管理员可以操作等级设置'
    }
    if (error.code === 404) {
      return '接口或记录不存在，请确认后端已同步'
    }
    if (error.code >= 500) {
      return '后端服务异常，请检查后端日志'
    }
    return fallbackMessage
  }

  const resetForm = () => {
    form.sortOrder = 1
    form.levelName = ''
    form.levelRate = '0.80'
    form.openPrice = '0.00'
    form.addAgentFeeEnabled = 1
    form.priceChangeFeeEnabled = 1
    form.enabled = 1
    formRef.value?.clearValidate()
  }

  const loadList = async (resetPage = false) => {
    if (resetPage) {
      pagination.current = 1
    }

    loading.value = true
    try {
      const pageData = await fetchDjszLevelList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        enabled: query.enabled === '' ? undefined : query.enabled
      })
      list.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '加载等级列表失败，请稍后重试'))
    } finally {
      loading.value = false
    }
  }

  const handleRefresh = async () => {
    await loadList()
  }

  const handleSearch = async () => {
    await loadList(true)
  }

  const handleReset = async () => {
    query.keyword = ''
    query.enabled = ''
    await loadList(true)
  }

  const handleCurrentChange = async (current: number) => {
    pagination.current = current
    await loadList()
  }

  const handleSizeChange = async (size: number) => {
    pagination.size = size
    pagination.current = 1
    await loadList()
  }

  const handleSelectionChange = (rows: DjszLevelItem[]) => {
    selectedRows.value = rows
  }

  const openCreateDialog = () => {
    isEdit.value = false
    editingId.value = null
    resetForm()
    dialogVisible.value = true
  }

  const openEditDialog = (row: DjszLevelItem) => {
    isEdit.value = true
    editingId.value = row.id
    form.sortOrder = Number(row.sortOrder || 0)
    form.levelName = row.levelName || ''
    form.levelRate = row.levelRate || '0.00'
    form.openPrice = row.openPrice || '0.00'
    form.addAgentFeeEnabled = row.addAgentFeeEnabled === 1 ? 1 : 0
    form.priceChangeFeeEnabled = row.priceChangeFeeEnabled === 1 ? 1 : 0
    form.enabled = row.enabled === 1 ? 1 : 0
    formRef.value?.clearValidate()
    dialogVisible.value = true
  }

  const toDecimalNumber = (value: string, fieldLabel: string) => {
    const normalizedText = String(value || '').trim()
    const numericValue = Number(normalizedText)
    if (!Number.isFinite(numericValue)) {
      throw new Error(`${fieldLabel}格式不正确`)
    }
    return numericValue
  }

  const handleSubmit = async () => {
    if (!formRef.value) {
      return
    }

    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }

    let levelRate = 0
    let openPrice = 0
    try {
      levelRate = toDecimalNumber(form.levelRate, '等级费率')
      openPrice = toDecimalNumber(form.openPrice, '开通价格')
    } catch (error) {
      ElMessage.warning(error instanceof Error ? error.message : '数值格式不正确')
      return
    }

    try {
      saving.value = true
      const payload = {
        sortOrder: form.sortOrder,
        levelName: form.levelName.trim(),
        levelRate,
        openPrice,
        addAgentFeeEnabled: form.addAgentFeeEnabled,
        priceChangeFeeEnabled: form.priceChangeFeeEnabled,
        enabled: form.enabled
      }

      if (isEdit.value && editingId.value) {
        await updateDjszLevel(editingId.value, payload)
        ElMessage.success('等级修改成功')
      } else {
        await createDjszLevel(payload)
        ElMessage.success('等级新增成功')
      }

      dialogVisible.value = false
      await loadList(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      saving.value = false
    }
  }

  const handleToggleEnabled = async (row: DjszLevelItem, enabledValue: string | number | boolean) => {
    const previousEnabled = row.enabled
    const nextEnabled = enabledValue ? 1 : 0
    row.enabled = nextEnabled

    try {
      await updateDjszLevel(row.id, { enabled: nextEnabled })
      ElMessage.success(nextEnabled === 1 ? '已启用该等级' : '已关闭该等级')
    } catch (error: unknown) {
      row.enabled = previousEnabled
      ElMessage.error(resolveRequestErrorMessage(error, '状态更新失败'))
    }
  }

  const handleDelete = async (row: DjszLevelItem) => {
    try {
      await ElMessageBox.confirm(
        `确认删除等级「${row.levelName || row.id}」吗？`,
        '删除确认',
        {
          type: 'warning',
          confirmButtonText: '确认删除',
          cancelButtonText: '取消'
        }
      )
      await deleteDjszLevel(row.id)
      ElMessage.success('删除成功')
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  const handleBatchDelete = async () => {
    const targetRows = selectedRows.value.filter((row) => Number(row.id) > 0)
    if (!targetRows.length) {
      ElMessage.warning('请先选择要删除的等级')
      return
    }

    try {
      await ElMessageBox.confirm(
        `确认删除选中的 ${targetRows.length} 个等级吗？该操作不可恢复。`,
        '批量删除确认',
        {
          type: 'warning',
          confirmButtonText: '确认删除',
          cancelButtonText: '取消'
        }
      )

      for (const userLevel of targetRows) {
        await deleteDjszLevel(userLevel.id)
      }
      ElMessage.success('批量删除成功')
      await loadList(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
    }
  }
</script>

<style scoped lang="scss">
  .djsz-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding-bottom: 8px;
  }

  .search-card,
  .table-card {
    margin: 0;
  }

  .search-form {
    display: grid;
    grid-template-columns: minmax(220px, 2fr) minmax(150px, 1fr) auto;
    gap: 12px;
    margin: 0;

    :deep(.el-form-item) {
      margin: 0;
    }

    :deep(.el-form-item__content) {
      width: 100%;
    }
  }

  .search-item {
    min-width: 0;
  }

  .keyword-item,
  .status-item {
    width: 100%;
  }

  .search-actions {
    justify-self: end;
  }

  .search-keyword,
  .search-select {
    width: 100%;
  }

  .search-action-space {
    :deep(.el-button) {
      min-width: 92px;
    }
  }

  .table-card {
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

  .toolbar-action-space {
    :deep(.el-button) {
      min-width: 110px;
    }
  }

  :deep(.djsz-table-card .el-table__cell) {
    padding-top: 8px;
    padding-bottom: 8px;
  }

  :deep(.djsz-table-card .custom-pagination) {
    padding-top: 8px;
  }

  :deep(.djsz-dialog .el-dialog__body) {
    padding-top: 12px;
    padding-bottom: 8px;
  }

  :deep(.djsz-dialog .el-form-item) {
    margin-bottom: 16px;
  }

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  @media (max-width: 992px) {
    .search-form {
      grid-template-columns: 1fr 1fr;
    }

    .search-actions {
      justify-self: start;
      grid-column: span 2;
    }

    .table-header {
      align-items: flex-start;
      flex-direction: column;
      gap: 8px;
    }

    :deep(.djsz-table-card .art-table-header .flex-wrap) {
      row-gap: 8px;
    }
  }

  @media (max-width: 768px) {
    .djsz-page {
      gap: 10px;
    }

    .search-form {
      grid-template-columns: 1fr;
      gap: 10px;
    }

    .search-actions {
      grid-column: auto;
      justify-self: stretch;
    }

    .search-action-space {
      width: 100%;

      :deep(.el-button) {
        flex: 1;
        min-width: 0;
      }
    }

    .toolbar-action-space {
      width: 100%;

      :deep(.el-button) {
        flex: 1;
        min-width: 0;
      }
    }

    :deep(.djsz-table-card .el-card__body) {
      padding-left: 10px;
      padding-right: 10px;
    }

    :deep(.djsz-dialog .el-dialog) {
      margin-top: 4vh;
    }
  }

  @media (max-width: 576px) {
    :deep(.djsz-table-card .el-table__cell) {
      font-size: 12px;
    }

    :deep(.djsz-dialog .el-dialog__header) {
      padding-bottom: 10px;
    }

    :deep(.djsz-dialog .el-dialog__footer) {
      padding-top: 6px;
    }
  }
</style>

