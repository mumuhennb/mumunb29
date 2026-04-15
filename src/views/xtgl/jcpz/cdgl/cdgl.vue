<template>
  <div class="menu-page art-full-height">
    <ArtSearchBar
      sanitizeOnSearch
      v-model="formFilters"
      :items="formItems"
      :showExpand="false"
      @reset="handleReset"
      @search="handleSearch"
    />

    <ElCard class="art-table-card" shadow="never">
      <ArtTableHeader
        :showZebra="false"
        :loading="loading"
        v-model:columns="columnChecks"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElButton v-auth="'add'" :icon="Plus" @click="handleAddMenu" v-ripple>
            新增菜单
          </ElButton>
          <ElButton :icon="isExpanded ? Fold : Expand" @click="toggleExpand" v-ripple>
            {{ isExpanded ? '收起' : '展开' }}
          </ElButton>
        </template>
      </ArtTableHeader>

      <ArtTable
        ref="tableRef"
        :row-key="getRowKey"
        :loading="loading"
        :columns="columns"
        :data="filteredTableData"
        :stripe="false"
        :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
        :default-expand-all="false"
      />

      <MenuDialog
        v-model:visible="dialogVisible"
        :type="dialogType"
        :editData="editData"
        :lockType="lockMenuType"
        :default-pid="defaultParentId"
        :parent-options="dialogParentOptions"
        :role-options="roleOptions"
        @submit="handleSubmit"
      />
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { formatMenuTitle } from '@/utils/router'
  import ArtButtonMore, { type ButtonMoreItem } from '@/components/core/forms/art-button-more/index.vue'
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import { useTableColumns } from '@/hooks/core/useTableColumns'
  import type { AppRouteRecord, RouteMeta } from '@/types/router'
  import MenuDialog from './modules/menu-dialog.vue'
  import {
    fetchCreateMenu,
    fetchCreateMenuAuth,
    fetchCreateMenuModule,
    fetchDeleteMenu,
    fetchDeleteMenuAuth,
    fetchDeleteMenuModule,
    fetchGetMenuList,
    fetchUpdateMenu,
    fetchUpdateMenuAuth,
    fetchUpdateMenuModule,
    type MenuAuthPayload,
    type MenuModulePayload,
    type MenuSavePayload
  } from '@/api/xtgl/jcpz/cdglapi'
  import { fetchGetRoleList } from '@/api/system-manage'
  import { Expand, Fold, Plus } from '@element-plus/icons-vue'
  import { ElTag, ElMessageBox, ElMessage } from 'element-plus'

  defineOptions({ name: 'Cdgl' })

  type DialogType = 'menu' | 'button' | 'module'
  type PermissionType = 'button' | 'module'
  type PermissionMode = 'none' | 'custom'
  type MenuMoreAction = 'add-button' | 'add-module' | 'copy' | 'move-up' | 'move-down'

  interface PermissionButton {
    title: string
    authMark: string
    sort: number
    status: number
  }

  interface PermissionModule {
    title: string
    moduleKey: string
    sort: number
    status: number
  }

  type MenuMeta = Partial<Omit<RouteMeta, 'authList' | 'permission'>> & {
    authList?: Array<{ title?: string; authMark?: string; authSort?: number; sort?: number; status?: number }>
    moduleList?: Array<{
      title?: string
      moduleKey?: string
      authMark?: string
      authSort?: number
      sort?: number
      status?: number
    }>
    permission?: {
      buttons?: Array<{ title?: string; authMark?: string; authSort?: number; sort?: number; status?: number }>
      modules?: Array<{
        title?: string
        moduleKey?: string
        authMark?: string
        authSort?: number
        sort?: number
        status?: number
      }>
    }
    isPermissionItem?: boolean
    permissionType?: PermissionType
    parentId?: number
    authMark?: string
    moduleKey?: string
    permissionSort?: number
    permissionStatus?: number
  }

  type MenuRow = AppRouteRecord & {
    id?: number
    pid?: number
    type?: string
    sort?: number
    status?: number
    authCode?: string
    permissionMode?: string
    meta?: MenuMeta
  }

  interface MenuFormData {
    menuType?: 'catalog' | 'menu' | 'button' | 'module'
    id?: number
    pid?: number
    name?: string
    path?: string
    label?: string
    component?: string
    icon?: string
    roles?: string[]
    sort?: number
    isEnable?: boolean
    keepAlive?: boolean
    isHide?: boolean
    isHideTab?: boolean
    link?: string
    isIframe?: boolean
    showBadge?: boolean
    showTextBadge?: string
    fixedTab?: boolean
    activePath?: string
    isFullPage?: boolean
    authName?: string
    authLabel?: string
    authSort?: number
    moduleName?: string
    moduleLabel?: string
    moduleSort?: number
  }

  interface SelectOption {
    label: string
    value: string
  }

  interface ParentMenuOption {
    label: string
    value: number
    disabled?: boolean
    children?: ParentMenuOption[]
  }

  const loading = ref(false)
  const isExpanded = ref(false)
  const tableRef = ref()

  const dialogVisible = ref(false)
  const dialogType = ref<DialogType>('menu')
  const editData = ref<MenuRow | Record<string, any> | null>(null)
  const defaultParentId = ref(0)
  const lockMenuType = ref(false)
  const roleOptions = ref<SelectOption[]>([])
  const roleOptionsLoaded = ref(false)
  const roleOptionsLoading = ref(false)

  const permissionContext = reactive({
    menuId: 0,
    oldMark: '',
    type: 'button' as PermissionType,
    isEdit: false
  })

  const initialSearchState = {
    name: '',
    route: '',
    permissionMode: ''
  }

  const formFilters = reactive({ ...initialSearchState })
  const appliedFilters = reactive({ ...initialSearchState })

  const formItems = computed(() => [
    {
      label: '菜单名称',
      key: 'name',
      type: 'input',
      props: { clearable: true }
    },
    {
      label: '路由地址',
      key: 'route',
      type: 'input',
      props: { clearable: true }
    },
    {
      label: '权限模式',
      key: 'permissionMode',
      type: 'select',
      props: {
        clearable: true,
        options: [
          { label: '全部', value: '' },
          { label: 'none（仅菜单可见）', value: 'none' },
          { label: 'custom（含按钮/模块）', value: 'custom' }
        ]
      }
    }
  ])

  onMounted(() => {
    void getMenuList()
  })

  const getMenuList = async (): Promise<void> => {
    loading.value = true
    try {
      const list = await fetchGetMenuList({ includeDisabled: true })
      tableData.value = Array.isArray(list) ? (list as MenuRow[]) : []
      permissionTableData.value = convertPermissionToChildren(tableData.value)
    } catch (error: any) {
      ElMessage.error(error?.message || '菜单数据加载失败')
    } finally {
      loading.value = false
    }
  }

  const loadRoleOptions = async (): Promise<void> => {
    if (roleOptionsLoaded.value || roleOptionsLoading.value) return
    roleOptionsLoading.value = true
    try {
      const pageSize = 200
      let current = 1
      let total = 0
      const roleMap = new Map<string, string>()

      do {
        const rolePage = await fetchGetRoleList({ current, size: pageSize })
        const records = rolePage.records || []
        total = Number(rolePage.total || 0)

        records.forEach((item) => {
          const roleCode = String(item.roleCode || '').trim()
          if (!roleCode) return
          const roleName = String(item.roleName || roleCode).trim()
          roleMap.set(roleCode, `${roleName} (${roleCode})`)
        })

        current += 1
      } while ((current - 1) * pageSize < total)

      roleOptions.value = Array.from(roleMap.entries())
        .map(([value, label]) => ({ value, label }))
        .sort((a, b) => a.value.localeCompare(b.value))
      roleOptionsLoaded.value = true
    } catch {
      roleOptions.value = []
    } finally {
      roleOptionsLoading.value = false
    }
  }

  const asPositiveNumber = (value: unknown, defaultValue = 1): number => {
    const num = Number(value)
    if (!Number.isFinite(num) || num <= 0) return defaultValue
    return num
  }

  const normalizeButtons = (meta?: MenuMeta): PermissionButton[] => {
    const source = Array.isArray(meta?.permission?.buttons)
      ? meta?.permission?.buttons
      : Array.isArray(meta?.authList)
        ? meta?.authList
        : []

    const dedup = new Map<string, PermissionButton>()
    source.forEach((item, index) => {
      const authMark = String(item?.authMark || '').trim()
      if (!authMark) return

      const status = Number(item?.status ?? 1)
      if (status !== 1) return

      if (dedup.has(authMark)) return
      dedup.set(authMark, {
        title: String(item?.title || authMark).trim() || authMark,
        authMark,
        sort: asPositiveNumber(item?.sort ?? item?.authSort, index + 1),
        status: 1
      })
    })

    return Array.from(dedup.values()).sort((a, b) => a.sort - b.sort)
  }

  const normalizeModules = (meta?: MenuMeta): PermissionModule[] => {
    const source = Array.isArray(meta?.permission?.modules)
      ? meta?.permission?.modules
      : Array.isArray(meta?.moduleList)
        ? meta?.moduleList
        : []

    const dedup = new Map<string, PermissionModule>()
    source.forEach((item, index) => {
      const moduleKey = String(item?.moduleKey || item?.authMark || '').trim()
      if (!moduleKey) return

      const status = Number(item?.status ?? 1)
      if (status !== 1) return

      if (dedup.has(moduleKey)) return
      dedup.set(moduleKey, {
        title: String(item?.title || moduleKey).trim() || moduleKey,
        moduleKey,
        sort: asPositiveNumber(item?.sort ?? item?.authSort, index + 1),
        status: 1
      })
    })

    return Array.from(dedup.values()).sort((a, b) => a.sort - b.sort)
  }

  const resolvePermissionMode = (row: MenuRow): PermissionMode => {
    const mode = String(row.permissionMode || '').trim().toLowerCase()
    if (mode === 'custom' || mode === 'none') {
      return mode
    }

    const hasCustom =
      normalizeButtons(row.meta as MenuMeta | undefined).length > 0 ||
      normalizeModules(row.meta as MenuMeta | undefined).length > 0

    return hasCustom ? 'custom' : 'none'
  }

  const toLegacyAuthList = (buttons: PermissionButton[]) =>
    buttons.map((item) => ({
      title: item.title,
      authMark: item.authMark,
      authSort: item.sort,
      status: item.status
    }))

  const buildParentMenuOptions = (rows: MenuRow[], editingId = 0): ParentMenuOption[] => {
    const disabledIds = new Set<number>()

    const markDescendants = (node: MenuRow): void => {
      const nodeId = Number(node.id || 0)
      if (nodeId > 0) {
        disabledIds.add(nodeId)
      }
      ;((node.children || []) as MenuRow[]).forEach((child) => markDescendants(child))
    }

    const findAndMark = (nodes: MenuRow[]): boolean => {
      for (const node of nodes) {
        const nodeId = Number(node.id || 0)
        if (editingId > 0 && nodeId === editingId) {
          markDescendants(node)
          return true
        }
        if (findAndMark((node.children || []) as MenuRow[])) {
          return true
        }
      }
      return false
    }

    findAndMark(rows)

    const buildNode = (node: MenuRow): ParentMenuOption | null => {
      const id = Number(node.id || 0)
      if (!id || node.meta?.isPermissionItem) return null

      const children = ((node.children || []) as MenuRow[])
        .map((child) => buildNode(child))
        .filter((child): child is ParentMenuOption => !!child)

      return {
        value: id,
        label: formatMenuTitle(node.meta?.title || String(node.name || id)),
        disabled: disabledIds.has(id),
        children: children.length ? children : undefined
      }
    }

    const tree = rows
      .map((item) => buildNode(item))
      .filter((item): item is ParentMenuOption => !!item)

    return [{ label: '无（一级）', value: 0 }, ...tree]
  }

  const dialogParentOptions = computed<ParentMenuOption[]>(() => {
    const editingId = dialogType.value === 'menu' ? Number((editData.value as MenuRow)?.id || 0) : 0
    return buildParentMenuOptions(tableData.value, editingId)
  })

  const getMenuTypeTag = (row: MenuRow): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
    if (row.meta?.isPermissionItem) {
      return row.meta.permissionType === 'module' ? 'warning' : 'danger'
    }

    const menuType = String(row.type || '').toLowerCase()
    if (menuType === 'catalog') return 'info'
    if (menuType === 'embedded') return 'success'
    if (menuType === 'link') return 'warning'
    if (menuType === 'menu') return 'primary'
    if (row.meta?.link && row.meta?.isIframe) return 'success'
    if (row.meta?.link) return 'warning'
    return 'info'
  }

  const getMenuTypeText = (row: MenuRow): string => {
    if (row.meta?.isPermissionItem) {
      return row.meta.permissionType === 'module' ? '模块' : '按钮'
    }

    const menuType = String(row.type || '').toLowerCase()
    if (menuType === 'catalog') return '目录'
    if (menuType === 'embedded') return '内嵌'
    if (menuType === 'link') return '外链'
    if (menuType === 'menu') return '菜单'
    if (row.meta?.link && row.meta?.isIframe) return '内嵌'
    if (row.meta?.link) return '外链'
    return '未知'
  }

  const getPermissionSummary = (row: MenuRow): string => {
    if (row.meta?.isPermissionItem) {
      if (row.meta.permissionType === 'module') {
        return row.meta.moduleKey || ''
      }
      return row.meta.authMark || ''
    }

    const buttons = normalizeButtons(row.meta)
    const modules = normalizeModules(row.meta)
    if (buttons.length === 0 && modules.length === 0) {
      return '-'
    }
    return `按钮 ${buttons.length} / 模块 ${modules.length}`
  }

  const { columnChecks, columns } = useTableColumns(() => [
    {
      prop: 'meta.title',
      label: '菜单名称',
      minWidth: 160,
      formatter: (row: MenuRow) => formatMenuTitle(row.meta?.title || '')
    },
    {
      prop: 'type',
      label: '菜单类型',
      width: 90,
      formatter: (row: MenuRow) => h(ElTag, { type: getMenuTypeTag(row) }, () => getMenuTypeText(row))
    },
    {
      prop: 'path',
      label: '路由',
      minWidth: 180,
      formatter: (row: MenuRow) => {
        if (row.meta?.isPermissionItem) return ''
        return row.meta?.link || row.path || ''
      }
    },
    {
      prop: 'permission',
      label: '权限定义',
      minWidth: 145,
      formatter: (row: MenuRow) => getPermissionSummary(row)
    },
    {
      prop: 'permissionMode',
      label: '权限模式',
      width: 120,
      formatter: (row: MenuRow) => {
        if (row.meta?.isPermissionItem) return ''
        const mode = resolvePermissionMode(row)
        return h(ElTag, { type: mode === 'custom' ? 'success' : 'info' }, () => mode)
      }
    },
    {
      prop: 'status',
      label: '状态',
      width: 80,
      formatter: (row: MenuRow) => {
        const enabled = row.status === undefined ? true : row.status === 1
        return h(ElTag, { type: enabled ? 'success' : 'warning' }, () => (enabled ? '启用' : '禁用'))
      }
    },
    {
      prop: 'operation',
      label: '操作',
      width: 260,
      align: 'center',
      headerAlign: 'center',
      formatter: (row: MenuRow) => {
        const buttonStyle = {
          style: {
            display: 'flex',
            justifyContent: 'center',
            alignItems: 'center',
            flexWrap: 'nowrap',
            whiteSpace: 'nowrap'
          }
        }

        if (row.meta?.isPermissionItem) {
          return h('div', buttonStyle, [
            h(ArtButtonTable, {
              type: 'edit',
              onClick: () => handleEditPermission(row)
            }),
            h(ArtButtonTable, {
              type: 'delete',
              onClick: () => handleDeletePermission(row)
            })
          ])
        }

        const moveMeta = getMenuMoveMeta(row)
        const moreList: ButtonMoreItem[] = [
          {
            key: 'add-button',
            label: '新增按钮权限',
            icon: 'ri:add-circle-line'
          },
          {
            key: 'add-module',
            label: '新增模块权限',
            icon: 'ri:apps-2-add-line'
          },
          {
            key: 'copy',
            label: '复制菜单',
            icon: 'ri:file-copy-2-line'
          },
          {
            key: 'move-up',
            label: '上移',
            icon: 'ri:arrow-up-line',
            disabled: !moveMeta.canMoveUp
          },
          {
            key: 'move-down',
            label: '下移',
            icon: 'ri:arrow-down-line',
            disabled: !moveMeta.canMoveDown
          }
        ]

        return h('div', buttonStyle, [
          h(ArtButtonTable, {
            type: 'add',
            icon: 'ri:node-tree',
            onClick: () => handleAddChildMenu(row)
          }),
          h(ArtButtonTable, {
            type: 'edit',
            onClick: () => handleEditMenu(row)
          }),
          h(ArtButtonTable, {
            type: 'view',
            icon: row.status === 1 ? 'ri:pause-circle-line' : 'ri:play-circle-line',
            onClick: () => handleToggleMenuStatus(row)
          }),
          h(ArtButtonTable, {
            type: 'delete',
            onClick: () => handleDeleteMenu(row)
          }),
          h(ArtButtonMore, {
            list: moreList,
            onClick: (item: ButtonMoreItem) => handleMoreAction(item, row)
          })
        ])
      }
    }
  ])

  const tableData = ref<MenuRow[]>([])
  const permissionTableData = ref<MenuRow[]>([])

  function flattenMenuRows(rows: MenuRow[]): MenuRow[] {
    const out: MenuRow[] = []
    const walk = (items: MenuRow[]) => {
      items.forEach((item) => {
        out.push(item)
        if (item.children?.length) {
          walk(item.children as MenuRow[])
        }
      })
    }
    walk(rows)
    return out
  }

  function getOrderedSiblings(row: MenuRow): MenuRow[] {
    const pid = Number(row.pid || 0)
    const menus = flattenMenuRows(tableData.value).filter((item) => Number(item.id || 0) > 0)
    const siblings = menus.filter((item) => Number(item.pid || 0) === pid)
    return siblings.sort((a, b) => {
      const sortDiff = Number(a.sort || 0) - Number(b.sort || 0)
      if (sortDiff !== 0) return sortDiff
      return Number(a.id || 0) - Number(b.id || 0)
    })
  }

  function getMenuMoveMeta(row: MenuRow): { canMoveUp: boolean; canMoveDown: boolean; index: number; total: number } {
    const siblings = getOrderedSiblings(row)
    const id = Number(row.id || 0)
    const index = siblings.findIndex((item) => Number(item.id || 0) === id)
    if (index < 0) {
      return { canMoveUp: false, canMoveDown: false, index: -1, total: siblings.length }
    }
    return {
      canMoveUp: index > 0,
      canMoveDown: index < siblings.length - 1,
      index,
      total: siblings.length
    }
  }

  function buildUniqueValue(base: string, exists: Set<string>, suffix = '_copy'): string {
    const safeBase = base.trim() || 'menu'
    let candidate = `${safeBase}${suffix}`
    let idx = 2
    while (exists.has(candidate)) {
      candidate = `${safeBase}${suffix}${idx}`
      idx += 1
    }
    return candidate
  }

  const getRowKey = (rawRow: Record<string, any>): string => {
    const row = rawRow as MenuRow
    const id = Number(row.id || 0)
    if (id > 0) return String(id)

    const parentId = Number(row.meta?.parentId || 0)
    const permissionType = String(row.meta?.permissionType || '').trim()
    const key =
      permissionType === 'module'
        ? String(row.meta?.moduleKey || '').trim()
        : String(row.meta?.authMark || '').trim()

    if (row.meta?.isPermissionItem) {
      return `perm-${permissionType}-${parentId}-${key || String(row.name || '')}`
    }

    const path = String(row.path || '').trim()
    const name = String(row.name || '').trim()
    if (path || name) {
      return `${path}|${name}`
    }

    return `row-${Number(row.sort || 0)}-${String(row.meta?.title || '')}`
  }

  const handleReset = (): void => {
    Object.assign(formFilters, { ...initialSearchState })
    Object.assign(appliedFilters, { ...initialSearchState })
  }

  const handleSearch = (payload?: Partial<typeof initialSearchState>): void => {
    const source = payload || formFilters
    Object.assign(appliedFilters, {
      name: String(source.name || ''),
      route: String(source.route || ''),
      permissionMode: String(source.permissionMode || '')
    })
  }

  const handleRefresh = (): void => {
    void getMenuList()
  }

  let lastMenuReloadHintAt = 0
  const MENU_RELOAD_HINT_INTERVAL = 2000

  const notifyMenuReloadRule = () => {
    const now = Date.now()
    if (now - lastMenuReloadHintAt < MENU_RELOAD_HINT_INTERVAL) {
      return
    }
    lastMenuReloadHintAt = now
    ElMessage.info('菜单与权限路由将在刷新浏览器或重新登录后重新加载生效')
  }

  const deepClone = <T,>(obj: T): T => {
    if (obj === null || typeof obj !== 'object') return obj
    if (obj instanceof Date) return new Date(obj) as T
    if (Array.isArray(obj)) return obj.map((item) => deepClone(item)) as T

    const cloned = {} as T
    for (const key in obj) {
      if (Object.prototype.hasOwnProperty.call(obj, key)) {
        cloned[key] = deepClone(obj[key])
      }
    }
    return cloned
  }

  const convertPermissionToChildren = (items: MenuRow[]): MenuRow[] => {
    return items.map((item) => {
      const clonedItem = deepClone(item)
      if (clonedItem.children?.length) {
        clonedItem.children = convertPermissionToChildren(clonedItem.children as MenuRow[])
      }

      if (!item.id || item.meta?.isPermissionItem) {
        return clonedItem
      }

      const buttons = normalizeButtons(item.meta)
      const modules = normalizeModules(item.meta)
      const baseKey = String(item.path ?? item.name ?? item.id ?? '')

      const buttonChildren: MenuRow[] = buttons.map((button, index) => ({
        path: `${baseKey}_button_${button.authMark}`,
        name: `${baseKey}_button_${button.authMark}`,
        sort: button.sort || index + 1,
        status: button.status,
        meta: {
          title: button.title,
          isPermissionItem: true,
          permissionType: 'button',
          parentId: item.id,
          authMark: button.authMark,
          permissionSort: button.sort,
          permissionStatus: button.status
        }
      }))

      const moduleChildren: MenuRow[] = modules.map((module, index) => ({
        path: `${baseKey}_module_${module.moduleKey}`,
        name: `${baseKey}_module_${module.moduleKey}`,
        sort: module.sort || index + 1,
        status: module.status,
        meta: {
          title: module.title,
          isPermissionItem: true,
          permissionType: 'module',
          parentId: item.id,
          moduleKey: module.moduleKey,
          permissionSort: module.sort,
          permissionStatus: module.status
        }
      }))

      const permissionChildren = [...buttonChildren, ...moduleChildren]
      if (permissionChildren.length > 0) {
        clonedItem.children = clonedItem.children?.length
          ? [...(clonedItem.children as MenuRow[]), ...permissionChildren]
          : permissionChildren
      }

      return clonedItem
    })
  }

  const searchMenu = (items: MenuRow[]): MenuRow[] => {
    const results: MenuRow[] = []

    const searchName = appliedFilters.name?.toLowerCase().trim() || ''
    const searchRoute = appliedFilters.route?.toLowerCase().trim() || ''
    const searchPermissionMode = appliedFilters.permissionMode?.toLowerCase().trim() || ''

    for (const item of items) {
      const isPermissionItem = !!item.meta?.isPermissionItem
      const menuTitle = formatMenuTitle(item.meta?.title || '').toLowerCase()
      const menuPath = (item.path || '').toLowerCase()

      const permissionKey = isPermissionItem
        ? String(
            item.meta?.permissionType === 'module' ? item.meta?.moduleKey || '' : item.meta?.authMark || ''
          )
            .toLowerCase()
            .trim()
        : ''

      const modeMatch =
        !searchPermissionMode || (isPermissionItem ? false : resolvePermissionMode(item) === searchPermissionMode)

      const nameMatch = !searchName || menuTitle.includes(searchName) || permissionKey.includes(searchName)
      const routeMatch = !searchRoute || menuPath.includes(searchRoute)

      if (item.children?.length) {
        const matchedChildren = searchMenu(item.children as MenuRow[])
        if (matchedChildren.length > 0) {
          const clonedItem = deepClone(item)
          clonedItem.children = matchedChildren
          results.push(clonedItem)
          continue
        }
      }

      if (nameMatch && routeMatch && modeMatch) {
        results.push(deepClone(item))
      }
    }

    return results
  }

  const hasSearchFilters = computed(
    () =>
      !!String(appliedFilters.name || '').trim() ||
      !!String(appliedFilters.route || '').trim() ||
      !!String(appliedFilters.permissionMode || '').trim()
  )

  const filteredTableData = computed(() => {
    if (!hasSearchFilters.value) {
      return permissionTableData.value
    }
    const searchedData = searchMenu(tableData.value)
    return convertPermissionToChildren(searchedData)
  })

  const resetPermissionContext = () => {
    permissionContext.menuId = 0
    permissionContext.oldMark = ''
    permissionContext.type = 'button'
    permissionContext.isEdit = false
  }

  const ensureRoleOptionsLoaded = async () => {
    if (roleOptionsLoaded.value) return
    await loadRoleOptions()
  }

  const handleAddMenu = async (): Promise<void> => {
    await ensureRoleOptionsLoaded()
    resetPermissionContext()
    dialogType.value = 'menu'
    defaultParentId.value = 0
    editData.value = null
    lockMenuType.value = false
    dialogVisible.value = true
  }

  const handleAddChildMenu = async (row: MenuRow): Promise<void> => {
    if (!row.id) {
      ElMessage.error('菜单ID不存在，无法新增子菜单')
      return
    }
    await ensureRoleOptionsLoaded()
    resetPermissionContext()
    dialogType.value = 'menu'
    defaultParentId.value = Number(row.id)
    editData.value = null
    lockMenuType.value = false
    dialogVisible.value = true
  }

  const startAddPermission = (row: MenuRow, type: PermissionType) => {
    if (!row.id) {
      ElMessage.error('菜单ID不存在，无法新增权限')
      return
    }

    permissionContext.menuId = row.id
    permissionContext.oldMark = ''
    permissionContext.type = type
    permissionContext.isEdit = false

    dialogType.value = type
    defaultParentId.value = Number(row.id || 0)
    editData.value = null
    lockMenuType.value = true
    dialogVisible.value = true
  }

  const handleAddAuth = (row: MenuRow): void => {
    startAddPermission(row, 'button')
  }

  const handleAddModule = (row: MenuRow): void => {
    startAddPermission(row, 'module')
  }

  const handleEditMenu = async (row: MenuRow): Promise<void> => {
    await ensureRoleOptionsLoaded()
    resetPermissionContext()
    dialogType.value = 'menu'
    defaultParentId.value = Number(row.pid || 0)
    editData.value = row
    lockMenuType.value = false
    dialogVisible.value = true
  }

  const handleEditPermission = (row: MenuRow): void => {
    const parentId = Number(row.meta?.parentId || 0)
    const permissionType = (row.meta?.permissionType || 'button') as PermissionType
    const mark = String(
      permissionType === 'module' ? row.meta?.moduleKey || '' : row.meta?.authMark || ''
    ).trim()

    if (!parentId || !mark) {
      ElMessage.error('权限数据不完整，无法编辑')
      return
    }

    permissionContext.menuId = parentId
    permissionContext.oldMark = mark
    permissionContext.type = permissionType
    permissionContext.isEdit = true

    dialogType.value = permissionType
    defaultParentId.value = parentId
    if (permissionType === 'module') {
      editData.value = {
        title: row.meta?.title,
        moduleKey: mark,
        sort: row.meta?.permissionSort || row.sort || 1
      }
    } else {
      editData.value = {
        title: row.meta?.title,
        authMark: mark,
        sort: row.meta?.permissionSort || row.sort || 1
      }
    }

    lockMenuType.value = true
    dialogVisible.value = true
  }

  const normalizeRouteValue = (value?: string): string => {
    if (!value) return ''
    return value
      .trim()
      .replace(/\\/g, '/')
      .replace(/\/{2,}/g, '/')
  }

  const normalizeRoleCodes = (roles?: string[]): string[] => {
    if (!Array.isArray(roles)) return []

    const dedup = new Set<string>()
    roles.forEach((item) => {
      const code = String(item || '').trim()
      if (!code) return
      dedup.add(code)
    })
    return Array.from(dedup)
  }

  const normalizeActivePath = (value?: string): string => {
    const normalized = normalizeRouteValue(value || '')
    if (!normalized) return ''
    return toAbsolutePath(normalized)
  }

  const toAbsolutePath = (value: string): string => {
    if (!value) return ''
    return value.startsWith('/') ? value : `/${value}`
  }

  const shouldInferMenuComponent = (path: string): boolean => {
    if (!path) return false
    if (path.includes(':')) return false
    if (path.startsWith('http://') || path.startsWith('https://')) return false
    return true
  }

  const buildMenuPayload = (formData: MenuFormData, previousMeta?: MenuMeta): MenuSavePayload => {
    const menuType = formData.menuType === 'catalog' ? 'catalog' : 'menu'
    const pid = Number.isFinite(Number(formData.pid)) ? Number(formData.pid) : 0
    const menuName = (formData.name || '').trim()
    const path = normalizeRouteValue(formData.path || '')
    const rawComponent = normalizeRouteValue(formData.component || '')
    const component =
      menuType === 'catalog'
        ? pid === 0
          ? rawComponent || '/index/index'
          : rawComponent === '/index/index'
            ? ''
            : rawComponent
        : rawComponent || (shouldInferMenuComponent(path) ? toAbsolutePath(path) : '')

    const code =
      (formData.label || '').trim() || path.replace(/[/:-]/g, '_') || `menu_${Date.now()}`

    const preservedButtons = normalizeButtons(previousMeta)
    const preservedModules = normalizeModules(previousMeta)
    const link = String(formData.link || '').trim()
    const isIframe = !!formData.isIframe

    if (isIframe && !link) {
      throw new Error('开启“是否内嵌”时，请填写外部链接')
    }

    const meta: Record<string, any> = {
      title: menuName,
      icon: String(formData.icon || '').trim(),
      keepAlive: !!formData.keepAlive,
      isHide: !!formData.isHide,
      isHideTab: !!formData.isHideTab,
      link,
      isIframe,
      showBadge: !!formData.showBadge,
      showTextBadge: String(formData.showTextBadge || '').trim(),
      fixedTab: !!formData.fixedTab,
      activePath: normalizeActivePath(formData.activePath),
      roles: normalizeRoleCodes(formData.roles),
      isFullPage: !!formData.isFullPage,
      isEnable: formData.isEnable !== false,
      permission: {
        buttons: preservedButtons,
        modules: preservedModules
      },
      authList: toLegacyAuthList(preservedButtons),
      moduleList: preservedModules
    }

    const permissionMode: PermissionMode =
      preservedButtons.length > 0 || preservedModules.length > 0 ? 'custom' : 'none'

    return {
      pid,
      name: code,
      type: menuType,
      path,
      component,
      redirect: '',
      authCode: '',
      status: formData.isEnable === false ? 0 : 1,
      sort: Number(formData.sort || 1),
      meta,
      permissionMode
    }
  }

  const handleSubmit = async (formData: MenuFormData): Promise<void> => {
    loading.value = true
    try {
      const submitType = (formData.menuType || dialogType.value) as DialogType

      if (submitType === 'button') {
        if (!permissionContext.menuId) {
          throw new Error('缺少父级菜单ID')
        }

        const payload: MenuAuthPayload = {
          authMark: (formData.authLabel || '').trim(),
          authName: (formData.authName || '').trim(),
          authSort: Number(formData.authSort || 1),
          status: 1
        }

        if (!payload.authMark || !payload.authName) {
          throw new Error('按钮名称和标识不能为空')
        }

        if (permissionContext.isEdit && permissionContext.oldMark) {
          await fetchUpdateMenuAuth(permissionContext.menuId, permissionContext.oldMark, payload)
          ElMessage.success('按钮权限更新成功')
          notifyMenuReloadRule()
        } else {
          await fetchCreateMenuAuth(permissionContext.menuId, payload)
          ElMessage.success('按钮权限新增成功')
          notifyMenuReloadRule()
        }
      } else if (submitType === 'module') {
        if (!permissionContext.menuId) {
          throw new Error('缺少父级菜单ID')
        }

        const payload: MenuModulePayload = {
          moduleKey: (formData.moduleLabel || '').trim(),
          moduleName: (formData.moduleName || '').trim(),
          moduleSort: Number(formData.moduleSort || 1),
          status: 1
        }

        if (!payload.moduleKey || !payload.moduleName) {
          throw new Error('模块名称和标识不能为空')
        }

        if (permissionContext.isEdit && permissionContext.oldMark) {
          await fetchUpdateMenuModule(permissionContext.menuId, permissionContext.oldMark, payload)
          ElMessage.success('模块权限更新成功')
          notifyMenuReloadRule()
        } else {
          await fetchCreateMenuModule(permissionContext.menuId, payload)
          ElMessage.success('模块权限新增成功')
          notifyMenuReloadRule()
        }
      } else {
        const previousMeta =
          formData.id && Number(formData.id) > 0 ? ((editData.value as MenuRow)?.meta as MenuMeta) : undefined
        const payload = buildMenuPayload(formData, previousMeta)

        if (!payload.meta?.title) {
          throw new Error('菜单名称不能为空')
        }

        if (formData.id && Number(formData.id) > 0) {
          await fetchUpdateMenu(Number(formData.id), payload)
          ElMessage.success('菜单更新成功')
          notifyMenuReloadRule()
        } else {
          await fetchCreateMenu(payload)
          ElMessage.success('菜单新增成功')
          notifyMenuReloadRule()
        }
      }

      dialogVisible.value = false
      defaultParentId.value = 0
      resetPermissionContext()
      await getMenuList()
    } catch (error: any) {
      ElMessage.error(error?.message || '保存失败')
    } finally {
      loading.value = false
    }
  }

  const handleToggleMenuStatus = async (row: MenuRow): Promise<void> => {
    if (!row.id) {
      ElMessage.error('菜单ID不存在，无法更新状态')
      return
    }

    const nextStatus = row.status === 1 ? 0 : 1
    const nextMeta = deepClone((row.meta || {}) as Record<string, any>)
    nextMeta.isEnable = nextStatus === 1

    try {
      await fetchUpdateMenu(row.id, {
        status: nextStatus,
        meta: nextMeta
      })
      ElMessage.success(nextStatus === 1 ? '菜单已启用' : '菜单已禁用')
      notifyMenuReloadRule()
      await getMenuList()
    } catch {
      ElMessage.error('状态更新失败')
    }
  }

  const handleCopyMenu = async (row: MenuRow): Promise<void> => {
    if (!row.id) {
      ElMessage.error('菜单ID不存在，无法复制')
      return
    }

    const siblings = getOrderedSiblings(row)
    const nameSet = new Set(siblings.map((item) => String(item.name || '').trim()))
    const pathSet = new Set(siblings.map((item) => normalizeRouteValue(String(item.path || ''))))

    const oldName = String(row.name || '').trim() || 'menu'
    const oldPath = normalizeRouteValue(String(row.path || ''))
    const copyName = buildUniqueValue(oldName, nameSet, '_copy')
    const copyPath = buildUniqueValue(oldPath || oldName, pathSet, '_copy')

    const nextMeta = deepClone((row.meta || {}) as Record<string, any>)
    const sourceTitle = formatMenuTitle(String(nextMeta.title || row.name || '菜单'))
    nextMeta.title = `${sourceTitle}（副本）`
    nextMeta.isEnable = row.status !== 0

    const payload: MenuSavePayload = {
      pid: Number(row.pid || 0),
      name: copyName,
      type: String(row.type || 'menu'),
      path: copyPath,
      component: String(row.component || ''),
      redirect: String(row.redirect || ''),
      authCode: String(row.authCode || ''),
      status: row.status === 0 ? 0 : 1,
      sort: Number(row.sort || 0) + 1,
      meta: nextMeta,
      permissionMode: resolvePermissionMode(row)
    }

    try {
      await fetchCreateMenu(payload)
      ElMessage.success('菜单复制成功')
      notifyMenuReloadRule()
      await getMenuList()
    } catch {
      ElMessage.error('菜单复制失败')
    }
  }

  const handleMoveMenu = async (row: MenuRow, direction: 'up' | 'down'): Promise<void> => {
    if (!row.id) {
      ElMessage.error('菜单ID不存在，无法排序')
      return
    }

    const siblings = getOrderedSiblings(row)
    const currentId = Number(row.id)
    const currentIndex = siblings.findIndex((item) => Number(item.id || 0) === currentId)
    if (currentIndex < 0) {
      ElMessage.error('未找到同级菜单，无法排序')
      return
    }

    const targetIndex = direction === 'up' ? currentIndex - 1 : currentIndex + 1
    if (targetIndex < 0 || targetIndex >= siblings.length) {
      ElMessage.info(direction === 'up' ? '已经是第一个菜单' : '已经是最后一个菜单')
      return
    }

    const reordered = [...siblings]
    ;[reordered[currentIndex], reordered[targetIndex]] = [reordered[targetIndex], reordered[currentIndex]]

    try {
      await Promise.all(
        reordered
          .filter((item) => Number(item.id || 0) > 0)
          .map((item, index) =>
            fetchUpdateMenu(Number(item.id), {
              sort: (index + 1) * 10
            })
          )
      )
      ElMessage.success(direction === 'up' ? '已上移' : '已下移')
      notifyMenuReloadRule()
      await getMenuList()
    } catch {
      ElMessage.error('排序更新失败')
    }
  }

  const handleMoreAction = (item: ButtonMoreItem, row: MenuRow): void => {
    const action = String(item.key || '') as MenuMoreAction
    switch (action) {
      case 'add-button':
        handleAddAuth(row)
        break
      case 'add-module':
        handleAddModule(row)
        break
      case 'copy':
        void handleCopyMenu(row)
        break
      case 'move-up':
        void handleMoveMenu(row, 'up')
        break
      case 'move-down':
        void handleMoveMenu(row, 'down')
        break
      default:
        break
    }
  }

  const handleDeleteMenu = async (row: MenuRow): Promise<void> => {
    if (!row.id) {
      ElMessage.error('菜单ID不存在，无法删除')
      return
    }

    try {
      await ElMessageBox.confirm('确定要删除该菜单吗？删除后不可恢复', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      await fetchDeleteMenu(row.id)
      ElMessage.success('删除成功')
      notifyMenuReloadRule()
      await getMenuList()
    } catch (error) {
      if (error !== 'cancel' && error !== 'close') {
        ElMessage.error('删除失败')
      }
    }
  }

  const handleDeletePermission = async (row: MenuRow): Promise<void> => {
    const parentId = Number(row.meta?.parentId || 0)
    const permissionType = (row.meta?.permissionType || 'button') as PermissionType
    const mark = String(
      permissionType === 'module' ? row.meta?.moduleKey || '' : row.meta?.authMark || ''
    ).trim()

    if (!parentId || !mark) {
      ElMessage.error('权限数据不完整，无法删除')
      return
    }

    try {
      await ElMessageBox.confirm('确定要删除该权限吗？删除后不可恢复', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })

      if (permissionType === 'module') {
        await fetchDeleteMenuModule(parentId, mark)
      } else {
        await fetchDeleteMenuAuth(parentId, mark)
      }

      ElMessage.success('删除成功')
      notifyMenuReloadRule()
      await getMenuList()
    } catch (error) {
      if (error !== 'cancel' && error !== 'close') {
        ElMessage.error('删除失败')
      }
    }
  }

  const toggleExpand = (): void => {
    isExpanded.value = !isExpanded.value
    nextTick(() => {
      if (!tableRef.value?.elTableRef || !filteredTableData.value) return

      const processRows = (rows: MenuRow[]) => {
        rows.forEach((row) => {
          if (row.children?.length) {
            tableRef.value.elTableRef.toggleRowExpansion(row, isExpanded.value)
            processRows(row.children as MenuRow[])
          }
        })
      }

      processRows(filteredTableData.value as MenuRow[])
    })
  }
</script>
