<template>
  <div class="fenlei-page" v-loading="loading">
    <ElCard v-show="showSearchBar" shadow="never" class="search-card">
      <ElForm inline class="search-form">
        <ElFormItem label="关键词">
          <ElInput
            v-model.trim="query.keyword"
            class="w-240"
            placeholder="ID / 名称 / 分类值"
            clearable
            @keyup.enter="handleSearch"
          />
        </ElFormItem>
        <ElFormItem label="显示">
          <ElSelect v-model="query.display" class="search-select">
            <ElOption label="全部" value="" />
            <ElOption label="显示中" value="1" />
            <ElOption label="已隐藏" value="0" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="推荐">
          <ElSelect v-model="query.recommend" class="search-select">
            <ElOption label="全部" value="" />
            <ElOption label="推荐" value="1" />
            <ElOption label="非推荐" value="0" />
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

    <ElCard shadow="never" class="table-card art-table-card fenlei-table-card">
      <template #header>
        <div class="table-header">
          <h3 class="table-title">分类管理</h3>
          <ElTag type="success" effect="light">{{ pagination.total }} 条数据</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="fenlei-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增分类</ElButton>
            <ElButton type="warning" :loading="hotLoading" @click="handleHotRecommend">
              热度推荐
            </ElButton>
            <ElDropdown @command="handleBatchCommand">
              <ElButton>
                批量操作
                <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem command="recommend">设为推荐</ElDropdownItem>
                  <ElDropdownItem command="unrecommend">取消推荐</ElDropdownItem>
                  <ElDropdownItem command="show">显示</ElDropdownItem>
                  <ElDropdownItem command="hide">隐藏</ElDropdownItem>
                  <ElDropdownItem command="saveSort">保存排序/置顶</ElDropdownItem>
                  <ElDropdownItem command="delete" divided>批量删除</ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
            <ElTag v-if="selectedRows.length" type="info" effect="plain">
              已选 {{ selectedRows.length }} 条
            </ElTag>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="id"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无分类数据"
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

        <template #sort="{ row }">
          <ElInputNumber
            :model-value="toSafeNumber(row.sort)"
            :controls="true"
            :min="0"
            :step="1"
            :step-strictly="true"
            :precision="0"
            :value-on-clear="0"
            size="default"
            class="cell-number"
            @change="(value) => handleSortChange(row, value)"
          />
        </template>

        <template #topSort="{ row }">
          <ElInputNumber
            :model-value="toSafeNumber(row.topSort)"
            :controls="true"
            :min="0"
            :step="1"
            :step-strictly="true"
            :precision="0"
            :value-on-clear="0"
            size="default"
            class="cell-number"
            :disabled="row.tjxm !== 1"
            @change="(value) => handleTopSortChange(row, value)"
          />
        </template>

        <template #name="{ row }">
          <ElInput
            :model-value="row.name"
            size="small"
            class="cell-name-input"
            maxlength="120"
            show-word-limit
            @change="(value) => handleNameChange(row, value)"
          />
        </template>

        <template #display="{ row }">
          <ElSwitch
            :model-value="row.status !== '0'"
            inline-prompt
            active-text="是"
            inactive-text="否"
            size="large"
            class="table-switch"
            @change="(value) => handleDisplaySwitch(row, Boolean(value))"
          />
        </template>

        <template #recommend="{ row }">
          <ElSwitch
            :model-value="row.tjxm === 1"
            inline-prompt
            active-text="是"
            inactive-text="否"
            size="large"
            class="table-switch"
            @change="(value) => handleRecommendSwitch(row, Boolean(value))"
          />
        </template>

        <template #tags="{ row }">
          <div class="tag-cell">
            <div class="tag-list">
              <ElTag v-if="row._tag" size="small" effect="plain" class="tag-item">
                {{ row._tag }}
              </ElTag>
              <span v-else class="muted">-</span>
            </div>
            <ArtButtonTable
              icon="ri:price-tag-3-line"
              icon-class="bg-primary/12 text-primary"
              @click="openTagDialog(row)"
            />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑分类' : '新增分类'"
      width="760px"
      destroy-on-close
    >
      <ElForm ref="formRef" :model="form" :rules="rules" label-position="top">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="10">
            <ElFormItem label="排序">
              <ElInputNumber v-model="form.sort" :min="0" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="14">
            <ElFormItem label="名称" prop="name">
              <ElInput
                v-model.trim="form.name"
                maxlength="120"
                show-word-limit
                placeholder="请输入分类名称"
              />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="24">
            <ElFormItem label="显示状态">
              <div class="dialog-switch">
                <ElSwitch v-model="form.enabled" />
                <span class="switch-state" :class="{ 'is-on': form.enabled }">
                  {{ form.enabled ? '显示中' : '已隐藏' }}
                </span>
              </div>
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElFormItem label="推荐">
          <div class="dialog-switch">
            <ElSwitch v-model="form.tjxm" />
            <span class="switch-state" :class="{ 'is-on': form.tjxm }">
              {{ form.tjxm ? '推荐中' : '未推荐' }}
            </span>
          </div>
        </ElFormItem>

        <template v-if="form.tjxm">
          <ElRow :gutter="12">
            <ElCol :xs="24" :md="10">
              <ElFormItem label="置顶值">
                <ElInputNumber v-model="form.topSort" :min="0" class="w-full" />
              </ElFormItem>
            </ElCol>
          </ElRow>

          <ElFormItem label="标签">
            <ElInput
              v-model.trim="form.tag"
              maxlength="24"
              clearable
              placeholder="仅支持一个标签；可留空"
              class="w-full"
              @blur="form.tag = sanitizeSingleTag(form.tag)"
            />
            <div class="quick-tags">
              <ElButton
                v-for="tag in quickTags"
                :key="`dlg-${tag}`"
                link
                type="primary"
                @click="setFormTag(tag)"
              >
                {{ tag }}
              </ElButton>
            </div>
          </ElFormItem>
        </template>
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

    <ElDialog v-model="tagDialogVisible" title="编辑标签" width="560px" destroy-on-close>
      <ElInput
        v-model.trim="tagDialog.tag"
        maxlength="24"
        clearable
        placeholder="仅支持一个标签；可留空"
        class="w-full"
        @blur="tagDialog.tag = sanitizeSingleTag(tagDialog.tag)"
      />
      <div class="quick-tags mt-10">
        <ElButton
          v-for="tag in quickTags"
          :key="`quick-${tag}`"
          link
          type="primary"
          @click="setTagDialog(tag)"
        >
          {{ tag }}
        </ElButton>
      </div>
      <template #footer>
        <ElSpace>
          <ElButton @click="tagDialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="tagDialog.saving" @click="saveTagDialog"
            >保存</ElButton
          >
        </ElSpace>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { ArrowDown, Plus } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchCreateFlsz,
    fetchDeleteFlsz,
    fetchDeleteFlszBatch,
    fetchFlszBulk,
    fetchFlszHotRecommend,
    fetchFlszList,
    fetchFlszSort,
    fetchUpdateFlsz,
    type FlszItem,
    type FlszSavePayload
  } from '@/api/xtgl/sppz/flszapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'Flsz' })

  interface FlszRow extends FlszItem {
    _tag: string
  }

  interface FlszForm {
    sort: number
    name: string
    enabled: boolean
    tjxm: boolean
    topSort: number
    tag: string
  }

  const quickTags = ['爆款', '新品', '限时', '热门', '促销']

  const loading = ref(false)
  const saving = ref(false)
  const hotLoading = ref(false)
  const showSearchBar = ref(false)
  const list = ref<FlszRow[]>([])
  const selectedRows = ref<FlszRow[]>([])

  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editingId = ref<number | null>(null)
  const formRef = ref<FormInstance>()

  const tagDialogVisible = ref(false)
  const tagDialog = reactive({
    rowId: 0,
    tag: '',
    saving: false
  })

  const query = reactive({
    keyword: '',
    display: '' as '' | '0' | '1',
    recommend: '' as '' | '0' | '1'
  })

  const pagination = reactive({
    current: 1,
    size: 15,
    total: 0
  })

  const columnChecks = ref<ColumnOption<FlszRow>[]>([
    { type: 'selection', width: 48, disabled: true },
    {
      prop: 'operation',
      label: '操作',
      width: 120,
      useSlot: true,
      align: 'center',
      disabled: true
    },
    { prop: 'id', label: 'ID', width: 72, align: 'center', disabled: true },
    {
      prop: 'sort',
      label: '排序',
      minWidth: 170,
      useSlot: true,
      align: 'center',
      className: 'num-op-col'
    },
    {
      prop: 'topSort',
      label: '置顶',
      minWidth: 170,
      useSlot: true,
      align: 'center',
      className: 'num-op-col'
    },
    { prop: 'display', label: '显示', width: 110, useSlot: true, align: 'center' },
    { prop: 'name', label: '名称', minWidth: 180, useSlot: true },
    { prop: 'recommend', label: '推荐', width: 110, useSlot: true, align: 'center' },
    { prop: 'goodsCount', label: '商品', width: 90, align: 'center' },
    { prop: 'tags', label: '标签', minWidth: 250, useSlot: true },
    { prop: 'time', label: '时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  const form = reactive<FlszForm>({
    sort: 0,
    name: '',
    enabled: true,
    tjxm: false,
    topSort: 0,
    tag: ''
  })

  const rules: FormRules<FlszForm> = {
    name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadList()
  })

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    const rawMessage = String((error as { message?: string } | undefined)?.message || '')
    if (rawMessage.toLowerCase().includes('no static resource')) {
      return '后端未加载分类接口，请重启后端服务后重试'
    }
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) {
      return '未登录或登录已过期，请重新登录'
    }
    if (error.code === 403) {
      return '当前账号无权限，仅超级管理员可操作分类配置'
    }
    if (error.code === 404) {
      return '接口或数据不存在，请确认后端已更新'
    }
    if (error.code >= 500) {
      return '后端服务异常，请稍后重试'
    }
    return fallback
  }

  function sanitizeSingleTag(input: unknown): string {
    const raw = String(input ?? '').trim()
    if (!raw) {
      return ''
    }

    let value = raw
    try {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed)) {
        value = String(parsed[0] ?? '').trim()
      } else if (typeof parsed === 'string') {
        value = parsed.trim()
      }
    } catch {
      // ignore
    }

    while (value.startsWith('[') && value.endsWith(']') && value.length >= 2) {
      value = value.slice(1, -1).trim()
    }
    while (
      ((value.startsWith('"') && value.endsWith('"')) ||
        (value.startsWith("'") && value.endsWith("'"))) &&
      value.length >= 2
    ) {
      value = value.slice(1, -1).trim()
    }

    value = value.split(/[,，、\r\n\t]+/g)[0]?.trim() || ''
    value = value.replace(/^[[]"'`\]]+|[[]"'`\]]+$/g, '').trim()

    if (!value || value === '[]' || value === '""' || value.toLowerCase() === 'null') {
      return ''
    }
    return value
  }

  function parseTagsText(tagsJson: string) {
    return sanitizeSingleTag(tagsJson)
  }
  function normalizeRow(item: FlszItem): FlszRow {
    const id = Number(item.id || 0)
    const status = String(item.status ?? '') === '0' ? '0' : '1'
    const row: FlszRow = {
      ...item,
      id,
      sort: Number(item.sort ?? 0),
      topSort: Number(item.topSort ?? 0),
      status,
      tjxm: Number(item.tjxm) === 1 ? 1 : 0,
      goodsCount: Number(item.goodsCount ?? 0),
      tagsJson: String(item.tagsJson || ''),
      time: String(item.time || ''),
      name: String(item.name || ''),
      _tag: parseTagsText(String(item.tagsJson || ''))
    }
    return row
  }

  function toSafeNumber(value: unknown) {
    const num = Number(value)
    if (!Number.isFinite(num)) {
      return 0
    }
    return num
  }

  function buildRowPayload(row: FlszRow): FlszSavePayload {
    const status = String(row.status || '') === '0' ? '0' : '1'
    const recommended = Number(row.tjxm) === 1

    return {
      sort: toSafeNumber(row.sort),
      name: String(row.name || '').trim(),
      status,
      tjxm: recommended ? 1 : 0,
      topSort: recommended ? toSafeNumber(row.topSort) : 0,
      tags: row._tag ? [row._tag] : []
    }
  }

  async function loadList(resetPage = false) {
    if (resetPage) {
      pagination.current = 1
    }

    loading.value = true
    try {
      const pageData = await fetchFlszList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        display: query.display || undefined,
        recommend: query.recommend || undefined
      })

      list.value = (pageData.records || []).map(normalizeRow)

      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '分类列表加载失败，请稍后重试'))
    } finally {
      loading.value = false
    }
  }

  async function handleRefresh() {
    await loadList()
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.keyword = ''
    query.display = ''
    query.recommend = ''
    await loadList(true)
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

  function handleSelectionChange(rows: FlszRow[]) {
    selectedRows.value = rows
  }

  async function handleSortChange(row: FlszRow, value: number | undefined) {
    const next = Number(value)
    if (!Number.isFinite(next)) {
      ElMessage.warning('排序必须是数字')
      return
    }
    const draft: FlszRow = { ...row, sort: next }
    await saveRow(draft, '排序已更新')
  }

  async function handleTopSortChange(row: FlszRow, value: number | undefined) {
    if (row.tjxm !== 1) {
      ElMessage.info('需先开启推荐，置顶才生效')
      return
    }
    const next = Number(value)
    if (!Number.isFinite(next)) {
      ElMessage.warning('置顶必须是数字')
      return
    }
    const draft: FlszRow = { ...row, topSort: next }
    await saveRow(draft, '置顶已更新')
  }

  async function handleNameChange(row: FlszRow, value: string) {
    const next = String(value || '').trim()
    if (!next) {
      ElMessage.warning('名称不能为空')
      return
    }
    if (next === row.name) {
      return
    }
    const draft: FlszRow = { ...row, name: next }
    await saveRow(draft, '名称已更新')
  }

  async function handleDisplaySwitch(row: FlszRow, enabled: boolean) {
    const draft: FlszRow = { ...row, status: enabled ? '1' : '0' }
    await saveRow(draft, '显示状态已更新')
  }

  async function handleRecommendSwitch(row: FlszRow, enabled: boolean) {
    const draft: FlszRow = { ...row, tjxm: enabled ? 1 : 0 }
    if (!enabled) {
      draft.topSort = 0
    }
    await saveRow(draft, '推荐状态已更新')
  }

  async function saveRow(row: FlszRow, successMessage = '已更新') {
    if (!row.id) {
      return
    }

    const payload = buildRowPayload(row)
    if (!payload.name) {
      ElMessage.warning('名称不能为空')
      return
    }

    try {
      await fetchUpdateFlsz(row.id, payload)
      ElMessage.success(successMessage)
      await loadList()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '更新失败，请稍后重试'))
      await loadList()
    }
  }

  function resetForm() {
    form.sort = 0
    form.name = ''
    form.enabled = true
    form.tjxm = false
    form.topSort = 0
    form.tag = ''
    formRef.value?.clearValidate()
  }
  function openCreateDialog() {
    isEdit.value = false
    editingId.value = null
    resetForm()
    dialogVisible.value = true
  }

  function openEditDialog(row: FlszRow) {
    isEdit.value = true
    editingId.value = row.id

    form.sort = toSafeNumber(row.sort)
    form.name = row.name || ''
    form.enabled = row.status !== '0'
    form.tjxm = row.tjxm === 1
    form.topSort = toSafeNumber(row.topSort)
    form.tag = sanitizeSingleTag(row._tag)
    formRef.value?.clearValidate()

    dialogVisible.value = true
  }

  function setFormTag(tag: string) {
    form.tag = sanitizeSingleTag(tag)
  }

  async function handleSubmit() {
    if (!formRef.value) {
      return
    }

    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }

    const name = String(form.name || '').trim()
    if (!name) {
      ElMessage.warning('名称不能为空')
      return
    }

    const payload: FlszSavePayload = {
      sort: toSafeNumber(form.sort),
      name,
      status: form.enabled ? '1' : '0',
      tjxm: form.tjxm ? 1 : 0,
      topSort: form.tjxm ? toSafeNumber(form.topSort) : 0,
      tags: (() => {
        const tag = sanitizeSingleTag(form.tag)
        return tag ? [tag] : []
      })()
    }

    try {
      saving.value = true
      if (isEdit.value && editingId.value) {
        await fetchUpdateFlsz(editingId.value, payload)
        ElMessage.success('分类更新成功')
      } else {
        await fetchCreateFlsz(payload)
        ElMessage.success('分类新增成功')
      }
      dialogVisible.value = false
      await loadList(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败，请稍后重试'))
    } finally {
      saving.value = false
    }
  }

  async function handleDelete(row: FlszRow) {
    if (!row.id) {
      return
    }
    try {
      await ElMessageBox.confirm('确认删除分类【' + (row.name || row.id) + '】吗？', '删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await fetchDeleteFlsz(row.id)
      ElMessage.success('删除成功')
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  async function handleBatchCommand(command: string | number | object) {
    const action = String(command)
    const ids = selectedRows.value
      .map((item) => Number(item.id))
      .filter((id) => Number.isFinite(id) && id > 0)

    if (action === 'saveSort') {
      if (!ids.length) {
        ElMessage.warning('请先勾选要保存的行')
        return
      }
      try {
        const payload = selectedRows.value.map((row) => ({
          id: row.id,
          sort: toSafeNumber(row.sort),
          topSort: toSafeNumber(row.topSort)
        }))
        const result = await fetchFlszSort(payload)
        ElMessage.success(`已保存 ${Number(result.updated || 0)} 条排序`)
        await loadList()
      } catch (error: unknown) {
        ElMessage.error(resolveRequestErrorMessage(error, '排序保存失败'))
      }
      return
    }

    if (!ids.length) {
      ElMessage.warning('请先勾选要操作的行')
      return
    }

    if (action === 'delete') {
      try {
        await ElMessageBox.confirm('确认删除选中 ' + ids.length + ' 条分类吗？', '批量删除确认', {
          type: 'warning',
          confirmButtonText: '确认删除',
          cancelButtonText: '取消'
        })
        await fetchDeleteFlszBatch(ids)
        ElMessage.success('批量删除成功')
        await loadList(true)
      } catch (error: unknown) {
        if (error === 'cancel' || error === 'close') {
          return
        }
        ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
      }
      return
    }

    try {
      await fetchFlszBulk({
        op: action as 'recommend' | 'unrecommend' | 'show' | 'hide' | 'delete',
        ids
      })
      ElMessage.success('批量操作成功')
      await loadList()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '批量操作失败'))
    }
  }

  async function handleHotRecommend() {
    try {
      await ElMessageBox.confirm('将按近 5 天销量自动设置推荐分类，是否继续？', '热度推荐确认', {
        type: 'warning',
        confirmButtonText: '继续',
        cancelButtonText: '取消'
      })
      hotLoading.value = true
      const result = await fetchFlszHotRecommend(5)
      const count = Number(result?.count || 0)
      if (count > 0) {
        ElMessage.success(`已更新 ${count} 条推荐分类`)
      } else {
        ElMessage.info('近 5 天没有可推荐的销量数据')
      }
      await loadList()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '热度推荐失败'))
    } finally {
      hotLoading.value = false
    }
  }

  function openTagDialog(row: FlszRow) {
    tagDialog.rowId = row.id
    tagDialog.tag = sanitizeSingleTag(row._tag)
    tagDialogVisible.value = true
  }

  function setTagDialog(tag: string) {
    tagDialog.tag = sanitizeSingleTag(tag)
  }

  async function saveTagDialog() {
    if (!tagDialog.rowId) {
      return
    }

    const row = list.value.find((item) => item.id === tagDialog.rowId)
    if (!row) {
      tagDialogVisible.value = false
      return
    }

    const draft: FlszRow = {
      ...row,
      _tag: sanitizeSingleTag(tagDialog.tag)
    }

    try {
      tagDialog.saving = true
      await fetchUpdateFlsz(draft.id, buildRowPayload(draft))
      ElMessage.success('标签已更新')
      tagDialogVisible.value = false
      await loadList()
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '标签更新失败'))
    } finally {
      tagDialog.saving = false
    }
  }
