<template>
  <div class="grzy-page w-full min-h-full bg-transparent" v-loading="loading">
    <div class="grzy-layout">
      <div class="grzy-left">
        <div class="art-card-sm relative p-9 pb-6 overflow-hidden text-center">
          <img class="absolute top-0 left-0 w-full h-50 object-cover" src="@imgs/user/bg.webp" />
          <img
            class="relative z-10 w-20 h-20 mt-30 mx-auto object-cover border-2 border-white rounded-full"
            :src="avatarUrl"
          />
          <h2 class="mt-5 text-xl font-normal">{{ displayName }}</h2>
          <p class="mt-3 text-sm text-[var(--el-text-color-secondary)]">
            UID: {{ info?.uid || '-' }} · 账号: {{ info?.user || '-' }}
          </p>

          <div class="w-75 mx-auto mt-6 text-left">
            <div class="mt-2.5">
              <ArtSvgIcon icon="ri:mail-line" class="text-g-700" />
              <span class="ml-2 text-sm">{{ info?.email || '-' }}</span>
            </div>
            <div class="mt-2.5">
              <ArtSvgIcon icon="ri:qq-line" class="text-g-700" />
              <span class="ml-2 text-sm">{{ info?.qq || info?.user || '-' }}</span>
            </div>
            <div class="mt-2.5">
              <ArtSvgIcon icon="ri:line-chart-line" class="text-g-700" />
              <span class="ml-2 text-sm">我的费率：{{ toFixed2(info?.addprice) }}</span>
            </div>
            <div class="mt-2.5">
              <ArtSvgIcon icon="ri:wallet-3-line" class="text-g-700" />
              <span class="ml-2 text-sm">余额：{{ toFixed2(info?.money) }}</span>
            </div>
          </div>

          <div class="mt-8 text-left rounded-lg border border-[var(--el-border-color-lighter)] p-3">
            <div class="text-sm font-medium">
              API Key：<span class="ml-1 break-all">{{ displayKeyText }}</span>
            </div>
            <ElSpace wrap class="mt-3">
              <ElButton v-if="!hasApiKey" size="small" type="primary" :loading="apiBusy" @click="handleOpenKey">
                开通
              </ElButton>
              <template v-else>
                <ElButton size="small" :loading="apiBusy" @click="handleRefreshKey">更换</ElButton>
                <ElButton size="small" type="danger" plain :loading="apiBusy" @click="handleCloseKey">
                  关闭
                </ElButton>
                <ElButton size="small" :loading="apiBusy" @click="handleCopyKey">复制</ElButton>
              </template>
            </ElSpace>
          </div>
        </div>
      </div>

      <div class="grzy-right">
        <div class="art-card-sm">
          <div class="card-head">
            <h1 class="card-title">基本设置</h1>
            <ElButton type="primary" :loading="savingProfile" @click="handleSaveProfile">保存</ElButton>
          </div>

          <ElForm ref="profileFormRef" :model="profileForm" :rules="profileRules" class="box-border p-5" label-position="top">
            <ElRow :gutter="16">
              <ElCol :xs="24" :sm="12">
                <ElFormItem label="昵称" prop="name">
                  <ElInput v-model.trim="profileForm.name" placeholder="请输入昵称" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :sm="12">
                <ElFormItem label="邀请费率" prop="yqprice">
                  <ElInputNumber
                    v-model="profileForm.yqprice"
                    class="w-full"
                    :min="0"
                    :step="0.01"
                    :step-strictly="true"
                    :precision="2"
                    controls-position="right"
                    placeholder="请输入邀请费率"
                  />
                </ElFormItem>
              </ElCol>

              <ElCol :xs="24" :sm="12">
                <ElFormItem label="密码" prop="pass">
                  <ElInput
                    v-model.trim="profileForm.pass"
                    type="password"
                    show-password
                    placeholder="留空表示不修改密码"
                  />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :sm="12">
                <ElFormItem label="邀请码">
                  <ElInput :model-value="inviteCodeDisplay" disabled>
                    <template #append>
                      <ElButton :loading="inviteCodeBusy" @click="handleInviteCodeAction">
                        {{ inviteCodeActionText }}
                      </ElButton>
                    </template>
                  </ElInput>
                </ElFormItem>
              </ElCol>

              <ElCol :xs="24" :sm="12">
                <ElFormItem label="QQ" prop="qq">
                  <ElInput v-model.trim="profileForm.qq" placeholder="请输入 QQ 号" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :sm="12">
                <ElFormItem label="微信" prop="wx">
                  <ElInput v-model.trim="profileForm.wx" placeholder="请输入微信号" />
                </ElFormItem>
              </ElCol>

              <ElCol :xs="24" :sm="12">
                <ElFormItem label="TG Bot Token" prop="tgBotToken">
                  <ElInput v-model.trim="profileForm.tgBotToken" placeholder="请输入 TG Bot Token" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :sm="12">
                <ElFormItem label="TG Chat ID" prop="tgChatId">
                  <ElInput v-model.trim="profileForm.tgChatId" placeholder="请输入 TG Chat ID" />
                </ElFormItem>
              </ElCol>

              <ElCol :xs="24" :sm="12">
                <ElFormItem label="邮箱" prop="email">
                  <ElInput v-model.trim="profileForm.email" placeholder="请输入邮箱地址" />
                </ElFormItem>
              </ElCol>
              <ElCol :xs="24" :sm="12">
                <ElFormItem label="ShowDoc" prop="wxshowdoc">
                  <ElInput v-model.trim="profileForm.wxshowdoc" placeholder="请输入 ShowDoc 地址或标识" />
                </ElFormItem>
              </ElCol>

              <ElCol :xs="24">
                <ElFormItem label="我的公告" prop="notice">
                  <ElInput
                    v-model="profileForm.notice"
                    type="textarea"
                    :rows="4"
                    maxlength="200"
                    show-word-limit
                    placeholder="支持 HTML，最多 200 字"
                  />
                </ElFormItem>
              </ElCol>
            </ElRow>
          </ElForm>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
  import defaultAvatar from '@imgs/user/avatar.webp'
  import { useUserStore } from '@/store/modules/user'
  import {
    closeGrzyApiKey,
    fetchGrzyInfo,
    openGrzyApiKey,
    refreshGrzyApiKey,
    regenerateGrzyInviteCode,
    updateGrzyProfile,
    type GrzyInfo
  } from '@/api/grzx/grzyapi'

  defineOptions({ name: 'GrzxGrzy' })

  const userStore = useUserStore()
  const userInfo = computed(() => userStore.getUserInfo)

  const loading = ref(false)
  const savingProfile = ref(false)
  const inviteCodeBusy = ref(false)
  const apiBusy = ref(false)

  const info = ref<GrzyInfo | null>(null)
  const profileFormRef = ref<FormInstance>()

  const profileForm = reactive({
    name: '',
    pass: '',
    yqprice: 0,
    email: '',
    qq: '',
    wx: '',
    tgBotToken: '',
    tgChatId: '',
    wxshowdoc: '',
    notice: ''
  })

  const isAdmin = computed(() => Number(info.value?.uid || userInfo.value?.userId || 0) === 1)
  const displayName = computed(() => info.value?.name || userInfo.value?.userName || info.value?.user || '-')
  const avatarUrl = computed(() => {
    const qq = info.value?.qq || info.value?.user || ''
    return qq ? `https://q1.qlogo.cn/g?b=qq&nk=${encodeURIComponent(qq)}&s=100` : defaultAvatar
  })

  const hasApiKey = computed(() => {
    const key = String(info.value?.key || '').trim()
    return !!key && key !== '0'
  })
  const displayKeyText = computed(() => {
    if (!hasApiKey.value) return '未开通'
    return String(info.value?.key || '').trim()
  })

  const hasInviteCode = computed(() => {
    const yqm = String(info.value?.yqm || '').trim()
    return !!yqm && yqm !== '0'
  })
  const inviteCodeDisplay = computed(() => (hasInviteCode.value ? String(info.value?.yqm || '').trim() : '未开通'))
  const inviteCodeActionText = computed(() => (hasInviteCode.value ? '刷新' : '开通'))

  const profileRules: FormRules = {
    name: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
    pass: [
      {
        validator: (_, value: string, callback) => {
          const val = String(value || '').trim()
          if (!val) {
            callback()
            return
          }
          if (val.length < 6) {
            callback(new Error('密码至少 6 位'))
            return
          }
          callback()
        },
        trigger: 'blur'
      }
    ],
    yqprice: [
      { required: true, message: '请输入邀请费率', trigger: 'change' },
      {
        validator: (_, value: number, callback) => {
          const num = Number(value)
          if (!Number.isFinite(num) || num < 0) {
            callback(new Error('邀请费率不能小于 0'))
            return
          }
          if (!isAdmin.value) {
            const minRate = Number(info.value?.addprice || 0)
            if (num < minRate) {
              callback(new Error('邀请费率不能低于你的费率'))
              return
            }
          }
          callback()
        },
        trigger: 'change'
      }
    ],
    email: [
      {
        validator: (_, value: string, callback) => {
          const val = String(value || '').trim()
          if (!val) {
            callback()
            return
          }
          const ok = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)
          callback(ok ? undefined : new Error('邮箱格式不正确'))
        },
        trigger: 'blur'
      }
    ],
    qq: [
      {
        validator: (_, value: string, callback) => {
          const val = String(value || '').trim()
          if (!val) {
            callback()
            return
          }
          const ok = /^[1-9]\d{4,11}$/.test(val)
          callback(ok ? undefined : new Error('QQ 格式不正确'))
        },
        trigger: 'blur'
      }
    ],
    notice: [{ max: 200, message: '公告最多 200 字', trigger: 'blur' }]
  }

  onMounted(async () => {
    await loadInfo()
  })

  const toFixed2 = (value: unknown) => {
    const num = Number(value || 0)
    return Number.isFinite(num) ? num.toFixed(2) : '0.00'
  }

  const loadInfo = async () => {
    loading.value = true
    try {
      const res = await fetchGrzyInfo()
      info.value = res
      profileForm.name = String(res.name || '')
      profileForm.pass = ''
      profileForm.yqprice = Number(res.yqprice || 0)
      profileForm.email = String(res.email || '')
      profileForm.qq = String(res.qq || '')
      profileForm.wx = String(res.wx || '')
      profileForm.tgBotToken = String(res.tgBotToken || '')
      profileForm.tgChatId = String(res.tgChatId || '')
      profileForm.wxshowdoc = String(res.wxshowdoc || '')
      profileForm.notice = String(res.my_notice || res.notice || '')
    } catch {
      ElMessage.error('个人主页信息加载失败，请检查后端服务')
    } finally {
      loading.value = false
    }
  }

  const handleSaveProfile = async () => {
    if (!profileFormRef.value) return
    try {
      await profileFormRef.value.validate()
    } catch {
      return
    }

    savingProfile.value = true
    try {
      const pass = profileForm.pass.trim()
      await updateGrzyProfile({
        name: profileForm.name.trim(),
        pass: pass || undefined,
        yqprice: Number(profileForm.yqprice),
        email: profileForm.email.trim(),
        qq: profileForm.qq.trim(),
        wx: profileForm.wx.trim(),
        tgBotToken: profileForm.tgBotToken.trim(),
        tgChatId: profileForm.tgChatId.trim(),
        wxshowdoc: profileForm.wxshowdoc.trim(),
        notice: profileForm.notice.trim()
      })
      ElMessage.success('保存成功')
      profileForm.pass = ''
      await loadInfo()
    } finally {
      savingProfile.value = false
    }
  }

  const handleOpenKey = async () => {
    const balance = Number(info.value?.money || 0)
    const feeTip = balance < 300 ? '将扣费 10 元' : '当前余额 >= 300，本次免费'
    await ElMessageBox.confirm(`${feeTip}，确定开通 Key 吗？`, '开通确认', { type: 'warning' })
    apiBusy.value = true
    try {
      const res = await openGrzyApiKey()
      ElMessage.success(res.msg || '开通成功')
      await loadInfo()
    } finally {
      apiBusy.value = false
    }
  }

  const handleRefreshKey = async () => {
    await ElMessageBox.confirm('确定更换 Key 吗？更换后旧 Key 将失效。', '更换确认', {
      type: 'warning'
    })
    apiBusy.value = true
    try {
      const res = await refreshGrzyApiKey()
      ElMessage.success(res.msg || '更换成功')
      await loadInfo()
    } finally {
      apiBusy.value = false
    }
  }

  const handleCloseKey = async () => {
    await ElMessageBox.confirm('确定关闭 Key 吗？关闭后接口将不可用。', '关闭确认', {
      type: 'warning'
    })
    apiBusy.value = true
    try {
      const res = await closeGrzyApiKey()
      ElMessage.success(res.msg || '关闭成功')
      await loadInfo()
    } finally {
      apiBusy.value = false
    }
  }

  const handleCopyKey = async () => {
    const key = String(info.value?.key || '').trim()
    if (!key || key === '0') {
      ElMessage.warning('当前还未开通 Key')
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
    ElMessage.success('Key 已复制')
  }

  const handleInviteCodeAction = async () => {
    const title = hasInviteCode.value ? '更换邀请码' : '开通邀请码'
    const content = hasInviteCode.value
      ? '是否更换邀请码？更换后旧邀请码将失效。'
      : '是否开通邀请码？系统将随机生成 4-6 位数字邀请码。'
    await ElMessageBox.confirm(content, title, { type: 'warning' })

    inviteCodeBusy.value = true
    try {
      const res = await regenerateGrzyInviteCode()
      ElMessage.success(`${hasInviteCode.value ? '邀请码更换成功' : '邀请码开通成功'}：${res.yqm}`)
      await loadInfo()
    } finally {
      inviteCodeBusy.value = false
    }
  }
</script>

<style scoped lang="scss">
  .grzy-page {
    overflow-y: auto;
    padding-bottom: 8px;
  }

  .grzy-layout {
    display: flex;
    align-items: flex-start;
    gap: 20px;
    margin-top: 10px;
  }

  .grzy-left {
    width: 448px;
    flex-shrink: 0;
  }

  .grzy-right {
    flex: 1;
    min-width: 0;
  }

  .card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 16px 0;
  }

  .card-title {
    margin: 0;
    font-size: 20px;
    font-weight: 400;
  }

  @media (max-width: 1280px) {
    .grzy-layout {
      display: block;
    }

    .grzy-left {
      width: 100%;
      margin-bottom: 14px;
    }
  }
</style>
