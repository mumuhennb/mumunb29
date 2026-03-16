<template>
  <div class="tdzh-page" v-loading="loading">
    <ElCard shadow="never" class="hero-card">
      <div class="hero-grid">
        <div class="hero-block">
          <div class="hero-label">通道账户</div>
          <div class="hero-value">{{ accountPage.total }}</div>
        </div>
        <div class="hero-block">
          <div class="hero-label">模板数量</div>
          <div class="hero-value">{{ templatePage.total }}</div>
        </div>
        <div class="hero-block">
          <div class="hero-label">可用账户</div>
          <div class="hero-value">{{ enabledAccountCount }}</div>
        </div>
      </div>
    </ElCard>

    <ElCard shadow="never" class="content-card">
      <ElTabs v-model="activeTab">
        <ElTabPane label="通道账户" name="account">
          <div class="toolbar">
            <ElInput
              v-model="accountQuery.keyword"
              clearable
              placeholder="搜索账户名 / SMTP账户 / 发件邮箱"
              class="w-300"
            />
            <ElSelect v-model="accountQuery.status" clearable placeholder="状态" class="w-140">
              <ElOption label="启用" :value="1" />
              <ElOption label="停用" :value="0" />
            </ElSelect>
            <ElButton type="primary" @click="loadAccounts(true)">查询</ElButton>
            <ElButton @click="resetAccountQuery">重置</ElButton>
            <ElButton type="success" :icon="Plus" @click="openAccountDialog()">新增账户</ElButton>
          </div>

          <ElTable :data="accountList" row-key="id" border>
            <ElTableColumn prop="id" label="ID" width="70" align="center" />
            <ElTableColumn prop="account_name" label="账户名" min-width="120" />
            <ElTableColumn prop="smtp_host" label="SMTP" min-width="160" />
            <ElTableColumn prop="smtp_user" label="SMTP账户" min-width="140" />
            <ElTableColumn prop="from_email" label="发件邮箱" min-width="170" />
            <ElTableColumn prop="daily_limit" label="日限额" width="90" align="center" />
            <ElTableColumn prop="daily_sent" label="已发送" width="90" align="center" />
            <ElTableColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ElTag :type="toFlag(row.status) === 1 ? 'success' : 'warning'">
                  {{ toFlag(row.status) === 1 ? '启用' : '停用' }}
                </ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn label="操作" width="240" align="center" fixed="right">
              <template #default="{ row }">
                <ElSpace>
                  <ElButton link type="primary" @click="openAccountDialog(row)">编辑</ElButton>
                  <ElButton link type="success" @click="openAccountTest(row)">测试</ElButton>
                  <ElButton link type="danger" @click="removeAccounts([row.id])">删除</ElButton>
                </ElSpace>
              </template>
            </ElTableColumn>
          </ElTable>

          <div class="pager">
            <ElPagination
              background
              layout="prev, pager, next, jumper, ->, total, sizes"
              :total="accountPage.total"
              :page-size="accountPage.size"
              :current-page="accountPage.current"
              :page-sizes="[10, 20, 30, 50]"
              @current-change="
                (value) => {
                  accountPage.current = value
                  loadAccounts()
                }
              "
              @size-change="
                (value) => {
                  accountPage.size = value
                  accountPage.current = 1
                  loadAccounts()
                }
              "
            />
          </div>
        </ElTabPane>

        <ElTabPane label="模板管理" name="template">
          <div class="toolbar">
            <ElInput
              v-model="templateQuery.keyword"
              clearable
              placeholder="搜索模板编码 / 模板名称 / 标题"
              class="w-300"
            />
            <ElSelect v-model="templateQuery.enabled" clearable placeholder="状态" class="w-140">
              <ElOption label="启用" :value="1" />
              <ElOption label="停用" :value="0" />
            </ElSelect>
            <ElButton type="primary" @click="loadTemplates(true)">查询</ElButton>
            <ElButton @click="resetTemplateQuery">重置</ElButton>
            <ElButton type="success" :icon="Plus" @click="openTemplateDialog()">新增模板</ElButton>
          </div>

          <ElTable :data="templateList" row-key="id" border>
            <ElTableColumn prop="id" label="ID" width="70" align="center" />
            <ElTableColumn prop="mb_code" label="模板编码" width="160" />
            <ElTableColumn prop="mb_name" label="模板名称" min-width="160" />
            <ElTableColumn prop="title_tpl" label="标题模板" min-width="200" show-overflow-tooltip />
            <ElTableColumn prop="channel_default" label="默认通道" width="160" align="center" />
            <ElTableColumn prop="enabled" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ElTag :type="toFlag(row.enabled) === 1 ? 'success' : 'warning'">
                  {{ toFlag(row.enabled) === 1 ? '启用' : '停用' }}
                </ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn label="操作" width="240" align="center" fixed="right">
              <template #default="{ row }">
                <ElSpace>
                  <ElButton link type="primary" @click="openTemplateDialog(row)">编辑</ElButton>
                  <ElButton link type="success" @click="openTemplateTest(row)">测试</ElButton>
                  <ElButton link type="danger" @click="removeTemplates([row.id])">删除</ElButton>
                </ElSpace>
              </template>
            </ElTableColumn>
          </ElTable>

          <div class="pager">
            <ElPagination
              background
              layout="prev, pager, next, jumper, ->, total, sizes"
              :total="templatePage.total"
              :page-size="templatePage.size"
              :current-page="templatePage.current"
              :page-sizes="[10, 20, 30, 50]"
              @current-change="
                (value) => {
                  templatePage.current = value
                  loadTemplates()
                }
              "
              @size-change="
                (value) => {
                  templatePage.size = value
                  templatePage.current = 1
                  loadTemplates()
                }
              "
            />
          </div>
        </ElTabPane>
      </ElTabs>
    </ElCard>

    <ElDialog
      v-model="accountDialog.visible"
      :title="accountDialog.form.id ? '编辑账户' : '新增账户'"
      width="760px"
      destroy-on-close
    >
      <ElForm :model="accountDialog.form" label-width="110px">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="账户名称"><ElInput v-model="accountDialog.form.accountName" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="SMTP主机"><ElInput v-model="accountDialog.form.smtpHost" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="SMTP端口">
              <ElInputNumber v-model="accountDialog.form.smtpPort" :min="1" :max="65535" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="加密">
              <ElSelect v-model="accountDialog.form.smtpSecure" class="w-full">
                <ElOption label="SSL" value="ssl" />
                <ElOption label="TLS" value="tls" />
                <ElOption label="NONE" value="none" />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="SMTP账户"><ElInput v-model="accountDialog.form.smtpUser" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="SMTP密码"><ElInput v-model="accountDialog.form.smtpPass" show-password /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="发件人名称"><ElInput v-model="accountDialog.form.fromName" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="发件邮箱"><ElInput v-model="accountDialog.form.fromEmail" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="权重"><ElInputNumber v-model="accountDialog.form.weight" :min="1" class="w-full" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="排序"><ElInputNumber v-model="accountDialog.form.sort" :min="0" class="w-full" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="日限额">
              <ElInputNumber v-model="accountDialog.form.dailyLimit" :min="0" class="w-full" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="状态">
              <ElSwitch v-model="accountDialog.form.status" :active-value="1" :inactive-value="0" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="16">
            <ElFormItem label="备注"><ElInput v-model="accountDialog.form.remark" /></ElFormItem>
          </ElCol>
        </ElRow>
      </ElForm>
      <template #footer>
        <ElButton @click="accountDialog.visible = false">取消</ElButton>
        <ElButton type="success" plain @click="openAccountTest()">测试发送</ElButton>
        <ElButton type="primary" @click="submitAccount">保存</ElButton>
      </template>
    </ElDialog>

    <ElDialog
      v-model="templateDialog.visible"
      :title="templateDialog.form.id ? '编辑模板' : '新增模板'"
      width="780px"
      destroy-on-close
    >
      <ElForm :model="templateDialog.form" label-width="110px">
        <ElRow :gutter="12">
          <ElCol :xs="24" :md="12">
            <ElFormItem label="模板编码"><ElInput v-model="templateDialog.form.mbCode" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="模板名称"><ElInput v-model="templateDialog.form.mbName" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="事件标识"><ElInput v-model="templateDialog.form.eventKey" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12">
            <ElFormItem label="默认通道">
              <ElCheckboxGroup v-model="templateDialog.form.channelDefault">
                <ElCheckbox label="showdoc" />
                <ElCheckbox label="email" />
                <ElCheckbox label="tg" />
              </ElCheckboxGroup>
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24"><ElFormItem label="标题模板"><ElInput v-model="templateDialog.form.titleTpl" /></ElFormItem></ElCol>
          <ElCol :xs="24">
            <ElFormItem label="内容模板(HTML)">
              <ElInput v-model="templateDialog.form.contentTpl" type="textarea" :rows="8" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24">
            <ElFormItem label="变量示例(JSON)">
              <ElInput v-model="templateDialog.form.variablesDemo" type="textarea" :rows="3" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="排序"><ElInputNumber v-model="templateDialog.form.sort" :min="0" class="w-full" /></ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="启用">
              <ElSwitch v-model="templateDialog.form.enabled" :active-value="1" :inactive-value="0" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="8">
            <ElFormItem label="系统模板">
              <ElSwitch v-model="templateDialog.form.isSystem" :active-value="1" :inactive-value="0" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24"><ElFormItem label="备注"><ElInput v-model="templateDialog.form.remark" /></ElFormItem></ElCol>
        </ElRow>
      </ElForm>
      <template #footer>
        <ElButton @click="templateDialog.visible = false">取消</ElButton>
        <ElButton type="success" plain @click="openTemplateTest()">测试发送</ElButton>
        <ElButton type="primary" @click="submitTemplate">保存</ElButton>
      </template>
    </ElDialog>

    <ElDialog
      v-model="testDialog.visible"
      :title="testDialog.mode === 'account' ? '账户测试发送' : '模板测试发送'"
      width="760px"
      destroy-on-close
    >
      <ElForm :model="testDialog.form" label-width="120px">
        <ElRow :gutter="12">
          <ElCol :xs="24">
            <ElFormItem label="测试通道">
              <ElCheckboxGroup v-model="testDialog.form.channels">
                <ElCheckbox label="email">Email</ElCheckbox>
                <ElCheckbox label="showdoc">ShowDoc(wxshowdoc)</ElCheckbox>
                <ElCheckbox label="tg">Telegram</ElCheckbox>
              </ElCheckboxGroup>
            </ElFormItem>
          </ElCol>

          <ElCol :xs="24" :md="12" v-if="testDialog.form.channels.includes('email')">
            <ElFormItem label="接收邮箱">
              <ElInput v-model="testDialog.form.emailTo" placeholder="例如：demo@example.com" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12" v-if="testDialog.form.channels.includes('email') && testDialog.mode === 'template'">
            <ElFormItem label="发件账号">
              <ElSelect
                v-model="testDialog.form.accountId"
                clearable
                class="w-full"
                placeholder="可选，默认系统首个可用账号"
              >
                <ElOption
                  v-for="item in enabledAccountOptions"
                  :key="item.id"
                  :label="`${item.account_name} (${item.smtp_user})`"
                  :value="item.id"
                />
              </ElSelect>
            </ElFormItem>
          </ElCol>
          <ElCol
            v-if="testDialog.form.channels.includes('email') && testDialog.mode === 'template' && !enabledAccountOptions.length"
            :xs="24"
          >
            <ElAlert type="warning" :closable="false" title="未检索到可用邮箱账号，请先在“通道账户”里启用账号后再测试。" />
          </ElCol>

          <ElCol :xs="24" :md="12" v-if="testDialog.form.channels.includes('showdoc')">
            <ElFormItem label="ShowDoc地址">
              <ElInput v-model="testDialog.form.showdocTo" placeholder="Token 或完整 Push URL (wxshowdoc)" />
            </ElFormItem>
          </ElCol>

          <ElCol :xs="24" :md="12" v-if="testDialog.form.channels.includes('tg')">
            <ElFormItem label="TG Bot Token">
              <ElInput v-model="testDialog.form.tgBotToken" placeholder="123:ABC..." />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24" :md="12" v-if="testDialog.form.channels.includes('tg')">
            <ElFormItem label="TG Chat ID">
              <ElInput v-model="testDialog.form.tgChatId" placeholder="例如：123456789" />
            </ElFormItem>
          </ElCol>

          <ElCol :xs="24">
            <ElFormItem label="测试标题">
              <ElInput v-model="testDialog.form.title" />
            </ElFormItem>
          </ElCol>
          <ElCol :xs="24">
            <ElFormItem label="测试内容(HTML)">
              <ElInput v-model="testDialog.form.content" type="textarea" :rows="6" />
            </ElFormItem>
          </ElCol>

          <ElCol :xs="24" v-if="testDialog.mode === 'template'">
            <ElFormItem label="变量示例(JSON)">
              <ElInput v-model="testDialog.form.variablesDemo" type="textarea" :rows="3" />
            </ElFormItem>
          </ElCol>
        </ElRow>
      </ElForm>

      <ElAlert
        v-if="testDialog.result"
        :title="`总计 ${testDialog.result.total || 0}，成功 ${testDialog.result.success || 0}，失败 ${testDialog.result.failed || 0}，跳过 ${testDialog.result.skipped || 0}`"
        type="info"
        :closable="false"
        class="result-alert"
      />

      <template #footer>
        <ElButton @click="testDialog.visible = false">关闭</ElButton>
        <ElButton type="primary" @click="submitTest">发送测试</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { Plus } from '@element-plus/icons-vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    fetchTdzhAccountList,
    fetchTdzhTemplateList,
    removeTdzhAccounts,
    removeTdzhTemplates,
    saveTdzhAccount,
    saveTdzhTemplate,
    testTdzhAccount,
    testTdzhTemplate,
    type TdzhAccountItem,
    type TdzhTemplateItem
  } from '@/api/xtgl/tzpz/tdzhapi'

  defineOptions({ name: 'XtglTzpzTdzh' })

  type AccountForm = {
    id?: number
    accountName: string
    smtpHost: string
    smtpPort: number
    smtpSecure: string
    smtpUser: string
    smtpPass: string
    fromName: string
    fromEmail: string
    weight: number
    sort: number
    dailyLimit: number
    status: number
    remark: string
  }

  type TemplateForm = {
    id?: number
    mbCode: string
    mbName: string
    eventKey: string
    titleTpl: string
    contentTpl: string
    channelDefault: string[]
    variablesDemo: string
    enabled: number
    isSystem: number
    sort: number
    remark: string
  }

  const loading = ref(false)
  const activeTab = ref<'account' | 'template'>('account')

  const accountQuery = reactive({ keyword: '', status: undefined as number | undefined })
  const accountPage = reactive({ current: 1, size: 20, total: 0 })
  const accountList = ref<TdzhAccountItem[]>([])
  const allEnabledAccounts = ref<TdzhAccountItem[]>([])

  const templateQuery = reactive({ keyword: '', enabled: undefined as number | undefined })
  const templatePage = reactive({ current: 1, size: 20, total: 0 })
  const templateList = ref<TdzhTemplateItem[]>([])

  const accountDialog = reactive({
    visible: false,
    form: buildDefaultAccountForm()
  })

  const templateDialog = reactive({
    visible: false,
    form: buildDefaultTemplateForm()
  })

  const testDialog = reactive({
    visible: false,
    mode: 'account' as 'account' | 'template',
    sourceAccount: {} as Record<string, unknown>,
    sourceTemplate: {} as Record<string, unknown>,
    form: {
      channels: ['email'] as string[],
      emailTo: '',
      showdocTo: '',
      tgBotToken: '',
      tgChatId: '',
      title: '通知中心测试',
      content: '<div style="font-size:14px;color:#333;">这是一条测试消息。</div>',
      accountId: undefined as number | undefined,
      variablesDemo: '{"uid":"10001","user":"test_user","name":"测试用户"}'
    },
    result: null as Record<string, any> | null
  })

  const enabledAccountCount = computed(() => allEnabledAccounts.value.length)
  const enabledAccountOptions = computed(() => allEnabledAccounts.value)

  onMounted(async () => {
    await Promise.all([loadAccounts(), loadTemplates(), loadEnabledAccountsForTest()])
  })

  function buildDefaultAccountForm(): AccountForm {
    return {
      id: undefined,
      accountName: '',
      smtpHost: '',
      smtpPort: 465,
      smtpSecure: 'ssl',
      smtpUser: '',
      smtpPass: '',
      fromName: '',
      fromEmail: '',
      weight: 1,
      sort: 100,
      dailyLimit: 0,
      status: 1,
      remark: ''
    }
  }

  function buildDefaultTemplateForm(): TemplateForm {
    return {
      id: undefined,
      mbCode: '',
      mbName: '',
      eventKey: '',
      titleTpl: '系统通知',
      contentTpl: '<div style="font-size:14px;color:#333;">通知内容</div>',
      channelDefault: ['showdoc', 'email', 'tg'],
      variablesDemo: '{"uid":"10001","user":"test_user","name":"测试用户"}',
      enabled: 1,
      isSystem: 0,
      sort: 100,
      remark: ''
    }
  }

  function toAccountForm(row: TdzhAccountItem): AccountForm {
    return {
      id: row.id,
      accountName: row.account_name || '',
      smtpHost: row.smtp_host || '',
      smtpPort: row.smtp_port || 465,
      smtpSecure: row.smtp_secure || 'ssl',
      smtpUser: row.smtp_user || '',
      smtpPass: row.smtp_pass || '',
      fromName: row.from_name || '',
      fromEmail: row.from_email || '',
      weight: row.weight || 1,
      sort: row.sort || 100,
      dailyLimit: row.daily_limit || 0,
      status: toFlag(row.status) === 0 ? 0 : 1,
      remark: row.remark || ''
    }
  }

  function toTemplateForm(row: TdzhTemplateItem): TemplateForm {
    return {
      id: row.id,
      mbCode: row.mb_code || '',
      mbName: row.mb_name || '',
      eventKey: row.event_key || '',
      titleTpl: row.title_tpl || '系统通知',
      contentTpl: row.content_tpl || '<div style="font-size:14px;color:#333;">通知内容</div>',
      channelDefault: String(row.channel_default || 'showdoc,email,tg')
        .split(',')
        .map((item) => item.trim())
        .filter(Boolean),
      variablesDemo: row.variables_demo || '{"uid":"10001","user":"test_user","name":"测试用户"}',
      enabled: toFlag(row.enabled) === 0 ? 0 : 1,
      isSystem: toFlag(row.is_system) === 1 ? 1 : 0,
      sort: row.sort || 100,
      remark: row.remark || ''
    }
  }

  function toFlag(value: unknown): 0 | 1 {
    return Number(value) === 1 ? 1 : 0
  }

  async function loadAccounts(reset = false) {
    if (reset) accountPage.current = 1
    loading.value = true
    try {
      const pageData = await fetchTdzhAccountList({
        page: accountPage.current,
        size: accountPage.size,
        keyword: accountQuery.keyword || undefined,
        status: accountQuery.status
      })
      accountList.value = pageData.records
      accountPage.total = pageData.total
      accountPage.current = pageData.current
      accountPage.size = pageData.size
    } finally {
      loading.value = false
    }
  }

  async function loadEnabledAccountsForTest() {
    const pageData = await fetchTdzhAccountList({
      page: 1,
      size: 500,
      status: 1
    })
    allEnabledAccounts.value = (pageData.records || []).filter((item) => toFlag(item.status) === 1)
  }

  async function loadTemplates(reset = false) {
    if (reset) templatePage.current = 1
    loading.value = true
    try {
      const pageData = await fetchTdzhTemplateList({
        page: templatePage.current,
        size: templatePage.size,
        keyword: templateQuery.keyword || undefined,
        enabled: templateQuery.enabled
      })
      templateList.value = pageData.records
      templatePage.total = pageData.total
      templatePage.current = pageData.current
      templatePage.size = pageData.size
    } finally {
      loading.value = false
    }
  }

  function resetAccountQuery() {
    accountQuery.keyword = ''
    accountQuery.status = undefined
    loadAccounts(true)
  }

  function resetTemplateQuery() {
    templateQuery.keyword = ''
    templateQuery.enabled = undefined
    loadTemplates(true)
  }

  function openAccountDialog(row?: TdzhAccountItem) {
    accountDialog.form = row ? toAccountForm(row) : buildDefaultAccountForm()
    accountDialog.visible = true
  }

  async function submitAccount() {
    const form = accountDialog.form
    if (!form.accountName || !form.smtpHost || !form.smtpUser || !form.smtpPass || !form.fromEmail) {
      ElMessage.warning('请补全必填项')
      return
    }
    await saveTdzhAccount({ ...form })
    accountDialog.visible = false
    ElMessage.success('保存成功')
    await Promise.all([loadAccounts(), loadEnabledAccountsForTest()])
  }

  async function removeAccounts(ids: number[]) {
    await ElMessageBox.confirm('确认删除所选账户？', '提示', { type: 'warning' })
    await removeTdzhAccounts(ids)
    ElMessage.success('删除成功')
    await Promise.all([loadAccounts(true), loadEnabledAccountsForTest()])
  }

  function openTemplateDialog(row?: TdzhTemplateItem) {
    templateDialog.form = row ? toTemplateForm(row) : buildDefaultTemplateForm()
    templateDialog.visible = true
  }

  async function submitTemplate() {
    const form = templateDialog.form
    if (!form.mbName) {
      ElMessage.warning('模板名称不能为空')
      return
    }
    await saveTdzhTemplate({
      ...form,
      channelDefault: form.channelDefault
    })
    templateDialog.visible = false
    ElMessage.success('保存成功')
    await loadTemplates()
  }

  async function removeTemplates(ids: number[]) {
    await ElMessageBox.confirm('确认删除所选模板？', '提示', { type: 'warning' })
    await removeTdzhTemplates(ids)
    ElMessage.success('删除成功')
    await loadTemplates(true)
  }

  function openAccountTest(row?: TdzhAccountItem) {
    const form = row ? toAccountForm(row) : accountDialog.form
    testDialog.mode = 'account'
    testDialog.sourceAccount = { ...form }
    testDialog.sourceTemplate = {}
    testDialog.form.channels = ['email']
    testDialog.form.title = `账户测试：${form.accountName || '通知中心'}`
    testDialog.form.content = '<div style="font-size:14px;color:#333;">这是一条账户测试消息。</div>'
    testDialog.form.accountId = form.id
    testDialog.result = null
    testDialog.visible = true
  }

  async function openTemplateTest(row?: TdzhTemplateItem) {
    const form = row ? toTemplateForm(row) : templateDialog.form
    if (!allEnabledAccounts.value.length) {
      await loadEnabledAccountsForTest()
    }
    testDialog.mode = 'template'
    testDialog.sourceTemplate = { ...form }
    testDialog.sourceAccount = {}
    testDialog.form.channels = form.channelDefault.length ? [...form.channelDefault] : ['showdoc', 'email']
    testDialog.form.title = form.titleTpl || '模板测试'
    testDialog.form.content = form.contentTpl || '<div style="font-size:14px;color:#333;">这是一条模板测试消息。</div>'
    testDialog.form.variablesDemo = form.variablesDemo || '{"uid":"10001","user":"test_user","name":"测试用户"}'
    testDialog.form.accountId = enabledAccountOptions.value[0]?.id
    testDialog.result = null
    testDialog.visible = true
  }

  async function submitTest() {
    if (!testDialog.form.channels.length) {
      ElMessage.warning('请至少选择一个测试通道')
      return
    }

    const basePayload: Record<string, unknown> = {
      channels: testDialog.form.channels,
      title: testDialog.form.title,
      content: testDialog.form.content,
      emailTo: testDialog.form.emailTo || undefined,
      showdocTo: testDialog.form.showdocTo || undefined,
      tgBotToken: testDialog.form.tgBotToken || undefined,
      tgChatId: testDialog.form.tgChatId || undefined,
      accountId: testDialog.form.accountId || undefined,
      variablesDemo: testDialog.form.variablesDemo || undefined
    }

    let result: Record<string, unknown>
    if (testDialog.mode === 'account') {
      result = await testTdzhAccount({ ...basePayload, ...testDialog.sourceAccount })
    } else {
      result = await testTdzhTemplate({ ...basePayload, ...testDialog.sourceTemplate })
    }

    testDialog.result = result
    const success = Number(result?.success || 0)
    const failed = Number(result?.failed || 0)
    const skipped = Number(result?.skipped || 0)
    ElMessage.success(`测试完成：成功 ${success}，失败 ${failed}，跳过 ${skipped}`)
  }
