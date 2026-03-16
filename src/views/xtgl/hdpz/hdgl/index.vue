<template>
  <div class="huodong-gl-page flex flex-col gap-4 pb-5" v-loading="tableLoading">
    <ArtSearchBar
      v-show="showSearchBar"
      v-model="logQuery"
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
          <h4 class="m-0">领取记录</h4>
          <ElTag type="info" effect="plain">已选 {{ selectedRows.length }} 条</ElTag>
        </div>
      </template>

      <ArtTableHeader
        v-model:columns="logColumnsChecked"
        v-model:showSearchBar="showSearchBar"
        :loading="tableLoading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="art-table-card"
        @refresh="loadLogs()"
      >
        <template #left>
          <ElSpace wrap>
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
        row-key="id"
        :loading="tableLoading"
        :data="logList"
        :columns="logTableColumns"
        :pagination="pagination"
        empty-text="暂无领取记录"
        empty-height="360px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #reward="{ row }">
          <span class="text-success">+{{ row.reward || '0' }}</span>
        </template>
        <template #operation="{ row }">
          <div class="flex">
            <ArtButtonTable type="delete" @click="handleDeleteOne(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { Delete } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import type { SearchFormItem } from '@/components/core/forms/art-search-bar/index.vue'
  import { deleteHdglLogs, fetchHdglLogList, type HdglLogItem } from '@/api/xtgl/hdpz/hdglapi'
  import { isHttpError } from '@/utils/http/error'

  defineOptions({ name: 'XtglHdpzHdgl' })

  const tableLoading = ref(false)
  const showSearchBar = ref(false)
  const logList = ref<HdglLogItem[]>([])
  const selectedRows = ref<HdglLogItem[]>([])
  const logQuery = reactive({ uid: '', hid: '' })
  const pagination = reactive({ current: 1, size: 10, total: 0 })

  const searchItems = computed<SearchFormItem[]>(() => [
    {
      label: '用户UID',
      key: 'uid',
      type: 'input',
      props: { clearable: true, placeholder: '输入用户UID' }
    },
    {
      label: '活动ID',
      key: 'hid',
      type: 'input',
      props: { clearable: true, placeholder: '输入活动ID' }
    }
  ])

  const logColumnsChecked = ref<ColumnOption<HdglLogItem>[]>([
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
    { prop: 'id', label: '记录ID', width: 100, align: 'center', checked: true, visible: true },
    { prop: 'uid', label: 'UID', width: 100, align: 'center', checked: true, visible: true },
    { prop: 'hid', label: '活动ID', width: 100, align: 'center', checked: true, visible: true },
    { prop: 'title', label: '活动标题', minWidth: 220, checked: true, visible: true },
    { prop: 'reward', label: '领取金币', width: 120, useSlot: true, align: 'right', checked: true, visible: true },
    { prop: 'addtime', label: '领取时间', width: 180, align: 'center', checked: true, visible: true }
  ])

  const logTableColumns = computed(() =>
    logColumnsChecked.value.filter((column) => {
      const visible = column.visible ?? column.checked
      return visible !== false
    })
  )

  onMounted(async () => {
    await loadLogs(true)
  })

  async function loadLogs(resetPage = false) {
    if (resetPage) {
      pagination.current = 1
    }
    tableLoading.value = true
    try {
      const uid = logQuery.uid ? Number(logQuery.uid) : undefined
      const hid = logQuery.hid ? Number(logQuery.hid) : undefined
      const pageData = await fetchHdglLogList({
        page: pagination.current,
        size: pagination.size,
        uid: Number.isFinite(uid as number) ? uid : undefined,
        hid: Number.isFinite(hid as number) ? hid : undefined
      })
      logList.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error: unknown) {
      ElMessage.error(resolveRequestErrorMessage(error, '领取记录加载失败，请稍后重试'))
    } finally {
      tableLoading.value = false
    }
  }

  function handleSearch() {
    return loadLogs(true)
  }

  function handleReset() {
    logQuery.uid = ''
    logQuery.hid = ''
    return loadLogs(true)
  }

  function handleSelectionChange(rows: HdglLogItem[]) {
    selectedRows.value = rows
  }

  function handleCurrentChange(current: number) {
    pagination.current = current
    return loadLogs()
  }

  function handleSizeChange(size: number) {
    pagination.size = size
    pagination.current = 1
    return loadLogs()
  }

  async function handleDeleteOne(row: HdglLogItem) {
    const id = Number(row.id)
    if (!id) {
      ElMessage.warning('记录ID无效')
      return
    }
    try {
      await ElMessageBox.confirm('确认删除该领取记录？', '删除确认', { type: 'warning' })
      await deleteHdglLogs([id])
      ElMessage.success('删除成功')
      await loadLogs()
    } catch (error: unknown) {
      if (error === 'cancel' || error === 'close') {
        return
      }
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  async function handleBatchDelete() {
    const ids = selectedRows.value.map((item) => Number(item.id)).filter((id) => id > 0)
    if (ids.length === 0) {
      ElMessage.warning('请先选择领取记录')
      return
    }
    try {
      await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条领取记录？`, '批量删除确认', { type: 'warning' })
      await deleteHdglLogs(ids)
      ElMessage.success('批量删除成功')
      await loadLogs(true)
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
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号无权限访问活动管理'
    if (error.code === 404) return '接口或记录不存在，请确认后端已更新'
    if (error.code >= 500) return '后端服务异常，请检查后端日志'
    return fallback
  }
</script>

