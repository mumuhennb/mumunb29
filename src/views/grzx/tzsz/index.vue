<template>
  <div class="tzsz-page" v-loading="notifyLoading">
    <ElAlert
      v-if="notifyHint"
      :title="notifyHint"
      type="warning"
      :closable="false"
      class="hero-alert"
    />

    <ElRow :gutter="12" class="summary-row">
      <ElCol v-for="item in summaryCards" :key="item.key" :xs="24" :sm="12" :lg="6">
        <div class="summary-card">
          <div class="summary-icon-wrap">
            <ArtSvgIcon :icon="item.icon" class="summary-icon" />
          </div>
          <div class="summary-body">
            <div class="summary-label">{{ item.label }}</div>
            <div class="summary-value">{{ item.value }}</div>
          </div>
        </div>
      </ElCol>
    </ElRow>

    <ElRow :gutter="12" class="content-row">
      <ElCol :xs="24" :lg="16">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title-wrap">
              <span class="panel-title">通知通道</span>
              <ElTag type="info" effect="plain">已启用 {{ enabledChannelCount }} 项</ElTag>
            </div>
          </template>
          <div class="switch-grid channel-grid">
            <div class="switch-item">
              <span class="switch-label">ShowDoc</span>
              <ElSwitch
                v-model="notifyForm.channels.showdoc"
                :active-value="1"
                :inactive-value="0"
              />
            </div>
            <div class="switch-item">
              <span class="switch-label">邮箱</span>
              <ElSwitch v-model="notifyForm.channels.email" :active-value="1" :inactive-value="0" />
            </div>
            <div class="switch-item">
              <span class="switch-label">TG</span>
              <ElSwitch v-model="notifyForm.channels.tg" :active-value="1" :inactive-value="0" />
            </div>
          </div>
        </ElCard>

        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title-wrap">
              <span class="panel-title">事件开关</span>
              <ElTag type="success" effect="plain">已启用 {{ enabledEventCount }} 项</ElTag>
            </div>
          </template>
          <div class="switch-grid event-grid">
            <div v-for="item in visibleEventItems" :key="item.key" class="switch-item">
              <span class="switch-label">{{ item.label }}</span>
              <ElSwitch
                v-model="notifyForm.events[item.key]"
                :active-value="1"
                :inactive-value="0"
              />
            </div>
          </div>
        </ElCard>

        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title-wrap">
              <span class="panel-title">静默时段与阈值</span>
            </div>
          </template>
          <div class="quiet-threshold-wrap">
            <div class="quiet-threshold-section">
              <div class="section-subtitle">静默时段</div>
              <ElRow :gutter="14">
                <ElCol :xs="24" :md="12">
                  <div class="field-card field-card-lg">
                    <div class="field-label">开始时间</div>
                    <ElTimePicker
                      v-model="notifyForm.quiet_hours.start"
                      class="w-full"
                      format="HH:mm"
                      value-format="HH:mm:ss"
                      placeholder="开始时间"
                    />
                  </div>
                </ElCol>
                <ElCol :xs="24" :md="12">
                  <div class="field-card field-card-lg">
                    <div class="field-label">结束时间</div>
                    <ElTimePicker
                      v-model="notifyForm.quiet_hours.end"
                      class="w-full"
                      format="HH:mm"
                      value-format="HH:mm:ss"
                      placeholder="结束时间"
                    />
                  </div>
                </ElCol>
              </ElRow>
            </div>
            <div class="quiet-threshold-section">
              <div class="section-subtitle">告警阈值</div>
              <ElRow :gutter="14">
                <ElCol :xs="24" :md="8">
                  <div class="field-card field-card-lg">
                    <div class="field-label">余额阈值</div>
                    <ElInputNumber
                      v-model="notifyForm.thresholds.yeyzsz"
                      class="w-full"
                      :min="0"
                      :step="1"
                      controls-position="right"
                    />
                  </div>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <div class="field-card field-card-lg">
                    <div class="field-label">API 余额阈值</div>
                    <ElInputNumber
                      v-model="notifyForm.thresholds.apiyeyzsz"
                      class="w-full"
                      :min="0"
                      :step="1"
                      controls-position="right"
                    />
                  </div>
                </ElCol>
                <ElCol :xs="24" :md="8">
                  <div class="field-card field-card-lg">
                    <div class="field-label">货源余额阈值</div>
                    <ElInputNumber
                      v-model="notifyForm.thresholds.hyyeyzsz"
                      class="w-full"
                      :min="0"
                      :step="1"
                      controls-position="right"
                    />
                  </div>
                </ElCol>
              </ElRow>
            </div>
          </div>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :lg="8">
        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title-wrap">
              <span class="panel-title">通道凭据</span>
            </div>
          </template>
          <div class="field-stack">
            <div class="field-card">
              <div class="field-label field-inline">
                <span>ShowDoc</span>
                <ElButton link type="primary" @click="handleOpenShowdocDialog">扫码绑定</ElButton>
              </div>
              <ElInput v-model.trim="notifyForm.creds.showdoc" placeholder="ShowDoc 推送地址" />
            </div>
            <div class="field-card">
              <div class="field-label">邮箱</div>
              <ElInput v-model.trim="notifyForm.creds.email" placeholder="邮箱地址" />
            </div>
            <div class="field-card">
              <div class="field-label">TG Bot Token</div>
              <ElInput
                v-model.trim="notifyForm.creds.tgBotToken"
                placeholder="例如：123456:ABC..."
              />
            </div>
            <div class="field-card">
              <div class="field-label">TG Chat ID</div>
              <ElInput v-model.trim="notifyForm.creds.tgChatId" placeholder="例如：123456789" />
            </div>
          </div>
        </ElCard>

        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title-wrap">
              <span class="panel-title">测试与保存</span>
            </div>
          </template>
          <div class="field-stack">
            <div class="field-card">
              <div class="field-label">测试内容</div>
              <ElInput
                v-model.trim="notifyTestContent"
                type="textarea"
                :rows="3"
                maxlength="200"
                show-word-limit
                placeholder="测试通知内容（默认：这是一条测试通知）"
              />
            </div>

            <div class="action-grid">
              <ElButton size="small" :loading="notifyTesting" @click="handleTestNotify"
                >测试通知</ElButton
              >
              <ElButton
                size="small"
                type="primary"
                :loading="notifySaving"
                @click="handleSaveNotify"
              >
                保存配置
              </ElButton>
            </div>

            <div class="preview-box">
              <div class="preview-title">当前启用通道</div>
              <div class="preview-value">{{ activeChannelsLabel || '未启用' }}</div>
            </div>
          </div>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElDialog v-model="showdocDialogVisible" title="ShowDoc 扫码绑定" width="420px">
      <div class="showdoc-dialog">
        <img
          v-if="showdocQrcode.url"
          class="showdoc-qrcode"
          :src="showdocQrcode.url"
          alt="二维码"
        />
        <ElEmpty v-else description="暂无二维码，请重试" :image-size="120" />
        <p class="showdoc-tip">请使用微信扫码并确认绑定后，再点击“我已扫码”。</p>
      </div>
      <template #footer>
        <ElButton @click="showdocDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="showdocChecking" @click="handleCheckShowdocScan">
          我已扫码
        </ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    saveTzszSettings,
    fetchTzszSettings,
    testTzszNotify,
    fetchTzszShowdocQrcode,
    checkTzszShowdocScanStatus
  } from '@/api/grzx/tzszapi'
  import { useUserStore } from '@/store/modules/user'

  defineOptions({ name: 'GrzxTzsz' })

  const userStore = useUserStore()
  const userInfo = computed(() => userStore.getUserInfo)

  const notifyLoading = ref(false)
  const notifySaving = ref(false)
  const notifyTesting = ref(false)
  const notifyHint = ref('')
  const notifyTestContent = ref('这是一条测试通知')

  const notifyForm = reactive({
    channels: {
      showdoc: 1,
      email: 0,
      tg: 0
    },
    events: {
      login: 1,
      logout: 1,
      gongdan: 1,
      gonggao: 0,
      ddwc: 0,
      ddyckg: 1,
      yeyjkg: 1,
      yqzckg: 1,
      xgmmkg: 1,
      mrsjkg: 0,
      huoyuan_yue: 0
    },
    quiet_hours: {
      start: '22:00:00',
      end: '08:00:00'
    },
    thresholds: {
      yeyzsz: 0,
      apiyeyzsz: 0,
      hyyeyzsz: 0
    },
    creds: {
      showdoc: '',
      email: '',
      tgBotToken: '',
      tgChatId: ''
    }
  })

  const showdocDialogVisible = ref(false)
  const showdocChecking = ref(false)
  const showdocQrcode = reactive({
    url: '',
    qrscene: ''
  })

  const isAdmin = computed(() => {
    const roles = userInfo.value?.roles || []
    return roles.includes('R_SUPER') || Number(userInfo.value?.userId || 0) === 1
  })

  const eventItems = [
    { key: 'login', label: '登录', adminOnly: false },
    { key: 'logout', label: '退出', adminOnly: false },
    { key: 'gongdan', label: '工单', adminOnly: false },
    { key: 'gonggao', label: '公告', adminOnly: false },
    { key: 'ddwc', label: '订单完成', adminOnly: false },
    { key: 'ddyckg', label: '订单异常', adminOnly: false },
    { key: 'yeyjkg', label: '余额预警', adminOnly: false },
    { key: 'yqzckg', label: '邀请注册', adminOnly: false },
    { key: 'xgmmkg', label: '修改密码', adminOnly: false },
    { key: 'mrsjkg', label: '每日数据', adminOnly: false },
    { key: 'huoyuan_yue', label: '货源余额', adminOnly: true }
  ] as const

  const visibleEventItems = computed(() =>
    eventItems.filter((item) => !item.adminOnly || isAdmin.value)
  )

  const enabledChannelCount = computed(
    () => Object.values(notifyForm.channels).filter((value) => Number(value) === 1).length
  )
  const enabledEventCount = computed(
    () =>
      Object.entries(notifyForm.events)
        .filter(([key]) => {
          const meta = eventItems.find((item) => item.key === key)
          return meta ? !meta.adminOnly || isAdmin.value : false
        })
        .filter(([, value]) => Number(value) === 1).length
  )

  const activeChannelsLabel = computed(() => {
    const map: Record<keyof typeof notifyForm.channels, string> = {
      showdoc: 'ShowDoc',
      email: '邮箱',
      tg: 'TG'
    }
    return (Object.keys(notifyForm.channels) as Array<keyof typeof notifyForm.channels>)
      .filter((key) => Number(notifyForm.channels[key]) === 1)
      .map((key) => map[key])
      .join(' / ')
  })

  const summaryCards = computed(() => [
    {
      key: 'channels',
      label: '通道启用',
      value: `${enabledChannelCount.value}/3`,
      icon: 'ri:notification-3-line'
    },
    {
      key: 'events',
      label: '事件启用',
      value: `${enabledEventCount.value}/${visibleEventItems.value.length}`,
      icon: 'ri:flashlight-line'
    },
    {
      key: 'quiet',
      label: '静默时段',
      value: `${notifyForm.quiet_hours.start.slice(0, 5)} - ${notifyForm.quiet_hours.end.slice(0, 5)}`,
      icon: 'ri:time-line'
    },
    {
      key: 'threshold',
      label: '余额阈值',
      value: `${Number(notifyForm.thresholds.yeyzsz || 0)}`,
      icon: 'ri:alarm-warning-line'
    }
  ])

  onMounted(async () => {
    await loadNotifySettings()
  })

  const normalizeTimeForPicker = (value: string) => {
    const val = String(value || '').trim()
    if (/^\d{2}:\d{2}:\d{2}$/.test(val)) return val
    if (/^\d{2}:\d{2}$/.test(val)) return `${val}:00`
    return '00:00:00'
  }

  const normalizeTimeForBackend = (value: string) => {
    const val = normalizeTimeForPicker(value)
    return val.slice(0, 5)
  }

  const loadNotifySettings = async () => {
    notifyLoading.value = true
    try {
      const res = await fetchTzszSettings()
      notifyHint.value = res.hint || ''
      Object.assign(notifyForm.channels, res.settings?.channels || {})
      Object.assign(notifyForm.events, res.settings?.events || {})
      Object.assign(notifyForm.quiet_hours, {
        start: normalizeTimeForPicker(res.settings?.quiet_hours?.start || '22:00'),
        end: normalizeTimeForPicker(res.settings?.quiet_hours?.end || '08:00')
      })
      Object.assign(notifyForm.thresholds, {
        yeyzsz: Number(res.settings?.thresholds?.yeyzsz || 0),
        apiyeyzsz: Number(res.settings?.thresholds?.apiyeyzsz || 0),
        hyyeyzsz: Number(res.settings?.thresholds?.hyyeyzsz || 0)
      })
      Object.assign(notifyForm.creds, res.creds || {})
    } catch {
      notifyHint.value = '通知设置接口暂不可用，请先确认后端已启动并包含 user-center notify 接口'
    } finally {
      notifyLoading.value = false
    }
  }

  const handleSaveNotify = async () => {
    notifySaving.value = true
    try {
      await saveTzszSettings({
        channels: { ...notifyForm.channels },
        events: { ...notifyForm.events },
        quietHours: {
          start: normalizeTimeForBackend(notifyForm.quiet_hours.start),
          end: normalizeTimeForBackend(notifyForm.quiet_hours.end)
        },
        thresholds: {
          yeyzsz: Number(notifyForm.thresholds.yeyzsz || 0),
          apiyeyzsz: Number(notifyForm.thresholds.apiyeyzsz || 0),
          hyyeyzsz: Number(notifyForm.thresholds.hyyeyzsz || 0)
        },
        creds: { ...notifyForm.creds }
      })
      ElMessage.success('通知设置保存成功')
      await loadNotifySettings()
    } finally {
      notifySaving.value = false
    }
  }

  const handleTestNotify = async () => {
    notifyTesting.value = true
    try {
      const res = await testTzszNotify({ content: notifyTestContent.value || '这是一条测试通知' })
      const lines = Object.entries(res.detail || {})
        .map(([k, v]) => `${k}: ${v}`)
        .join('\n')
      ElMessageBox.alert(lines || res.msg || '无返回详情', '测试结果', {
        type: res.okAny ? 'success' : 'warning'
      })
    } finally {
      notifyTesting.value = false
    }
  }

  const handleOpenShowdocDialog = async () => {
    const res = await fetchTzszShowdocQrcode()
    showdocQrcode.url = res.url || ''
    showdocQrcode.qrscene = res.qrscene || ''
    showdocDialogVisible.value = true
  }

  const handleCheckShowdocScan = async () => {
    if (!showdocQrcode.qrscene) {
      ElMessage.warning('二维码参数缺失，请重新获取')
      return
    }
    showdocChecking.value = true
    try {
      const res = await checkTzszShowdocScanStatus({ qrscene: showdocQrcode.qrscene })
      if (res.bound) {
        notifyForm.creds.showdoc = res.url || notifyForm.creds.showdoc
        ElMessage.success(res.msg || 'ShowDoc 绑定成功')
        showdocDialogVisible.value = false
      } else {
        ElMessage.info(res.msg || '等待扫码')
      }
      await loadNotifySettings()
    } finally {
      showdocChecking.value = false
    }
  }
