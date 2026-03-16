<template>
  <ElDialog
    v-model="visible"
    title="权限管理"
    width="560px"
    align-center
    class="el-dialog-border"
    @close="handleClose"
  >
    <ElScrollbar height="70vh">
      <ElTree
        ref="treeRef"
        :data="treeData"
        show-checkbox
        node-key="nodeKey"
        :default-expand-all="expandAll"
        :props="treeProps"
        @check="handleTreeCheck"
      >
        <template #default="{ data }">
          <div class="node-row">
            <span v-if="data.isPerm">{{ data.label }}</span>
            <span v-else>{{ treeProps.label(data) }}</span>
          </div>
        </template>
      </ElTree>
    </ElScrollbar>

    <template #footer>
      <ElButton @click="toggleExpandAll">{{ expandAll ? '全部收起' : '全部展开' }}</ElButton>
      <ElButton style="margin-left: 8px" @click="toggleSelectAll">
        {{ selectAll ? '取消全选' : '全部选择' }}
      </ElButton>
      <ElButton type="primary" :loading="loading" @click="handleSave">保存</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import {
    fetchJsglMenus,
    fetchJsglPerm,
    saveJsglPerm,
    type JsglGrantPayload,
    type JsglPermPayload,
    type JsglRow
  } from '@/api/xtgl/yhpz/jsglapi'
  import { formatMenuTitle } from '@/utils/router'

  interface Props {
    modelValue: boolean
    roleData?: JsglRow
  }

  interface Emits {
    (e: 'update:modelValue', value: boolean): void
    (e: 'success'): void
  }

  interface TreeNode {
    nodeKey: string
    id?: number
    name?: string
    label?: string
    meta?: Record<string, any>
    isPerm?: boolean
    permType?: 'button' | 'module'
    menuId?: number
    authMark?: string
    moduleKey?: string
    children?: TreeNode[]
    [key: string]: any
  }

  const props = withDefaults(defineProps<Props>(), {
    modelValue: false,
    roleData: undefined
  })

  const emit = defineEmits<Emits>()

  const treeRef = ref()
  const loading = ref(false)
  const expandAll = ref(true)
  const selectAll = ref(false)
  const menus = ref<any[]>([])

  const visible = computed({
    get: () => props.modelValue,
    set: (value) => emit('update:modelValue', value)
  })

  const getRoleId = (): number => {
    const role = props.roleData as Record<string, any> | undefined
    return Number(role?.roleId ?? role?.id ?? 0)
  }

  const pickButtons = (meta?: Record<string, any>): Array<Record<string, any>> => {
    if (!meta || typeof meta !== 'object') return []
    if (meta.permission && Array.isArray(meta.permission.buttons)) {
      return meta.permission.buttons
    }
    return Array.isArray(meta.authList) ? meta.authList : []
  }

  const pickModules = (meta?: Record<string, any>): Array<Record<string, any>> => {
    if (!meta || typeof meta !== 'object') return []
    if (meta.permission && Array.isArray(meta.permission.modules)) {
      return meta.permission.modules
    }
    return Array.isArray(meta.moduleList) ? meta.moduleList : []
  }

  const treeData = computed<TreeNode[]>(() => {
    const loop = (row: any): TreeNode => {
      const menuId = Number(row.id || 0)
      const children: TreeNode[] = Array.isArray(row.children)
        ? row.children.map((item: any) => loop(item))
        : []

      const btnList = pickButtons(row.meta)
      const modList = pickModules(row.meta)

      if (menuId > 0) {
        btnList.forEach((item) => {
          const authMark = String(item?.authMark || '').trim()
          if (!authMark) return
          children.push({
            nodeKey: `perm:button:${menuId}:${authMark}`,
            label: `[按钮] ${item?.title || authMark}`,
            isPerm: true,
            permType: 'button',
            menuId,
            authMark
          })
        })

        modList.forEach((item) => {
          const moduleKey = String(item?.moduleKey || item?.authMark || '').trim()
          if (!moduleKey) return
          children.push({
            nodeKey: `perm:module:${menuId}:${moduleKey}`,
            label: `[模块] ${item?.title || moduleKey}`,
            isPerm: true,
            permType: 'module',
            menuId,
            moduleKey
          })
        })
      }

      return {
        ...row,
        nodeKey: `menu:${menuId}`,
        children
      }
    }

    return (menus.value || []).map((item) => loop(item))
  })

  const treeProps = {
    children: 'children',
    label: (data: any) => formatMenuTitle(data.meta?.title) || data.label || data.name || ''
  }

  const getAllNodeKeys = (rows: TreeNode[]): string[] => {
    const keys: string[] = []
    const travel = (list: TreeNode[]) => {
      list.forEach((item) => {
        keys.push(item.nodeKey)
        if (item.children?.length) {
          travel(item.children)
        }
      })
    }
    travel(rows)
    return keys
  }

  const syncSelectAll = () => {
    const tree = treeRef.value
    if (!tree) return

    const checked = tree.getCheckedKeys() as string[]
    const all = getAllNodeKeys(treeData.value)
    selectAll.value = checked.length > 0 && checked.length === all.length
  }

  const setCheckedFromPerm = async (perm: JsglPermPayload) => {
    await nextTick()
    const tree = treeRef.value
    if (!tree) return

    const keys: string[] = []
    ;(perm.menuIds || []).forEach((menuId) => {
      const id = Number(menuId)
      if (id > 0) keys.push(`menu:${id}`)
    })
    ;(perm.authList || []).forEach((item) => {
      const menuId = Number(item?.menuId || 0)
      const grantType = String(item?.grantType || 'button')
        .trim()
        .toLowerCase()
      const authMark = String(item?.authMark || '').trim()
      if (menuId > 0 && authMark && (grantType === 'button' || grantType === 'module')) {
        keys.push(`perm:${grantType}:${menuId}:${authMark}`)
      }
    })

    tree.setCheckedKeys(Array.from(new Set(keys)))
    syncSelectAll()
  }

  const initData = async () => {
    const roleId = getRoleId()
    if (!roleId) {
      ElMessage.error('角色ID不存在，无法配置权限')
      return
    }

    loading.value = true
    try {
      const [menuTree, perm] = await Promise.all([fetchJsglMenus(), fetchJsglPerm(roleId)])
      menus.value = Array.isArray(menuTree) ? menuTree : []
      await setCheckedFromPerm(perm)
    } catch (error) {
      console.error('init role permission failed:', error)
      ElMessage.error('加载角色权限失败')
    } finally {
      loading.value = false
    }
  }

  watch(
    () => props.modelValue,
    (value) => {
      if (value) {
        initData()
      }
    }
  )

  const handleClose = () => {
    visible.value = false
    treeRef.value?.setCheckedKeys([])
    selectAll.value = false
  }

  const handleSave = async () => {
    const roleId = getRoleId()
    if (!roleId) {
      ElMessage.error('角色ID不存在，无法保存权限')
      return
    }

    const tree = treeRef.value
    if (!tree) return

    const checkedKeys = tree.getCheckedKeys() as string[]
    const halfCheckedKeys = tree.getHalfCheckedKeys() as string[]

    const menuSet = new Set<number>()
    const grantMap = new Map<string, JsglGrantPayload>()

    ;[...checkedKeys, ...halfCheckedKeys].forEach((key) => {
      if (!key.startsWith('menu:')) return
      const menuId = Number(key.split(':')[1] || 0)
      if (menuId > 0) {
        menuSet.add(menuId)
      }
    })

    checkedKeys.forEach((key) => {
      let grantType = ''
      let menuId = 0
      let authMark = ''

      if (key.startsWith('perm:')) {
        const parts = key.split(':')
        grantType = String(parts[1] || '')
          .trim()
          .toLowerCase()
        menuId = Number(parts[2] || 0)
        authMark = String(parts[3] || '').trim()
      } else if (key.startsWith('auth:')) {
        // 兼容旧版节点键格式
        const parts = key.split(':')
        grantType = 'button'
        menuId = Number(parts[1] || 0)
        authMark = String(parts[2] || '').trim()
      } else {
        return
      }

      if (!menuId || !authMark) return
      if (grantType !== 'button' && grantType !== 'module') return

      menuSet.add(menuId)
      const mapKey = `${menuId}:${grantType}:${authMark}`
      if (grantMap.has(mapKey)) return
      grantMap.set(mapKey, { menuId, grantType, authMark })
    })

    loading.value = true
    try {
      await saveJsglPerm(roleId, {
        menuIds: Array.from(menuSet),
        authList: Array.from(grantMap.values())
      })
      ElMessage.success('权限保存成功')
      emit('success')
      handleClose()
    } catch (error) {
      console.error('save role permission failed:', error)
      ElMessage.error('权限保存失败')
    } finally {
      loading.value = false
    }
  }

  const toggleExpandAll = () => {
    const tree = treeRef.value
    if (!tree) return

    const nodes = tree.store.nodesMap
    Object.values(nodes).forEach((node: any) => {
      node.expanded = !expandAll.value
    })
    expandAll.value = !expandAll.value
  }

  const toggleSelectAll = () => {
    const tree = treeRef.value
    if (!tree) return

    if (!selectAll.value) {
      tree.setCheckedKeys(getAllNodeKeys(treeData.value))
      selectAll.value = true
    } else {
      tree.setCheckedKeys([])
      selectAll.value = false
    }
  }

  const handleTreeCheck = () => {
    syncSelectAll()
  }
</script>

<style scoped>
  .node-row {
    display: flex;
    align-items: center;
  }
</style>
