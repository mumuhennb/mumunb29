<template>
  <div class="ssgg-page" v-loading="loading">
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

    <ElCard shadow="never" class="table-card art-table-card ssgg-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">系统公告列表</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条数据</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="ssgg-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增公告</ElButton>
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
        empty-text="暂无系统公告"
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
            class="compact-switch"
            :model-value="row.status !== '0'"
            @change="(value) => handleToggleStatus(row, value)"
          />
        </template>

        <template #top="{ row }">
          <ElSwitch
            class="compact-switch"
            :model-value="row.top === '1'"
            @change="(value) => handleToggleTop(row, value)"
          />
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑系统公告' : '新增系统公告'"
      width="820px"
      destroy-on-close
    >
      <ElForm ref="formRef" :model="form" :rules="rules" label-position="top">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="14">
            <ElFormItem label="公告标题" prop="title">
              <ElInput
                v-model.trim="form.title"
                placeholder="请输入公告标题"
                maxlength="250"
                show-word-limit
              />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="10">
            <ElFormItem label="作者" prop="author">
              <ElInput
                v-model.trim="form.author"
                placeholder="请输入作者"
                maxlength="100"
                show-word-limit
              />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElFormItem label="公告内容" prop="content">
          <ElInput
            v-model="form.content"
            type="textarea"
            :rows="8"
            placeholder="请输入公告内容"
            maxlength="8000"
            show-word-limit
          />
        </ElFormItem>

        <ElFormItem>
          <div class="switch-note-group">
            <div class="switch-note-item">
              <ElSwitch v-model="form.status" class="compact-switch" />
              <span>显示开关：关闭后该系统公告不在前台展示</span>
            </div>
            <div class="switch-note-item">
              <ElSwitch v-model="form.top" class="compact-switch" />
              <span>置顶开关：开启后系统公告优先展示</span>
            </div>
          </div>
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
    createSsggNotice,
    fetchSsggList,
    removeSsggNotices,
    sortSsggNotice,
    updateSsggNotice,
    type SsggNoticeItem
  } from '@/api/xtgl/jcpz/ssggapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Ssgg' })

  interface SsggForm {
    title: string
    author: string
    content: string
    status: boolean
    top: boolean
  }

  const loading = ref(false)
  const saving = ref(false)
  const showSearchBar = ref(false)
  const list = ref<SsggNoticeItem[]>([])
  const selectedRows = ref<SsggNoticeItem[]>([])
  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editingId = ref<number | null>(null)

  const query = reactive({
    status: '0' as '0' | '1'
  })

  const pagination = reactive({
    current: 1,
    size: 25,
    total: 0
  })

  const columnChecks = ref<ColumnOption<SsggNoticeItem>[]>([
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
    { prop: 'title', label: '标题', minWidth: 220, showOverflowTooltip: true },
    { prop: 'content', label: '内容', minWidth: 320, useSlot: true },
    { prop: 'status', label: '显示', width: 118, useSlot: true, align: 'center' },
    { prop: 'top', label: '置顶', width: 118, useSlot: true, align: 'center' },
    { prop: 'author', label: '作者', width: 120, align: 'center' },
    { prop: 'readCount', label: '阅读量', width: 90, align: 'center' },
    { prop: 'addTime', label: '添加时间', width: 170, align: 'center' },
    { prop: 'updateTime', label: '更新时间', width: 170, align: 'center' },
    { prop: 'id', label: 'ID', width: 90, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  const formRef = ref<FormInstance>()
  const form = reactive<SsggForm>({
    title: '',
    author: '',
    content: '',
    status: true,
    top: false
  })

  const rules: FormRules<SsggForm> = {
    title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
    author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
    content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadList()
  })

  const resolveRequestErrorMessage = (error: unknown, fallback: string) => {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录后再试'
    }
    if (error.code === 403) {
      return '当前账号没有系统公告权限，请使用管理员账号'
    }
    if (error.code === 404) {
      return '系统公告接口不存在，请确认后端已部署'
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
    form.author = ''
    form.content = ''
    form.status = true
    form.top = false
    formRef.value?.clearValidate()
  }

  const loadList = async (resetPage = false) => {
    if (resetPage) {
      pagination.current = 1
    }

    loading.value = true
    try {
      const pageData = await fetchSsggList({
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
      ElMessage.error(resolveRequestErrorMessage(error, '系统公告加载失败，请稍后重试'))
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

  const handleSelectionChange = (rows: SsggNoticeItem[]) => {
    selectedRows.value = rows
  }

  const openCreateDialog = () => {
    isEdit.value = false
    editingId.value = null
    resetForm()
    dialogVisible.value = true
  }

  const openEditDialog = (row: SsggNoticeItem) => {
    isEdit.value = true
    editingId.value = row.id
    form.title = row.title || ''
    form.author = row.author || ''
    form.content = row.content || ''
    form.status = row.status !== '0'
    form.top = row.top === '1'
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
        author: form.author.trim(),
        content: form.content.trim(),
        status: form.status ? 1 : 0,
        top: form.top ? 1 : 0
      }

      if (isEdit.value && editingId.value) {
        await updateSsggNotice(editingId.value, payload)
        ElMessage.success('系统公告更新成功')
      } else {
        await createSsggNotice(payload)
        ElMessage.success('系统公告新增成功')
      }

      dialogVisible.value = false
      await loadList(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      saving.value = false
    }
  }

  const handleToggleStatus = async (row: SsggNoticeItem, enabled: string | number | boolean) => {
    const oldStatus = row.status
    const nextStatus = enabled ? '1' : '0'
    row.status = nextStatus

    try {
      await updateSsggNotice(row.id, { status: nextStatus === '1' ? 1 : 0 })
      ElMessage.success(nextStatus === '1' ? '已设为显示' : '已设为隐藏')
    } catch (error: unknown) {
      row.status = oldStatus
      ElMessage.error(resolveRequestErrorMessage(error, '状态更新失败'))
    }
  }

  const handleToggleTop = async (row: SsggNoticeItem, enabled: string | number | boolean) => {
    const oldTop = row.top
    const nextTop = enabled ? '1' : '0'
    row.top = nextTop

    try {
      await updateSsggNotice(row.id, { top: nextTop === '1' ? 1 : 0 })
      ElMessage.success(nextTop === '1' ? '已设为置顶' : '已取消置顶')
    } catch (error: unknown) {
      row.top = oldTop
      ElMessage.error(resolveRequestErrorMessage(error, '置顶状态更新失败'))
    }
  }

  const handleSort = async (row: SsggNoticeItem, type: 'up' | 'down') => {
    try {
      await sortSsggNotice(row.id, type)
      ElMessage.success('排序更新成功')
      await loadList()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '排序更新失败'))
    }
  }

  const handleDelete = async (row: SsggNoticeItem) => {
    try {
      await ElMessageBox.confirm(`确认删除系统公告“${row.title || row.id}”吗？`, '删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await removeSsggNotices([row.id])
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
      await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条系统公告吗？`, '批量删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await removeSsggNotices(ids)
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
  .ssgg-page {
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

  .compact-switch {
    :deep(.el-switch__core) {
      min-width: 42px;
    }
  }

  .switch-note-group {
    width: 100%;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }

  .switch-note-item {
    min-height: 40px;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 10px;
    border: 1px solid var(--el-border-color-lighter);
    border-radius: 8px;
    color: var(--el-text-color-regular);
    font-size: 13px;
    background: var(--el-fill-color-extra-light);
  }

  @media (max-width: 768px) {
    .w-180 {
      width: 100%;
    }

    .table-header {
      align-items: flex-start;
      flex-direction: column;
    }

    .switch-note-group {
      grid-template-columns: 1fr;
    }
  }
</style>

