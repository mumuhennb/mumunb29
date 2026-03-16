<template>
  <div class="fszx-page" v-loading="loading">
    <ElCard shadow="never" class="hero-card">
      <div class="hero-grid">
        <div class="hero-item">
          <span>待发任务</span>
          <b>{{ pendingTaskCount }}</b>
        </div>
        <div class="hero-item">
          <span>任务总数</span>
          <b>{{ taskPage.total }}</b>
        </div>
        <div class="hero-item">
          <span>日志总数</span>
          <b>{{ logPage.total }}</b>
        </div>
      </div>
    </ElCard>

    <ElCard shadow="never" class="channel-card">
      <div class="channel-grid">
        <div v-for="item in channelStats" :key="item.channel" class="channel-item">
          <div class="channel-head">
            <span class="channel-name">{{ channelText(item.channel) }}</span>
            <span class="channel-total">总计 {{ item.total }}</span>
          </div>
          <div class="channel-meta">
            <span class="ok">成功 {{ item.success }}</span>
            <span class="bad">失败 {{ item.failed }}</span>
            <span class="skip">跳过 {{ item.skipped }}</span>
          </div>
        </div>
      </div>
    </ElCard>

    <ElCard shadow="never" class="content-card">
      <ElTabs v-model="activeTab">
        <ElTabPane label="发送中心" name="send">
          <ElForm :model="sendForm" label-width="100px">
            <ElRow :gutter="12">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="发送模板">
                  <ElSelect
                    v-model="sendForm.mbId"
                    clearable
                    class="w-full"
                    @change="handleTplChange"
                  >
                    <ElOption
                      v-for="item in tplOptions"
                      :key="item.id"
                      :label="`${item.mb_name} (${item.mb_code})`"
                      :value="item.id"
                    />
                  </ElSelect>
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="发送通道">
                  <ElCheckboxGroup v-model="sendForm.channels">
                    <ElCheckbox label="showdoc">ShowDoc</ElCheckbox>
                    <ElCheckbox label="email">Email</ElCheckbox>
                    <ElCheckbox label="tg">TG</ElCheckbox>
                  </ElCheckboxGroup>
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24">
                <ElFormItem label="标题模板">
                  <ElInput
                    v-model="sendForm.titleTpl"
                    placeholder="支持变量 {{uid}} {{user}} {{name}} {{time}}"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24">
                <ElFormItem label="内容模板">
                  <ElInput
                    v-model="sendForm.contentTpl"
                    type="textarea"
                    :rows="5"
                    placeholder="支持变量 {{uid}} {{user}} {{name}} {{time}}"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="目标类型">
                  <ElRadioGroup v-model="sendForm.targetType">
                    <ElRadio label="all_agent">全部启用用户</ElRadio>
                    <ElRadio label="single_user">单个用户</ElRadio>
                    <ElRadio label="multi_user">多个用户</ElRadio>
                  </ElRadioGroup>
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="计划时间">
                  <ElDatePicker
                    v-model="sendForm.scheduleTime"
                    type="datetime"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    placeholder="留空表示立即发送"
                    class="w-full"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol v-if="sendForm.targetType === 'single_user'" :xs="24">
                <ElFormItem label="目标用户">
                  <ElSelect
                    v-model="sendForm.targetUid"
                    filterable
                    remote
                    reserve-keyword
                    :remote-method="searchUsers"
                    :loading="userLoading"
                    class="w-full"
                    placeholder="输入 UID / 账号 / 名称"
                  >
                    <ElOption
                      v-for="item in userOptions"
                      :key="item.uid"
                      :label="`${item.uid} / ${item.user} / ${item.name || ''}`"
                      :value="item.uid"
                    />
                  </ElSelect>
                </ElFormItem>
              </ElCol>
              <ElCol v-if="sendForm.targetType === 'multi_user'" :xs="24">
                <ElFormItem label="目标用户">
                  <ElSelect
                    v-model="sendForm.targetUids"
                    multiple
                    filterable
                    remote
                    reserve-keyword
                    :remote-method="searchUsers"
                    :loading="userLoading"
                    class="w-full"
                    placeholder="输入 UID / 账号 / 名称并多选"
                  >
                    <ElOption
                      v-for="item in userOptions"
                      :key="item.uid"
                      :label="`${item.uid} / ${item.user} / ${item.name || ''}`"
                      :value="item.uid"
                    />
                  </ElSelect>
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>

          <ElSpace>
            <ElButton type="primary" @click="submitTask">创建任务</ElButton>
            <ElButton @click="resetSendForm">重置</ElButton>
            <ElButton type="success" plain @click="runPending">执行待发任务</ElButton>
          </ElSpace>
        </ElTabPane>

        <ElTabPane label="待发任务列表" name="task">
          <div class="toolbar">
            <ElInput
              v-model="taskQuery.keyword"
              clearable
              placeholder="任务编号 / 创建人"
              class="w-260"
            />
            <ElSelect v-model="taskQuery.status" clearable placeholder="状态" class="w-150">
              <ElOption label="待发送" value="pending" />
              <ElOption label="发送中" value="running" />
              <ElOption label="已完成" value="completed" />
              <ElOption label="失败" value="failed" />
              <ElOption label="已取消" value="canceled" />
            </ElSelect>
            <ElButton type="primary" @click="loadTasks(true)">查询</ElButton>
            <ElButton @click="resetTaskQuery">重置</ElButton>
          </div>

          <ElTable :data="taskList" row-key="id" border>
            <ElTableColumn prop="id" label="ID" width="70" align="center" />
            <ElTableColumn prop="rw_no" label="任务编号" width="170" />
            <ElTableColumn
              prop="mb_snapshot_title"
              label="标题"
              min-width="160"
              show-overflow-tooltip
            />
            <ElTableColumn prop="channel_list" label="通道" width="130" align="center" />
            <ElTableColumn label="目标类型" width="110" align="center">
              <template #default="{ row }">
                <span>{{ targetTypeText(row.target_type) }}</span>
              </template>
            </ElTableColumn>
            <ElTableColumn prop="status" label="状态" width="95" align="center">
              <template #default="{ row }">
                <ElTag :type="statusTag(row.status)">{{ taskStatusText(row.status) }}</ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn label="发送统计" width="170" align="center">
              <template #default="{ row }">
                <span class="sok">成功 {{ row.sent_success || 0 }}</span>
                <span class="sfail"> 失败 {{ row.sent_fail || 0 }}</span>
                <span class="sskip"> 跳过 {{ row.sent_skip || 0 }}</span>
              </template>
            </ElTableColumn>
            <ElTableColumn prop="schedule_time" label="计划时间" width="170" />
            <ElTableColumn prop="created_name" label="创建人" width="100" />
            <ElTableColumn label="操作" width="220" align="center" fixed="right">
              <template #default="{ row }">
                <ElSpace>
                  <ElButton link type="primary" @click="runTask(row.id)">执行</ElButton>
                  <ElButton link type="warning" @click="cancelTask(row.id)">取消</ElButton>
                  <ElButton
                    v-if="row.status === 'failed'"
                    link
                    type="danger"
                    @click="retryTask(row.id)"
                  >
                    失败重试
                  </ElButton>
                </ElSpace>
              </template>
            </ElTableColumn>
          </ElTable>

          <div class="pager">
            <ElPagination
              background
              layout="prev, pager, next, jumper, ->, total, sizes"
              :total="taskPage.total"
              :page-size="taskPage.size"
              :current-page="taskPage.current"
              :page-sizes="[10, 20, 30, 50]"
              @current-change="
                (value) => {
                  taskPage.current = value
                  loadTasks()
                }
              "
              @size-change="
                (value) => {
                  taskPage.size = value
                  taskPage.current = 1
                  loadTasks()
                }
              "
            />
          </div>
        </ElTabPane>

        <ElTabPane label="发送日志" name="log">
          <div class="toolbar">
            <ElInput
              v-model="logQuery.keyword"
              clearable
              placeholder="任务号 / 账号 / 接收地址 / 错误信息"
              class="w-260"
            />
            <ElInput v-model="logQuery.uid" clearable placeholder="UID" class="w-120" />
            <ElInput v-model="logQuery.taskId" clearable placeholder="任务ID" class="w-120" />
            <ElSelect v-model="logQuery.channel" clearable placeholder="通道" class="w-120">
              <ElOption label="showdoc" value="showdoc" />
              <ElOption label="email" value="email" />
              <ElOption label="tg" value="tg" />
            </ElSelect>
            <ElSelect v-model="logQuery.status" clearable placeholder="状态" class="w-120">
              <ElOption label="成功" value="success" />
              <ElOption label="失败" value="failed" />
              <ElOption label="跳过" value="skipped" />
            </ElSelect>
            <ElButton type="primary" @click="loadLogs(true)">查询</ElButton>
            <ElButton @click="resetLogQuery">重置</ElButton>
          </div>

          <ElTable :data="logList" row-key="id" border>
            <ElTableColumn prop="id" label="ID" width="70" align="center" />
            <ElTableColumn prop="rw_no" label="任务号" width="170" />
            <ElTableColumn prop="uid" label="UID" width="80" align="center" />
            <ElTableColumn prop="user" label="账号" width="130" />
            <ElTableColumn prop="channel" label="通道" width="90" align="center" />
            <ElTableColumn prop="receiver" label="接收地址" min-width="170" show-overflow-tooltip />
            <ElTableColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ElTag :type="logStatusTag(row.status)">{{ logStatusText(row.status) }}</ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn
              prop="error_message"
              label="错误信息"
              min-width="220"
              show-overflow-tooltip
            />
            <ElTableColumn prop="send_time" label="发送时间" width="170" />
          </ElTable>

          <div class="pager">
            <ElPagination
              background
              layout="prev, pager, next, jumper, ->, total, sizes"
              :total="logPage.total"
              :page-size="logPage.size"
              :current-page="logPage.current"
              :page-sizes="[10, 20, 30, 50]"
              @current-change="
                (value) => {
                  logPage.current = value
                  loadLogs()
                }
              "
              @size-change="
                (value) => {
                  logPage.size = value
                  logPage.current = 1
                  loadLogs()
                }
              "
            />
          </div>
        </ElTabPane>
      </ElTabs>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { ElMessage } from 'element-plus'
  import {
    cancelFszxTask,
    createFszxTask,
    fetchFszxChannelStats,
    fetchFszxLogPage,
    fetchFszxTaskPage,
    fetchFszxTemplateOptions,
    fetchFszxUsers,
    retryFszxFailedTask,
    runFszxPendingTasks,
    runFszxTask,
    type FszxChannelStatsItem,
    type FszxLogItem,
    type FszxTaskItem,
    type FszxTemplateItem,
    type FszxUserItem
  } from '@/api/xtgl/tzpz/fszxapi'

  defineOptions({ name: 'XtglTzpzFszx' })

  const loading = ref(false)
  const userLoading = ref(false)
  const activeTab = ref<'send' | 'task' | 'log'>('send')

  const tplOptions = ref<FszxTemplateItem[]>([])
  const userOptions = ref<FszxUserItem[]>([])

  const sendForm = reactive({
    mbId: undefined as number | undefined,
    channels: ['showdoc'] as string[],
    titleTpl: '系统通知',
    contentTpl: '',
    targetType: 'multi_user',
    targetUid: undefined as number | undefined,
    targetUids: [] as number[],
    scheduleTime: '' as string | undefined
  })

  const taskQuery = reactive({ keyword: '', status: '' })
  const taskPage = reactive({ current: 1, size: 20, total: 0 })
  const taskList = ref<FszxTaskItem[]>([])

  const logQuery = reactive({ keyword: '', uid: '', taskId: '', channel: '', status: '' })
  const logPage = reactive({ current: 1, size: 20, total: 0 })
  const logList = ref<FszxLogItem[]>([])

  const pendingTaskCount = computed(
    () => taskList.value.filter((item) => item.status === 'pending').length
  )
  const channelStats = ref<FszxChannelStatsItem[]>([
    { channel: 'showdoc', total: 0, success: 0, failed: 0, skipped: 0 },
    { channel: 'email', total: 0, success: 0, failed: 0, skipped: 0 },
    { channel: 'tg', total: 0, success: 0, failed: 0, skipped: 0 }
  ])

  onMounted(async () => {
    await Promise.all([loadTemplates(), loadTasks(), loadLogs(), loadChannelStats()])
    searchUsers('')
  })

  async function loadTemplates() {
    const pageData = await fetchFszxTemplateOptions({ page: 1, size: 200, enabled: 1 })
    tplOptions.value = pageData.records || []
  }

  async function searchUsers(keyword: string) {
    userLoading.value = true
    try {
      userOptions.value = await fetchFszxUsers({ keyword, limit: 2000 })
    } finally {
      userLoading.value = false
    }
  }

  async function loadChannelStats() {
    const stats = await fetchFszxChannelStats()
    const merged = new Map<string, FszxChannelStatsItem>()
    ;['showdoc', 'email', 'tg'].forEach((channel) => {
      merged.set(channel, { channel, total: 0, success: 0, failed: 0, skipped: 0 })
    })
    ;(stats || []).forEach((item) => {
      if (!item?.channel) return
      merged.set(item.channel, {
        channel: item.channel,
        total: Number(item.total || 0),
        success: Number(item.success || 0),
        failed: Number(item.failed || 0),
        skipped: Number(item.skipped || 0)
      })
    })
    channelStats.value = Array.from(merged.values())
  }

  function handleTplChange(id: number | undefined) {
    if (!id) return
    const current = tplOptions.value.find((item) => item.id === id)
    if (!current) return
    sendForm.titleTpl = current.title_tpl || '系统通知'
    sendForm.contentTpl = current.content_tpl || ''
    sendForm.channels = String(current.channel_default || 'showdoc')
      .split(',')
      .filter(Boolean)
  }

  async function submitTask() {
    if (!sendForm.channels.length) {
      ElMessage.warning('请至少选择一个通道')
      return
    }
    if (!sendForm.titleTpl) {
      ElMessage.warning('标题不能为空')
      return
    }
    if (sendForm.targetType === 'single_user' && !sendForm.targetUid) {
      ElMessage.warning('请选择单个目标用户')
      return
    }
    if (sendForm.targetType === 'multi_user' && !sendForm.targetUids.length) {
      ElMessage.warning('请至少选择一个目标用户')
      return
    }

    const targetUids =
      sendForm.targetType === 'single_user'
        ? [sendForm.targetUid]
        : sendForm.targetType === 'multi_user'
          ? sendForm.targetUids
          : []

    await createFszxTask({
      mbId: sendForm.mbId,
      channels: sendForm.channels,
      titleTpl: sendForm.titleTpl,
      contentTpl: sendForm.contentTpl,
      targetType: sendForm.targetType,
      targetUids,
      scheduleTime: sendForm.scheduleTime || undefined
    })
    ElMessage.success('任务创建成功')
    await Promise.all([loadTasks(true), loadLogs(true), loadChannelStats()])
  }

  function resetSendForm() {
    Object.assign(sendForm, {
      mbId: undefined,
      channels: ['showdoc'],
      titleTpl: '系统通知',
      contentTpl: '',
      targetType: 'multi_user',
      targetUid: undefined,
      targetUids: [],
      scheduleTime: ''
    })
  }

  async function runPending() {
    const result = await runFszxPendingTasks(20)
    ElMessage.success(`执行完成：${result.done || 0}/${result.total || 0}`)
    await Promise.all([loadTasks(), loadLogs(), loadChannelStats()])
  }

  async function loadTasks(reset = false) {
    if (reset) taskPage.current = 1
    loading.value = true
    try {
      const pageData = await fetchFszxTaskPage({
        page: taskPage.current,
        size: taskPage.size,
        keyword: taskQuery.keyword || undefined,
        status: taskQuery.status || undefined
      })
      taskList.value = pageData.records || []
      taskPage.total = pageData.total
      taskPage.current = pageData.current
      taskPage.size = pageData.size
    } finally {
      loading.value = false
    }
  }

  async function runTask(id: number) {
    await runFszxTask(id)
    ElMessage.success('任务已触发执行')
    await Promise.all([loadTasks(), loadLogs(), loadChannelStats()])
  }

  async function cancelTask(id: number) {
    await cancelFszxTask(id)
    ElMessage.success('任务已取消')
    await Promise.all([loadTasks(), loadChannelStats()])
  }

  async function retryTask(id: number) {
    await retryFszxFailedTask(id)
    ElMessage.success('失败任务已重试')
    await Promise.all([loadTasks(), loadLogs(), loadChannelStats()])
  }

  function resetTaskQuery() {
    taskQuery.keyword = ''
    taskQuery.status = ''
    loadTasks(true)
  }

  async function loadLogs(reset = false) {
    if (reset) logPage.current = 1
    loading.value = true
    try {
      const pageData = await fetchFszxLogPage({
        page: logPage.current,
        size: logPage.size,
        keyword: logQuery.keyword || undefined,
        uid: Number(logQuery.uid) || undefined,
        taskId: Number(logQuery.taskId) || undefined,
        channel: logQuery.channel || undefined,
        status: logQuery.status || undefined
      })
      logList.value = pageData.records || []
      logPage.total = pageData.total
      logPage.current = pageData.current
      logPage.size = pageData.size
    } finally {
      loading.value = false
    }
  }

  function resetLogQuery() {
    Object.assign(logQuery, { keyword: '', uid: '', taskId: '', channel: '', status: '' })
    loadLogs(true)
  }

  function taskStatusText(status: string) {
    if (status === 'pending') return '待发送'
    if (status === 'running') return '发送中'
    if (status === 'completed') return '已完成'
    if (status === 'failed') return '失败'
    if (status === 'canceled') return '已取消'
    return status || '-'
  }

  function targetTypeText(targetType: string) {
    if (targetType === 'all_agent') return '全部用户'
    if (targetType === 'single_user') return '单个用户'
    if (targetType === 'multi_user') return '多个用户'
    return targetType || '-'
  }

  function logStatusText(status: string) {
    if (status === 'success') return '成功'
    if (status === 'failed') return '失败'
    if (status === 'skipped') return '跳过'
    return status || '-'
  }

  function statusTag(status: string) {
    if (status === 'completed') return 'success'
    if (status === 'pending') return 'warning'
    if (status === 'running') return 'primary'
    if (status === 'failed') return 'danger'
    return 'info'
  }

  function logStatusTag(status: string) {
    if (status === 'success') return 'success'
    if (status === 'failed') return 'danger'
    return 'info'
  }

  function channelText(channel: string) {
    if (channel === 'showdoc') return 'ShowDoc'
    if (channel === 'email') return 'Email'
    if (channel === 'tg') return 'Telegram'
    return channel
  }