</script>

<style scoped lang="scss">
  .tzsz-page {
    padding-bottom: 8px;
  }

  .panel-card {
    margin-bottom: 12px;

    :deep(.el-card__body) {
      padding: 14px;
    }
  }

  .hero-alert {
    margin-bottom: 12px;
  }

  .summary-row,
  .content-row {
    margin-bottom: 0;
  }

  .summary-card {
    min-height: 96px;
    margin-bottom: 12px;
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px;
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color-overlay);
    transition: all 0.2s ease;
  }

  .summary-card:hover {
    border-color: #b3c8ff;
    box-shadow: 0 8px 22px rgb(99 123 187 / 10%);
    transform: translateY(-1px);
  }

  .summary-icon-wrap {
    flex: 0 0 40px;
    width: 40px;
    height: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 10px;
    background: linear-gradient(135deg, #dce9ff 0%, #edf4ff 100%);
  }

  .summary-icon {
    font-size: 18px;
    color: #3f63c8;
  }

  .summary-body {
    min-width: 0;
  }

  .summary-label {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .summary-value {
    margin-top: 5px;
    color: var(--el-text-color-primary);
    font-size: 16px;
    font-weight: 600;
    line-height: 1.2;
    word-break: break-word;
  }

  .panel-title-wrap {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .panel-title {
    font-size: 16px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }

  .switch-grid {
    display: grid;
    gap: 10px;
  }

  .channel-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .event-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .switch-item {
    min-height: 46px;
    padding: 10px 12px;
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-fill-color-extra-light);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .switch-label {
    font-size: 13px;
    font-weight: 500;
    color: var(--el-text-color-primary);
  }

  .quiet-threshold-wrap {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .quiet-threshold-section {
    padding: 14px;
    border-radius: 12px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-bg-color-overlay);

    :deep(.el-row) {
      row-gap: 12px;
    }
  }

  .section-subtitle {
    margin-bottom: 12px;
    font-size: 13px;
    font-weight: 600;
    color: var(--el-text-color-regular);
  }

  .field-stack {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .field-card {
    padding: 10px 12px;
    border-radius: 10px;
    border: 1px solid var(--el-border-color-lighter);
    background: var(--el-fill-color-extra-light);
  }

  .field-card-lg {
    min-height: 94px;
    padding: 13px 12px;
  }

  .field-label {
    margin-bottom: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
    line-height: 1.1;
  }

  .field-inline {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }

  .w-full {
    width: 100%;
  }

  .action-grid {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
  }

  .action-grid :deep(.el-button) {
    min-width: 88px;
    padding: 6px 12px;
    font-size: 14px;
  }

  .preview-box {
    padding: 10px 12px;
    border-radius: 10px;
    border: 1px dashed #b4c7f5;
    background: linear-gradient(135deg, #f8fbff 0%, #edf4ff 100%);
  }

  .preview-title {
    color: #4d67ad;
    font-size: 12px;
  }

  .preview-value {
    margin-top: 5px;
    color: #2c4a95;
    font-size: 14px;
    font-weight: 600;
    line-height: 1.45;
    word-break: break-word;
  }

  .showdoc-dialog {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
  }

  .showdoc-qrcode {
    width: 220px;
    height: 220px;
    object-fit: cover;
    border-radius: 8px;
    border: 1px solid var(--el-border-color-lighter);
  }

  .showdoc-tip {
    margin: 0;
    color: var(--el-text-color-secondary);
    font-size: 13px;
    text-align: center;
    line-height: 1.6;
  }

  :deep(.el-input-number) {
    width: 100%;
  }

  @media (max-width: 1280px) {
    .event-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 768px) {
    .channel-grid,
    .event-grid {
      grid-template-columns: 1fr;
    }

    .quiet-threshold-wrap {
      gap: 10px;
    }

    .quiet-threshold-section {
      padding: 11px;

      :deep(.el-row) {
        row-gap: 10px;
      }
    }

    .field-card-lg {
      min-height: auto;
      padding: 11px 10px;
    }

    .action-grid {
      justify-content: flex-start;
    }
  }
</style>
