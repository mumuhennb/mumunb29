<template>
  <ElDialog v-model="visible" title="角色成员" width="800px" align-center @close="handleClose">
    <div class="tips">维护当前角色绑定的用户，保存后立即生效。</div>

    <div class="transfer-wrapper">
      <ElTransfer
        v-model="selectedUserIds"
        :data="userOptions"
        filterable
        :filter-method="filterMethod"
        :titles="['可选用户', '已分配用户']"
        filter-placeholder="搜索账号/昵称/UID"
        :props="{ key: 'key', label: 'label', disabled: 'disabled' }"
        class="cy-transfer"
      />
    </div>

    <template #footer>
      <ElButton @click="handleClose">取消</ElButton>
      <ElButton type="primary" :loading="saving" @click="handleSave">保存</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import {
    fetchJsglUserList,
    fetchJsglUsers,
    saveJsglUsers,
    type JsglRow
  } from '@/api/xtgl/yhpz/jsglapi'
  import { ElMessage, type TransferDataItem } from 'element-plus'

  interface Props {
    modelValue: boolean
    roleData?: JsglRow
  }

  interface Emits {
    (e: 'update:modelValue', value: boolean): void
    (e: 'success'): void
  }

  const props = withDefaults(defineProps<Props>(), {
    modelValue: false,
    roleData: undefined
  })

  const emit = defineEmits<Emits>()

  const visible = computed({
    get: () => props.modelValue,
    set: (value) => emit('update:modelValue', value)
  })

  const userOptions = ref<TransferDataItem[]>([])
  const selectedUserIds = ref<number[]>([])
  const saving = ref(false)

  const getRoleId = (): number => {
    const role = props.roleData as Record<string, any> | undefined
    return Number(role?.roleId ?? role?.id ?? 0)
  }

  const buildUserLabel = (row: Record<string, any>): string => {
    const uid = Number(row.uid || 0)
    const user = String(row.user || '').trim()
    const name = String(row.name || '').trim()

    const text = [`UID:${uid}`]
    if (user) text.push(`账号:${user}`)
    if (name && name !== user) text.push(`昵称:${name}`)
    return text.join(' | ')
  }

  const loadAllUsers = async (): Promise<TransferDataItem[]> => {
    const pageSize = 200
    let current = 1
    let total = 0
    const cache = new Map<number, TransferDataItem>()

    do {
      const page = await fetchJsglUserList({ current, size: pageSize })
      const rows = Array.isArray(page.records) ? page.records : []
      total = Number(page.total || 0)

      rows.forEach((item) => {
        const uid = Number(item.uid || 0)
        if (!uid) return
        cache.set(uid, {
          key: uid,
          label: buildUserLabel(item as Record<string, any>)
        })
      })

      current += 1
      if (current > 100) break
    } while ((current - 1) * pageSize < total)

    return Array.from(cache.values()).sort((a, b) => a.key - b.key)
  }

  const initDialog = async () => {
    const roleId = getRoleId()
    if (!roleId) {
      ElMessage.error('角色ID不存在，无法维护成员')
      return
    }

    saving.value = true
    try {
      const [allUsers, roleUsersResp] = await Promise.all([
        loadAllUsers(),
        fetchJsglUsers(roleId).catch((error) => {
          console.error('load role users failed:', error)
          return { userIds: [] as number[] }
        })
      ])

      userOptions.value = allUsers
      const roleUserIds = Array.isArray(roleUsersResp?.userIds)
        ? roleUsersResp.userIds.map((item) => Number(item)).filter((item) => item > 0)
        : []

      const existing = new Set(
        userOptions.value.map((item) => Number(item.key || 0)).filter(Boolean)
      )
      roleUserIds.forEach((uid) => {
        if (!existing.has(uid)) {
          userOptions.value.push({
            key: uid,
            label: `UID:${uid} | 已绑定（当前列表不可见）`
          })
        }
      })

      userOptions.value.sort((a, b) => a.key - b.key)
      selectedUserIds.value = Array.from(new Set(roleUserIds))
    } catch (error) {
      console.error('load role users failed:', error)
      ElMessage.error('加载角色成员失败')
    } finally {
      saving.value = false
    }
  }

  watch(
    () => props.modelValue,
    (value) => {
      if (value) {
        initDialog()
      }
    }
  )

  const filterMethod = (query: string, item: TransferDataItem) => {
    if (!query) return true
    return String(item.label || '')
      .toLowerCase()
      .includes(query.trim().toLowerCase())
  }

  const handleSave = async () => {
    const roleId = getRoleId()
    if (!roleId) {
      ElMessage.error('角色ID不存在，无法保存成员')
      return
    }

    saving.value = true
    try {
      await saveJsglUsers(roleId, {
        userIds: Array.from(
          new Set(selectedUserIds.value.map((item) => Number(item)).filter((item) => item > 0))
        )
      })
      ElMessage.success('角色成员保存成功')
      emit('success')
      handleClose()
    } catch (error) {
      console.error('save role users failed:', error)
      ElMessage.error('角色成员保存失败')
    } finally {
      saving.value = false
    }
  }

  const handleClose = () => {
    visible.value = false
    selectedUserIds.value = []
    userOptions.value = []
  }
</script>

<style scoped lang="scss">
  .tips {
    margin-bottom: 12px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .transfer-wrapper {
    display: flex;
    justify-content: center;
    padding: 10px 0;
  }

  .cy-transfer {
    display: flex;
    align-items: center;
    justify-content: center;

    :deep(.el-transfer-panel) {
      width: 320px;
      height: 420px;
    }

    :deep(.el-transfer__buttons) {
      padding: 0 12px;
      display: flex;
      flex-direction: column;
      gap: 12px;
    }

    :deep(.el-button + .el-button) {
      margin-left: 0;
    }
  }
</style>