</script>

<style scoped lang="scss">
  .fszx-page {
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding-bottom: 16px;
  }

  .hero-card {
    background: linear-gradient(135deg, #f6f8ff, #f7fcff);
    border: 1px solid #dfe8ff;
  }

  .channel-card {
    background: linear-gradient(160deg, #f8fbff, #ffffff);
    border: 1px solid #e7edf8;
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

  .hero-item {
    padding: 12px 14px;
    border-radius: 10px;
    background: #fff;
    border: 1px solid #edf2fa;
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    color: #5d6a80;
  }

  .hero-item b {
    font-size: 21px;
    color: #1f2a44;
  }

  .channel-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .channel-item {
    border: 1px solid #eaf0fb;
    border-radius: 10px;
    padding: 12px 14px;
    background: #fff;
  }

  .channel-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;
  }

  .channel-name {
    font-weight: 600;
    color: #1f2a44;
  }

  .channel-total {
    color: #6a7c93;
    font-size: 12px;
  }

  .channel-meta {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;
    font-size: 12px;
  }

  .channel-meta .ok {
    color: #2f9d54;
  }

  .channel-meta .bad {
    color: #e45656;
  }

  .channel-meta .skip {
    color: #7a8596;
  }

  .toolbar {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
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

  .w-260 {
    width: 260px;
  }

  .w-150 {
    width: 150px;
  }

  .w-120 {
    width: 120px;
  }

  .w-full {
    width: 100%;
  }

  .sok {
    color: #2f9d54;
  }

  .sfail {
    color: #f56c6c;
  }

  .sskip {
    color: #909399;
  }

  :deep(.el-table th.el-table__cell) {
    background: #f7faff;
    color: #2b3a55;
  }

  @media (max-width: 900px) {
    .hero-grid {
      grid-template-columns: 1fr;
    }

    .channel-grid {
      grid-template-columns: 1fr;
    }

    .w-260,
    .w-150,
    .w-120 {
      width: 100%;
    }
  }
</style>
