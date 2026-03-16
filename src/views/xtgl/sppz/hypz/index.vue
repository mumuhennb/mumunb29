<template>
  <div class="hypz-page" v-loading="loading">
    <ElCard shadow="never" class="top-card art-table-card hypz-table-card">
      <div class="type-tabs">
        <ElTag
          :effect="query.pt === '' ? 'dark' : 'plain'"
          :type="query.pt === '' ? 'primary' : 'info'"
          class="tab-tag"
          @click="changeType('')"
        >
          全部 {{ typeStats.total }}
        </ElTag>
        <ElTag
          v-for="item in typeStats.items"
          :key="item.pt"
          :effect="query.pt === item.pt ? 'dark' : 'plain'"
          :type="query.pt === item.pt ? 'primary' : 'info'"
          class="tab-tag"
          @click="changeType(item.pt)"
        >
          {{ item.pt }} {{ item.count }}
        </ElTag>
      </div>

      <div class="toolbar-row">
        <ElForm inline class="query-form">
          <ElFormItem label="接口名称">
            <ElInput
              v-model.trim="query.keyword"
              placeholder="请输入接口名称"
              class="w-220"
              clearable
            />
          </ElFormItem>
          <ElFormItem label="状态">
            <ElSelect v-model="query.status" placeholder="请选择状态" class="w-140">
              <ElOption label="全部" value="" />
              <ElOption label="启用" value="0" />
              <ElOption label="停用" value="1" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem>
            <ElSpace>
              <ElButton type="primary" :icon="Search" @click="handleSearch">搜索</ElButton>
              <ElButton :icon="RefreshLeft" @click="handleReset">重置</ElButton>
            </ElSpace>
          </ElFormItem>
        </ElForm>
      </div>

      <ArtTableHeader
        v-model:columns="columnChecks"
        :loading="loading"
        layout="refresh,size,fullscreen,columns,settings"
        fullClass="hypz-table-card"
        @refresh="handleRefresh"
      >
        <template #left>
          <ElSpace wrap class="toolbar-action-space">
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">添加</ElButton>
            <ElButton type="success" plain :icon="Refresh" @click="handleSyncBalance"
              >同步余额</ElButton
            >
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
        row-key="hid"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        :pagination-options="paginationOptions"
        empty-text="暂无货源数据"
        empty-height="340px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #pt="{ row }">
          <ElTag type="info">{{ row.pt || '-' }}</ElTag>
        </template>

        <template #status="{ row }">
          <ElSwitch
            :model-value="toStatusFlag(row.status)"
            :active-value="0"
            :inactive-value="1"
            @change="(val) => handleStatusChange(row, Number(val) as 0 | 1)"
          />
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
      :title="isEdit ? '编辑货源' : '添加货源'"
      class="hypz-dialog"
      width="760px"
      align-center
      destroy-on-close
      :close-on-click-modal="false"
    >
      <div class="dialog-body-wrap">
        <ElForm ref="formRef" :model="form" :rules="rules" label-width="100px">
          <ElFormItem label="接口名称" prop="name">
            <ElInput v-model.trim="form.name" placeholder="请输入接口名称" />
          </ElFormItem>

          <ElFormItem label="接口类型" prop="pt">
            <div class="type-select-wrap">
              <ElTag
                v-for="item in backendTypeOptions"
                :key="item.value"
                class="type-item"
                :effect="selectedType === item.value ? 'dark' : 'plain'"
                :type="selectedType === item.value ? 'primary' : 'info'"
                @click="chooseType(item.value)"
              >
                {{ item.label }}
              </ElTag>
              <ElTag
                class="type-item"
                :effect="selectedType === CUSTOM_TYPE_VALUE ? 'dark' : 'plain'"
                :type="selectedType === CUSTOM_TYPE_VALUE ? 'primary' : 'info'"
                @click="chooseType(CUSTOM_TYPE_VALUE)"
              >
                自定义
              </ElTag>
            </div>
            <ElInput
              v-if="selectedType === CUSTOM_TYPE_VALUE"
              v-model.trim="customTypeInput"
              placeholder="输入自定义类型标识"
              class="mt-8"
            />
          </ElFormItem>

          <ElFormItem v-if="isCustomType" label="认证方式">
            <ElSelect v-model="form.rzfs" class="w-full">
              <ElOption :value="1" label="UID + Key (参数)" />
              <ElOption :value="2" label="Token (参数)" />
              <ElOption :value="3" label="Token (请求头)" />
              <ElOption :value="4" label="Cookie" />
            </ElSelect>
          </ElFormItem>

          <ElFormItem label="接口地址" prop="url">
            <ElInput v-model.trim="form.url" placeholder="请输入接口地址" />
          </ElFormItem>

          <ElFormItem v-if="showUserField" label="UID" prop="user">
            <ElInput v-model.trim="form.user" placeholder="请输入 UID / 账号" />
          </ElFormItem>

          <ElFormItem v-if="showPassField" label="Key" prop="pass">
            <ElInput v-model.trim="form.pass" show-password placeholder="请输入 Key / 密码" />
          </ElFormItem>

          <ElFormItem v-if="showTokenField" label="Token" prop="token">
            <ElInput
              v-model.trim="form.token"
              :placeholder="isCustomType ? '请输入 Token' : '该类型要求 Token'"
            />
          </ElFormItem>

          <ElFormItem v-if="showCookieField" label="Cookie" prop="cookie">
            <ElInput
              v-model="form.cookie"
              type="textarea"
              :rows="3"
              :placeholder="isCustomType ? '请输入 Cookie' : '该类型要求 Cookie'"
            />
          </ElFormItem>

          <ElCollapse v-if="isCustomType">
            <ElCollapseItem title="可选参数（扩展认证/IP）" name="optional">
              <ElFormItem v-if="!showUserField" label="UID(可选)">
                <ElInput v-model.trim="form.user" placeholder="请输入 UID / 账号（可选）" />
              </ElFormItem>
              <ElFormItem v-if="!showPassField" label="Key(可选)">
                <ElInput
                  v-model.trim="form.pass"
                  show-password
                  placeholder="请输入 Key / 密码（可选）"
                />
              </ElFormItem>
              <ElFormItem v-if="!showTokenField" label="Token(可选)">
                <ElInput v-model.trim="form.token" placeholder="Token（可选）" />
              </ElFormItem>
              <ElFormItem v-if="!showCookieField" label="Cookie(可选)">
                <ElInput
                  v-model="form.cookie"
                  type="textarea"
                  :rows="3"
                  placeholder="Cookie（可选）"
                />
              </ElFormItem>
              <ElFormItem label="模拟 IP">
                <ElInput v-model.trim="form.ip" placeholder="模拟 IP（可选）" />
              </ElFormItem>
            </ElCollapseItem>
          </ElCollapse>

          <ElFormItem label="余额预警阈值">
            <ElInput v-model.trim="form.moneyyz" placeholder="低于该值触发预警" />
          </ElFormItem>
          <ElFormItem label="模板备注">
            <ElInput v-model.trim="form.beizhu" placeholder="模板备注（可选）" />
          </ElFormItem>

          <template v-if="showTemplateConfigEditor">
            <ElDivider>接口列表</ElDivider>

            <ElTable :data="form.apis" border>
              <ElTableColumn label="启用" width="80" align="center">
                <template #default="{ row }">
                  <ElSwitch v-model="row.enabled" :active-value="1" :inactive-value="0" />
                </template>
              </ElTableColumn>
              <ElTableColumn label="接口" prop="name" width="120" align="center" />
              <ElTableColumn label="请求方式" width="150" align="center">
                <template #default="{ row }">
                  <ElSelect v-model="row.method" class="w-full">
                    <ElOption
                      v-for="item in METHOD_OPTIONS"
                      :key="item.value"
                      :value="item.value"
                      :label="item.label"
                    />
                  </ElSelect>
                </template>
              </ElTableColumn>
              <ElTableColumn label="接口路径" min-width="260">
                <template #default="{ row }">
                  <ElInput v-model.trim="row.path" placeholder="例如 /api.php?act=get" />
                </template>
              </ElTableColumn>
              <ElTableColumn label="映射" width="90" align="center">
                <template #default="{ row, $index }">
                  <ElButton link type="primary" @click="openMappingDialog(row.code, $index)"
                    >配置</ElButton
                  >
                </template>
              </ElTableColumn>
            </ElTable>
          </template>

          <ElFormItem label="货源状态" class="footer-form-item">
            <ElRadioGroup v-model="form.status">
              <ElRadio :value="'0'">启用</ElRadio>
              <ElRadio :value="'1'">停用</ElRadio>
            </ElRadioGroup>
          </ElFormItem>
          <ElFormItem v-if="showTemplateConfigEditor" label="模板状态" class="footer-form-item">
            <ElRadioGroup v-model="form.zt">
              <ElRadio :value="1">启用</ElRadio>
              <ElRadio :value="0">停用</ElRadio>
            </ElRadioGroup>
          </ElFormItem>
        </ElForm>
      </div>

      <template #footer>
        <div class="footer-actions">
          <ElSpace>
            <ElButton @click="dialogVisible = false">取消</ElButton>
            <ElButton type="primary" :loading="saving" @click="handleSubmit">确定</ElButton>
          </ElSpace>
        </div>
      </template>
    </ElDialog>

    <ApiMappingDialog
      v-model="mappingVisible"
      title="参数/字段映射配置"
      :value="currentMappingValue"
      :default-value="currentMappingDefault"
      :request-local-options="REQUEST_LOCAL_OPTIONS"
      :response-local-options="RESPONSE_LOCAL_OPTIONS"
      @confirm="onMappingConfirm"
    />
  </div>