</script>

<style scoped lang="scss">
  .tdzh-page {
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding-bottom: 18px;
  }

  .hero-card {
    background: linear-gradient(135deg, #f4f9ff, #f8fcff);
    border: 1px solid #d9ecff;
  }

  .content-card {
    border: 1px solid #e8eef8;
    background: #fff;
  }

  .hero-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .hero-block {
    padding: 12px 14px;
    border-radius: 10px;
    background: #ffffff;
    border: 1px solid #edf2fa;
  }

  .hero-label {
    color: #73839a;
    font-size: 12px;
  }

  .hero-value {
    margin-top: 5px;
    font-size: 20px;
    color: #1f2a44;
    font-weight: 700;
  }

  .toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
    padding: 10px;
    border-radius: 10px;
    border: 1px solid #eef3fb;
    background: #fbfdff;
  }

  .pager {
    margin-top: 12px;
    display: flex;
    justify-content: flex-end;
  }

  .result-alert {
    margin-top: 6px;
  }

  .w-300 {
    width: 300px;
  }

  .w-140 {
    width: 140px;
  }

  .w-full {
    width: 100%;
  }

  :deep(.el-table th.el-table__cell) {
    background: #f7faff;
    color: #2b3a55;
  }

  @media (max-width: 900px) {
    .hero-grid {
      grid-template-columns: 1fr;
    }

    .w-300,
    .w-140 {
      width: 100%;
    }
  }
</style>

