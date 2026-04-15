<template>
  <div class="art-full-height">
    <Ssuo
      v-show="showSearchBar"
      v-model="searchForm"
      @search="handleSearch"
      @reset="resetSearchParams"
    />

    <ElCard
      class="art-table-card"
      shadow="never"
      :style="{ 'margin-top': showSearchBar ? '12px' : '0' }"
    >
      <ArtTableHeader
        v-model:columns="columnChecks"
        v-model:showSearchBar="showSearchBar"
        :loading="loading"
        @refresh="refreshData"
      >
        <template #left>
          <ElSpace wrap>
            <ElButton @click="showEditDialog('add')" v-ripple>新增角色</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        :loading="loading"
        :data="data"
        :columns="columns"
        :pagination="pagination"
        @pagination:size-change="handleSizeChange"
        @pagination:current-change="handleCurrentChange"
      />
    </ElCard>

    <Jstan
      v-model="editDialogVisible"
      :dialog-type="dialogType"
      :role-data="currentRole"
      @success="refreshData"
    />

    <Qxtan v-model="permDialogVisible" :role-data="currentRole" @success="refreshData" />

    <Cytan v-model="userDialogVisible" :role-data="currentRole" @success="refreshData" />
  </div>
</template>

<script setup lang="ts">
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import { useTable } from '@/hooks/core/useTable'
  import { deleteJsgl, fetchJsglList, type JsglRow } from '@/api/xtgl/yhpz/jsglapi'
  import Ssuo from './modules/ssuo.vue'
  import Jstan from './modules/jstan.vue'
  import Qxtan from './modules/qxtan.vue'
  import Cytan from './modules/cytan.vue'
  import { ElMessage, ElMessageBox, ElTag } from 'element-plus'

  defineOptions({ name: 'Jsgl' })

  const searchForm = ref({
    roleName: undefined,
    roleCode: undefined,
    description: undefined,
    enabled: undefined,
    daterange: undefined
  })

  const showSearchBar = ref(false)
  const editDialogVisible = ref(false)
  const permDialogVisible = ref(false)
  const userDialogVisible = ref(false)
  const currentRole = ref<JsglRow | undefined>(undefined)

  const {
    columns,
    columnChecks,
    data,
    loading,
    pagination,
    getData,
    searchParams,
    resetSearchParams,
    handleSizeChange,
    handleCurrentChange,
    refreshData
  } = useTable({
    core: {
      apiFn: fetchJsglList,
      apiParams: {
        current: 1,
        size: 10
      },
      excludeParams: ['daterange'],
      columnsFactory: () => [
        {
          prop: 'roleId',
          label: '角色ID',
          width: 100
        },
        {
          prop: 'roleName',
          label: '角色名称',
          minWidth: 120
        },
        {
          prop: 'roleCode',
          label: '角色编码',
          minWidth: 140
        },
        {
          prop: 'description',
          label: '角色描述',
          minWidth: 160,
          showOverflowTooltip: true
        },
        {
          prop: 'enabled',
          label: '角色状态',
          width: 100,
          formatter: (row) => {
            const status = row.enabled
              ? { type: 'success', text: '启用' }
              : { type: 'warning', text: '禁用' }
            return h(ElTag, { type: status.type as 'success' | 'warning' }, () => status.text)
          }
        },
        {
          prop: 'createTime',
          label: '创建日期',
          width: 180,
          sortable: true
        },
        {
          prop: 'operation',
          label: '操作',
          width: 156,
          formatter: (row) =>
            h('div', { class: 'flex-c gap-2' }, [
              h(ArtButtonTable, {
                icon: 'ri:user-3-line',
                iconClass: 'bg-primary/12 text-primary',
                onClick: () => showPermDialog(row as JsglRow)
              }),
              h(ArtButtonTable, {
                icon: 'ri:team-line',
                iconClass: 'bg-info/12 text-info',
                onClick: () => showUserDialog(row as JsglRow)
              }),
              h(ArtButtonTable, {
                type: 'edit',
                onClick: () => showEditDialog('edit', row as JsglRow)
              }),
              h(ArtButtonTable, {
                type: 'delete',
                onClick: () => handleDelete(row as JsglRow)
              })
            ])
        }
      ]
    }
  })

  const dialogType = ref<'add' | 'edit'>('add')

  const getRoleId = (row?: Record<string, any>): number => Number(row?.roleId ?? row?.id ?? 0)

  const assignCurrentRole = (row?: JsglRow) => {
    if (!row) {
      currentRole.value = undefined
      return
    }

    currentRole.value = {
      ...row,
      roleId: getRoleId(row as Record<string, any>)
    }
  }

  const showEditDialog = (type: 'add' | 'edit', row?: JsglRow) => {
    dialogType.value = type
    assignCurrentRole(row)
    editDialogVisible.value = true
  }

  const showPermDialog = (row?: JsglRow) => {
    assignCurrentRole(row)
    permDialogVisible.value = true
  }

  const showUserDialog = (row?: JsglRow) => {
    assignCurrentRole(row)
    userDialogVisible.value = true
  }

  const handleSearch = (params: Record<string, any>) => {
    const { daterange, ...rest } = params
    const [startTime, endTime] = Array.isArray(daterange) ? daterange : [null, null]
    Object.assign(searchParams, { ...rest, startTime, endTime })
    getData()
  }

  const handleDelete = (row: JsglRow) => {
    const roleId = getRoleId(row as Record<string, any>)
    if (!roleId) {
      ElMessage.error('角色ID不存在，无法删除')
      return
    }

    ElMessageBox.confirm(`确定删除角色“${row.roleName}”吗？此操作不可恢复。`, '删除确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
      .then(async () => {
        await deleteJsgl(roleId)
        ElMessage.success('删除成功')
        refreshData()
      })
      .catch(() => {
        ElMessage.info('已取消删除')
      })
  }
</script>
