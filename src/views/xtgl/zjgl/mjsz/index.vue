<template>
  <div class="mjsz-page" v-loading="tableLoading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="代理 UID">
          <ElInput
            v-model.trim="query.uidKeyword"
            class="search-input"
            clearable
            placeholder="请输入代理UID关键字"
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem>
          <ElSpace wrap class="toolbar-action-space">
            <ElButton type="primary" :icon="Search" @click="handleSearch">搜索</ElButton>
            <ElButton :icon="RefreshRight" @click="handleReset">重置</ElButton>
          </ElSpace>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="table-card art-table-card mjsz-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">密价列表</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条数据</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="mjsz-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap class="toolbar-action-space">
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">添加密价</ElButton>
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
        row-key="mid"
        :loading="tableLoading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无密价数据"
        empty-height="320px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #goods="{ row }">
          <div class="ellipsis-cell">[{{ row.cid }}] {{ row.className || '该商品已被删除' }}</div>
        </template>

        <template #category="{ row }">
          <span>[{{ row.categoryId || '-' }}] {{ row.categoryName || '-' }}</span>
        </template>

        <template #mode="{ row }">
          <span>{{ modeLabelMap[row.mode] || '-' }}</span>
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
      :title="isEdit ? '编辑密价' : '新增密价'"
      class="mjsz-dialog"
      width="760px"
      destroy-on-close
    >
      <ElForm ref="formRef" :model="formModel" :rules="formRules" label-position="top">
        <ElRow v-if="!isEdit" :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="添加类型" prop="type">
              <ElSelect v-model="formModel.type" class="full-width">
                <ElOption :value="0" label="单个商品" />
                <ElOption :value="1" label="多个商品" />
                <ElOption :value="2" label="单个分类" />
                <ElOption :value="3" label="多个分类" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="指定代理" prop="uid">
              <ElSelectV2
                v-model="formModel.uid"
                class="full-width"
                clearable
                filterable
                :height="320"
                :item-height="34"
                :options="agentSelectOptions"
                placeholder="请选择代理"
              />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElFormItem v-if="!isEdit && formModel.type === 0" label="选择商品">
          <ElSelectV2
            v-model="formModel.cid"
            class="full-width"
            clearable
            filterable
            :height="320"
            :item-height="34"
            :options="goodsSelectOptions"
            placeholder="请选择商品"
          />
        </ElFormItem>

        <ElFormItem v-if="!isEdit && formModel.type === 1" label="选择多个商品">
          <ElSelectV2
            v-model="formModel.cidList"
            class="full-width"
            multiple
            filterable
            clearable
            :height="320"
            :item-height="34"
            :options="goodsSelectOptions"
            placeholder="可多选商品"
          />
        </ElFormItem>

        <ElFormItem v-if="!isEdit && formModel.type === 2" label="选择分类">
          <ElSelectV2
            v-model="formModel.cid"
            class="full-width"
            clearable
            filterable
            :height="320"
            :item-height="34"
            :options="categorySelectOptions"
            placeholder="请选择分类"
          />
        </ElFormItem>

        <ElFormItem v-if="!isEdit && formModel.type === 3" label="选择多个分类">
          <ElSelectV2
            v-model="formModel.cidList"
            class="full-width"
            multiple
            filterable
            clearable
            :height="320"
            :item-height="34"
            :options="categorySelectOptions"
            placeholder="可多选分类"
          />
        </ElFormItem>

        <ElAlert
          v-if="isEdit"
          type="info"
          :closable="false"
          show-icon
          class="edit-tip"
          :title="`当前记录：代理UID ${editingRow?.uid || '-'}，商品 [${editingRow?.cid || '-'}] ${editingRow?.className || '已删除商品'}`"
        />

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="密价类型" prop="mode">
              <ElSelect v-model="formModel.mode" class="full-width" placeholder="请选择密价类型">
                <ElOption :value="0" label="直接定价" />
                <ElOption :value="1" label="加法（现价 + 值）" />
                <ElOption :value="2" label="减法（现价 - 值）" />
                <ElOption :value="3" label="乘法（现价 × 值）" />
                <ElOption :value="4" label="除法（现价 ÷ 值）" />
                <ElOption :value="5" label="折扣（百分比）" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem :label="priceInputLabel" prop="price">
              <ElInput
                v-model.trim="formModel.price"
                class="full-width"
                :placeholder="priceInputPlaceholder"
              />
            </ElFormItem>
            <div v-if="Number(formModel.mode) === 5" class="price-tip"
              >折扣按百分比输入，例如 85 表示 85 折。</div
            >
          </ElCol>
        </ElRow>
      </ElForm>

      <template #footer>
        <ElSpace>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitLoading" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认新增' }}
          </ElButton>
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { Delete, Plus, RefreshRight, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import type { MjszListItem } from '@/api/xtgl/zjgl/mjszapi'
  import {
    createMjsz,
    deleteMjszBatch,
    fetchMjszList,
    fetchMjszOptions,
    updateMjsz
  } from '@/api/xtgl/zjgl/mjszapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglZjglMjsz' })

  interface MjszFormModel {
    type: 0 | 1 | 2 | 3
    uid: number | null
    cid: number | null
    cidList: number[]
    mode: 0 | 1 | 2 | 3 | 4 | 5 | null
    price: string
  }

  interface SelectOption {
    label: string
    value: number
  }

  const modeLabelMap: Record<number, string> = {
    0: '直接定价',
    1: '加法',
    2: '减法',
    3: '乘法',
    4: '除法',
    5: '折扣(%)'
  }

  const tableLoading = ref(false)
  const showSearchBar = ref(false)
  const submitLoading = ref(false)
  const list = ref<MjszListItem[]>([])
  const selectedRows = ref<MjszListItem[]>([])

  const query = reactive({ uidKeyword: '' })

  const pagination = reactive({
    current: 1,
    size: 25,
    total: 0
  })

  const columnChecks = ref<ColumnOption<MjszListItem>[]>([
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
    { prop: 'mid', label: 'ID', width: 90, align: 'center' },
    { prop: 'uid', label: '代理UID', width: 100, align: 'center' },
    { prop: 'goods', label: '商品名称', minWidth: 260, useSlot: true },
    { prop: 'category', label: '所属分类', width: 180, useSlot: true, align: 'center' },
    { prop: 'mode', label: '类型', width: 150, useSlot: true, align: 'center' },
    { prop: 'price', label: '数值', width: 130, align: 'center' },
    { prop: 'addtime', label: '添加时间', width: 170, align: 'center' },
    { prop: 'uptime', label: '修改时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((columnItem) => {
      const visible = columnItem.visible ?? columnItem.checked
      return visible !== false
    })
  )

  const optionData = reactive({
    goods: [] as Array<{ id: number; name: string }>,
    categories: [] as Array<{ id: number; name: string }>,
    agents: [] as Array<{ id: number; name: string }>
  })

  const goodsSelectOptions = computed<SelectOption[]>(() =>
    optionData.goods.map((item) => ({ value: item.id, label: `[${item.id}] ${item.name}` }))
  )

  const categorySelectOptions = computed<SelectOption[]>(() =>
    optionData.categories.map((item) => ({ value: item.id, label: `[${item.id}] ${item.name}` }))
  )

  const agentSelectOptions = computed<SelectOption[]>(() =>
    optionData.agents.map((agent) => ({ value: agent.id, label: `[${agent.id}] ${agent.name}` }))
  )

  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editingRow = ref<MjszListItem | null>(null)
  const formRef = ref<FormInstance>()

  const formModel = reactive<MjszFormModel>({
    type: 0,
    uid: null,
    cid: null,
    cidList: [],
    mode: null,
    price: ''
  })

  const priceInputLabel = computed(() => (Number(formModel.mode) === 5 ? '折扣(%)' : '数值'))

  const priceInputPlaceholder = computed(() =>
    Number(formModel.mode) === 5 ? '请输入折扣百分比，例如 85' : '请输入计算数值'
  )

  const formRules: FormRules<MjszFormModel> = {
    type: [{ required: true, message: '请选择添加类型', trigger: 'change' }],
    uid: [{ required: true, message: '请选择代理', trigger: 'change' }],
    mode: [{ required: true, message: '请选择密价类型', trigger: 'change' }],
    price: [{ required: true, message: '请输入数值', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadPageData()
  })

  async function loadPageData() {
    tableLoading.value = true
    try {
      await Promise.all([loadOptions(), loadList(true)])
    } finally {
      tableLoading.value = false
    }
  }

  async function loadOptions() {
    const response = await fetchMjszOptions()

    optionData.goods = Array.isArray(response.goods)
      ? response.goods
          .map((item) => {
            const source = item as unknown as Record<string, unknown>
            return { id: Number(source.id ?? source.cid ?? 0), name: String(source.name || '') }
          })
          .filter((item) => item.id > 0)
      : []

    optionData.categories = Array.isArray(response.categories)
      ? response.categories
          .map((item) => {
            const source = item as unknown as Record<string, unknown>
            return { id: Number(source.id ?? 0), name: String(source.name || '') }
          })
          .filter((item) => item.id > 0)
      : []

    optionData.agents = Array.isArray(response.agents)
      ? response.agents
          .map((item) => {
            const source = item as unknown as Record<string, unknown>
            return { id: Number(source.id ?? source.uid ?? 0), name: String(source.name || '') }
          })
          .filter((item) => item.id > 0)
      : []
  }

  async function loadList(resetPage = false) {
    if (resetPage) {
      pagination.current = 1
    }
    tableLoading.value = true
    try {
      const pageData = await fetchMjszList({
        page: pagination.current,
        size: pagination.size,
        uidKeyword: query.uidKeyword || undefined
      })
      list.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '密价列表加载失败，请稍后重试'))
    } finally {
      tableLoading.value = false
    }
  }

  function handleSelectionChange(rows: MjszListItem[]) {
    selectedRows.value = rows
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.uidKeyword = ''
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

  function resetForm() {
    formModel.type = 0
    formModel.uid = null
    formModel.cid = null
    formModel.cidList = []
    formModel.mode = null
    formModel.price = ''
    formRef.value?.clearValidate()
  }

  function openCreateDialog() {
    isEdit.value = false
    editingRow.value = null
    resetForm()
    dialogVisible.value = true
  }

  function openEditDialog(row: MjszListItem) {
    isEdit.value = true
    editingRow.value = row
    formModel.type = 0
    formModel.uid = row.uid
    formModel.cid = row.cid
    formModel.cidList = []
    formModel.mode = Number(row.mode) as 0 | 1 | 2 | 3 | 4 | 5
    formModel.price = String(row.price || '')
    formRef.value?.clearValidate()
    dialogVisible.value = true
  }

  async function handleSubmit() {
    if (!formRef.value) {
      return
    }

    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }

    if (!isEdit.value && formModel.uid == null) {
      ElMessage.warning('请选择代理')
      return
    }

    if (!isEdit.value && formModel.type === 0 && !formModel.cid) {
      ElMessage.warning('请选择商品')
      return
    }
    if (!isEdit.value && formModel.type === 1 && formModel.cidList.length === 0) {
      ElMessage.warning('请至少选择一个商品')
      return
    }
    if (!isEdit.value && formModel.type === 2 && !formModel.cid) {
      ElMessage.warning('请选择分类')
      return
    }
    if (!isEdit.value && formModel.type === 3 && formModel.cidList.length === 0) {
      ElMessage.warning('请至少选择一个分类')
      return
    }

    submitLoading.value = true
    try {
      const modeValue = Number(formModel.mode) as 0 | 1 | 2 | 3 | 4 | 5
      if (isEdit.value) {
        if (!editingRow.value) {
          ElMessage.error('缺少编辑行数据')
          return
        }
        await updateMjsz(editingRow.value.mid, {
          mode: modeValue,
          price: formModel.price
        })
        ElMessage.success('密价更新成功')
      } else {
        const payload: {
          type: 0 | 1 | 2 | 3
          uid: number
          mode: 0 | 1 | 2 | 3 | 4 | 5
          price: string
          cid?: number
          cidList?: number[]
        } = {
          type: formModel.type,
          uid: Number(formModel.uid),
          mode: modeValue,
          price: formModel.price
        }
        if (formModel.type === 0 || formModel.type === 2) {
          payload.cid = Number(formModel.cid)
        } else {
          payload.cidList = formModel.cidList.map((item) => Number(item))
        }
        await createMjsz(payload)
        ElMessage.success('密价新增成功')
      }
      dialogVisible.value = false
      await loadList(!isEdit.value)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      submitLoading.value = false
    }
  }

  async function handleDelete(row: MjszListItem) {
    try {
      await ElMessageBox.confirm(
        `确认删除密价记录 #${row.mid}（代理UID: ${row.uid}）吗？`,
        '删除确认',
        {
          type: 'warning',
          confirmButtonText: '确认删除',
          cancelButtonText: '取消'
        }
      )
      await deleteMjszBatch([row.mid])
      ElMessage.success('删除成功')
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败，请稍后重试'))
    }
  }

  async function handleBatchDelete() {
    const ids = selectedRows.value.map((item) => Number(item.mid)).filter((id) => id > 0)
    if (ids.length === 0) {
      ElMessage.warning('请先选择要删除的数据')
      return
    }

    try {
      await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条密价记录吗？`, '批量删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await deleteMjszBatch(ids)
      ElMessage.success('批量删除成功')
      await loadList(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
    }
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '当前账号没有权限，仅超级管理员可操作密价设置'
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
  .mjsz-page {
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

  .search-input {
    width: min(320px, 72vw);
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
  }

  .ellipsis-cell {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .full-width {
    width: 100%;
  }

  .edit-tip {
    margin-bottom: 14px;
  }

  .price-tip {
    color: var(--el-color-info);
    font-size: 12px;
    line-height: 1.6;
    margin-top: -6px;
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

    .search-input {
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

    :deep(.mjsz-table-card .art-table-header .flex-wrap) {
      width: 100%;
    }

    :deep(.mjsz-table-card .el-pagination) {
      justify-content: center;
      flex-wrap: wrap;
    }

    :deep(.mjsz-table-card .custom-pagination) {
      overflow-x: auto;
      justify-content: center;
    }

    :deep(.mjsz-dialog .el-dialog) {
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

