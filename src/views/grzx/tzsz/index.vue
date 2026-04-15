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
      <ElCol v-for="item in summaryCards" :key="item.key" :xs="12" :lg="6">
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

    <ElRow :gutter="12">
      <ElCol :xs="24" :xl="16">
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
              <span class="switch-label">Telegram</span>
              <ElSwitch v-model="notifyForm.channels.tg" :active-value="1" :inactive-value="0" />
            </div>
          </div>
        </ElCard>

        <ElCard shadow="never" class="panel-card">
          <template #header>
            <div class="panel-title-wrap">
              <span class="panel-title">静默时段</span>
            </div>
          </template>

          <ElForm label-position="top" class="settings-form">
            <ElRow :gutter="12">
              <ElCol :xs="24" :md="12">
                <ElFormItem label="静默开始时间">
                  <ElTimePicker
                    v-model="notifyForm.quiet_hours.start"
                    class="w-full"
                    format="HH:mm"
                    value-format="HH:mm:ss"
                    placeholder="请选择时间"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :md="12">
                <ElFormItem label="静默结束时间">
                  <ElTimePicker
                    v-model="notifyForm.quiet_hours.end"
                    class="w-full"
                    format="HH:mm"
                    value-format="HH:mm:ss"
                    placeholder="请选择时间"
                  />
                </ElFormItem>
              </ElCol>
            </ElRow>

          </ElForm>
        </ElCard>
      </ElCol>

      <ElCol :xs="24" :xl="8">
        <div class="aside-sticky">
          <ElCard shadow="never" class="panel-card">
            <template #header>
              <div class="panel-title-wrap">
                <span class="panel-title">通道凭据</span>
                <ElTag type="info" effect="plain">{{ activeChannelsLabel || '未启用' }}</ElTag>
              </div>
            </template>

            <ElForm label-position="top" class="settings-form">
              <ElFormItem label="ShowDoc 推送地址">
                <ElInput
                  v-model.trim="notifyForm.creds.showdoc"
                  placeholder="请输入 ShowDoc 推送地址"
                >
                  <template #append>
                    <div class="showdoc-actions">
                      <ElTooltip content="扫码绑定 ShowDoc">
                        <ElButton text type="primary" @click="handleOpenShowdocDialog">
                          <ArtSvgIcon icon="ri:qr-code-line" />
                        </ElButton>
                      </ElTooltip>
                    </div>
                  </template>
                </ElInput>
              </ElFormItem>

              <ElFormItem label="邮箱地址">
                <ElInput
                  v-model.trim="notifyForm.creds.email"
                  placeholder="例如：admin@example.com"
                />
              </ElFormItem>

              <ElFormItem label="TG Bot Token">
                <ElInput
                  v-model.trim="notifyForm.creds.tgBotToken"
                  placeholder="例如：123456:ABC..."
                />
              </ElFormItem>

              <ElFormItem label="TG Chat ID">
                <ElInput v-model.trim="notifyForm.creds.tgChatId" placeholder="例如：123456789" />
              </ElFormItem>
            </ElForm>
          </ElCard>

          <ElCard shadow="never" class="panel-card">
            <template #header>
              <div class="panel-title-wrap">
                <span class="panel-title">测试与保存</span>
              </div>
            </template>

            <ElForm label-position="top" class="settings-form">
              <ElFormItem label="测试内容">
                <ElInput
                  v-model.trim="notifyTestContent"
                  type="textarea"
                  :rows="4"
                  maxlength="200"
                  show-word-limit
                  placeholder="测试通知内容（默认：这是一条测试通知）"
                />
              </ElFormItem>
            </ElForm>

            <div class="action-grid">
              <ElButton
                class="action-btn"
                :icon="Bell"
                :loading="notifyTesting"
                @click="handleTestNotify"
              >
                测试通知
              </ElButton>
              <ElButton
                class="action-btn"
                type="primary"
                :icon="Check"
                :loading="notifySaving"
                @click="handleSaveNotify"
              >
                保存配置
              </ElButton>
            </div>
          </ElCard>
        </div>
      </ElCol>
    </ElRow>

    <ElDialog v-model="showdocDialogVisible" title="ShowDoc 扫码绑定" width="420px" append-to-body>
      <div class="showdoc-dialog">
        <img
          v-if="showdocQrcode.url"
          class="showdoc-qrcode"
          :src="showdocQrcode.url"
          alt="ShowDoc 二维码"
        />
        <ElEmpty v-else description="暂无二维码，请稍后重试" :image-size="120" />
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
  import { Bell, Check } from '@element-plus/icons-vue'
  import {
    saveTzszSettings,
    fetchTzszSettings,
    testTzszNotify,
    fetchTzszShowdocQrcode,
    checkTzszShowdocScanStatus
  } from '@/api/grzx/tzszapi'

  defineOptions({ name: 'GrzxTzsz' })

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
    quiet_hours: {
      start: '22:00:00',
      end: '08:00:00'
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

  const enabledChannelCount = computed(
    () => Object.values(notifyForm.channels).filter((value) => Number(value) === 1).length
  )

  const activeChannelsLabel = computed(() => {
    const map: Record<keyof typeof notifyForm.channels, string> = {
      showdoc: 'ShowDoc',
      email: '邮箱',
      tg: 'Telegram'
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
      key: 'quiet',
      label: '静默时段',
      value: `${notifyForm.quiet_hours.start.slice(0, 5)} - ${notifyForm.quiet_hours.end.slice(0, 5)}`,
      icon: 'ri:time-line'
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
      Object.assign(notifyForm.quiet_hours, {
        start: normalizeTimeForPicker(res.settings?.quiet_hours?.start || '22:00'),
        end: normalizeTimeForPicker(res.settings?.quiet_hours?.end || '08:00')
      })
      Object.assign(notifyForm.creds, res.creds || {})
    } catch {
      notifyHint.value = '通知设置接口暂不可用，请确认后端已启动并包含 user-center notify 接口'
    } finally {
      notifyLoading.value = false
    }
  }

  const handleSaveNotify = async () => {
    notifySaving.value = true
    try {
      await saveTzszSettings({
        channels: { ...notifyForm.channels },
        quietHours: {
          start: normalizeTimeForBackend(notifyForm.quiet_hours.start),
          end: normalizeTimeForBackend(notifyForm.quiet_hours.end)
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
      ElMessage.warning('二维码参数缺失，请重新获取二维码')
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
    --panel-border: var(--el-border-color-lighter);
    --card-bg: var(--el-bg-color-overlay);
  }

  .hero-alert {
    margin-bottom: 12px;
  }

  .summary-row {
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
    border: 1px solid var(--panel-border);
    background: var(--card-bg);
    transition: all 0.2s ease;
  }

  .summary-card:hover {
    border-color: color-mix(in srgb, var(--el-color-primary) 45%, var(--panel-border));
    box-shadow: 0 10px 24px rgb(83 110 168 / 10%);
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
    background: linear-gradient(
      135deg,
      color-mix(in srgb, var(--el-color-primary-light-8) 68%, #fff) 0%,
      color-mix(in srgb, var(--el-color-primary-light-9) 62%, #fff) 100%
    );
  }

  .summary-icon {
    font-size: 18px;
    color: var(--el-color-primary);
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

  .panel-card {
    margin-bottom: 12px;
    border: 1px solid var(--panel-border);

    :deep(.el-card__body) {
      padding: 14px;
    }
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

  .switch-item {
    min-height: 46px;
    padding: 10px 12px;
    border-radius: 10px;
    border: 1px solid var(--panel-border);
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

  .settings-form {
    :deep(.el-form-item) {
      margin-bottom: 14px;
    }
  }

  .w-full {
    width: 100%;
  }

  :deep(.el-input-number) {
    width: 100%;
  }

  .aside-sticky {
    position: sticky;
    top: 12px;
  }

  .showdoc-actions {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .showdoc-actions :deep(.el-button) {
    margin: 0;
    width: 36px;
    min-height: 30px;
    padding: 0;
  }

  .action-grid {
    display: flex;
    justify-content: flex-end;
    align-items: center;
    flex-wrap: wrap;
    gap: 10px;
  }

  .action-btn {
    width: auto;
    min-width: 104px;
    padding: 0 12px;
    border-radius: 8px;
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
    border: 1px solid var(--panel-border);
  }

  .showdoc-tip {
    margin: 0;
    color: var(--el-text-color-secondary);
    font-size: 13px;
    text-align: center;
    line-height: 1.6;
  }

  @media (max-width: 1280px) {
  }

  @media (max-width: 1200px) {
    .aside-sticky {
      position: static;
    }
  }

  @media (max-width: 768px) {
    .channel-grid {
      grid-template-columns: 1fr;
    }

    .action-grid {
      justify-content: flex-start;
      flex-wrap: nowrap;
      gap: 8px;
    }

    .action-btn {
      flex: 0 0 auto;
      min-width: 88px;
      height: 32px;
      padding: 0 10px;
      font-size: 13px;
      white-space: nowrap;
    }

    .action-btn :deep(.el-icon) {
      display: none;
    }
  }
</style>

