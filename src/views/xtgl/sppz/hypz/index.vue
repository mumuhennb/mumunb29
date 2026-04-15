<template>
  <div class="hypz-page" v-loading="loading">
    <ElCard shadow="never" class="top-card art-table-card hypz-table-card">
      <ElTabs v-model="query.biz_category" class="type-tabs" @tab-change="handleBizTabChange">
        <ElTabPane v-for="item in bizCategoryTabs" :key="item.value" :name="item.value">
          <template #label>
            <span class="tab-label-wrap">
              <span>{{ item.label }}</span>
              <span class="tab-badge">{{ getBizCategoryCount(item.value) }}</span>
            </span>
          </template>
        </ElTabPane>
      </ElTabs>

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
              <ElOption label="禁用" value="1" />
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
            <ElButton type="primary" :icon="Plus" @click="openCreateDialog">新增</ElButton>
            <ElDropdown @command="handleBatchCommand">
              <ElButton>
                批量操作
                <ElIcon class="el-icon--right"><ArrowDown /></ElIcon>
              </ElButton>
              <template #dropdown>
                <ElDropdownMenu>
                  <ElDropdownItem command="syncBalance" :disabled="selectedRows.length === 0">
                    同步余额 ({{ selectedRows.length }})
                  </ElDropdownItem>
                  <ElDropdownItem command="delete" divided :disabled="selectedRows.length === 0">
                    批量删除 ({{ selectedRows.length }})
                  </ElDropdownItem>
                </ElDropdownMenu>
              </template>
            </ElDropdown>
            <ElTag v-if="selectedRows.length" type="info" effect="plain">
              已选 {{ selectedRows.length }} 项
            </ElTag>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        row-key="hid"
        :loading="loading"
        :data="list"
        :columns="tableColumns"
        :pagination="pagination"
        empty-text="暂无货源数据"
        empty-height="340px"
        @selection-change="handleSelectionChange"
        @pagination:current-change="handleCurrentChange"
        @pagination:size-change="handleSizeChange"
      >
        <template #pt="{ row }">
          <ElTag type="info">{{ getTypeLabel(row.pt) }}</ElTag>
        </template>

        <template #biz_category="{ row }">
          <ElTag type="success" effect="plain">
            {{ getBizCategoryLabel(row.biz_category) }}
          </ElTag>
        </template>

        <template #status="{ row }">
          <ElSwitch
            :model-value="toStatusFlag(row.status)"
            :active-value="0"
            :inactive-value="1"
            @change="(val) => handleStatusChange(row, Number(val) as 0 | 1)"
          />
        </template>

        <template #order_sync_kg="{ row }">
          <ElSwitch
            :model-value="toFlag(row.order_sync_kg, 1)"
            :active-value="1"
            :inactive-value="0"
            @change="(val) => handleOrderSyncChange(row, Number(val) as 0 | 1)"
          />
        </template>

        <template #operation="{ row }">
          <div class="operation-group">
            <ElTooltip content="同步余额" placement="top">
              <span>
                <ArtButtonTable
                  icon="ri:wallet-3-line"
                  icon-class="bg-success/12 text-success"
                  @click="handleSyncBalanceByRow(row)"
                />
              </span>
            </ElTooltip>
            <ArtButtonTable type="edit" @click="openEditDialog(row)" />
            <ArtButtonTable type="delete" @click="handleDelete(row)" />
          </div>
        </template>
      </ArtTable>
    </ElCard>

    <ElDialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑货源' : '新增货源'"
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

          <template v-if="!isDakaCategory">
            <ElFormItem label="接口类型" prop="pt">
              <div class="type-select-wrap">
                <ElTag
                  v-for="item in currentCategoryTypeOptions"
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
                  自定义类型
                </ElTag>
              </div>
              <ElInput
                v-if="selectedType === CUSTOM_TYPE_VALUE"
                v-model.trim="customTypeInput"
                placeholder="请输入自定义类型标识"
                class="mt-8"
              />
            </ElFormItem>

            <ElFormItem v-if="isCustomType" label="认证方式">
              <ElSelect v-model="form.rzfs" class="w-full">
                <ElOption :value="1" label="UID + Key（参数）" />
                <ElOption :value="2" label="Token（参数）" />
                <ElOption :value="3" label="Token（请求头）" />
                <ElOption :value="4" label="Cookie" />
              </ElSelect>
            </ElFormItem>

            <ElFormItem label="接口地址" prop="url">
              <ElInput v-model.trim="form.url" placeholder="请输入接口地址" />
            </ElFormItem>

            <ElFormItem v-if="showUserField" label="账号" prop="user">
              <ElInput v-model.trim="form.user" placeholder="请输入账号" />
            </ElFormItem>

            <ElFormItem v-if="showPassField" label="密码" prop="pass">
              <ElInput v-model.trim="form.pass" show-password placeholder="请输入密码" />
            </ElFormItem>

            <ElFormItem v-if="showTokenField" label="Token" prop="token">
              <ElInput
                v-model.trim="form.token"
                :placeholder="isCustomType ? 'Token（可选）' : '请按模板要求填写上游 Token'"
              />
            </ElFormItem>

            <ElFormItem v-if="showCookieField" label="Cookie" prop="cookie">
              <ElInput
                v-model="form.cookie"
                type="textarea"
                :rows="3"
                :placeholder="isCustomType ? 'Cookie（可选）' : '请按模板要求填写上游 Cookie'"
              />
            </ElFormItem>

            <ElCollapse v-if="isCustomType">
              <ElCollapseItem title="可选参数（认证/IP）" name="optional">
                <ElFormItem v-if="!showUserField" label="账号（可选）">
                  <ElInput v-model.trim="form.user" placeholder="请输入账号（可选）" />
                </ElFormItem>
                <ElFormItem v-if="!showPassField" label="密码（可选）">
                  <ElInput
                    v-model.trim="form.pass"
                    show-password
                    placeholder="请输入密码（可选）"
                  />
                </ElFormItem>
                <ElFormItem v-if="!showTokenField" label="Token（可选）">
                  <ElInput v-model.trim="form.token" placeholder="Token（可选）" />
                </ElFormItem>
                <ElFormItem v-if="!showCookieField" label="Cookie（可选）">
                  <ElInput
                    v-model="form.cookie"
                    type="textarea"
                    :rows="3"
                    placeholder="Cookie（可选）"
                  />
                </ElFormItem>
                <ElFormItem label="模拟请求 IP">
                  <ElInput v-model.trim="form.ip" placeholder="模拟 IP（可选）" />
                </ElFormItem>
              </ElCollapseItem>
            </ElCollapse>

            <ElFormItem label="余额预警阈值">
              <ElInput v-model.trim="form.moneyyz" placeholder="余额低于该值时预警" />
            </ElFormItem>
            <ElFormItem label="模板备注">
              <ElInput v-model.trim="form.beizhu" placeholder="模板备注（可选）" />
            </ElFormItem>

            <ElFormItem v-if="isPaperServiceLunwenType" label="论文服务价格配置">
              <div class="daka-goods-wrap">
                <ElSpace>
                  <ElButton
                    v-if="paperServiceAllowCustom"
                    type="primary"
                    plain
                    @click="addYylwServiceRow"
                  >
                    新增服务项
                  </ElButton>
                  <ElButton
                    type="warning"
                    plain
                    :loading="yylwServiceLoading"
                    @click="handleInitYylwServices"
                  >
                    重置默认服务配置
                  </ElButton>
                </ElSpace>

                <ElTable
                  :data="yylwServices"
                  border
                  class="mt-8"
                  empty-text="暂无服务配置"
                  v-loading="yylwServiceLoading"
                >
                  <ElTableColumn label="服务标识" min-width="160">
                    <template #default="{ row }">
                      <ElInput
                        v-model.trim="row.serviceKey"
                        placeholder="例如 paper_addon"
                        :disabled="!row.isCustom"
                      />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="服务名称" min-width="180">
                    <template #default="{ row }">
                      <ElInput v-model.trim="row.serviceName" placeholder="请输入服务名称" />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="单价" width="160" align="center">
                    <template #default="{ row }">
                      <ElInputNumber
                        v-model="row.price"
                        :min="0"
                        :precision="2"
                        :step="0.1"
                        controls-position="right"
                        class="w-full"
                      />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="状态" width="120" align="center">
                    <template #default="{ row }">
                      <ElSwitch v-model="row.status" :active-value="1" :inactive-value="0" />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="操作" width="120" align="center">
                    <template #default="{ $index }">
                      <ElButton
                        link
                        type="danger"
                        :disabled="!paperServiceAllowCustom"
                        @click="removeYylwServiceRow($index)"
                      >
                        删除
                      </ElButton>
                    </template>
                  </ElTableColumn>
                </ElTable>
              </div>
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
          </template>

          <template v-else>
            <ElFormItem label="接口类型" prop="pt">
              <div class="type-select-wrap">
                <ElTag
                  v-for="item in dakaTypeOptions"
                  :key="item.value"
                  class="type-item"
                  :effect="form.pt === item.value ? 'dark' : 'plain'"
                  :type="form.pt === item.value ? 'primary' : 'info'"
                  @click="chooseDakaType(item.value)"
                >
                  {{ item.label }}
                </ElTag>
              </div>
            </ElFormItem>

            <ElFormItem label="接口地址" prop="url">
              <ElInput v-model.trim="form.url" placeholder="请输入接口地址" />
            </ElFormItem>

            <ElFormItem v-if="isTaishanDakaType" label="UID" prop="user">
              <ElInput v-model.trim="form.user" placeholder="请输入泰山上游账号" />
            </ElFormItem>

            <ElFormItem v-if="isTaishanDakaType" label="Key（可选）" prop="pass">
              <ElInput
                v-model.trim="form.pass"
                show-password
                placeholder="可选；当 UID 为空时可作为账号兜底"
              />
            </ElFormItem>

            <ElFormItem label="Token" prop="token">
              <ElInput
                v-model.trim="form.token"
                :placeholder="isTaishanDakaType ? '请输入泰山 Token' : '请输入 Token'"
              />
            </ElFormItem>

            <ElFormItem label="商品配置">
              <div class="daka-goods-wrap">
                <ElSpace>
                  <ElButton type="primary" plain @click="addDakaGood">新增商品</ElButton>
                  <ElButton type="warning" plain @click="resetDakaGoods">恢复默认</ElButton>
                </ElSpace>

                <ElTable :data="form.goods_pz" border class="mt-8" empty-text="暂无商品配置">
                  <ElTableColumn label="类型" width="120" align="center">
                    <template #default="{ row }">
                      <ElInput v-model.trim="row.type" placeholder="类型" />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="平台名称" min-width="220">
                    <template #default="{ row }">
                      <ElInput v-model.trim="row.name" placeholder="平台名称" />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="单价" width="160" align="center">
                    <template #default="{ row }">
                      <ElInputNumber
                        v-model="row.price"
                        :min="0"
                        :precision="2"
                        :step="0.1"
                        controls-position="right"
                        class="w-full"
                      />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="状态" width="100" align="center">
                    <template #default="{ row }">
                      <ElSwitch v-model="row.status" :active-value="1" :inactive-value="0" />
                    </template>
                  </ElTableColumn>
                  <ElTableColumn label="操作" width="90" align="center">
                    <template #default="{ $index }">
                      <ElButton link type="danger" @click="removeDakaGood($index)">删除</ElButton>
                    </template>
                  </ElTableColumn>
                </ElTable>
              </div>
            </ElFormItem>
          </template>

          <ElFormItem label="货源状态" class="footer-form-item">
            <ElRadioGroup v-model="form.status">
              <ElRadio :value="'0'">启用</ElRadio>
              <ElRadio :value="'1'">禁用</ElRadio>
            </ElRadioGroup>
          </ElFormItem>
          <ElFormItem v-if="!isDakaCategory" label="订单同步" class="footer-form-item">
            <ElSwitch
              v-model="form.order_sync_kg"
              :active-value="1"
              :inactive-value="0"
              inline-prompt
              active-text="开"
              inactive-text="关"
            />
          </ElFormItem>
          <ElFormItem v-if="showTemplateConfigEditor" label="模板状态" class="footer-form-item">
            <ElRadioGroup v-model="form.zt">
              <ElRadio :value="1">启用</ElRadio>
              <ElRadio :value="0">禁用</ElRadio>
            </ElRadioGroup>
          </ElFormItem>
        </ElForm>
      </div>

      <template #footer>
        <div class="footer-actions">
          <ElSpace>
            <ElButton @click="dialogVisible = false">取消</ElButton>
            <ElButton type="primary" :loading="saving" @click="handleSubmit">提交</ElButton>
          </ElSpace>
        </div>
      </template>
    </ElDialog>

    <ApiMappingDialog
      v-model="mappingVisible"
      title="参数/字段映射"
      :value="currentMappingValue"
      :default-value="currentMappingDefault"
      :request-local-options="REQUEST_LOCAL_OPTIONS"
      :response-local-options="RESPONSE_LOCAL_OPTIONS"
      @confirm="onMappingConfirm"
    />
  </div>
