<template>
  <ElDialog
    :title="dialogTitle"
    :model-value="visible"
    @update:model-value="handleCancel"
    width="860px"
    align-center
    class="menu-dialog"
    @closed="handleClosed"
  >
    <ArtForm
      ref="formRef"
      v-model="form"
      :items="formItems"
      :rules="rules"
      :span="width > 640 ? 12 : 24"
      :gutter="20"
      label-width="100px"
      :show-reset="false"
      :show-submit="false"
    >
      <template #menuType>
        <ElRadioGroup v-model="form.menuType" :disabled="disableMenuType">
          <ElRadioButton label="catalog">目录</ElRadioButton>
          <ElRadioButton label="menu">菜单</ElRadioButton>
          <ElRadioButton v-if="showPermissionTypeOption" label="button">按钮</ElRadioButton>
          <ElRadioButton v-if="showPermissionTypeOption" label="module">模块</ElRadioButton>
        </ElRadioGroup>
      </template>

      <template #icon>
        <div class="flex items-center gap-2 w-full">
          <ElSelect
            v-model="form.icon"
            class="w-full"
            clearable
            filterable
            allow-create
            default-first-option
            placeholder="选择或输入图标，如 ri:menu-line"
          >
            <ElOption v-for="icon in quickIconOptions" :key="icon" :label="icon" :value="icon">
              <div class="flex items-center gap-2">
                <ArtSvgIcon :icon="icon" class="text-base" />
                <span>{{ icon }}</span>
              </div>
            </ElOption>
          </ElSelect>

          <ElPopover v-model:visible="iconPickerVisible" placement="bottom-end" :width="540" trigger="click">
            <template #reference>
              <ElButton>选图标</ElButton>
            </template>
            <div class="icon-picker-panel">
              <div class="icon-picker-toolbar">
                <ElInput
                  v-model="iconKeyword"
                  clearable
                  placeholder="搜索图标，例如 menu / user / line"
                />
                <ElSelect v-model="iconCategory" class="icon-picker-category">
                  <ElOption label="全部" value="all" />
                  <ElOption label="Remix Icon" value="ri" />
                  <ElOption label="Line MD" value="line-md" />
                  <ElOption label="Spinners" value="svg-spinners" />
                </ElSelect>
              </div>
              <div class="icon-picker-grid">
                <ElTooltip
                  v-for="icon in filteredPickerIcons"
                  :key="icon"
                  :content="icon"
                  placement="top"
                  effect="dark"
                >
                  <button
                    type="button"
                    class="icon-picker-item"
                    :class="{ active: form.icon === icon }"
                    @click="selectIcon(icon)"
                  >
                    <ArtSvgIcon :icon="icon" class="text-lg" />
                  </button>
                </ElTooltip>
              </div>
              <div class="icon-picker-actions">
                <span class="text-xs text-g-500">共 {{ filteredPickerIcons.length }} 个图标</span>
                <ElButton text @click="clearIcon">清空</ElButton>
              </div>
            </div>
          </ElPopover>

          <div
            v-if="form.icon"
            class="size-8 flex items-center justify-center rounded border border-[var(--el-border-color)]"
          >
            <ArtSvgIcon :icon="form.icon" class="text-base" />
          </div>
        </div>
      </template>
    </ArtForm>

    <template #footer>
      <span class="dialog-footer">
        <ElButton @click="handleCancel">取消</ElButton>
        <ElButton type="primary" @click="handleSubmit">确定</ElButton>
      </span>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import type { FormRules } from 'element-plus'
  import type { AppRouteRecord } from '@/types/router'
  import type { FormItem } from '@/components/core/forms/art-form/index.vue'
  import ArtForm from '@/components/core/forms/art-form/index.vue'
  import { useWindowSize } from '@vueuse/core'
  import { formatMenuTitle } from '@/utils/router'

  const { width } = useWindowSize()

  type DialogType = 'catalog' | 'menu' | 'button' | 'module'

  interface MenuFormData {
    id: number
    pid: number
    name: string
    path: string
    label: string
    component: string
    icon: string
    isEnable: boolean
    sort: number
    keepAlive: boolean
    isHide: boolean
    isHideTab: boolean
    link: string
    isIframe: boolean
    showBadge: boolean
    showTextBadge: string
    fixedTab: boolean
    activePath: string
    roles: string[]
    isFullPage: boolean
    authName: string
    authLabel: string
    authSort: number
    moduleName: string
    moduleLabel: string
    moduleSort: number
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

  interface Props {
    visible: boolean
    editData?: AppRouteRecord | any
    type?: DialogType
    lockType?: boolean
    defaultPid?: number
    parentOptions?: ParentMenuOption[]
    roleOptions?: SelectOption[]
  }

  interface Emits {
    (e: 'update:visible', value: boolean): void
    (e: 'submit', data: MenuFormData & { menuType: DialogType }): void
  }

  const props = withDefaults(defineProps<Props>(), {
    visible: false,
    type: 'menu',
    lockType: false,
    defaultPid: 0,
    parentOptions: () => [],
    roleOptions: () => []
  })

  const emit = defineEmits<Emits>()

  const formRef = ref()
  const isEdit = ref(false)

  const createDefaultForm = (): MenuFormData & { menuType: DialogType } => ({
    menuType: 'menu',
    id: 0,
    pid: 0,
    name: '',
    path: '',
    label: '',
    component: '',
    icon: '',
    isEnable: true,
    sort: 1,
    keepAlive: true,
    isHide: false,
    isHideTab: false,
    link: '',
    isIframe: false,
    showBadge: false,
    showTextBadge: '',
    fixedTab: false,
    activePath: '',
    roles: [],
    isFullPage: false,
    authName: '',
    authLabel: '',
    authSort: 1,
    moduleName: '',
    moduleLabel: '',
    moduleSort: 1
  })

  const form = reactive<MenuFormData & { menuType: DialogType }>(createDefaultForm())

  const rules = reactive<FormRules>({
    name: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
    path: [{ required: true, message: '请输入路由地址', trigger: 'blur' }],
    label: [{ required: true, message: '请输入权限标识', trigger: 'blur' }],
    authName: [{ required: true, message: '请输入按钮名称', trigger: 'blur' }],
    authLabel: [{ required: true, message: '请输入按钮标识', trigger: 'blur' }],
    moduleName: [{ required: true, message: '请输入模块名称', trigger: 'blur' }],
    moduleLabel: [{ required: true, message: '请输入模块标识', trigger: 'blur' }]
  })

  const quickIconOptions = [
    'ri:menu-line',
    'ri:home-smile-2-line',
    'ri:settings-3-line',
    'ri:user-3-line',
    'ri:user-settings-line',
    'ri:book-2-line',
    'ri:apps-2-line',
    'ri:dashboard-line',
    'ri:price-tag-3-line',
    'ri:file-list-3-line',
    'ri:table-3',
    'ri:bar-chart-box-line',
    'ri:notification-3-line',
    'ri:shield-check-line',
    'ri:tools-line',
    'ri:shopping-cart-2-line'
  ]

  const pickerIconGroups = {
    ri: [
      'ri:menu-line',
      'ri:home-smile-2-line',
      'ri:settings-3-line',
      'ri:user-3-line',
      'ri:user-settings-line',
      'ri:book-2-line',
      'ri:apps-2-line',
      'ri:dashboard-line',
      'ri:price-tag-3-line',
      'ri:file-list-3-line',
      'ri:table-3',
      'ri:bar-chart-box-line',
      'ri:notification-3-line',
      'ri:shield-check-line',
      'ri:tools-line',
      'ri:shopping-cart-2-line',
      'ri:global-line',
      'ri:server-line',
      'ri:wallet-3-line',
      'ri:line-chart-line',
      'ri:links-line',
      'ri:calendar-event-line',
      'ri:question-answer-line',
      'ri:file-edit-line',
      'ri:toggle-line',
      'ri:database-2-line',
      'ri:key-2-line',
      'ri:lock-password-line',
      'ri:archive-line',
      'ri:cloud-line'
    ],
    'line-md': [
      'line-md:phone-call-twotone-loop',
      'line-md:switch-off',
      'line-md:sun-rising-filled-loop',
      'line-md:volume-high-filled',
      'line-md:github-twotone',
      'line-md:telegram',
      'line-md:reddit-loop',
      'line-md:coffee-half-empty-filled-loop'
    ],
    'svg-spinners': [
      'svg-spinners:3-dots-fade',
      'svg-spinners:3-dots-bounce',
      'svg-spinners:3-dots-move',
      'svg-spinners:3-dots-rotate',
      'svg-spinners:blocks-shuffle-2',
      'svg-spinners:clock',
      'svg-spinners:tadpole',
      'svg-spinners:blocks-wave'
    ]
  } as const

  const iconPickerVisible = ref(false)
  const iconKeyword = ref('')
  const iconCategory = ref<'all' | keyof typeof pickerIconGroups>('all')

  const filteredPickerIcons = computed(() => {
    const pool =
      iconCategory.value === 'all'
        ? Object.values(pickerIconGroups).flat()
        : pickerIconGroups[iconCategory.value]
    const keyword = iconKeyword.value.trim().toLowerCase()
    if (!keyword) return pool
    return pool.filter((icon) => icon.toLowerCase().includes(keyword))
  })

  const selectIcon = (icon: string): void => {
    form.icon = icon
  }

  const clearIcon = (): void => {
    form.icon = ''
  }

  const showPermissionTypeOption = computed(() => props.type === 'button' || props.type === 'module')
  const isButtonType = computed(() => form.menuType === 'button')
  const isModuleType = computed(() => form.menuType === 'module')

  const mergedRoleOptions = computed<SelectOption[]>(() => {
    const roleMap = new Map<string, string>()

    props.roleOptions.forEach((item) => {
      if (!item?.value) return
      roleMap.set(item.value, item.label || item.value)
    })

    ;(form.roles || []).forEach((roleCode) => {
      if (!roleCode) return
      if (!roleMap.has(roleCode)) {
        roleMap.set(roleCode, roleCode)
      }
    })

    return Array.from(roleMap.entries()).map(([value, label]) => ({ value, label }))
  })

  const formItems = computed<FormItem[]>(() => {
    const baseItems: FormItem[] = [{ label: '菜单类型', key: 'menuType', span: 24 }]
    const switchSpan = width.value < 640 ? 12 : 6

    if (!isButtonType.value && !isModuleType.value) {
      return [
        ...baseItems,
        {
          label: '上级菜单',
          key: 'pid',
          type: 'treeselect',
          span: 24,
          props: {
            data: props.parentOptions,
            nodeKey: 'value',
            checkStrictly: true,
            expandOnClickNode: true,
            renderAfterExpand: false,
            props: {
              label: 'label',
              value: 'value',
              children: 'children',
              disabled: 'disabled'
            },
            clearable: false,
            filterable: true,
            placeholder: '一级菜单请选择“无（一级）”'
          }
        },
        { label: '菜单名称', key: 'name', type: 'input', props: { placeholder: '请输入菜单名称' } },
        {
          label: '路由地址',
          key: 'path',
          type: 'input',
          props: { placeholder: '如：/system/menu' }
        },
        { label: '权限标识', key: 'label', type: 'input', props: { placeholder: '如：Menus' } },
        {
          label: '组件路径',
          key: 'component',
          type: 'input',
          props: { placeholder: '如：/system/menu（目录可留空）' }
        },
        { label: '图标', key: 'icon', type: 'input', props: { placeholder: '如：ri:menu-line' } },
        {
          label: '角色权限',
          key: 'roles',
          type: 'select',
          props: {
            options: mergedRoleOptions.value,
            multiple: true,
            clearable: true,
            filterable: true,
            collapseTags: true,
            collapseTagsTooltip: true,
            placeholder: '请选择角色权限（为空表示不限制）'
          }
        },
        {
          label: '菜单排序',
          key: 'sort',
          type: 'number',
          props: { min: 1, controlsPosition: 'right', style: { width: '100%' } }
        },
        {
          label: '外部链接',
          key: 'link',
          type: 'input',
          props: { placeholder: '如：https://www.example.com' }
        },
        {
          label: '文本徽章',
          key: 'showTextBadge',
          type: 'input',
          props: { placeholder: '如：New / Hot' }
        },
        {
          label: '激活路径',
          key: 'activePath',
          type: 'input',
          props: { placeholder: '如：/system/user' }
        },
        { label: '是否启用', key: 'isEnable', type: 'switch', span: switchSpan },
        { label: '页面缓存', key: 'keepAlive', type: 'switch', span: switchSpan },
        { label: '隐藏菜单', key: 'isHide', type: 'switch', span: switchSpan },
        { label: '标签隐藏', key: 'isHideTab', type: 'switch', span: switchSpan },
        { label: '是否内嵌', key: 'isIframe', type: 'switch', span: switchSpan },
        { label: '显示徽章', key: 'showBadge', type: 'switch', span: switchSpan },
        { label: '固定标签', key: 'fixedTab', type: 'switch', span: switchSpan },
        { label: '全屏页面', key: 'isFullPage', type: 'switch', span: switchSpan }
      ]
    }

    if (isButtonType.value) {
      return [
        ...baseItems,
        {
          label: '按钮名称',
          key: 'authName',
          type: 'input',
          props: { placeholder: '如：新增、编辑、删除' }
        },
        {
          label: '按钮标识',
          key: 'authLabel',
          type: 'input',
          props: { placeholder: '如：add、edit、delete' }
        },
        {
          label: '按钮排序',
          key: 'authSort',
          type: 'number',
          props: { min: 1, controlsPosition: 'right', style: { width: '100%' } }
        }
      ]
    }

    return [
      ...baseItems,
      {
        label: '模块名称',
        key: 'moduleName',
        type: 'input',
        props: { placeholder: '如：统计卡片、高级筛选' }
      },
      {
        label: '模块标识',
        key: 'moduleLabel',
        type: 'input',
        props: { placeholder: '如：stats_card、advanced_filter' }
      },
      {
        label: '模块排序',
        key: 'moduleSort',
        type: 'number',
        props: { min: 1, controlsPosition: 'right', style: { width: '100%' } }
      }
    ]
  })

  const dialogTitle = computed(() => {
    const typeLabel =
      form.menuType === 'button'
        ? '按钮权限'
        : form.menuType === 'module'
          ? '模块权限'
          : form.menuType === 'catalog'
            ? '目录'
            : '菜单'

    return isEdit.value ? `编辑${typeLabel}` : `新增${typeLabel}`
  })

  const disableMenuType = computed(() => {
    if (props.type === 'button' || props.type === 'module') return true
    return !!props.lockType
  })

  const resetForm = (): void => {
    formRef.value?.reset()
    Object.assign(form, createDefaultForm())
  }

  const loadFormData = (): void => {
    if (!props.editData) return

    isEdit.value = true

    if (props.type !== 'button' && props.type !== 'module') {
      const row = props.editData
      const rowType = String(row.type || '').toLowerCase()
      form.menuType = rowType === 'catalog' ? 'catalog' : 'menu'
      form.id = row.id || 0
      form.pid = row.pid || 0
      form.name = formatMenuTitle(row.meta?.title || '')
      form.path = row.path || ''
      form.label = row.name || ''
      form.component = row.component || ''
      form.icon = row.meta?.icon || ''
      form.sort = row.meta?.sort || row.sort || 1
      form.keepAlive = row.meta?.keepAlive ?? false
      form.isHide = row.meta?.isHide ?? false
      form.isHideTab = row.meta?.isHideTab ?? false
      form.isEnable = row.meta?.isEnable ?? row.status !== 0
      form.link = row.meta?.link || ''
      form.isIframe = row.meta?.isIframe ?? false
      form.showBadge = row.meta?.showBadge ?? false
      form.showTextBadge = row.meta?.showTextBadge || ''
      form.fixedTab = row.meta?.fixedTab ?? false
      form.activePath = row.meta?.activePath || ''
      form.roles = row.meta?.roles || []
      form.isFullPage = row.meta?.isFullPage ?? false
      return
    }

    if (props.type === 'button') {
      const row = props.editData
      form.authName = row.title || ''
      form.authLabel = row.authMark || ''
      form.authSort = row.sort || 1
      return
    }

    const row = props.editData
    form.moduleName = row.title || ''
    form.moduleLabel = row.moduleKey || ''
    form.moduleSort = row.sort || 1
  }

  const handleSubmit = async (): Promise<void> => {
    if (!formRef.value) return

    try {
      await formRef.value.validate()
      emit('submit', { ...form })
    } catch {
      ElMessage.error('表单校验失败，请检查输入')
    }
  }

  const handleCancel = (): void => {
    emit('update:visible', false)
  }

  const handleClosed = (): void => {
    resetForm()
    isEdit.value = false
  }

  watch(
    () => props.visible,
    (newVal) => {
      if (!newVal) return

      resetForm()
      if (props.type === 'button') {
        form.menuType = 'button'
      } else if (props.type === 'module') {
        form.menuType = 'module'
      } else {
        form.menuType = 'menu'
      }
      form.pid = Number(props.defaultPid || 0)

      nextTick(() => {
        if (props.editData) {
          loadFormData()
        }
      })
    }
  )

  watch(
    () => props.type,
    (newType) => {
      if (!props.visible) return

      if (newType === 'button') {
        form.menuType = 'button'
      } else if (newType === 'module') {
        form.menuType = 'module'
      } else {
        form.menuType = 'menu'
      }
    }
  )
</script>

<style scoped>
  .icon-picker-panel {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .icon-picker-toolbar {
    display: grid;
    grid-template-columns: 1fr 130px;
    gap: 8px;
  }

  .icon-picker-category {
    width: 100%;
  }

  .icon-picker-grid {
    max-height: 280px;
    overflow: auto;
    display: grid;
    grid-template-columns: repeat(8, minmax(0, 1fr));
    gap: 8px;
    padding-right: 2px;
  }

  .icon-picker-item {
    width: 100%;
    height: 36px;
    border-radius: 6px;
    border: 1px solid var(--el-border-color);
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--el-bg-color);
    cursor: pointer;
    transition: all 0.2s;
  }

  .icon-picker-item:hover {
    border-color: var(--el-color-primary);
    color: var(--el-color-primary);
  }

  .icon-picker-item.active {
    border-color: var(--el-color-primary);
    color: var(--el-color-primary);
    background: var(--el-color-primary-light-9);
  }

  .icon-picker-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  @media (max-width: 640px) {
    .icon-picker-grid {
      grid-template-columns: repeat(6, minmax(0, 1fr));
    }

    .icon-picker-toolbar {
      grid-template-columns: 1fr;
    }
  }
</style>
