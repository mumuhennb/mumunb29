<template>
  <div class="yhgl-page art-full-height">
    <ElCard class="art-table-card" shadow="never">
      <ElForm :inline="true" :model="query" class="query-form" @keyup.enter="handleSearch">
        <ElFormItem label="账号">
          <ElInput v-model.trim="query.userName" placeholder="请输入账号" clearable />
        </ElFormItem>
        <ElFormItem label="邮箱">
          <ElInput v-model.trim="query.userEmail" placeholder="请输入邮箱" clearable />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <ElOption label="在线" value="1" />
            <ElOption label="离线" value="2" />
            <ElOption label="异常" value="3" />
            <ElOption label="注销" value="4" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem>
          <ElButton type="primary" @click="handleSearch">查询</ElButton>
          <ElButton @click="handleReset">重置</ElButton>
        </ElFormItem>
      </ElForm>

      <ElTable v-loading="loading" :data="rows" border stripe class="user-table">
        <ElTableColumn prop="id" label="UID" min-width="90" />
        <ElTableColumn prop="userName" label="账号" min-width="140" />
        <ElTableColumn prop="nickName" label="昵称" min-width="140" />
        <ElTableColumn prop="userEmail" label="邮箱" min-width="180" />
        <ElTableColumn prop="userPhone" label="QQ" min-width="120" />
        <ElTableColumn prop="status" label="状态" width="90">
          <template #default="{ row }">
            <ElTag :type="statusType(row.status)">{{ statusText(row.status) }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="createTime" label="创建时间" min-width="170" />
        <ElTableColumn label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <ElButton type="primary" link @click="openDialog(row)">编辑</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>

      <div class="pager-wrap">
        <ElPagination
          v-model:current-page="pager.current"
          v-model:page-size="pager.size"
          :total="pager.total"
          :page-sizes="[10, 20, 50, 100]"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </ElCard>

    <ElDialog v-model="dialogVisible" title="编辑用户" width="520px" destroy-on-close>
      <ElForm :model="editForm" label-width="90px">
        <ElFormItem label="账号">
          <ElInput v-model="editForm.userName" disabled />
        </ElFormItem>
        <ElFormItem label="昵称">
          <ElInput v-model.trim="editForm.nickName" />
        </ElFormItem>
        <ElFormItem label="邮箱">
          <ElInput v-model.trim="editForm.userEmail" />
        </ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="editForm.status" style="width: 100%">
            <ElOption label="在线" value="1" />
            <ElOption label="离线" value="2" />
            <ElOption label="异常" value="3" />
            <ElOption label="注销" value="4" />
          </ElSelect>
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" @click="handleSubmit">提交</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { fetchGetUserList } from '@/api/system-manage'
  import { ElMessage } from 'element-plus'

  defineOptions({ name: 'Yhgl' })

  type UserRow = Api.SystemManage.UserListItem

  const loading = ref(false)
  const rows = ref<UserRow[]>([])

  const query = reactive({
    userName: '',
    userEmail: '',
    status: ''
  })

  const pager = reactive({
    current: 1,
    size: 20,
    total: 0
  })

  const dialogVisible = ref(false)
  const editForm = reactive<Partial<UserRow>>({})

  const statusText = (status: string) => {
    if (status === '1') return '在线'
    if (status === '2') return '离线'
    if (status === '3') return '异常'
    if (status === '4') return '注销'
    return '未知'
  }

  const statusType = (status: string) => {
    if (status === '1') return 'success'
    if (status === '2') return 'info'
    if (status === '3') return 'warning'
    if (status === '4') return 'danger'
    return 'info'
  }

  const loadData = async () => {
    loading.value = true
    try {
      const res = await fetchGetUserList({
        current: pager.current,
        size: pager.size,
        userName: query.userName || undefined,
        userEmail: query.userEmail || undefined,
        status: query.status || undefined
      })
      rows.value = res.records || []
      pager.total = Number(res.total || 0)
      pager.current = Number(res.current || 1)
      pager.size = Number(res.size || 20)
    } finally {
      loading.value = false
    }
  }

  const handleSearch = () => {
    pager.current = 1
    loadData()
  }

  const handleReset = () => {
    query.userName = ''
    query.userEmail = ''
    query.status = ''
    pager.current = 1
    loadData()
  }

  const handleSizeChange = (size: number) => {
    pager.size = size
    pager.current = 1
    loadData()
  }

  const handleCurrentChange = (current: number) => {
    pager.current = current
    loadData()
  }

  const openDialog = (row: UserRow) => {
    Object.assign(editForm, row)
    dialogVisible.value = true
  }

  const handleSubmit = () => {
    const index = rows.value.findIndex((item) => item.id === editForm.id)
    if (index > -1) {
      rows.value[index] = { ...rows.value[index], ...(editForm as UserRow) }
    }
    dialogVisible.value = false
    ElMessage.success('提交成功')
  }

  onMounted(() => {
    loadData()
  })
</script>

<style scoped lang="scss">
  .yhgl-page {
    .query-form {
      margin-bottom: 12px;
    }

    .user-table {
      width: 100%;
    }

    .pager-wrap {
      display: flex;
      justify-content: flex-end;
      margin-top: 12px;
    }
  }
</style>
