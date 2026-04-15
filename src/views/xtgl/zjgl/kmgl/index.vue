<template>
  <div class="kmgl-page" v-loading="tableLoading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="卡号">
          <ElInput
            v-model.trim="query.code"
            class="search-input"
            placeholder="请输入卡号"
            clearable
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="使用者">
          <ElInput
            v-model.trim="query.user"
            class="search-input"
            placeholder="请输入使用者"
            clearable
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="金额">
          <ElInput
            v-model.trim="query.price"
            class="search-price"
            placeholder="请输入金额"
            clearable
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="query.status" class="search-status">
            <ElOption label="全部" value="" />
            <ElOption label="未使用" value="1" />
            <ElOption label="已使用" value="0" />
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
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard
      shadow="never"
      class="table-card art-table-card kmgl-table-card"
      :style="{ 'margin-top': showSearchBar ? '12px' : '0' }"
    >
      <template #header>
        <div class="table-header">
          <h3 class="table-title">卡密管理</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="search,refresh,size,fullscreen,columns,settings"
        fullClass="kmgl-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap class="toolbar-action-space">
            <ElButton type="primary" @click="openCreateDialog">
              <ArtSvgIcon icon="ri:add-circle-line" class="mr-1" />
              生成卡密
            </ElButton>
            <ElButton :disabled="!hasSelectedRows" @click="handleCopySelectedCodes">
              <ArtSvgIcon icon="ri:file-copy-line" class="mr-1" />
              复制已选
            </ElButton>
            <ElButton :disabled="!hasSelectedRows" @click="handleExportSelectedCodes">
              <ArtSvgIcon icon="ri:download-2-line" class="mr-1" />
              导出已选
            </ElButton>
            <ElButton type="danger" plain :disabled="!hasSelectedRows" @click="handleBatchDelete">
              <ArtSvgIcon icon="ri:delete-bin-6-line" class="mr-1" />
              批量删除
            </ElButton>
            <ElTag v-if="hasSelectedRows" type="info" effect="plain"
              >已选 {{ selectedRows.length }} 条</ElTag
            >
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        :loading="tableLoading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无卡密记录"
        empty-height="320px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #status="{ row }">
          <div class="status-cell">
            <ElTag :type="statusType(row.status)">{{ statusText(row.status) }}</ElTag>
            <ElButton
              v-if="row.status === '1'"
              type="primary"
              link
              size="small"
              @click="handleMarkUsed(row)"
            >
              <ArtSvgIcon icon="ri:checkbox-circle-line" class="mr-1" />
              设为已使用
            </ElButton>
          </div>
        </template>

        <template #limitPerBatch="{ row }">
          <span>{{ row.limitPerBatch ? `${row.limitPerBatch} 个` : '不限制' }}</span>
        </template>

        <template #expireAt="{ row }">
          <span>{{ row.expireAt || '永不过期' }}</span>
        </template>

        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑卡密' : '生成卡密'"
      width="640px"
      destroy-on-close
      class="kmgl-dialog"
    >
      <ElForm ref="formRef" :model="formModel" :rules="formRules" label-position="top">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="加密密钥" prop="codeKey">
              <ElInput v-model.trim="formModel.codeKey" placeholder="请输入加密密钥" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="单个金额" prop="price">
              <ElInput v-model.trim="formModel.price" placeholder="请输入单个卡密金额" />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <template v-if="!isEdit">
          <ElRow :gutter="12">
            <ElCol :xs="24" :md="12">
              <ElFormItem label="生成数量" prop="quantity">
                <ElInputNumber v-model="formModel.quantity" :min="1" :step="1" class="full-width" />
              </ElFormItem>
            </ElCol>
            <ElCol :xs="24" :md="12">
              <ElFormItem label="可领数量（留空不限制）">
                <ElInputNumber
                  v-model="formModel.limitPerBatch"
                  :min="1"
                  :step="1"
                  class="full-width"
                  controls-position="right"
                />
              </ElFormItem>
            </ElCol>
          </ElRow>

          <ElFormItem label="过期时间（留空永不过期）">
            <ElDatePicker
              v-model="formModel.expireAt"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              format="YYYY-MM-DD HH:mm:ss"
              clearable
              class="full-width"
              placeholder="请选择过期时间"
            />
          </ElFormItem>
        </template>

        <template v-else>
          <ElFormItem label="状态" prop="status">
            <ElSelect v-model="formModel.status" class="full-width">
              <ElOption :value="1" label="未使用" />
              <ElOption :value="0" label="已使用" />
              <ElOption :value="2" label="已过期" />
            </ElSelect>
          </ElFormItem>
        </template>
      </ElForm>

      <template #footer>
        <ElSpace>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitLoading" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认生成' }}
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    createKmglBatch,
    deleteKmglBatch,
    fetchKmglList,
    markKmglUsed,
    updateKmglItem,
    type KmglItem
  } from '@/api/xtgl/zjgl/kmglapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglZjglKmgl' })

  interface KmglFormModel {
    codeKey: string
    price: string
    quantity: number
    limitPerBatch: number | null
    expireAt: string
    status: 0 | 1 | 2
  }

  interface KmglSearchQuery {
    code: string
    user: string
    price: string
    status: '' | '0' | '1'
  }

  const tableLoading = ref(false)
  const submitLoading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<KmglItem[]>([])
  const selectedRows = ref<KmglItem[]>([])

  const query = reactive<KmglSearchQuery>({
    code: '',
    user: '',
    price: '',
    status: ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const columnChecks = ref<ColumnOption<KmglItem>[]>([
    { type: 'selection', width: 48, disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 110,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { type: 'globalIndex', label: '序号', width: 70, disabled: true },
    { prop: 'id', label: 'ID', width: 90, align: 'center' },
    { prop: 'code', label: '卡号', minWidth: 240 },
    { prop: 'price', label: '金额', width: 100, align: 'center' },
    { prop: 'status', label: '状态', width: 190, useSlot: true, align: 'center' },
    { prop: 'codeKey', label: '加密密钥', minWidth: 150 },
    { prop: 'user', label: '使用者', width: 120, align: 'center' },
    { prop: 'useTime', label: '使用时间', width: 170, align: 'center' },
    { prop: 'addTime', label: '生成时间', width: 170, align: 'center' },
    { prop: 'expireAt', label: '过期时间', width: 170, useSlot: true, align: 'center' },
    { prop: 'limitPerBatch', label: '批次最大可领', width: 130, useSlot: true, align: 'center' },
    { prop: 'updateTime', label: '修改时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )
  const hasSelectedRows = computed(() => selectedRows.value.length > 0)

  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editId = ref<number | null>(null)
  const formRef = ref<FormInstance>()

  const formModel = reactive<KmglFormModel>({
    codeKey: '',
    price: '0.10',
    quantity: 10,
    limitPerBatch: null,
    expireAt: '',
    status: 1
  })

  const formRules: FormRules<KmglFormModel> = {
    codeKey: [{ required: true, message: '请输入加密密钥', trigger: 'blur' }],
    price: [{ required: true, message: '请输入金额', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadList(true)
  })

  async function loadList(resetPage = false) {
    if (resetPage) pagination.current = 1
    tableLoading.value = true
    try {
      const pageData = await fetchKmglList({
        page: pagination.current,
        size: pagination.size,
        code: query.code || undefined,
        user: query.user || undefined,
        price: query.price || undefined,
        status: query.status === '' ? undefined : Number(query.status)
      })
      list.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '卡密列表加载失败，请稍后重试'))
    } finally {
      tableLoading.value = false
    }
  }

  function handleSelectionChange(rows: KmglItem[]) {
    selectedRows.value = rows
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.code = ''
    query.user = ''
    query.price = ''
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

  function getSelectedCodes() {
    return selectedRows.value
      .map((item) => String(item.code || '').trim())
      .filter((code) => code.length > 0)
  }

  async function copyText(text: string) {
    if (navigator?.clipboard?.writeText && window.isSecureContext) {
      await navigator.clipboard.writeText(text)
      return
    }
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.setAttribute('readonly', 'readonly')
    textarea.style.position = 'fixed'
    textarea.style.top = '-9999px'
    document.body.appendChild(textarea)
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
  }

  async function handleCopySelectedCodes() {
    const codes = getSelectedCodes()
    if (!codes.length) {
      ElMessage.warning('请先选择要复制的卡密')
      return
    }
    try {
      await copyText(codes.join('\n'))
      ElMessage.success(`已复制 ${codes.length} 条卡密`)
    } catch {
      ElMessage.error('复制失败，请检查浏览器权限')
    }
  }

  function handleExportSelectedCodes() {
    const codes = getSelectedCodes()
    if (!codes.length) {
      ElMessage.warning('请先选择要导出的卡密')
      return
    }
    const content = `${codes.join('\n')}\n`
    const blob = new Blob([content], { type: 'text/plain;charset=utf-8' })
    const link = document.createElement('a')
    const timestamp = new Date().toISOString().replace(/[:T]/g, '-').slice(0, 16)
    link.href = URL.createObjectURL(blob)
    link.download = `卡密导出-${timestamp}.txt`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    URL.revokeObjectURL(link.href)
    ElMessage.success(`导出成功，共 ${codes.length} 条`)
  }

  function resetForm() {
    formModel.codeKey = window.location.host || ''
    formModel.price = '0.10'
    formModel.quantity = 10
    formModel.limitPerBatch = null
    formModel.expireAt = ''
    formModel.status = 1
    formRef.value?.clearValidate()
  }

  function openCreateDialog() {
    isEdit.value = false
    editId.value = null
    resetForm()
    dialogVisible.value = true
  }

  function openEditDialog(row: KmglItem) {
    isEdit.value = true
    editId.value = Number(row.id)
    formModel.codeKey = row.codeKey || ''
    formModel.price = row.price || ''
    formModel.quantity = 1
    formModel.limitPerBatch = null
    formModel.expireAt = ''
    formModel.status = Number(row.status) === 2 ? 2 : Number(row.status) === 0 ? 0 : 1
    formRef.value?.clearValidate()
    dialogVisible.value = true
  }

  async function handleSubmit() {
    if (!formRef.value) return
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return

    if (!isEdit.value && Number(formModel.quantity) <= 0) {
      ElMessage.warning('生成数量必须大于 0')
      return
    }

    submitLoading.value = true
    try {
      if (isEdit.value) {
        if (!editId.value) {
          ElMessage.error('缺少卡密 ID')
          return
        }
        await updateKmglItem(editId.value, {
          codeKey: formModel.codeKey,
          price: formModel.price,
          status: formModel.status
        })
        ElMessage.success('卡密更新成功')
        dialogVisible.value = false
        await loadList()
        return
      }

      const insertedCount = await createKmglBatch({
        codeKey: formModel.codeKey,
        price: formModel.price,
        quantity: Number(formModel.quantity),
        limitPerBatch:
          formModel.limitPerBatch && formModel.limitPerBatch > 0
            ? formModel.limitPerBatch
            : undefined,
        expireAt: formModel.expireAt || undefined
      })
      ElMessage.success(`生成成功，共 ${Number(insertedCount || 0)} 条卡密`)
      dialogVisible.value = false
      await loadList(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      submitLoading.value = false
    }
  }

  async function handleMarkUsed(row: KmglItem) {
    if (row.status !== '1') {
      ElMessage.warning('仅未使用状态可设置为已使用')
      return
    }
    try {
      await ElMessageBox.confirm(`确认将卡密 #${row.id} 设置为已使用吗？`, '操作确认', {
        type: 'warning',
        confirmButtonText: '确认',
        cancelButtonText: '取消'
      })
      await markKmglUsed(Number(row.id))
      ElMessage.success('已设置为已使用')
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '设置失败，请稍后重试'))
    }
  }

  async function handleDelete(row: KmglItem) {
    try {
      await ElMessageBox.confirm(`确认删除卡密 #${row.id} 吗？`, '删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await deleteKmglBatch([Number(row.id)])
      ElMessage.success('删除成功')
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败，请稍后重试'))
    }
  }

  async function handleBatchDelete() {
    const ids = selectedRows.value.map((item) => Number(item.id)).filter((id) => id > 0)
    if (!ids.length) {
      ElMessage.warning('请先选择要删除的数据')
      return
    }

    try {
      await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条卡密记录吗？`, '批量删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await deleteKmglBatch(ids)
      ElMessage.success('批量删除成功')
      await loadList(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
    }
  }

  function statusText(status: string) {
    if (status === '1') return '未使用'
    if (status === '2') return '已过期'
    return '已使用'
  }

  function statusType(status: string): 'primary' | 'danger' | 'success' {
    if (status === '1') return 'primary'
    if (status === '2') return 'success'
    return 'danger'
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) return fallback
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号没有权限，仅超级管理员可操作卡密管理'
    if (error.code === 404) return '接口或记录不存在，请确认后端已更新'
    if (error.code >= 500) return '后端服务异常，请检查后端日志'
    return fallback
  }
</script>

<style scoped lang="scss">
  .kmgl-page {
    padding-bottom: 8px;
    padding-inline: clamp(4px, 1.2vw, 10px);
  }

  .search-card {
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 12px;
  }

  .search-form {
    :deep(.el-form-item) {
      margin-bottom: 8px;
    }
  }

  .search-input {
    width: min(240px, 58vw);
  }

  .search-price,
  .search-status {
    width: min(160px, 40vw);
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
    color: #223052;
  }

  .status-cell {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
  }

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .full-width {
    width: 100%;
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

    .search-input,
    .search-price,
    .search-status {
      width: 100%;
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

    :deep(.kmgl-table-card .art-table-header .flex-wrap) {
      width: 100%;
    }

    :deep(.kmgl-dialog .el-dialog) {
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