</template>

<script setup lang="ts">
  import { ArrowDown, Plus, RefreshLeft, Search } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import type { FormInstance, FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchCreateHypz,
    fetchDeleteHypzAdzsServiceConfig,
    fetchDeleteHypzYylwServiceConfig,
    fetchDeleteHypzZwlwServiceConfig,
    fetchDeleteHypzs,
    fetchHypzAdzsServiceConfigs,
    fetchHypzYylwServiceConfigs,
    fetchHypzZwlwServiceConfigs,
    fetchInitHypzAdzsServiceConfigs,
    fetchInitHypzYylwServiceConfigs,
    fetchInitHypzZwlwServiceConfigs,
    fetchHypzList,
    fetchHypzMeta,
    fetchSaveHypzAdzsServiceConfig,
    fetchSaveHypzYylwServiceConfig,
    fetchSaveHypzZwlwServiceConfig,
    fetchSyncDakaBalance,
    fetchSyncHypzBalance,
    fetchUpdateHypz,
    type HypzItem,
    type HypzSyncBalanceResult,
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
  import {
    BIZ_CATEGORY_LABEL_MAP as bizCategoryLabelMap,
    FALLBACK_BIZ_CATEGORY_OPTIONS as fallbackBizCategoryOptions,
    createEmptyBizCategoryStats,
    inferBizCategoryByPt,
    normalizeBizCategoryLabel,
    normalizeBizCategoryValue,
    parseBizCategoryStats,
    type BizCategoryOption
  } from './modules/biz-category'
  import {
    DAKA_TYPE_OPTIONS as dakaTypeOptions,
    createDefaultDakaGoods,
    createEmptyDakaGood,
    normalizeDakaType,
    parseDakaGoods,
    shouldResetDakaGoodsByTypeSwitch,
    type DakaGoodsRow
  } from './modules/daka-goods'
  import {
    createDefaultPaperServiceRows,
    getCorePaperServiceKeySet,
    normalizePaperServiceKey,
    normalizePaperServiceRows,
    type PaperServiceType,
    type YylwServiceRow
  } from './modules/yylw-service'

  defineOptions({ name: 'Hypz' })

  interface HypzForm {
    biz_category: string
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
    order_sync_kg: 0 | 1
    rzfs: 1 | 2 | 3 | 4
    gonggong_cs: Record<string, string>
    gonggong_tou: Record<string, string>
    zt: 0 | 1
    beizhu: string
    apis: ApiConfigRow[]
    goods_pz: DakaGoodsRow[]
  }

  type AuthMode = 1 | 2 | 3 | 4
  type CredentialField = 'user' | 'pass' | 'token' | 'cookie'
  interface BuiltInTypeProfile {
    rzfs: AuthMode
    required: CredentialField[]
  }

  const CUSTOM_TYPE_VALUE = '__custom__'
  type YylwServiceFormRow = YylwServiceRow & { isCustom?: boolean }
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
    yylw: { rzfs: 1, required: ['user', 'pass'] },
    zwlw: { rzfs: 1, required: ['user', 'pass'] },
    adzs: { rzfs: 2, required: ['token'] },
    yyzhs: { rzfs: 3, required: ['token'] },
    xxtgf: { rzfs: 2, required: ['token'] },
    zjygf: { rzfs: 2, required: ['token'] },
    moocgf: { rzfs: 2, required: ['token'] },
    zykgf: { rzfs: 2, required: ['token'] }
  }
  const fallbackTypeOptions: HypzTypeOption[] = [
    { value: '29', label: '29平台' },
    { value: 'xuemei', label: '学妹' },
    { value: 'liunian', label: '流年' },
    { value: '1122', label: '1122' },
    { value: 'axx', label: '爱学习' },
    { value: 'xxtgf', label: '学习通团购' },
    { value: 'zjygf', label: '职教云团购' },
    { value: 'hzw', label: 'HZW' },
    { value: 'yylw', label: '优优论文' },
    { value: 'zwlw', label: '智文论文' },
    { value: 'adzs', label: '爱点助手' },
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
    pt: '',
    biz_category: 'wangke'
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
  const bizCategoryTabs = ref<BizCategoryOption[]>(fallbackBizCategoryOptions)
  const bizCategoryStats = ref<Record<string, number>>(createEmptyBizCategoryStats())
  const typeAuthModeMap = ref<Record<string, AuthMode>>({})
  const yylwServices = ref<YylwServiceFormRow[]>(
    createDefaultPaperServiceRows('yylw').map((row) => ({ ...row, isCustom: false }))
  )
  const yylwServiceLoading = ref(false)
  const yylwServiceLoaded = ref(false)
  const yylwServiceLoadedType = ref<PaperServiceType | ''>('')
  const yylwLoadedServiceKeys = ref<string[]>([])
  const selectedType = ref<string>(CUSTOM_TYPE_VALUE)
  const customTypeInput = ref('')
  const currentBizCategory = computed(() =>
    normalizeBizCategoryValue(form.biz_category || query.biz_category, form.pt)
  )
  const isDakaCategory = computed(
    () => normalizeBizCategoryValue(form.biz_category, form.pt) === 'daka'
  )
  const isTaishanDakaType = computed(
    () => isDakaCategory.value && normalizeDakaType(form.pt) === 'taishan'
  )
  const isCustomType = computed(() => selectedType.value === CUSTOM_TYPE_VALUE)
  const showTemplateConfigEditor = computed(() => !isDakaCategory.value && isCustomType.value)
  const requiredCredentialSet = computed<Set<CredentialField>>(() => {
    if (isDakaCategory.value) {
      if (isTaishanDakaType.value) {
        return new Set(['user', 'token'])
      }
      return new Set(['token'])
    }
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
  const currentCategoryTypeOptions = computed(() =>
    backendTypeOptions.value.filter((item) => {
      const itemCategory = inferBizCategoryByPt(item.value)
      if (itemCategory === 'daka') return false
      return itemCategory === currentBizCategory.value
    })
  )
  const currentPaperServiceType = computed<PaperServiceType | ''>(() => {
    if (currentBizCategory.value !== 'lunwen') return ''
    return normalizePaperServiceTypeKey(form.pt)
  })
  const paperServiceAllowCustom = computed(() => currentPaperServiceType.value === 'yylw')
  const isPaperServiceLunwenType = computed(() => Boolean(currentPaperServiceType.value))
  const typeLabelMap = computed<Record<string, string>>(() => {
    const map: Record<string, string> = {}
    backendTypeOptions.value.forEach((item) => {
      const key = normalizeTypeKey(item.value)
      if (!key) return
      map[key] = item.label || item.value
    })
    return map
  })

  const rules: FormRules<HypzForm> = {
    name: [{ required: true, message: '请输入接口名称', trigger: 'blur' }],
    pt: [{ required: true, message: '请选择接口类型', trigger: 'blur' }],
    url: [{ required: true, message: '请输入接口地址', trigger: 'blur' }],
    user: [{ validator: buildCredentialValidator('user', '账号'), trigger: 'blur' }],
    pass: [{ validator: buildCredentialValidator('pass', '密码'), trigger: 'blur' }],
    token: [{ validator: buildCredentialValidator('token', 'Token'), trigger: 'blur' }],
    cookie: [{ validator: buildCredentialValidator('cookie', 'Cookie'), trigger: 'blur' }]
  }

  const columnChecks = ref<ColumnOption<HypzItem>[]>([
    { type: 'selection', width: 48, disabled: true, fixed: 'left' },
    {
      prop: 'operation',
      label: '操作',
      width: 170,
      useSlot: true,
      align: 'center',
      fixed: 'left',
      disabled: true
    },
    { prop: 'hid', label: 'ID', width: 90, align: 'center', sortable: true },
    { prop: 'biz_category', label: '分类', minWidth: 110, useSlot: true, align: 'center' },
    { prop: 'pt', label: '类型', minWidth: 100, useSlot: true, align: 'center' },
    { prop: 'name', label: '货源名称', minWidth: 150, showOverflowTooltip: true },
    { prop: 'status', label: '状态', width: 110, useSlot: true, align: 'center' },
    {
      prop: 'order_sync_kg',
      label: '订单同步',
      width: 110,
      useSlot: true,
      align: 'center'
    },
    { prop: 'url', label: '接口地址', minWidth: 230, showOverflowTooltip: true },
    { prop: 'money', label: '余额', width: 110, align: 'center' },
    { prop: 'addtime', label: '创建时间', width: 170, align: 'center' }
  ])

  const tableColumns = computed(() =>
    columnChecks.value.filter((col) => {
      const visible = col.visible ?? col.checked
      return visible !== false
    })
  )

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

  watch(
    () => form.biz_category,
    (value) => {
      const category = normalizeBizCategoryValue(value, form.pt)
      if (category !== 'daka') return
      if (!form.pt) {
        form.pt = dakaTypeOptions[0]?.value || 'baitan'
      }
      form.rzfs = 1
      if (!Array.isArray(form.goods_pz) || form.goods_pz.length === 0) {
        form.goods_pz = createDefaultDakaGoods(form.pt)
      }
    }
  )

  watch(
    () => [dialogVisible.value, form.biz_category, form.pt],
    ([visible]) => {
      if (!visible) return
      const type = resolvePaperServiceType()
      if (!type) return
      if (yylwServiceLoading.value) return
      if (yylwServiceLoaded.value && yylwServiceLoadedType.value === type) return
      loadYylwServiceConfigs()
    }
  )

  function normalizeTypeKey(typeValue: unknown) {
    return String(typeValue || '')
      .trim()
      .toLowerCase()
  }

  function normalizePaperServiceTypeKey(typeValue: unknown): PaperServiceType | '' {
    const type = normalizeTypeKey(typeValue)
    if (type === 'yylw' || type === 'youyou') {
      return 'yylw'
    }
    if (type === 'zwlw' || type === 'zhiwen') {
      return 'zwlw'
    }
    if (type === 'adzs' || type === 'adlw' || type === 'aidian') {
      return 'adzs'
    }
    return ''
  }

  function getBizCategoryLabel(value: unknown) {
    const key = normalizeBizCategoryValue(value)
    return bizCategoryLabelMap[key] || key || '-'
  }

  function getBizCategoryCount(value: unknown) {
    const key = normalizeBizCategoryValue(value)
    return Number(bizCategoryStats.value[key] || 0)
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
      if (isTaishanDakaType.value && field === 'user') {
        const userText = String(form.user ?? '').trim()
        const passText = String(form.pass ?? '').trim()
        if (!userText && !passText) {
          callback(new Error('请填写 UID，或填写 Key 作为账号兜底'))
          return
        }
        callback()
        return
      }
      if (!requiredCredentialSet.value.has(field)) {
        callback()
        return
      }
      const text = String(value ?? '').trim()
      if (!text) {
        const requiredLabel =
          isDakaCategory.value && field === 'user'
            ? '账号'
            : isDakaCategory.value && field === 'pass'
              ? '密码'
              : label
        callback(new Error(`请输入${requiredLabel}`))
        return
      }
      callback()
    }
  }

  function createEmptyForm(): HypzForm {
    const category = normalizeBizCategoryValue(query.biz_category || 'wangke')
    const defaultDakaType = dakaTypeOptions[0]?.value || 'baitan'
    return {
      biz_category: category,
      pt: category === 'daka' ? defaultDakaType : '',
      name: '',
      url: '',
      user: '',
      pass: '',
      token: '',
      ip: '',
      cookie: '',
      moneyyz: '',
      status: '0',
      order_sync_kg: 1,
      rzfs: 1,
      gonggong_cs: { auth: 'uid_key_param', baseUrl: '' },
      gonggong_tou: {},
      zt: 1,
      beizhu: '',
      apis: createBuiltInPresetApis(),
      goods_pz: category === 'daka' ? createDefaultDakaGoods(defaultDakaType) : []
    }
  }

  function getTypeLabel(typeValue: unknown) {
    const raw = String(typeValue || '').trim()
    if (!raw) return '-'
    const key = normalizeTypeKey(raw)
    return typeLabelMap.value[key] || raw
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
      const rawBizCategories = Array.isArray(meta?.bizCategoryOptions)
        ? meta.bizCategoryOptions
        : []
      const normalizedBizCategories = rawBizCategories
        .map((item) => ({
          value: normalizeBizCategoryValue(item?.value),
          label: normalizeBizCategoryLabel(item?.value, item?.label)
        }))
        .filter((item) => item.value && item.label)
      bizCategoryTabs.value =
        normalizedBizCategories.length > 0 ? normalizedBizCategories : fallbackBizCategoryOptions
      bizCategoryStats.value = parseBizCategoryStats(meta?.bizCategoryStats, bizCategoryTabs.value)
      if (!bizCategoryTabs.value.some((item) => item.value === query.biz_category)) {
        query.biz_category = bizCategoryTabs.value[0]?.value || 'wangke'
      }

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
      bizCategoryTabs.value = fallbackBizCategoryOptions
      bizCategoryStats.value = createEmptyBizCategoryStats()
      if (!bizCategoryTabs.value.some((item) => item.value === query.biz_category)) {
        query.biz_category = bizCategoryTabs.value[0]?.value || 'wangke'
      }
      typeAuthModeMap.value = {}
    }
  }

  function resolvePaperServiceType(typeValue: unknown = form.pt): PaperServiceType | '' {
    const fromCurrent = normalizePaperServiceTypeKey(typeValue)
    if (fromCurrent) {
      return fromCurrent
    }
    return normalizePaperServiceTypeKey(selectedType.value)
  }

  function currentPaperServiceName(type: PaperServiceType) {
    if (type === 'zwlw') return '智文论文'
    if (type === 'adzs') return '爱点助手'
    return '优优论文'
  }

  async function fetchPaperServiceConfigs(type: PaperServiceType) {
    if (type === 'adzs') {
      return fetchHypzAdzsServiceConfigs()
    }
    if (type === 'zwlw') {
      return fetchHypzZwlwServiceConfigs()
    }
    return fetchHypzYylwServiceConfigs()
  }

  async function fetchSavePaperServiceConfig(
    type: PaperServiceType,
    payload: { serviceKey: string; serviceName: string; price: number; status: 0 | 1 }
  ) {
    if (type === 'adzs') {
      return fetchSaveHypzAdzsServiceConfig(payload)
    }
    if (type === 'zwlw') {
      return fetchSaveHypzZwlwServiceConfig(payload)
    }
    return fetchSaveHypzYylwServiceConfig(payload)
  }

  async function fetchDeletePaperServiceConfig(type: PaperServiceType, serviceKey: string) {
    if (type === 'adzs') {
      return fetchDeleteHypzAdzsServiceConfig(serviceKey)
    }
    if (type === 'zwlw') {
      return fetchDeleteHypzZwlwServiceConfig(serviceKey)
    }
    return fetchDeleteHypzYylwServiceConfig(serviceKey)
  }

  async function fetchInitPaperServiceConfigs(type: PaperServiceType) {
    if (type === 'adzs') {
      return fetchInitHypzAdzsServiceConfigs()
    }
    if (type === 'zwlw') {
      return fetchInitHypzZwlwServiceConfigs()
    }
    return fetchInitHypzYylwServiceConfigs()
  }

  async function loadYylwServiceConfigs(force = false) {
    const type = resolvePaperServiceType()
    if (!type) {
      yylwServices.value = createDefaultPaperServiceRows('yylw').map((row) => ({
        ...row,
        isCustom: false
      }))
      yylwLoadedServiceKeys.value = []
      yylwServiceLoaded.value = false
      yylwServiceLoadedType.value = ''
      return
    }
    if (!force && yylwServiceLoaded.value && yylwServiceLoadedType.value === type) return
    yylwServiceLoading.value = true
    try {
      const rows = await fetchPaperServiceConfigs(type)
      const coreServiceKeys = getCorePaperServiceKeySet(type)
      yylwServices.value = normalizePaperServiceRows(type, rows).map((row) => ({
        ...row,
        isCustom: !coreServiceKeys.has(normalizeYylwServiceKey(row.serviceKey, type))
      }))
      yylwLoadedServiceKeys.value = yylwServices.value
        .map((row) => normalizeYylwServiceKey(row.serviceKey, type))
        .filter(Boolean)
      yylwServiceLoaded.value = true
      yylwServiceLoadedType.value = type
    } catch (error) {
      yylwServices.value = createDefaultPaperServiceRows(type).map((row) => ({
        ...row,
        isCustom: false
      }))
      yylwLoadedServiceKeys.value = []
      yylwServiceLoaded.value = false
      yylwServiceLoadedType.value = ''
      ElMessage.error(
        resolveRequestErrorMessage(error, `${currentPaperServiceName(type)}服务配置加载失败`)
      )
    } finally {
      yylwServiceLoading.value = false
    }
  }

  function normalizeYylwServiceKey(value: unknown, type: PaperServiceType = 'yylw') {
    return normalizePaperServiceKey(value, type)
  }

  function addYylwServiceRow() {
    if (!paperServiceAllowCustom.value) {
      const type = resolvePaperServiceType()
      const label = type ? currentPaperServiceName(type) : '当前论文类型'
      ElMessage.warning(`${label}仅支持默认服务配置`)
      return
    }
    yylwServices.value.push({
      serviceKey: '',
      serviceName: '',
      price: 0,
      status: 1,
      isCustom: true
    } as YylwServiceFormRow)
  }

  function removeYylwServiceRow(index: number) {
    if (!paperServiceAllowCustom.value) {
      const type = resolvePaperServiceType()
      const label = type ? currentPaperServiceName(type) : '当前论文类型'
      ElMessage.warning(`${label}默认项不可删除`)
      return
    }
    yylwServices.value.splice(index, 1)
  }

  function prepareYylwServiceRowsForSave() {
    const source = Array.isArray(yylwServices.value) ? yylwServices.value : []
    const out: Array<{ serviceKey: string; serviceName: string; price: number; status: 0 | 1 }> = []
    const keySet = new Set<string>()
    const activeType = resolvePaperServiceType() || 'yylw'
    source.forEach((row, idx) => {
      const serviceKey = normalizeYylwServiceKey(row.serviceKey, activeType)
      if (!serviceKey) {
        throw new Error(`第 ${idx + 1} 行：serviceKey 不能为空`)
      }
      if (!/^[a-z0-9][a-z0-9_-]{0,63}$/.test(serviceKey)) {
        throw new Error(`第 ${idx + 1} 行：serviceKey 格式不正确（仅支持小写字母/数字/_/-）`)
      }
      if (keySet.has(serviceKey)) {
        throw new Error(`serviceKey 重复：${serviceKey}`)
      }
      keySet.add(serviceKey)

      const price = Number(row.price || 0)
      out.push({
        serviceKey,
        serviceName: String(row.serviceName || '').trim(),
        price: Number.isFinite(price) && price >= 0 ? Number(price.toFixed(2)) : 0,
        status: toBinaryFlag(row.status)
      })
    })
    return out
  }

  async function saveAllYylwServices() {
    const type = resolvePaperServiceType()
    if (!type) return
    const rows = prepareYylwServiceRowsForSave()
    const nextKeySet = new Set(rows.map((row) => row.serviceKey))
    const removeKeys = yylwLoadedServiceKeys.value.filter((key) => !nextKeySet.has(key))

    for (const row of rows) {
      await fetchSavePaperServiceConfig(type, {
        serviceKey: row.serviceKey,
        serviceName: row.serviceName,
        price: row.price,
        status: row.status
      })
    }
    for (const key of removeKeys) {
      await fetchDeletePaperServiceConfig(type, key)
    }
    await loadYylwServiceConfigs(true)
  }

  async function handleInitYylwServices() {
    const type = resolvePaperServiceType()
    if (!type) return
    const serviceName = currentPaperServiceName(type)
    try {
      await ElMessageBox.confirm(
        `确认将${serviceName}服务配置重置为默认值吗？该操作会恢复默认价格与状态。`,
        '重置确认',
        {
          type: 'warning',
          confirmButtonText: '确认重置',
          cancelButtonText: '取消'
        }
      )
      yylwServiceLoading.value = true
      await fetchInitPaperServiceConfigs(type)
      ElMessage.success(`${serviceName}服务配置重置完成`)
      await loadYylwServiceConfigs(true)
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '服务配置重置失败'))
    } finally {
      yylwServiceLoading.value = false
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
    const paperType = resolvePaperServiceType(typeValue)
    if (
      paperType &&
      !yylwServiceLoading.value &&
      (!yylwServiceLoaded.value || yylwServiceLoadedType.value !== paperType)
    ) {
      loadYylwServiceConfigs()
    }
  }

  function chooseDakaType(typeValue: string) {
    const prevType = form.pt
    form.pt = String(typeValue || '').trim()
    if (shouldResetDakaGoodsByTypeSwitch(form.goods_pz, prevType)) {
      form.goods_pz = createDefaultDakaGoods(form.pt)
    }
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

  function toBinaryFlag(value: unknown): 0 | 1 {
    return Number(value) === 0 ? 0 : 1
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
    form.biz_category = normalizeBizCategoryValue(source.biz_category, source.pt)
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
    form.order_sync_kg = toFlag(source.order_sync_kg, 1)

    form.rzfs = Number(source.rzfs || 1) as 1 | 2 | 3 | 4
    form.gonggong_cs = parseJsonObject(source.gonggong_cs) as Record<string, string>
    form.gonggong_tou = parseJsonObject(source.gonggong_tou) as Record<string, string>
    form.zt = toFlag(source.zt, 1)
    form.beizhu = String(source.beizhu || source.name || '')
    form.goods_pz =
      form.biz_category === 'daka' ? parseDakaGoods(source.goods_pz, true, form.pt) : []

    const baseApis = createBuiltInPresetApis()
    form.apis = baseApis.map((api) => ({
      ...parseApiPz(source[`${api.code}_pz`], api),
      enabled: toFlag(source[`${api.code}_kg`], api.enabled)
    }))
  }

  function buildSubmitPayload() {
    const bizCategory = normalizeBizCategoryValue(form.biz_category, form.pt)
    const keepDakaCredentials = bizCategory === 'daka' && normalizeDakaType(form.pt) === 'taishan'
    const normalizedGoods = (form.goods_pz || [])
      .map((item) => {
        const price = Number(item.price || 0)
        return {
          type: String(item.type || '').trim(),
          name: String(item.name || '').trim(),
          price: Number.isFinite(price) ? price : 0,
          status: toBinaryFlag(item.status)
        }
      })
      .filter((item) => item.type || item.name)

    const payload: Record<string, unknown> = {
      biz_category: bizCategory,
      pt: form.pt.trim(),
      name: form.name.trim(),
      url: form.url.trim(),
      user: bizCategory === 'daka' && !keepDakaCredentials ? '' : form.user.trim(),
      pass: bizCategory === 'daka' && !keepDakaCredentials ? '' : form.pass.trim(),
      token: form.token.trim(),
      ip: bizCategory === 'daka' ? '' : form.ip.trim(),
      cookie: bizCategory === 'daka' ? '' : form.cookie,
      moneyyz: form.moneyyz.trim(),
      status: form.status,
      order_sync_kg: form.order_sync_kg,
      rzfs: bizCategory === 'daka' ? 2 : form.rzfs,
      gonggong_cs: JSON.stringify(form.gonggong_cs || {}),
      gonggong_tou: JSON.stringify(form.gonggong_tou || {}),
      zt: form.zt,
      beizhu: String(form.beizhu || form.name || '').trim()
    }
    if (bizCategory === 'daka') {
      payload.goods_pz = JSON.stringify(normalizedGoods)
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
    if (error.code === 401) return '请先登录或登录已过期'
    if (error.code === 403) return '当前账号无权限'
    if (error.code === 404) return '接口或记录不存在'
    if (error.code >= 500) {
      const msg = String(error.message || '')
      if (
        msg.includes('aidian_price_config') ||
        msg.includes('zwlw') ||
        msg.includes('adzs') ||
        msg.includes('serviceKey') ||
        msg.includes('zhiwen') ||
        msg.includes('aidian')
      ) {
        return msg
      }
      return '后端服务异常，请稍后重试'
    }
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
        pt: query.pt || undefined,
        biz_category: query.biz_category || undefined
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

  function changeBizCategory(category: string) {
    query.biz_category = normalizeBizCategoryValue(category)
    loadList(true)
  }

  function handleBizTabChange(name: string | number) {
    changeBizCategory(String(name || 'wangke'))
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
    form.biz_category = normalizeBizCategoryValue(query.biz_category)
    if (form.biz_category === 'daka') {
      selectedType.value = CUSTOM_TYPE_VALUE
      customTypeInput.value = ''
      form.pt = dakaTypeOptions[0]?.value || 'baitan'
      form.rzfs = 1
      form.goods_pz = createDefaultDakaGoods(form.pt)
    } else {
      if (currentCategoryTypeOptions.value.length > 0) {
        if (form.biz_category === 'lunwen') {
          const yylwOption = currentCategoryTypeOptions.value.find(
            (item) => normalizeTypeKey(item.value) === 'yylw'
          )
          const adzsOption = currentCategoryTypeOptions.value.find(
            (item) => normalizeTypeKey(item.value) === 'adzs'
          )
          const zwlwOption = currentCategoryTypeOptions.value.find(
            (item) => normalizeTypeKey(item.value) === 'zwlw'
          )
          chooseType(
            yylwOption?.value ||
              adzsOption?.value ||
              zwlwOption?.value ||
              currentCategoryTypeOptions.value[0].value
          )
        } else {
          chooseType(currentCategoryTypeOptions.value[0].value)
        }
      } else {
        chooseType(CUSTOM_TYPE_VALUE)
      }
    }
    dialogVisible.value = true
    yylwServiceLoaded.value = false
    yylwServiceLoadedType.value = ''
    formRef.value?.clearValidate()
  }

  function openEditDialog(row: HypzItem) {
    isEdit.value = true
    editingId.value = row.hid
    fillFormFromRow(row)
    if (normalizeBizCategoryValue(form.biz_category, row.pt) === 'daka') {
      selectedType.value = CUSTOM_TYPE_VALUE
      customTypeInput.value = ''
      form.pt = String(row.pt || dakaTypeOptions[0]?.value || 'baitan')
      form.rzfs = 1
    } else {
      applyTypeSelectorByPt(String(row.pt || ''))
    }
    dialogVisible.value = true
    yylwServiceLoaded.value = false
    yylwServiceLoadedType.value = ''
    formRef.value?.clearValidate()
  }

  async function handleStatusChange(row: HypzItem, status: 0 | 1) {
    const old = String(row.status || '0')
    row.status = String(status)
    try {
      await fetchUpdateHypz(row.hid, { status: String(status) })
      ElMessage.success('状态更新成功')
    } catch (error) {
      row.status = old
      ElMessage.error(resolveRequestErrorMessage(error, '状态更新失败'))
    }
  }

  async function handleOrderSyncChange(row: HypzItem, orderSyncKg: 0 | 1) {
    const old = toFlag(row.order_sync_kg, 1)
    row.order_sync_kg = orderSyncKg
    try {
      await fetchUpdateHypz(row.hid, { order_sync_kg: orderSyncKg })
      ElMessage.success(`订单同步已${orderSyncKg === 1 ? '开启' : '关闭'}`)
    } catch (error) {
      row.order_sync_kg = old
      ElMessage.error(resolveRequestErrorMessage(error, '订单同步更新失败'))
    }
  }

  function getSelectedIds() {
    return selectedRows.value.map((item) => item.hid).filter((id) => Number(id) > 0)
  }

  function isDakaRow(row: Pick<HypzItem, 'biz_category' | 'pt'>) {
    return normalizeBizCategoryValue(row.biz_category, row.pt) === 'daka'
  }

  function resolveSyncGroups(ids: number[], rows: HypzItem[] = []) {
    const safeIds = Array.from(
      new Set(ids.map((id) => Number(id)).filter((id) => Number.isFinite(id) && id > 0))
    )
    const idSet = new Set(safeIds)
    const rowMap = new Map<number, HypzItem>()
    rows.forEach((row) => {
      const hid = Number(row.hid)
      if (idSet.has(hid)) {
        rowMap.set(hid, row)
      }
    })
    list.value.forEach((row) => {
      const hid = Number(row.hid)
      if (idSet.has(hid) && !rowMap.has(hid)) {
        rowMap.set(hid, row)
      }
    })

    const dakaIds: number[] = []
    const normalIds: number[] = []
    safeIds.forEach((id) => {
      const row = rowMap.get(id)
      if (row && isDakaRow(row)) {
        dakaIds.push(id)
      } else {
        normalIds.push(id)
      }
    })
    return { safeIds, dakaIds, normalIds }
  }

  function mergeSyncResults(results: HypzSyncBalanceResult[]): HypzSyncBalanceResult {
    const seed: HypzSyncBalanceResult = {
      total: 0,
      success: 0,
      failed: 0,
      skipped: 0,
      updatedAt: new Date().toISOString(),
      details: []
    }
    return results.reduce<HypzSyncBalanceResult>((acc, item) => {
      acc.total += Number(item.total || 0)
      acc.success += Number(item.success || 0)
      acc.failed += Number(item.failed || 0)
      acc.skipped += Number(item.skipped || 0)
      const accDetails = Array.isArray(acc.details) ? acc.details : (acc.details = [])
      if (Array.isArray(item.details) && accDetails.length < 20) {
        accDetails.push(...item.details.slice(0, 20 - accDetails.length))
      }
      if (item.updatedAt) {
        acc.updatedAt = String(item.updatedAt)
      }
      return acc
    }, seed)
  }

  async function handleSyncBalanceByIds(
    ids: number[],
    scene: 'single' | 'batch',
    rows: HypzItem[] = []
  ) {
    const { safeIds, dakaIds, normalIds } = resolveSyncGroups(ids, rows)
    if (!safeIds.length) {
      ElMessage.warning('请先选择货源')
      return
    }

    try {
      const results: HypzSyncBalanceResult[] = []
      if (normalIds.length > 0) {
        results.push(await fetchSyncHypzBalance(normalIds))
      }
      if (dakaIds.length > 0) {
        results.push(await fetchSyncDakaBalance(dakaIds))
      }
      const result = mergeSyncResults(results)
      const summary = `成功 ${Number(result.success || 0)}，失败 ${Number(result.failed || 0)}，跳过 ${Number(result.skipped || 0)}`
      ElMessage.success(
        scene === 'single' ? `余额同步完成：${summary}` : `批量同步完成：${summary}`
      )
      await loadList()
    } catch (error) {
      ElMessage.error(resolveRequestErrorMessage(error, '余额同步失败'))
    }
  }

  async function handleSyncBalanceByRow(row: HypzItem) {
    await handleSyncBalanceByIds([row.hid], 'single', [row])
  }

  async function handleBatchSyncBalance() {
    await handleSyncBalanceByIds(getSelectedIds(), 'batch', selectedRows.value)
  }

  async function handleBatchCommand(command: string | number | object) {
    const action = String(command || '')
    if (action === 'syncBalance') {
      await handleBatchSyncBalance()
      return
    }
    if (action === 'delete') {
      await handleBatchDelete()
    }
  }

  async function handleDelete(row: HypzItem) {
    try {
      await ElMessageBox.confirm(`确认删除货源「${row.name || row.hid}」吗？`, '删除确认', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
      await fetchDeleteHypzs([row.hid])
      ElMessage.success('删除成功')
      await loadTypeMeta()
      await loadList()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(resolveRequestErrorMessage(error, '删除失败'))
    }
  }

  async function handleBatchDelete() {
    const ids = getSelectedIds()
    if (!ids.length) {
      ElMessage.warning('请选择要删除的记录')
      return
    }
    try {
      await ElMessageBox.confirm(`确认删除已选 ${ids.length} 条货源记录吗？`, '批量删除确认', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
      await fetchDeleteHypzs(ids)
      ElMessage.success('批量删除成功')
      await loadTypeMeta()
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

  function addDakaGood() {
    form.goods_pz.push(createEmptyDakaGood())
  }

  function removeDakaGood(index: number) {
    form.goods_pz.splice(index, 1)
  }

  function resetDakaGoods() {
    form.goods_pz = createDefaultDakaGoods(form.pt)
  }

  async function handleSubmit() {
    if (!formRef.value) return
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return

    const payload = buildSubmitPayload()
    saving.value = true
    try {
      if (isPaperServiceLunwenType.value) {
        await saveAllYylwServices()
      }
      if (isEdit.value && editingId.value) {
        await fetchUpdateHypz(editingId.value, payload)
      } else {
        await fetchCreateHypz(payload)
      }
      ElMessage.success('保存成功')
      dialogVisible.value = false
      await loadTypeMeta()
      await loadList(true)
    } catch (error) {
      const localMessage = error instanceof Error ? String(error.message || '').trim() : ''
      ElMessage.error(localMessage || resolveRequestErrorMessage(error, '保存失败'))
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
    margin-bottom: 12px;
    :deep(.el-tabs__header) {
      margin-bottom: 10px;
    }

    :deep(.el-tabs__content) {
      display: none;
    }

    :deep(.el-tabs__item) {
      height: 36px;
      line-height: 36px;
      padding: 0 14px;
      font-weight: 500;
    }
  }

  .tab-label-wrap {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .tab-badge {
    min-width: 24px;
    height: 18px;
    padding: 0 6px;
    border-radius: 4px;
    background: #f2f3f5;
    color: #606266;
    font-size: 12px;
    line-height: 18px;
    text-align: center;
  }

  :deep(.el-tabs__item.is-active .tab-badge) {
    background: #409eff;
    color: #fff;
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

  .daka-goods-wrap {
    width: 100%;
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
