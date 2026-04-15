<template>
  <div class="bzpz-page" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="显示状态">
          <ElSelect v-model="query.status" class="w-180" placeholder="请选择状态">
            <ElOption label="全部" value="0" />
            <ElOption label="仅显示" value="1" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElSpace wrap>
            <ElButton type="primary" @click="handleSearch">查询</ElButton>
            <ElButton @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card bzpz-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">帮助配置列表</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条数据</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="bzpz-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增</ElButton>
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
        empty-text="暂无帮助配置"
        empty-height="320px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #operation="{ row }">
          <div class="operation-group">
            <ArtButtonTable
              icon="ri:arrow-up-line"
              icon-class="bg-primary/12 text-primary"
              @click="handleSort(row, 'up')"
            />
            <ArtButtonTable
              icon="ri:arrow-down-line"
              icon-class="bg-info/12 text-info"
              @click="handleSort(row, 'down')"
            />
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>

        <template #content="{ row }">
          <div class="content-cell">{{ normalizeContent(row.content) }}</div>
        </template>

        <template #status="{ row }">
          <ElSwitch
            :model-value="row.status !== '0'"
            inline-prompt
            active-text="显示"
            inactive-text="隐藏"
            @change="(value) => handleToggleStatus(row, value)"
          />
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑帮助配置' : '新增帮助配置'"
      width="760px"
      destroy-on-close
    >
      <ElForm ref="formRef" :model="form" :rules="rules" label-position="top">
        <ElFormItem label="标题" prop="title">
          <ElInput
            v-model.trim="form.title"
            placeholder="请输入标题"
            maxlength="500"
            show-word-limit
          />
        </ElFormItem>
        <ElFormItem label="内容" prop="content">
          <ElInput
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="请输入内容，支持换行文本"
            maxlength="6000"
            show-word-limit
          />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSwitch v-model="form.status" inline-prompt active-text="显示" inactive-text="隐藏" />
        </ElFormItem>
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
  import { Delete, Plus } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    createBzpzDoc,
    deleteBzpzDocs,
    fetchBzpzList,
    sortBzpzDoc,
    updateBzpzDoc,
    type BzpzHelpDocItem
  } from '@/api/xtgl/jcpz/bzpzapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Bzpz' })

  interface HelpDocForm {
    title: string
    content: string
    status: boolean
  }

  const loading = ref(false)
  const saving = ref(false)
  const showSearchBar = ref(false)
  const list = ref<BzpzHelpDocItem[]>([])
  const selectedRows = ref<BzpzHelpDocItem[]>([])
  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editingId = ref<number | null>(null)

  const query = reactive({
    status: '0' as '0' | '1'
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const columnChecks = ref<ColumnOption<BzpzHelpDocItem>[]>([
    { type: 'selection', width: 48, disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 190,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { type: 'globalIndex', label: '序号', width: 70, disabled: true },
    { prop: 'title', label: '标题', minWidth: 200, showOverflowTooltip: true },
    { prop: 'content', label: '内容', minWidth: 320, useSlot: true },
    { prop: 'status', label: '状态', width: 120, useSlot: true, align: 'center' },
    { prop: 'readCount', label: '阅读量', width: 90, align: 'center' },
    { prop: 'addTime', label: '添加时间', width: 170, align: 'center' },
    { prop: 'upTime', label: '更新时间', width: 170, align: 'center' },
    { prop: 'id', label: 'ID', width: 90, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  const formRef = ref<FormInstance>()
  const form = reactive<HelpDocForm>({
    title: '',
    content: '',
    status: true
  })

  const rules: FormRules<HelpDocForm> = {
    title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
    content: [{ required: true, message: '请输入内容', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadList()
  })

  const resolveRequestErrorMessage = (error: unknown, fallback: string) => {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '当前账号没有权限，仅超级管理员可操作帮助配置'
    }
    if (error.code === 404) {
      return '接口不存在或记录不存在，请确认后端已更新'
    }
    if (error.code >= 500) {
      return '后端服务异常，请检查后端日志'
    }
    return fallback
  }

  const normalizeContent = (value: string | undefined) => {
    return String(value || '')
      .replace(/<br\s*\/?>/gi, '\n')
      .replace(/\\n/g, '\n')
      .replace(/\r\n/g, '\n')
      .replace(/\r/g, '\n')
  }

  const resetForm = () => {
    form.title = ''
    form.content = ''
    form.status = true
    formRef.value?.clearValidate()
  }

  const loadList = async (resetPage = false) => {
    if (resetPage) {
      pagination.current = 1
    }

    loading.value = true
    try {
      const pageData = await fetchBzpzList({
        current: pagination.current,
        size: pagination.size,
        status: query.status
      })
      list.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '帮助配置加载失败，请稍后重试'))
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
    query.status = '0'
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

  const handleSelectionChange = (rows: BzpzHelpDocItem[]) => {
    selectedRows.value = rows
  }

  const openCreateDialog = () => {
    isEdit.value = false
    editingId.value = null
    resetForm()
    dialogVisible.value = true
  }

  const openEditDialog = (row: BzpzHelpDocItem) => {
    isEdit.value = true
    editingId.value = row.id
    form.title = row.title || ''
    form.content = row.content || ''
    form.status = row.status !== '0'
    formRef.value?.clearValidate()
    dialogVisible.value = true
  }

  const handleSubmit = async () => {
    if (!formRef.value) {
      return
    }

    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }

    try {
      saving.value = true
      const payload = {
        title: form.title.trim(),
        content: form.content.trim(),
        status: form.status ? 1 : 0
      }

      if (isEdit.value && editingId.value) {
        await updateBzpzDoc(editingId.value, payload)
        ElMessage.success('帮助配置更新成功')
      } else {
        await createBzpzDoc(payload)
        ElMessage.success('帮助配置新增成功')
      }

      dialogVisible.value = false
      await loadList(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      saving.value = false
    }
  }

  const handleToggleStatus = async (row: BzpzHelpDocItem, enabled: string | number | boolean) => {
    const oldStatus = row.status
    const nextStatus = enabled ? '1' : '0'
    row.status = nextStatus

    try {
      await updateBzpzDoc(row.id, { status: nextStatus === '1' ? 1 : 0 })
      ElMessage.success(nextStatus === '1' ? '已设为显示' : '已设为隐藏')
    } catch (error: unknown) {
      row.status = oldStatus
      ElMessage.error(resolveRequestErrorMessage(error, '状态更新失败'))
    }
  }

  const handleSort = async (row: BzpzHelpDocItem, type: 'up' | 'down') => {
    try {
      await sortBzpzDoc(row.id, type)
      ElMessage.success('排序更新成功')
      await loadList()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '排序更新失败'))
    }
  }

  const handleDelete = async (row: BzpzHelpDocItem) => {
    try {
      await ElMessageBox.confirm(`确认删除帮助配置「${row.title || row.id}」吗？`, '删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await deleteBzpzDocs([row.id])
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
    const ids = selectedRows.value.map((item) => item.id).filter((id) => Number(id) > 0)
    if (!ids.length) {
      ElMessage.warning('请先选择要删除的数据')
      return
    }
    try {
      await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条帮助配置吗？`, '批量删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await deleteBzpzDocs(ids)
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
  .bzpz-page {
    padding-bottom: 8px;
  }

  .search-card {
    margin-bottom: 12px;
  }

  .search-form {
    margin-bottom: -18px;
  }

  .w-180 {
    width: 180px;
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

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .content-cell {
    line-height: 1.6;
    white-space: pre-line;
    word-break: break-word;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }

  @media (max-width: 768px) {
    .w-180 {
      width: 100%;
    }

    .table-header {
      align-items: flex-start;
      flex-direction: column;
    }
  }
</style>