</script>

<style scoped lang="scss">
  .fenlei-page {
    padding-bottom: 8px;
  }

  .search-card {
    margin-bottom: 12px;
  }

  .search-form {
    margin-bottom: -18px;
  }

  .w-240 {
    width: 240px;
  }

  .w-140 {
    width: 140px;
  }

  .search-select {
    width: 168px;
  }

  .w-full {
    width: 100%;
  }

  .mt-10 {
    margin-top: 10px;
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

  .cell-number {
    width: 148px;

    :deep(.el-input__wrapper) {
      min-height: 38px;
      padding-top: 0;
      padding-bottom: 0;
    }

    :deep(.el-input-number__increase),
    :deep(.el-input-number__decrease) {
      width: 30px;
    }
  }

  :deep(td.num-op-col .cell) {
    overflow: visible;
    text-overflow: clip;
  }

  .cell-name-input {
    :deep(.el-input__wrapper) {
      min-height: 36px;
      padding-top: 0;
      padding-bottom: 0;
    }
  }

  .table-switch {
    :deep(.el-switch__core) {
      min-width: 52px;
    }
  }

  .tag-cell {
    display: flex;
    align-items: center;
    gap: 8px;
    justify-content: space-between;
  }

  .tag-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    min-height: 24px;
  }

  .tag-item {
    max-width: 140px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .quick-tags {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }

  .muted {
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }

  .dialog-switch {
    display: inline-flex;
    align-items: center;
    gap: 10px;

    :deep(.el-switch) {
      --el-switch-on-color: var(--el-color-primary);
      --el-switch-off-color: var(--el-border-color);
    }
  }

  .switch-state {
    padding: 2px 10px;
    border-radius: 999px;
    border: 1px solid var(--el-border-color);
    background: var(--el-fill-color-light);
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 20px;
  }

  .switch-state.is-on {
    color: var(--el-color-primary);
    border-color: var(--el-color-primary-light-7);
    background: var(--el-color-primary-light-9);
  }

  @media (max-width: 768px) {
    .w-240,
    .search-select {
      width: 100%;
    }

    .search-form {
      margin-bottom: 0;
    }

    .search-form :deep(.el-form-item) {
      display: flex;
      align-items: center;
      width: 100%;
      margin-right: 0;
      margin-bottom: 10px;
    }

    .search-form :deep(.el-form-item__label) {
      width: 58px !important;
      justify-content: flex-start;
      text-align: left;
      line-height: 34px;
      padding: 0 8px 0 0;
    }

    .search-form :deep(.el-form-item__content) {
      flex: 1;
      min-width: 0;
      width: 100%;
    }

    .table-header {
      align-items: flex-start;
      flex-direction: column;
    }

    .tag-cell {
      align-items: flex-start;
      flex-direction: column;
      gap: 2px;
    }
  }
</style>
