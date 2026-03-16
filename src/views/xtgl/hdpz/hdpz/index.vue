<template>
  <div class="hdpz-page flex flex-col gap-4 pb-5" v-loading="tableLoading">
    <ArtSearchBar
      v-show="showSearchBar"
      v-model="activityQuery"
      :items="searchItems"
      :is-expand="false"
      :show-expand="true"
      :show-reset-button="true"
      :show-search-button="true"
      @search="handleSearch"
      @reset="handleReset"
    />

    <ElCard shadow="never" class="art-table-card" style="margin-top: 0">
      <template #header>
        <div class="flex-cb">
          <h4 class="m-0">活动配置</h4>
          <ElTag type="info" effect="plain">已选 {{ selectedRows.length }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="activityColumnsChecked"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="art-table-card"
        @refresh="loadActivities()"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog" v-ripple>新增活动</ElButton>
            <ElButton
              type="danger"
              plain
              :icon="Delete"
              :disabled="selectedRows.length === 0"
              @click="handleBatchDelete"
              v-ripple
            >
              批量删除 ({{ selectedRows.length }})
            </ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="hid"
        :loading="tableLoading"
        :data="activityList"
        :columns="activityTableColumns"
        :pagination="activityPagination"
        empty-text="暂无活动配置"
        empty-height="360px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleActivityCurrentChange"
        @pagination:size-change="handleActivitySizeChange"
      >
        <template #type="{ row }">{{ activityTypeText(row.type) }}</template>
        <template #status="{ row }">
          <ElTag v-if="Number(row.status) === 1" type="success">启用</ElTag>
          <ElTag v-else>禁用</ElTag>
        </template>
        <template #content="{ row }">
          <span class="ellipsis" :title="row.content || ''">{{ row.content || '-' }}</span>
        </template>
        <template #operation="{ row }">
          <div class="flex">
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDeleteActivity(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑活动' : '新增活动'"
      width="760px"
      class="activity-dialog"
      align-center
      append-to-body
      destroy-on-close
    >
      <ElForm ref="formRef" :model="formModel" :rules="formRules" label-position="top">
        <ElFormItem label="标题" prop="title">
          <ElInput v-model.trim="formModel.title" placeholder="例如：邀请新人奖励" />
        </ElFormItem>

        <ElFormItem label="类型" prop="type">
          <ElSelect v-model="formModel.type" placeholder="请选择活动类型">
            <ElOption
              v-for="item in activityTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>

        <ElFormItem label="活动说明">
          <ElInput v-model="formModel.content" type="textarea" :rows="4" placeholder="领取规则/完成条件/注意事项" />
        </ElFormItem>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="达标值" prop="requireValue">
              <ElInput v-model.trim="formModel.requireValue" placeholder="例如 3 / 100 / 500" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="奖励金币" prop="reward">
              <ElInput v-model.trim="formModel.reward" placeholder="例如 0.5 / 2 / 10" />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="活动开始">
              <ElDatePicker
                v-model="formModel.startTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="可空"
                clearable
                class="full-width"
              />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="活动结束">
              <ElDatePicker
                v-model="formModel.endTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="可空"
                clearable
                class="full-width"
              />
            </ElFormItem>
          </ElCol>
        </ElRow>

        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="排序">
              <ElInputNumber v-model="formModel.sort" :min="0" class="full-width" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="状态">
              <ElRadioGroup v-model="formModel.status">
                <ElRadio :value="1">启用</ElRadio>
                <ElRadio :value="0">禁用</ElRadio>
              </ElRadioGroup>
            </ElFormItem>
          </ElCol>
        </ElRow>
      </ElForm>

      <template #footer>
        <ElSpace>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitLoading" @click="handleSave">保存</ElButton>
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
  import type { SearchFormItem } from '@/components/core/forms/art-search-bar/index.vue'
  import {
    deleteHdpzActivities,
    fetchHdpzActivityList,
    saveHdpzActivity,
    type HdpzActivityItem
  } from '@/api/xtgl/hdpz/hdpzapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglHdpzHdpz' })

  interface ActivityFormModel {
    hid: number | null
    title: string
    type: string
    content: string
    requireValue: string
    reward: string
    startTime: string
    endTime: string
    sort: number
    status: number
  }

  const activityTypeOptions = [
    { value: 'invite_reward', label: '邀请有礼' },
    { value: 'spend_day_reward', label: '单日消费奖励' },
    { value: 'spend_master_reward', label: '消费达人奖励' },
    { value: 'recharge_total_reward', label: '累计充值奖励' }
  ]

  const tableLoading = ref(false)
  const showSearchBar = ref(false)
  const submitLoading = ref(false)
  const activityList = ref<HdpzActivityItem[]>([])
  const selectedRows = ref<HdpzActivityItem[]>([])
  const activityQuery = reactive({ keyword: '', type: '', status: '' as '' | number })
  const activityPagination = reactive({ current: 1, size: 10, total: 0 })

  const searchItems = computed<SearchFormItem[]>(() => [
    {
      label: '标题',
      key: 'keyword',
      type: 'input',
      props: { clearable: true, placeholder: '输入标题关键字' }
    },
    {
      label: '活动类型',
      key: 'type',
      type: 'select',
      props: {
        clearable: true,
        placeholder: '全部',
        options: activityTypeOptions.map((item) => ({ label: item.label, value: item.value }))
      }
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        clearable: true,
        placeholder: '全部',
        options: [
          { label: '启用', value: 1 },
          { label: '禁用', value: 0 }
        ]
      }
    }
  ])

  const activityColumnsChecked = ref<ColumnOption<HdpzActivityItem>[]>([
    { type: 'selection', width: 48, disabled: true, checked: true, visible: true },
    {
      prop: 'operation',
      label: '操作',
      width: 110,
      useSlot: true,
      align: 'center',
      disabled: true,
      checked: true,
      visible: true
    },
    { prop: 'hid', label: 'ID', width: 80, align: 'center', checked: true, visible: true },
    { prop: 'title', label: '标题', minWidth: 180, checked: true, visible: true },
    { prop: 'type', label: '类型', width: 150, useSlot: true, align: 'center', checked: true, visible: true },
    { prop: 'content', label: '活动说明', minWidth: 200, useSlot: true, checked: true, visible: true },
    { prop: 'requireValue', label: '达标值', width: 110, align: 'right', checked: true, visible: true },
    { prop: 'reward', label: '奖励金币', width: 110, align: 'right', checked: true, visible: true },
    { prop: 'startTime', label: '开始时间', width: 170, align: 'center', checked: true, visible: true },
    { prop: 'endTime', label: '结束时间', width: 170, align: 'center', checked: true, visible: true },
    { prop: 'sort', label: '排序', width: 90, align: 'center', checked: true, visible: true },
    { prop: 'status', label: '状态', width: 90, useSlot: true, align: 'center', checked: true, visible: true },
    { prop: 'addtime', label: '添加时间', width: 170, align: 'center', checked: true, visible: true },
    { prop: 'endtime', label: '更新时间', width: 170, align: 'center', checked: true, visible: true }
  ])

  const activityTableColumns = computed(() =>
    activityColumnsChecked.value.filter((column) => {
      const visible = column.visible ?? column.checked
      return visible !== false
    })
  )

  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const formRef = ref<FormInstance>()
  const formModel = reactive<ActivityFormModel>({
    hid: null,
    title: '',
    type: '',
    content: '',
    requireValue: '',
    reward: '',
    startTime: '',
    endTime: '',
    sort: 0,
    status: 1
  })

  const formRules: FormRules<ActivityFormModel> = {
    title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
    type: [{ required: true, message: '请选择活动类型', trigger: 'change' }],
    requireValue: [{ required: true, message: '请输入达标值', trigger: 'blur' }],
    reward: [{ required: true, message: '请输入奖励金币', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadActivities(true)
  })

  async function loadActivities(resetPage = false) {
    if (resetPage) {
      activityPagination.current = 1
    }
    tableLoading.value = true
    try {
      const pageData = await fetchHdpzActivityList({
        page: activityPagination.current,
        size: activityPagination.size,
        keyword: activityQuery.keyword || undefined,
        type: activityQuery.type || undefined,
        status: activityQuery.status === '' ? undefined : Number(activityQuery.status)
      })
      activityList.value = pageData.records
      activityPagination.total = pageData.total
      activityPagination.current = pageData.current
      activityPagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '活动列表加载失败，请稍后重试'))
    } finally {
      tableLoading.value = false
    }
  }

  function handleSearch() {
    return loadActivities(true)
  }

  function handleReset() {
    activityQuery.keyword = ''
    activityQuery.type = ''
    activityQuery.status = ''
    return loadActivities(true)
  }

  function handleSelectionChange(rows: HdpzActivityItem[]) {
    selectedRows.value = rows
  }

  function handleActivityCurrentChange(current: number) {
    activityPagination.current = current
    return loadActivities()
  }

  function handleActivitySizeChange(size: number) {
    activityPagination.size = size
    activityPagination.current = 1
    return loadActivities()
  }

  function openCreateDialog() {
    isEdit.value = false
    resetForm()
    dialogVisible.value = true
  }

  function openEditDialog(row: HdpzActivityItem) {
    isEdit.value = true
    formModel.hid = row.hid
    formModel.title = row.title || ''
    formModel.type = row.type || ''
    formModel.content = row.content || ''
    formModel.requireValue = String(row.requireValue || '')
    formModel.reward = String(row.reward || '')
    formModel.startTime = row.startTime || ''
    formModel.endTime = row.endTime || ''
    formModel.sort = Number(row.sort || 0)
    formModel.status = Number(row.status || 0)
    formRef.value?.clearValidate()
    dialogVisible.value = true
  }

  function resetForm() {
    formModel.hid = null
    formModel.title = ''
    formModel.type = ''
    formModel.content = ''
    formModel.requireValue = ''
    formModel.reward = ''
    formModel.startTime = ''
    formModel.endTime = ''
    formModel.sort = 0
    formModel.status = 1
    formRef.value?.clearValidate()
  }

  async function handleSave() {
    if (!formRef.value) {
      return
    }
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) {
      return
    }

    const requireValue = Number(formModel.requireValue)
    const reward = Number(formModel.reward)
    if (!Number.isFinite(requireValue)) {
      ElMessage.warning('达标值必须是数字')
      return
    }
    if (!Number.isFinite(reward)) {
      ElMessage.warning('奖励金币必须是数字')
      return
    }

    submitLoading.value = true
    try {
      await saveHdpzActivity({
        hid: formModel.hid || undefined,
        title: formModel.title,
        type: formModel.type,
        content: formModel.content,
        requireValue: formModel.requireValue,
        reward: formModel.reward,
        startTime: formModel.startTime || undefined,
        endTime: formModel.endTime || undefined,
        sort: formModel.sort,
        status: formModel.status
      })
      ElMessage.success('保存成功')
      dialogVisible.value = false
      await loadActivities(true)
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '操作失败，请稍后重试'))
    } finally {
      submitLoading.value = false
    }
  }

  async function handleDeleteActivity(row: HdpzActivityItem) {
    try {
      await ElMessageBox.confirm('确认删除该活动？将同时删除该活动领取记录。', '删除确认', { type: 'warning' })
      await deleteHdpzActivities([row.hid])
      ElMessage.success('删除成功')
      await loadActivities(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  async function handleBatchDelete() {
    const ids = selectedRows.value.map((item) => Number(item.hid)).filter((id) => id > 0)
    if (ids.length === 0) {
      ElMessage.warning('请先选择要删除的活动')
      return
    }
    try {
      await ElMessageBox.confirm('确认删除选中活动？将同时删除对应领取记录。', '批量删除确认', {
        type: 'warning'
      })
      await deleteHdpzActivities(ids)
      ElMessage.success('批量删除成功')
      await loadActivities(true)
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
    }
  }

  function activityTypeText(value: string) {
    const matched = activityTypeOptions.find((item) => item.value === value)
    return matched ? matched.label : value || '-'
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) {
      return fallback
    }
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号无权限访问活动配置'
    if (error.code === 404) return '接口或记录不存在，请确认后端已更新'
    if (error.code >= 500) return '后端服务异常，请检查后端日志'
    return fallback
  }
</script>

<style scoped lang="scss">
  .ellipsis {
    display: inline-block;
    max-width: 260px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    vertical-align: middle;
  }

  .full-width {
    width: 100%;
  }

  :deep(.activity-dialog .el-dialog) {
    margin: 0 !important;
    max-width: min(760px, 92vw);
    width: min(760px, 92vw);
    border-radius: 12px;
  }

  :deep(.activity-dialog .el-dialog__body) {
    max-height: min(68vh, 620px);
    overflow-y: auto;
    overflow-x: hidden;
    padding-top: 12px;
  }

  :deep(.activity-dialog .el-dialog__footer) {
    padding-top: 12px;
    border-top: 1px solid var(--el-border-color-lighter);
  }
</style>

