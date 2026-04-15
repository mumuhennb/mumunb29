<template>
  <div class="grzx-dlgl-page art-full-height">
    <div class="user-page art-full-height">
      <DlglUserSearch
        v-show="showSearchBar"
        v-model="searchForm"
        @search="handleSearch"
        @reset="handleResetSearch"
      />

      <ElCard class="art-table-card mt-3" shadow="never">
        <ArtTableHeader
          v-model:columns="columnChecks"
          v-model:showSearchBar="showSearchBar"
          :loading="loading"
          @refresh="refreshData"
        >
          <template #left>
            <ElSpace wrap>
              <ElButton @click="openAddDialog" :disabled="!userHtkhEnabled" v-ripple>新增代理</ElButton>
              <ElTag v-if="!userHtkhEnabled" type="warning" effect="plain">站点已关闭新增代理</ElTag>
              <ElButton v-if="canCrossRecharge" type="success" @click="openCrossDialog" v-ripple>
                跨户充值
              </ElButton>
              <ElButton v-if="isManager" type="danger" @click="handleBatchDelete" v-ripple>
                批量删除
              </ElButton>
            </ElSpace>
          </template>
        </ArtTableHeader>

        <ArtTable
          :loading="loading"
          :data="data"
          :columns="columns"
          :pagination="pagination"
          @selection-change="handleSelectionChange"
          @pagination:size-change="handleSizeChange"
          @pagination:current-change="handleCurrentChange"
        />
      </ElCard>
    </div>
  </div>

  <ElDialog v-model="addDialogVisible" title="新增代理" width="520px" @closed="resetAddForm">
    <ElForm ref="addFormRef" :model="addForm" :rules="addRules" label-width="100px">
      <ElFormItem label="昵称" prop="name">
        <ElInput v-model.trim="addForm.name" placeholder="请输入昵称" />
      </ElFormItem>
      <ElFormItem label="账号(QQ)" prop="user">
        <ElInput v-model.trim="addForm.user" placeholder="请输入账号(QQ号)" />
      </ElFormItem>
      <ElFormItem label="登录密码" prop="pass">
        <ElInput
          v-model.trim="addForm.pass"
          type="password"
          show-password
          :placeholder="`请输入登录密码（默认：${defaultPass}）`"
        />
      </ElFormItem>
      <ElFormItem label="选择等级" prop="addprice">
        <ElSelect v-model="addForm.addprice" placeholder="请选择等级" class="w-full">
          <ElOption
            v-for="item in levelOptions"
            :key="item.rate"
            :label="`${item.name} [费率:${item.rate}]`"
            :value="item.rate"
            :disabled="isAddLevelDisabled(item)"
          />
        </ElSelect>
        <div class="mt-2 text-xs text-[var(--el-text-color-secondary)]">{{
          addBudgetInlineText
        }}</div>
      </ElFormItem>
    </ElForm>
    <template #footer>
      <ElButton @click="addDialogVisible = false">取消</ElButton>
      <ElButton type="primary" @click="handleAddSubmit">保存</ElButton>
    </template>
  </ElDialog>

  <ElDialog v-model="rateDialogVisible" title="修改费率" width="460px" @closed="resetRateForm">
    <ElForm ref="rateFormRef" :model="rateForm" :rules="rateRules" label-width="100px">
      <ElFormItem label="选择等级" prop="addprice">
        <ElSelect v-model="rateForm.addprice" placeholder="请选择等级" class="w-full">
          <ElOption
            v-for="item in levelOptions"
            :key="item.rate"
            :label="`${item.name} [费率:${item.rate}]`"
            :value="item.rate"
          />
        </ElSelect>
      </ElFormItem>
    </ElForm>
    <template #footer>
      <ElButton @click="rateDialogVisible = false">取消</ElButton>
      <ElButton type="primary" @click="handleRateSubmit">保存</ElButton>
    </template>
  </ElDialog>

  <ElDialog v-model="crossDialogVisible" title="跨户充值" width="420px" @closed="resetCrossForm">
    <ElForm ref="crossFormRef" :model="crossForm" :rules="crossRules" label-width="100px">
      <ElFormItem label="UID" prop="uid">
        <ElInputNumber v-model="crossForm.uid" :min="1" class="w-full" controls-position="right" />
      </ElFormItem>
      <ElFormItem label="金额" prop="money">
        <ElInputNumber
          v-model="crossForm.money"
          :min="0.01"
          :precision="2"
          class="w-full"
          controls-position="right"
        />
      </ElFormItem>
    </ElForm>
    <template #footer>
      <ElButton @click="crossDialogVisible = false">取消</ElButton>
      <ElButton type="primary" @click="handleCrossSubmit">保存</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import { useWindowSize } from '@vueuse/core'
  import { computed, h, onMounted, reactive, ref, watch } from 'vue'
  import type { FormInstance, FormRules } from 'element-plus'
  import { ElImage, ElMessage, ElMessageBox, ElSwitch, ElTag, ElTooltip } from 'element-plus'
  import ArtButtonTable from '@/components/core/forms/art-button-table/index.vue'
  import { useTable } from '@/hooks/core/useTable'
  import { useUserStore } from '@/store/modules/user'
  import ArtButtonMore, {
    type ButtonMoreItem
  } from '@/components/core/forms/art-button-more/index.vue'
  import {
    batchDeleteDlglAgents,
    closeDlglAgentKey,
    createDlglAgent,
    deductDlglAgent,
    crossRechargeDlglAgent,
    deleteDlglAgent,
    fetchDlglAgentDetail,
    fetchDlglAgentList,
    fetchDlglLevelOptions,
    openDlglAgentKey,
    rechargeDlglAgent,
    resetDlglAgentPassword,
    setDlglInviteCode,
    toggleDlglCzAuth,
    updateDlglAgentActive,
    updateDlglAgentRate,
    type DlglAgentItem,
    type DlglAgentListParams,
    type DlglLevelItem
  } from '@/api/grzx/dlglapi'
  import DlglUserSearch from '@/components/grzx/dlgl/user-search.vue'

  defineOptions({ name: 'GrzxDlgl' })

  type AgentRow = DlglAgentItem

  const userStore = useUserStore()
  const roleKeys = computed(() =>
    Array.isArray(userStore.info?.roles)
      ? userStore.info.roles.map((item) => String(item || '').trim().toUpperCase())
      : []
  )
  const isManager = computed(() => {
    return roleKeys.value.includes('R_SUPER') || roleKeys.value.includes('R_ADMIN')
  })
  const profileKuahu = computed(() => String(userStore.info?.profile?.kuahu ?? '').trim())
  const crossRechargeEnabled = ref<boolean | null>(null)
  const canCrossRecharge = computed(() => {
    if (crossRechargeEnabled.value !== null) return crossRechargeEnabled.value
    return profileKuahu.value === '1'
  })

  const searchForm = ref<DlglAgentListParams>({
    type: 1,
    qq: '',
    status: ''
  })
  const { width } = useWindowSize()
  const isMobile = computed(() => width.value <= 768)
  const showSearchBar = ref(true)

  const levelOptions = ref<DlglLevelItem[]>([])
  const currentAddPrice = ref(0)
  const userKtmoney = ref(0)
  const defaultPass = ref('abc123456')
  const userHtkhEnabled = ref(true)
  const flatOpenAllowed = ref(false)
  const agentFlatOpenExtraFee = ref(0)
  const apiKeyOpenFee = ref(5)

  const selectedRows = ref<AgentRow[]>([])

  const addDialogVisible = ref(false)
  const rateDialogVisible = ref(false)
  const crossDialogVisible = ref(false)

  const addFormRef = ref<FormInstance>()
  const rateFormRef = ref<FormInstance>()
  const crossFormRef = ref<FormInstance>()

  const addForm = reactive({
    name: '',
    user: '',
    pass: '',
    addprice: undefined as number | undefined
  })

  const rateForm = reactive({
    uid: 0,
    addprice: undefined as number | undefined
  })

  const crossForm = reactive({
    uid: undefined as number | undefined,
    money: undefined as number | undefined
  })

  const addRules: FormRules = {
    name: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
    user: [
      { required: true, message: '请输入账号(QQ)', trigger: 'blur' },
      { pattern: /^[1-9]\d{4,10}$/, message: '账号必须为 QQ 号', trigger: 'blur' }
    ],
    pass: [
      { required: true, message: '请输入登录密码', trigger: 'blur' },
      { min: 6, max: 32, message: '密码长度需在 6-32 位之间', trigger: 'blur' }
    ],
    addprice: [{ required: true, message: '请选择等级', trigger: 'change' }]
  }

  const rateRules: FormRules = {
    addprice: [{ required: true, message: '请选择等级', trigger: 'change' }]
  }

  const crossRules: FormRules = {
    uid: [{ required: true, message: '请输入 UID', trigger: 'blur' }],
    money: [{ required: true, message: '请输入金额', trigger: 'blur' }]
  }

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
      apiFn: fetchDlglAgentList,
      apiParams: {
        current: 1,
        size: 10,
        type: 1,
        qq: '',
        status: ''
      },
      columnsFactory: () => [
        { type: 'selection', width: 50, align: 'center', headerAlign: 'center' },
        {
          prop: 'operation',
          label: '操作',
          width: 190,
          align: 'center',
          headerAlign: 'center',
          formatter: (row: AgentRow) =>
            h('div', { class: 'flex-c gap-2' }, [
              h(
                ElTooltip,
                { content: '充值', placement: 'top' },
                () =>
                  h(ArtButtonTable, {
                    icon: 'ri:wallet-3-line',
                    iconClass: 'bg-success/12 text-success',
                    onClick: () => handleRecharge(row)
                  })
              ),
              h(
                ElTooltip,
                { content: '详情', placement: 'top' },
                () =>
                  h(ArtButtonTable, {
                    icon: 'ri:file-list-3-line',
                    iconClass: 'bg-info/12 text-info',
                    onClick: () => handleViewDetail(row)
                  })
              ),
              h(ArtButtonMore, {
                list: buildRowActions(row),
                onClick: (item: ButtonMoreItem) => handleRowAction(item, row)
              })
            ])
        },
        { prop: 'uid', label: 'UID', width: 80, sortable: true, align: 'center', headerAlign: 'center' },
        { prop: 'uuid', label: '上级', width: 80, sortable: true, align: 'center', headerAlign: 'center' },
        {
          prop: 'avatar',
          label: '头像',
          width: 80,
          align: 'center',
          headerAlign: 'center',
          formatter: (row: AgentRow) => {
            const src = avatarUrl(row)
            return h(ElImage, {
              src,
              previewSrcList: [src],
              previewTeleported: true,
              fit: 'cover',
              style: {
                width: '38px',
                height: '38px',
                borderRadius: '50%',
                border: '2px solid #e5e7eb'
              }
            })
          }
        },
        {
          prop: 'active',
          label: '状态',
          width: 120,
          align: 'center',
          headerAlign: 'center',
          formatter: (row: AgentRow) =>
            h(ElSwitch, {
              class: 'dlgl-status-switch',
              modelValue: Number(row.active) === 1,
              disabled: !isManager.value,
              onChange: (val: string | number | boolean) => handleToggleActive(row, Boolean(val))
            })
        },
        {
          prop: 'user',
          label: '账号',
          minWidth: 120,
          align: 'center',
          headerAlign: 'center',
          showOverflowTooltip: true
        },
        {
          prop: 'name',
          label: '昵称',
          minWidth: 120,
          align: 'center',
          headerAlign: 'center',
          showOverflowTooltip: true
        },
        {
          prop: 'money',
          label: '余额￥',
          width: 100,
          sortable: true,
          align: 'center',
          headerAlign: 'center'
        },
        {
          prop: 'addprice',
          label: '费率',
          width: 90,
          sortable: true,
          align: 'center',
          headerAlign: 'center'
        },
        {
          prop: 'dd',
          label: '单量',
          width: 90,
          align: 'center',
          headerAlign: 'center'
        },
        {
          prop: 'dlNum',
          label: '代理',
          width: 90,
          align: 'center',
          headerAlign: 'center'
        },
        {
          prop: 'key',
          label: 'Key',
          minWidth: 120,
          align: 'center',
          headerAlign: 'center',
          formatter: (row: AgentRow) => renderKeyCell(row)
        },
        {
          prop: 'yqm',
          label: '邀请码',
          width: 120,
          align: 'center',
          headerAlign: 'center',
          formatter: (row: AgentRow) => renderInviteCell(row)
        },
        {
          prop: 'zcz',
          label: '总充值￥',
          width: 110,
          align: 'center',
          headerAlign: 'center'
        },
        {
          prop: 'addtime',
          label: '添加时间',
          width: 180
        },
        {
          prop: 'endtime',
          label: '最后在线',
          width: 180
        }
      ]
    }
  })

  const addBudgetInlineText = computed(() => {
    const detail = calcAddBudget(addForm.addprice)
    if (!detail) return '请选择等级后查看扣费说明'
    if (detail.isFlatOpen && !flatOpenAllowed.value) {
      return '当前账号不支持平开，请选择更高级费率'
    }
    const formula =
      detail.flatOpenExtra > 0
        ? `${detail.deduction} + ${detail.fee} + ${detail.flatOpenExtra}`
        : `${detail.deduction} + ${detail.fee}`
    const flatText = detail.flatOpenExtra > 0 ? `，平开附加费：${detail.flatOpenExtra}` : ''
    return `到账：${detail.arrive}，手续费：${detail.fee}${flatText}，将扣：${formula} = ${detail.total}`
  })

  watch(
    isMobile,
    (mobile) => {
      if (mobile) showSearchBar.value = true
    },
    { immediate: true }
  )

  onMounted(async () => {
    await loadLevels()
  })

  const loadLevels = async () => {
    const res = await fetchDlglLevelOptions()
    levelOptions.value = res?.levels || []
    currentAddPrice.value = Number(res?.currentAddPrice || 0)
    userKtmoney.value = Number(res?.userKtmoney || 0)
    defaultPass.value = res?.defaultPass || 'abc123456'
    userHtkhEnabled.value = res?.userHtkhEnabled !== false
    flatOpenAllowed.value = res?.flatOpenAllowed === true
    agentFlatOpenExtraFee.value = round2(Number(res?.agentFlatOpenExtraFee || 0))
    apiKeyOpenFee.value = round2(Number(res?.apiKeyOpenFee ?? 5))
    crossRechargeEnabled.value =
      typeof res?.crossRechargeEnabled === 'boolean' ? res.crossRechargeEnabled : null
  }

  const handleSearch = (params: DlglAgentListParams) => {
    Object.assign(searchParams, {
      type: Number(params.type || 1),
      qq: (params.qq || '').trim(),
      status: String(params.status || '')
    })
    getData()
  }

  const handleResetSearch = () => {
    searchForm.value = { type: 1, qq: '', status: '' }
    resetSearchParams()
  }

  const handleSelectionChange = (rows: AgentRow[]) => {
    selectedRows.value = rows || []
  }

  const avatarUrl = (row: AgentRow) => {
    const qq = row.qq || row.user || ''
    return `https://q1.qlogo.cn/g?b=qq&nk=${encodeURIComponent(qq)}&s=100`
  }

  const hasKeyValue = (value?: string) => {
    const key = (value || '').trim()
    return key !== '' && key !== '0'
  }

  const renderKeyCell = (row: AgentRow) => {
    if (!hasKeyValue(row.key)) {
      return h(
        ElTag,
        {
          type: 'primary',
          effect: 'light',
          class: 'cursor-pointer',
          onClick: () => handleKeyCellClick(row)
        },
        () => '点击开通'
      )
    }

    if (row.key === '__HIDDEN__') {
      return h(ElTag, { type: 'info' }, () => '不可见')
    }

    return h(
      ElTag,
      {
        type: 'success',
        effect: 'light',
        class: 'cursor-pointer',
        onClick: () => copyKey(row.key)
      },
      () => '点击复制'
    )
  }

  const renderInviteCell = (row: AgentRow) => {
    if (!row.yqm) {
      return h(
        ElTag,
        {
          type: 'primary',
          effect: 'light',
          class: 'cursor-pointer',
          onClick: () => handleSetInviteCode(row)
        },
        () => '点击设置'
      )
    }

    return h(
      'span',
      {
        class: 'cursor-pointer text-[var(--el-color-success)]',
        onClick: () => handleSetInviteCode(row)
      },
      row.yqm
    )
  }

  const buildRowActions = (row: AgentRow): ButtonMoreItem[] => {
    const keyOpened = hasKeyValue(row.key)

    const list: ButtonMoreItem[] = [
      { key: 'editRate', label: '修改费率', icon: 'ri:edit-line' },
      { key: 'key', label: keyOpened ? '关闭 Key' : '开通 Key', icon: 'ri:key-2-line' },
      { key: 'yqm', label: '设置邀请码', icon: 'ri:links-line' }
    ]

    if (isManager.value) {
      list.push(
        { key: 'deduct', label: '扣费', icon: 'ri:money-cny-box-line', color: '#e6a23c' },
        { key: 'resetPass', label: '重置密码', icon: 'ri:lock-password-line' },
        { key: 'czAuth', label: '切换在线充值权限', icon: 'ri:wallet-3-line' },
        { key: 'remove', label: '删除', icon: 'ri:delete-bin-5-line', color: '#f56c6c' }
      )
    }

    return list
  }

  const handleRowAction = async (item: ButtonMoreItem, row: AgentRow) => {
    switch (item.key) {
      case 'editRate':
        await openRateDialog(row)
        break
      case 'key':
        await handleToggleKey(row)
        break
      case 'yqm':
        await handleSetInviteCode(row)
        break
      case 'czAuth':
        await handleToggleCzAuth(row)
        break
      case 'resetPass':
        await handleResetPassword(row)
        break
      case 'deduct':
        await handleDeduct(row)
        break
      case 'remove':
        await handleDeleteRow(row)
        break
      default:
        break
    }
  }

  const openAddDialog = async () => {
    await loadLevels()
    if (!userHtkhEnabled.value) {
      ElMessage.warning('当前站点已关闭新增代理')
      return
    }
    addForm.pass = defaultPass.value || ''
    addDialogVisible.value = true
  }

  const isFlatOpenRate = (rate?: number) => {
    return Number(rate || 0) === Number(currentAddPrice.value || 0)
  }

  const isAddLevelDisabled = (item: DlglLevelItem) => {
    return isFlatOpenRate(item.rate) && !flatOpenAllowed.value
  }

  const resetAddForm = () => {
    addFormRef.value?.resetFields()
    addForm.name = ''
    addForm.user = ''
    addForm.pass = ''
    addForm.addprice = undefined
  }

  const calcAddBudget = (rate?: number) => {
    if (!rate) return null
    const level = levelOptions.value.find((item) => Number(item.rate) === Number(rate))
    if (!level) return null

    const arrive = Number(level.money || 0)
    const fee = Number(userKtmoney.value || 0)
    const deduction = round2(arrive * (Number(currentAddPrice.value || 0) / Number(rate)))
    const isFlatOpen = isFlatOpenRate(rate)
    const flatOpenExtra =
      isFlatOpen && flatOpenAllowed.value ? Number(agentFlatOpenExtraFee.value || 0) : 0

    return {
      arrive: round2(arrive),
      fee: round2(fee),
      deduction,
      flatOpenExtra: round2(flatOpenExtra),
      isFlatOpen,
      total: round2(deduction + fee + flatOpenExtra)
    }
  }

  const handleAddSubmit = async () => {
    try {
      if (!addFormRef.value) return
      await addFormRef.value.validate()

      const budget = calcAddBudget(addForm.addprice)
      if (!budget) {
        ElMessage.warning('请选择等级')
        return
      }
      if (budget.isFlatOpen && !flatOpenAllowed.value) {
        ElMessage.warning('当前账号不支持平开，请选择更高级费率')
        return
      }

      const confirmLines = [`代理到账：${budget.arrive}`, `手续费：${budget.fee}`]
      if (budget.flatOpenExtra > 0) {
        confirmLines.push(`平开附加费：${budget.flatOpenExtra}`)
      }
      const totalFormula =
        budget.flatOpenExtra > 0
          ? `${budget.deduction} + ${budget.fee} + ${budget.flatOpenExtra}`
          : `${budget.deduction} + ${budget.fee}`
      confirmLines.push(`将扣除您：${totalFormula} = ${budget.total}`)

      await ElMessageBox.confirm(
        confirmLines.join('\n'),
        '扣费预算',
        { type: 'warning' }
      )

      const rateValue = Number(addForm.addprice)
      await createDlglAgent({
        name: addForm.name.trim(),
        user: addForm.user.trim(),
        pass: addForm.pass.trim(),
        addprice: rateValue,
        qq: addForm.user.trim(),
        wx: '',
        active: 1,
        yqprice: rateValue,
        money: 0,
        zcz: 0,
        dd: 0,
        wxpush: '',
        kuahu: '0',
        key: '0',
        czAuth: '0'
      })
      ElMessage.success('新增代理成功')
      addDialogVisible.value = false
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const openRateDialog = async (row: AgentRow) => {
    await loadLevels()
    rateForm.uid = row.uid
    rateForm.addprice = Number(row.addprice)
    rateDialogVisible.value = true
  }

  const resetRateForm = () => {
    rateFormRef.value?.resetFields()
    rateForm.uid = 0
    rateForm.addprice = undefined
  }

  const handleRateSubmit = async () => {
    if (!rateFormRef.value) return
    await rateFormRef.value.validate()

    await updateDlglAgentRate({
      uid: Number(rateForm.uid),
      addprice: Number(rateForm.addprice)
    })

    ElMessage.success('修改费率成功')
    rateDialogVisible.value = false
    await refreshData()
  }

  const openCrossDialog = () => {
    if (!canCrossRecharge.value) {
      ElMessage.warning('当前账号无跨户充值权限')
      return
    }
    crossDialogVisible.value = true
  }

  const resetCrossForm = () => {
    crossFormRef.value?.resetFields()
    crossForm.uid = undefined
    crossForm.money = undefined
  }

  const handleCrossSubmit = async () => {
    if (!crossFormRef.value) return
    await crossFormRef.value.validate()

    await crossRechargeDlglAgent({
      uid: Number(crossForm.uid),
      money: Number(crossForm.money)
    })

    ElMessage.success('跨户充值成功')
    crossDialogVisible.value = false
    await refreshData()
  }

  const handleRecharge = async (row: AgentRow) => {
    try {
      const { value } = await ElMessageBox.prompt(
        `给 ${row.name || row.user || `UID:${row.uid}`} 充值金额`,
        '代理充值',
        {
          inputPattern: /^(0|[1-9]\d*)(\.\d{1,2})?$/,
          inputErrorMessage: '请输入正确金额'
        }
      )

      const money = Number(value)
      await rechargeDlglAgent({ uid: row.uid, money })
      ElMessage.success('充值成功')
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const handleDeduct = async (row: AgentRow) => {
    try {
      const { value } = await ElMessageBox.prompt(
        `扣减 ${row.name || row.user || `UID:${row.uid}`} 的余额金额`,
        '代理扣费',
        {
          inputPattern: /^(0|[1-9]\d*)(\.\d{1,2})?$/,
          inputErrorMessage: '请输入正确金额'
        }
      )

      const money = Number(value)
      await deductDlglAgent({ uid: row.uid, money })
      ElMessage.success('扣费成功')
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const handleViewDetail = async (row: AgentRow) => {
    const detail = await fetchDlglAgentDetail(row.uid)

    const lines = [
      ['UID', detail.uid],
      ['账号', detail.user],
      ['昵称', detail.name],
      ['上级UID', detail.uuid],
      ['上级账号', detail.parentUser || '-'],
      ['上级昵称', detail.parentName || '-'],
      ['状态', Number(detail.active) === 1 ? '正常' : '封禁'],
      ['费率', detail.addprice],
      ['余额', detail.money],
      ['总充值', detail.zcz],
      ['下级数量', detail.dlNum],
      ['订单数量', detail.dd],
      ['邀请码', detail.yqm || '-'],
      ['添加时间', detail.addtime || '-'],
      ['最后在线', detail.endtime || '-']
    ]

    const detailText = lines.map(([label, value]) => `${label}：${String(value ?? '-')}`).join('\n')

    await ElMessageBox.alert(detailText, '代理详情', {
      confirmButtonText: '关闭'
    })
  }

  const handleKeyCellClick = async (row: AgentRow) => {
    if (hasKeyValue(row.key) && row.key !== '__HIDDEN__') {
      await copyKey(row.key)
      return
    }

    if (row.key === '__HIDDEN__') {
      ElMessage.warning('当前权限不可查看 Key')
      return
    }

    await handleToggleKey(row)
  }

  const handleToggleKey = async (row: AgentRow) => {
    const keyOpened = hasKeyValue(row.key)

    try {
      if (keyOpened) {
        await ElMessageBox.confirm(`确定关闭 UID:${row.uid} 的 Key 吗？`, '关闭确认', {
          type: 'warning'
        })
        await closeDlglAgentKey({ uid: row.uid })
        ElMessage.success('关闭 Key 成功')
      } else {
        await ElMessageBox.confirm(`开通 API Key 将扣除 ${apiKeyOpenFee.value} 元，确定继续？`, '开通确认', {
          type: 'warning'
        })
        await openDlglAgentKey({ uid: row.uid })
        ElMessage.success('开通 Key 成功')
      }

      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const copyKey = async (key: string) => {
    if (!key || key === '__HIDDEN__') {
      ElMessage.warning('未获取到可复制的 Key')
      return
    }

    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(key)
    } else {
      const input = document.createElement('textarea')
      input.value = key
      document.body.appendChild(input)
      input.select()
      document.execCommand('copy')
      document.body.removeChild(input)
    }

    ElMessage.success('已复制 Key')
  }

  const handleSetInviteCode = async (row: AgentRow) => {
    try {
      const { value } = await ElMessageBox.prompt(
        `设置 ${row.name || row.user || `UID:${row.uid}`} 的邀请码（至少 4 位数字）`,
        '设置邀请码',
        {
          inputValue: row.yqm || '',
          inputPattern: /^$|^\d{4,}$/,
          inputErrorMessage: '请输入数字，至少 4 位'
        }
      )

      await setDlglInviteCode({ uid: row.uid, yqm: value?.trim() || undefined })
      ElMessage.success('设置邀请码成功')
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const handleToggleCzAuth = async (row: AgentRow) => {
    await toggleDlglCzAuth({ uid: row.uid })
    ElMessage.success('在线充值权限已切换')
    await refreshData()
  }

  const handleResetPassword = async (row: AgentRow) => {
    try {
      const { value } = await ElMessageBox.prompt(
        `请输入 UID:${row.uid} 的新登录密码`,
        '重置密码',
        {
          inputType: 'password',
          inputPlaceholder: '6-32 位',
          inputPattern: /^.{6,32}$/,
          inputErrorMessage: '密码长度需在 6-32 位之间'
        }
      )
      await resetDlglAgentPassword({
        uid: row.uid,
        pass: String(value || '').trim()
      })
      ElMessage.success('重置密码成功')
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const handleDeleteRow = async (row: AgentRow) => {
    try {
      await ElMessageBox.confirm(`确定删除 UID:${row.uid} 吗？`, '删除确认', {
        type: 'warning'
      })
      await deleteDlglAgent({ uid: row.uid })
      ElMessage.success('删除成功')
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const handleBatchDelete = async () => {
    if (!selectedRows.value.length) {
      ElMessage.warning('请先选择要删除的代理')
      return
    }

    try {
      const uids = selectedRows.value.map((item) => item.uid)
      await ElMessageBox.confirm('确定删除选中的代理吗？', '批量删除确认', {
        type: 'warning'
      })
      await batchDeleteDlglAgents({ uids })
      ElMessage.success('批量删除成功')
      await refreshData()
    } catch (error) {
      if (!isCancelError(error)) throw error
    }
  }

  const handleToggleActive = async (row: AgentRow, val: boolean) => {
    try {
      await updateDlglAgentActive({
        uid: row.uid,
        active: val ? 1 : 0
      })
      row.active = val ? 1 : 0
      ElMessage.success(val ? '已解封' : '已封禁')
    } catch (error) {
      await refreshData()
      throw error
    }
  }

  const round2 = (value: number) => {
    return Math.round((value + Number.EPSILON) * 100) / 100
  }

  const escapeHtml = (raw: string) => {
    return raw
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;')
  }

  const isCancelError = (error: unknown) => {
    const text = String(error || '')
    return text.includes('cancel') || text.includes('close')
  }
</script>

<style scoped lang="scss">
  .grzx-dlgl-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    min-height: 100%;
  }

  .user-page {
    min-height: 0;
  }

  @media (max-width: 768px) {
    .grzx-dlgl-page {
      gap: 10px;
    }
  }

  :deep(.dlgl-status-switch) {
    --el-switch-on-color: var(--el-color-primary);
    --el-switch-off-color: var(--el-border-color);
  }
</style>