</template>

<script setup lang="ts">
  import { Delete, Plus, Refresh, RefreshLeft, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchCreateHypz,
    fetchDeleteHypzs,
    fetchHypzList,
    fetchHypzMeta,
    fetchSyncHypzBalance,
    fetchUpdateHypz,
    type HypzItem,
    type HypzTypeOption
  } from '@/api/xtgl/sppz/hypzapi'
  import { isHttpError } from '@/utils/http/error'
  import ApiMappingDialog from './components/ApiMappingDialog.vue'
  import {
    METHOD_OPTIONS,
    REQUEST_LOCAL_OPTIONS,
    RESPONSE_LOCAL_OPTIONS,
    DEFAULT_API_MAPPINGS,
    cloneMapRows,
    createDefaultApis,
    type ApiConfigRow,
    type MapRow
  } from './constants/hypz-template'

  defineOptions({ name: 'Hypz' })

  interface HypzForm {
    pt: string
    name: string
    url: string
    user: string
    pass: string
    token: string
    ip: string
    cookie: string
    moneyyz: string
    status: '0' | '1'
    rzfs: 1 | 2 | 3 | 4
    gonggong_cs: Record<string, string>
    gonggong_tou: Record<string, string>
    zt: 0 | 1
    beizhu: string
    apis: ApiConfigRow[]
  }

  type AuthMode = 1 | 2 | 3 | 4
  type CredentialField = 'user' | 'pass' | 'token' | 'cookie'
  interface BuiltInTypeProfile {
    rzfs: AuthMode
    required: CredentialField[]
  }

  const CUSTOM_TYPE_VALUE = '__custom__'
  const AUTH_REQUIRED_BY_MODE: Record<AuthMode, CredentialField[]> = {
    1: ['user', 'pass'],
    2: ['token'],
    3: ['token'],
    4: ['cookie']
  }
  const DEFAULT_BUILTIN_PROFILE: BuiltInTypeProfile = {
    rzfs: 1,
    required: ['user', 'pass']
  }
  const BUILTIN_TYPE_PROFILES: Record<string, BuiltInTypeProfile> = {
    axx: { rzfs: 2, required: ['token'] },
    aixuexi: { rzfs: 2, required: ['token'] },
    '1122': { rzfs: 2, required: ['token'] },
    yyzhs: { rzfs: 3, required: ['token'] },
    xxtgf: { rzfs: 2, required: ['token'] },
    zjygf: { rzfs: 2, required: ['token'] },
    moocgf: { rzfs: 2, required: ['token'] },
    zykgf: { rzfs: 2, required: ['token'] }
  }
  const fallbackTypeOptions: HypzTypeOption[] = [
    { value: '29', label: '29通用' },
    { value: 'xuemei', label: '学妹' },
    { value: 'liunian', label: '流年' },
    { value: '1122', label: 'SpaceX' },
    { value: 'axx', label: '爱学习' },
    { value: 'xxtgf', label: '学习通官方' },
    { value: 'zjygf', label: '职教云官方' },
    { value: 'hzw', label: '海贼王' },
    { value: 'Benz', label: 'Benz' }
  ]
  const hiddenTypeValues = new Set(['shaonian', 'daxiong', 'yl', 'wktm'])
  const loading = ref(false)
  const saving = ref(false)
  const list = ref<HypzItem[]>([])
  const selectedRows = ref<HypzItem[]>([])
  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const editingId = ref<number | null>(null)

  const query = reactive({
    keyword: '',
    status: '' as '' | '0' | '1',
    pt: ''
  })

  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0
  })

  const formRef = ref<FormInstance>()
  const form = reactive<HypzForm>(createEmptyForm())

  const mappingVisible = ref(false)
  const editingApiIndex = ref<number | null>(null)
  const currentMappingValue = ref<{ reqMap: MapRow[]; respMap: MapRow[] }>({
    reqMap: [],
    respMap: []
  })
  const currentMappingDefault = ref<{ reqMap: MapRow[]; respMap: MapRow[] }>({
    reqMap: [],
    respMap: []
  })
  const backendTypeOptions = ref<HypzTypeOption[]>([])
  const typeAuthModeMap = ref<Record<string, AuthMode>>({})
  const selectedType = ref<string>(CUSTOM_TYPE_VALUE)
  const customTypeInput = ref('')
  const isCustomType = computed(() => selectedType.value === CUSTOM_TYPE_VALUE)
  const showTemplateConfigEditor = computed(() => isCustomType.value)
  const requiredCredentialSet = computed<Set<CredentialField>>(() => {
    if (isCustomType.value) {
      return new Set(AUTH_REQUIRED_BY_MODE[form.rzfs] || [])
    }
    const profile = resolveBuiltInTypeProfile(selectedType.value || form.pt)
    return new Set(profile.required)
  })
  const showUserField = computed(() => requiredCredentialSet.value.has('user'))
  const showPassField = computed(() => requiredCredentialSet.value.has('pass'))
  const showTokenField = computed(() => requiredCredentialSet.value.has('token'))
  const showCookieField = computed(() => requiredCredentialSet.value.has('cookie'))

  const rules: FormRules<HypzForm> = {
    name: [{ required: true, message: '请输入接口名称', trigger: 'blur' }],
    pt: [{ required: true, message: '请输入接口类型', trigger: 'blur' }],
    url: [{ required: true, message: '请输入接口地址', trigger: 'blur' }],
    user: [{ validator: buildCredentialValidator('user', 'UID / 账号'), trigger: 'blur' }],
    pass: [{ validator: buildCredentialValidator('pass', 'Key / 密码'), trigger: 'blur' }],
    token: [{ validator: buildCredentialValidator('token', 'Token'), trigger: 'blur' }],
    cookie: [{ validator: buildCredentialValidator('cookie', 'Cookie'), trigger: 'blur' }]
  }

  const paginationOptions = {
    pageSizes: [10, 20, 30, 50, 100],
    align: 'right' as const,
    layout: 'sizes, prev, pager, next, jumper',
    background: true,
    pagerCount: 7
  }

  const columnChecks = ref<ColumnOption<HypzItem>[]>([
    { type: 'selection', width: 48, disabled: true },
    { type: 'globalIndex', label: '序号', width: 72, disabled: true },
    { prop: 'hid', label: 'ID', width: 90, align: 'center', sortable: true },
    { prop: 'pt', label: '类型', minWidth: 100, useSlot: true, align: 'center' },
    { prop: 'name', label: '货源名称', minWidth: 150, showOverflowTooltip: true },
    { prop: 'url', label: '接口地址', minWidth: 230, showOverflowTooltip: true },
    { prop: 'money', label: '余额', width: 110, align: 'center' },
    { prop: 'status', label: '状态', width: 110, useSlot: true, align: 'center' },
    { prop: 'addtime', label: '创建时间', width: 170, align: 'center' },
    {
      prop: 'operation',
      label: '操作',
      width: 120,
      useSlot: true,
      align: 'center',
      fixed: 'right',
      disabled: true
    }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

  const typeStats = computed(() => {
    const counter = new Map<string, number>()
    list.value.forEach((item) => {
      const key = String(item.pt || '').trim()
      if (!key) return
      counter.set(key, (counter.get(key) || 0) + 1)
    })
    return {
      total: pagination.total,
      items: Array.from(counter.entries())
        .map(([pt, count]) => ({ pt, count }))
        .sort((a, b) => b.count - a.count)
    }
  })

  onMounted(async () => {
    await loadTypeMeta()
    await loadList(true)
  })

  watch(
    () => customTypeInput.value,
    (value) => {
      if (selectedType.value === CUSTOM_TYPE_VALUE) {
        form.pt = String(value || '').trim()
      }
    }
  )

  function normalizeTypeKey(typeValue: unknown) {
    return String(typeValue || '')
      .trim()
      .toLowerCase()
  }

  function normalizeAuthMode(raw: unknown): AuthMode | null {
    const value = Number(raw)
    if (value >= 1 && value <= 4) {
      return value as AuthMode
    }
    return null
  }

  function resolveBuiltInTypeProfile(typeValue: string): BuiltInTypeProfile {
    const key = normalizeTypeKey(typeValue)
    const modeFromMeta = normalizeAuthMode(typeAuthModeMap.value[key])
    if (modeFromMeta) {
      return {
        rzfs: modeFromMeta,
        required: AUTH_REQUIRED_BY_MODE[modeFromMeta]
      }
    }
    return BUILTIN_TYPE_PROFILES[key] || DEFAULT_BUILTIN_PROFILE
  }

  function applySelectedTypeAuthProfile() {
    if (isCustomType.value) return
    const profile = resolveBuiltInTypeProfile(selectedType.value || form.pt)
    form.rzfs = profile.rzfs
  }

  function buildCredentialValidator(field: CredentialField, label: string) {
    return (_rule: unknown, value: unknown, callback: (error?: Error) => void) => {
      if (!requiredCredentialSet.value.has(field)) {
        callback()
        return
      }
      const text = String(value ?? '').trim()
      if (!text) {
        callback(new Error(`请输入${label}`))
        return
      }
      callback()
    }
  }

  function createEmptyForm(): HypzForm {
    return {
      pt: '',
      name: '',
      url: '',
      user: '',
      pass: '',
      token: '',
      ip: '',
      cookie: '',
      moneyyz: '',
      status: '0',
      rzfs: 1,
      gonggong_cs: { auth: 'uid_key_param', baseUrl: '' },
      gonggong_tou: {},
      zt: 1,
      beizhu: '',
      apis: createBuiltInPresetApis()
    }
  }

  function createBuiltInPresetApis() {
    const defaults = createDefaultApis()
    return defaults.map((api) => ({
      ...api,
      reqMap: cloneMapRows(DEFAULT_API_MAPPINGS[api.code]?.reqMap || []),
      respMap: cloneMapRows(DEFAULT_API_MAPPINGS[api.code]?.respMap || [])
    }))
  }

  async function loadTypeMeta() {
    try {
      const meta = await fetchHypzMeta()
      const rawList = Array.isArray(meta?.typeOptions) ? meta.typeOptions : []
      const dynamicList = rawList
        .map((item) => ({
          value: String(item?.value || '').trim(),
          label: String(item?.label || item?.value || '').trim()
        }))
        .filter((item) => item.value && !hiddenTypeValues.has(normalizeTypeKey(item.value)))

      const merged = new Map<string, HypzTypeOption>()
      for (const item of fallbackTypeOptions) {
        merged.set(normalizeTypeKey(item.value), item)
      }
      for (const item of dynamicList) {
        const key = normalizeTypeKey(item.value)
        if (!merged.has(key)) {
          merged.set(key, item)
        }
      }
      backendTypeOptions.value = Array.from(merged.values())
      const rawAuthModes =
        meta && typeof meta.typeAuthModes === 'object' && !Array.isArray(meta.typeAuthModes)
          ? meta.typeAuthModes
          : {}
      const parsedAuthModes: Record<string, AuthMode> = {}
      Object.entries(rawAuthModes).forEach(([key, value]) => {
        const mode = normalizeAuthMode(value)
        if (!mode) return
        parsedAuthModes[normalizeTypeKey(key)] = mode
      })
      typeAuthModeMap.value = parsedAuthModes
    } catch {
      backendTypeOptions.value = fallbackTypeOptions
      typeAuthModeMap.value = {}
    }
  }

  function chooseType(typeValue: string) {
    selectedType.value = typeValue
    if (typeValue === CUSTOM_TYPE_VALUE) {
      form.pt = String(customTypeInput.value || '').trim()
      return
    }
    customTypeInput.value = ''
    form.pt = typeValue
    applySelectedTypeAuthProfile()
  }

  function applyTypeSelectorByPt(pt: string) {
    const safePt = String(pt || '').trim()
    const matched = backendTypeOptions.value.find(
      (item) => normalizeTypeKey(item.value) === normalizeTypeKey(safePt)
    )
    if (matched) {
      selectedType.value = matched.value
      customTypeInput.value = ''
      form.pt = matched.value
      applySelectedTypeAuthProfile()
      return
    }
    selectedType.value = CUSTOM_TYPE_VALUE
    customTypeInput.value = safePt
    form.pt = safePt
  }

  function toStatusFlag(status: string | undefined): 0 | 1 {
    return status === '1' ? 1 : 0
  }

  function toFlag(value: unknown, fallback: 0 | 1 = 0): 0 | 1 {
    if (value === 1 || value === true) return 1
    if (value === 0 || value === false) return 0
    if (typeof value === 'number') return value === 0 ? 0 : 1
    if (typeof value === 'string') {
      const raw = value.trim().toLowerCase()
      if (raw === '1' || raw === 'true') return 1
      if (raw === '0' || raw === 'false') return 0
    }
    return fallback
  }

  function parseJsonObject(raw: unknown): Record<string, unknown> {
    if (raw && typeof raw === 'object' && !Array.isArray(raw)) {
      return raw as Record<string, unknown>
    }
    const text = String(raw ?? '').trim()
    if (!text) return {}
    try {
      const parsed = JSON.parse(text)
      if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
        return parsed as Record<string, unknown>
      }
      return {}
    } catch {
      return {}
    }
  }

  function parseMapRows(raw: unknown) {
    const list = Array.isArray(raw) ? raw : []
    return list
      .map((item) => {
        if (!item || typeof item !== 'object') return { upstream: '', local: '' }
        const source = item as Record<string, unknown>
        return {
          upstream: String(source.upstream ?? source.key ?? '').trim(),
          local: String(source.local ?? source.value ?? '').trim()
        }
      })
      .filter((item) => item.upstream || item.local)
  }

  function parseLegacyReqMap(raw: unknown) {
    const parsed = parseJsonObject(raw)
    return Object.entries(parsed)
      .map(([upstream, localRaw]) => ({
        upstream: String(upstream || '').trim(),
        local: String(localRaw ?? '').trim()
      }))
      .filter((item) => item.upstream || item.local)
  }

  function normalizeApiMethod(parsed: Record<string, unknown>): ApiConfigRow['method'] {
    const methodRaw = String(parsed.method ?? parsed.m ?? '')
      .trim()
      .toUpperCase()
    const contentTypeRaw = String(parsed.ct ?? parsed.contentType ?? '')
      .trim()
      .toLowerCase()
    if (methodRaw === 'GET' || methodRaw === 'POST_JSON' || methodRaw === 'POST_FORM') {
      return methodRaw as ApiConfigRow['method']
    }
    if (methodRaw === 'POST') return contentTypeRaw === 'json' ? 'POST_JSON' : 'POST_FORM'
    return 'POST_FORM'
  }

  function parseApiPz(raw: unknown, api: ApiConfigRow): ApiConfigRow {
    const parsed = parseJsonObject(raw)
    const reqMap = parseMapRows(parsed.reqMap)
    const respMap = parseMapRows(parsed.respMap)
    return {
      ...api,
      method: normalizeApiMethod(parsed),
      path: String(parsed.path ?? parsed.u ?? api.path ?? '').trim(),
      reqMap: reqMap.length > 0 ? reqMap : parseLegacyReqMap(parsed.p),
      respMap
    }
  }

  function fillFormFromRow(row: HypzItem) {
    const source = row as unknown as Record<string, unknown>
    form.pt = String(source.pt || '')
    form.name = String(source.name || '')
    form.url = String(source.url || '')
    form.user = String(source.user || '')
    form.pass = String(source.pass || '')
    form.token = String(source.token || '')
    form.ip = String(source.ip || '')
    form.cookie = String(source.cookie || '')
    form.moneyyz = String(source.moneyyz || '')
    form.status = String(source.status || '0') === '1' ? '1' : '0'

    form.rzfs = Number(source.rzfs || 1) as 1 | 2 | 3 | 4
    form.gonggong_cs = parseJsonObject(source.gonggong_cs) as Record<string, string>
    form.gonggong_tou = parseJsonObject(source.gonggong_tou) as Record<string, string>
    form.zt = toFlag(source.zt, 1)
    form.beizhu = String(source.beizhu || source.name || '')

    const baseApis = createBuiltInPresetApis()
    form.apis = baseApis.map((api) => ({
      ...parseApiPz(source[`${api.code}_pz`], api),
      enabled: toFlag(source[`${api.code}_kg`], api.enabled)
    }))
  }

  function buildSubmitPayload() {
    const payload: Record<string, unknown> = {
      pt: form.pt.trim(),
      name: form.name.trim(),
      url: form.url.trim(),
      user: form.user.trim(),
      pass: form.pass.trim(),
      token: form.token.trim(),
      ip: form.ip.trim(),
      cookie: form.cookie,
      moneyyz: form.moneyyz.trim(),
      status: form.status,
      rzfs: form.rzfs,
      gonggong_cs: JSON.stringify(form.gonggong_cs || {}),
      gonggong_tou: JSON.stringify(form.gonggong_tou || {}),
      zt: form.zt,
      beizhu: String(form.beizhu || form.name || '').trim()
    }

    if (showTemplateConfigEditor.value) {
      form.apis.forEach((api) => {
        payload[`${api.code}_kg`] = api.enabled
        payload[`${api.code}_pz`] = JSON.stringify({
          method: api.method,
          path: String(api.path || '').trim(),
          reqMap: cloneMapRows(api.reqMap),
          respMap: cloneMapRows(api.respMap)
        })
      })
    }
    return payload
  }

  function resolveRequestErrorMessage(error: unknown, fallback: string) {
    if (!isHttpError(error)) return fallback
    if (error.code === 401) return '未登录或登录已过期，请重新登录'
    if (error.code === 403) return '当前账号无权限'
    if (error.code === 404) return '接口不存在或记录不存在'
    if (error.code >= 500) return '后端服务异常，请稍后重试'
    return error.message || fallback
  }

  async function loadList(resetPage = false) {
    if (resetPage) pagination.current = 1
    loading.value = true
    try {
      const pageData = await fetchHypzList({
        page: pagination.current,
        size: pagination.size,
        keyword: query.keyword || undefined,
        status: query.status || undefined,
        pt: query.pt || undefined
      })
      list.value = pageData.records
      pagination.total = pageData.total
      pagination.current = pageData.current
      pagination.size = pageData.size
      selectedRows.value = []
    } catch (error) {
      ElMessage.error(resolveRequestErrorMessage(error, '列表加载失败'))
    } finally {
      loading.value = false
    }
  }

  function changeType(pt: string) {
    query.pt = pt
    loadList(true)
  }

  async function handleSearch() {
    await loadList(true)
  }

  async function handleReset() {
    query.keyword = ''
    query.status = ''
    query.pt = ''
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

  function handleSelectionChange(rows: HypzItem[]) {
    selectedRows.value = rows
  }

  function openCreateDialog() {
    isEdit.value = false
    editingId.value = null
    Object.assign(form, createEmptyForm())
    if (backendTypeOptions.value.length > 0) {
      chooseType(backendTypeOptions.value[0].value)
    } else {
      chooseType(CUSTOM_TYPE_VALUE)
    }
    dialogVisible.value = true
    formRef.value?.clearValidate()
  }

  function openEditDialog(row: HypzItem) {
    isEdit.value = true
    editingId.value = row.hid
    fillFormFromRow(row)
    applyTypeSelectorByPt(String(row.pt || ''))
    dialogVisible.value = true
    formRef.value?.clearValidate()
  }

  async function handleStatusChange(row: HypzItem, status: 0 | 1) {
    const old = String(row.status || '0')
    row.status = String(status)
    try {
      await fetchUpdateHypz(row.hid, { status: String(status) })
      ElMessage.success('状态已更新')
    } catch (error) {
      row.status = old
      ElMessage.error(resolveRequestErrorMessage(error, '状态更新失败'))
    }
  }

  async function handleSyncBalance() {
    try {
      const selectedIds = selectedRows.value.map((item) => item.hid).filter((id) => Number(id) > 0)
      const fallbackCurrentPageIds = list.value
        .map((item) => item.hid)
        .filter((id) => Number(id) > 0)
      const ids = selectedIds.length > 0 ? selectedIds : fallbackCurrentPageIds
      const result = await fetchSyncHypzBalance(ids)
      ElMessage.success(
        `同步完成：成功 ${Number(result.success || 0)}，失败 ${Number(result.failed || 0)}，跳过 ${Number(result.skipped || 0)}`
      )
      await loadList()
    } catch (error) {
      ElMessage.error(resolveRequestErrorMessage(error, '同步余额失败'))
    }
  }

  async function handleDelete(row: HypzItem) {
    try {
      await ElMessageBox.confirm(`确认删除货源「${row.name || row.hid}」吗？`, '删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await fetchDeleteHypzs([row.hid])
      ElMessage.success('删除成功')
      await loadList()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  async function handleBatchDelete() {
    const ids = selectedRows.value.map((item) => item.hid).filter((id) => Number(id) > 0)
    if (!ids.length) {
      ElMessage.warning('请先选择要删除的数据')
      return
    }
    try {
      await ElMessageBox.confirm(`确认删除选中的 ${ids.length} 条货源记录吗？`, '批量删除确认', {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      })
      await fetchDeleteHypzs(ids)
      ElMessage.success('批量删除成功')
      await loadList(true)
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '批量删除失败'))
    }
  }

  function openMappingDialog(code: string, index: number) {
    editingApiIndex.value = index
    const target = form.apis[index]
    currentMappingValue.value = {
      reqMap: cloneMapRows(target.reqMap),
      respMap: cloneMapRows(target.respMap)
    }
    currentMappingDefault.value = {
      reqMap: cloneMapRows(DEFAULT_API_MAPPINGS[code]?.reqMap || []),
      respMap: cloneMapRows(DEFAULT_API_MAPPINGS[code]?.respMap || [])
    }
    mappingVisible.value = true
  }

  function onMappingConfirm(value: { reqMap: MapRow[]; respMap: MapRow[] }) {
    if (editingApiIndex.value === null) return
    form.apis[editingApiIndex.value].reqMap = cloneMapRows(value.reqMap)
    form.apis[editingApiIndex.value].respMap = cloneMapRows(value.respMap)
  }

  async function handleSubmit() {
    if (!formRef.value) return
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return

    const payload = buildSubmitPayload()
    saving.value = true
    try {
      if (isEdit.value && editingId.value) {
        await fetchUpdateHypz(editingId.value, payload)
      } else {
        await fetchCreateHypz(payload)
      }
      ElMessage.success('保存成功')
      dialogVisible.value = false
      await loadList(true)
    } catch (error) {
      ElMessage.error(resolveRequestErrorMessage(error, '保存失败'))
    } finally {
      saving.value = false
    }
  }
</script>

<style scoped lang="scss">
  .hypz-page {
    padding-bottom: 10px;
  }

  .top-card {
    :deep(.el-card__body) {
      padding-top: 14px;
    }
  }

  .type-tabs {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
  }

  .tab-tag {
    cursor: pointer;
  }

  .toolbar-row {
    margin-bottom: 10px;
  }

  .w-220 {
    width: 220px;
  }

  .w-140 {
    width: 140px;
  }

  .w-full {
    width: 100%;
  }

  .query-form {
    :deep(.el-form-item) {
      margin-right: 12px;
      margin-bottom: 10px;
    }

    :deep(.el-form-item__content) {
      min-width: 0;
    }
  }

  .operation-group {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  :deep(.hypz-table-card .el-table thead th) {
    background: #f5f7fa;
    color: #1f2937;
    font-weight: 600;
  }

  :deep(.hypz-table-card .el-table__row:hover > td) {
    background: #f8fbff !important;
  }

  :deep(.hypz-table-card .custom-pagination) {
    margin-top: 8px;
  }

  .dialog-body-wrap {
    max-height: 68vh;
    overflow-y: auto;
    padding-right: 4px;
  }

  .hypz-dialog {
    :deep(.el-dialog) {
      max-width: 760px;
      width: 760px;
    }
  }

  .type-select-wrap {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .type-item {
    cursor: pointer;
  }

  .mt-8 {
    margin-top: 8px;
  }

  .footer-form-item {
    margin-top: 10px;
  }

  .footer-actions {
    display: flex;
    justify-content: center;
    width: 100%;
  }

  @media (max-width: 768px) {
    .w-220,
    .w-140 {
      width: 100%;
    }

    .query-form {
      :deep(.el-form-item) {
        width: 100%;
        margin-right: 0;
      }

      :deep(.el-form-item__content) {
        width: 100%;
      }
    }

    .toolbar-action-space {
      :deep(.el-space__item) {
        margin-right: 0 !important;
      }

      :deep(.el-button) {
        display: flex;
        flex: 1 1 calc(50% - 8px);
      }
    }

    :deep(.hypz-table-card .custom-pagination .el-pagination) {
      width: 100%;
      justify-content: center;
      flex-wrap: wrap;
    }

    :deep(.hypz-table-card .art-table-header .flex-wrap) {
      width: 100%;
    }

    :deep(.hypz-table-card .art-table-header .toolbar-action-space) {
      width: 100%;
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }

    :deep(.hypz-table-card .custom-pagination) {
      justify-content: center;
    }

    :deep(.hypz-table-card .el-pagination) {
      justify-content: center;
      flex-wrap: wrap;
    }

    .hypz-dialog {
      :deep(.el-dialog) {
        width: 94vw !important;
        max-width: 94vw;
      }
    }
  }

  @media (max-width: 576px) {
    .top-card {
      :deep(.el-card__body) {
        padding: 12px;
      }
    }

    .toolbar-action-space {
      :deep(.el-button) {
        flex: 1 1 100%;
      }
    }

    :deep(.hypz-table-card .el-table__cell) {
      padding: 8px 4px;
    }

    :deep(.hypz-table-card .cell) {
      font-size: 12px;
    }
  }
</style>


