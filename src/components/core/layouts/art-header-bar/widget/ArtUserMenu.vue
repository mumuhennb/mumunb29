<template>
  <ElPopover
    ref="userMenuPopover"
    placement="bottom-end"
    :width="240"
    :hide-after="0"
    :offset="10"
    trigger="hover"
    :show-arrow="false"
    popper-class="user-menu-popover"
    popper-style="padding: 5px 16px;"
  >
    <template #reference>
      <img
        class="size-8.5 mr-5 c-p rounded-full max-sm:w-6.5 max-sm:h-6.5 max-sm:mr-[16px]"
        :src="avatarSrc"
        alt="avatar"
      />
    </template>
    <template #default>
      <div class="pt-3">
        <div class="flex-c pb-1 px-0">
          <img class="w-10 h-10 mr-3 ml-0 overflow-hidden rounded-full float-left" :src="avatarSrc" />
          <div class="w-[calc(100%-60px)] h-full">
            <span class="block text-sm font-medium text-g-800 truncate">{{ displayName }}</span>
            <span class="block mt-0.5 text-xs text-g-500 truncate">账号：{{ displayAccount }}</span>
          </div>
        </div>
        <ul class="py-4 mt-3 border-t border-g-300/80">
          <li class="btn-item" @click="goPage('/grzx/grzy')">
            <ArtSvgIcon icon="ri:user-3-line" />
            <span>{{ $t('topBar.user.userCenter') }}</span>
          </li>
          <li v-if="allowParentMigrate" class="btn-item" @click="openParentMigrateDialog">
            <ArtSvgIcon icon="ri:git-merge-line" />
            <span>上级迁移</span>
          </li>
          <li class="btn-item" @click="openPasswordDialog">
            <ArtSvgIcon icon="ri:lock-password-line" />
            <span>修改密码</span>
          </li>
          <li class="btn-item" @click="lockScreen()">
            <ArtSvgIcon icon="ri:lock-line" />
            <span>{{ $t('topBar.user.lockScreen') }}</span>
          </li>
          <div class="w-full h-px my-2 bg-g-300/80"></div>
          <div class="log-out c-p" @click="loginOut">
            {{ $t('topBar.user.logout') }}
          </div>
        </ul>
      </div>
    </template>
  </ElPopover>

  <ElDialog
    v-model="parentMigrateVisible"
    title="上级迁移"
    width="460px"
    destroy-on-close
    :close-on-click-modal="false"
  >
    <ElForm label-position="top">
      <ElFormItem label="上级UID" required>
        <ElInput
          v-model.trim="parentMigrateForm.parentUid"
          placeholder="请输入上级UID"
          clearable
          maxlength="10"
        />
      </ElFormItem>
      <ElFormItem label="邀请码" required>
        <ElInput
          v-model.trim="parentMigrateForm.inviteCode"
          placeholder="请输入该上级的邀请码"
          clearable
          maxlength="32"
        />
      </ElFormItem>
    </ElForm>
    <template #footer>
      <ElButton @click="parentMigrateVisible = false">取消</ElButton>
      <ElButton type="primary" :loading="parentMigrateLoading" @click="submitParentMigrate">确定</ElButton>
    </template>
  </ElDialog>

  <ElDialog
    v-model="passwordVisible"
    title="修改密码"
    width="460px"
    destroy-on-close
    :close-on-click-modal="false"
  >
    <ElForm label-position="top">
      <ElFormItem label="原始密码" required>
        <ElInput v-model="passwordForm.oldPassword" type="password" show-password maxlength="64" />
      </ElFormItem>
      <ElFormItem label="新密码" required>
        <ElInput
          v-model="passwordForm.newPassword"
          type="password"
          show-password
          maxlength="64"
          placeholder="至少6位，建议包含大小写字母、数字、符号"
        />
        <div class="pwd-strength-wrap">
          <ElProgress
            :percentage="passwordStrength.percent"
            :stroke-width="7"
            :show-text="false"
            :color="passwordStrength.color"
          />
          <span class="pwd-strength-text" :style="{ color: passwordStrength.color }">
            密码强度：{{ passwordStrength.label }}
          </span>
        </div>
      </ElFormItem>
      <ElFormItem label="确认新密码" required>
        <ElInput v-model="passwordForm.confirmPassword" type="password" show-password maxlength="64" />
      </ElFormItem>
    </ElForm>
    <template #footer>
      <ElButton @click="passwordVisible = false">取消</ElButton>
      <ElButton type="primary" :loading="passwordLoading" @click="submitPassword">确定</ElButton>
    </template>
  </ElDialog>
</template>

<script setup lang="ts">
  import { useI18n } from 'vue-i18n'
  import { useRouter } from 'vue-router'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { useUserStore } from '@/store/modules/user'
  import { useCfpzStore } from '@/store/modules/cfpz'
  import { fetchLogout } from '@/api/auth'
  import { migrateGrzyParent, updateGrzyPassword } from '@/api/grzx/grzyapi'
  import { mittBus } from '@/utils/sys'
  import defaultAvatar from '@imgs/user/avatar.webp'

  defineOptions({ name: 'ArtUserMenu' })

  const router = useRouter()
  const { t } = useI18n()
  const userStore = useUserStore()
  const cfpzStore = useCfpzStore()

  const { getUserInfo: userInfo } = storeToRefs(userStore)
  const userMenuPopover = ref()

  const parentMigrateVisible = ref(false)
  const parentMigrateLoading = ref(false)
  const parentMigrateForm = reactive({
    parentUid: '',
    inviteCode: ''
  })

  const passwordVisible = ref(false)
  const passwordLoading = ref(false)
  const passwordForm = reactive({
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  })

  const displayName = computed(() => userInfo.value.nickName || userInfo.value.userName || '用户')
  const displayAccount = computed(() => userInfo.value.account || userInfo.value.userName || '-')
  const avatarSrc = computed(() => userInfo.value.avatar || defaultAvatar)
  const allowParentMigrate = computed(() => parseBoolSwitch(cfpzStore.q('sjqykg', '0')))

  const passwordStrength = computed(() => calcPasswordStrength(passwordForm.newPassword))

  onMounted(() => {
    cfpzStore.load().catch(() => undefined)
  })

  const goPage = (path: string): void => {
    closeUserMenu()
    router.push(path)
  }

  const openParentMigrateDialog = (): void => {
    if (!allowParentMigrate.value) {
      ElMessage.warning('上级迁移功能暂未开启')
      return
    }
    closeUserMenu()
    parentMigrateForm.parentUid = ''
    parentMigrateForm.inviteCode = ''
    parentMigrateVisible.value = true
  }

  const openPasswordDialog = (): void => {
    closeUserMenu()
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordVisible.value = true
  }

  const submitParentMigrate = async (): Promise<void> => {
    const parentUidNum = Number(parentMigrateForm.parentUid)
    if (!Number.isInteger(parentUidNum) || parentUidNum <= 0) {
      ElMessage.warning('请输入正确的上级UID')
      return
    }
    if (!parentMigrateForm.inviteCode.trim()) {
      ElMessage.warning('请输入邀请码')
      return
    }
    parentMigrateLoading.value = true
    try {
      await migrateGrzyParent({
        parentUid: parentUidNum,
        inviteCode: parentMigrateForm.inviteCode.trim()
      })
      ElMessage.success('上级迁移成功')
      parentMigrateVisible.value = false
    } finally {
      parentMigrateLoading.value = false
    }
  }

  const submitPassword = async (): Promise<void> => {
    const oldPassword = passwordForm.oldPassword.trim()
    const newPassword = passwordForm.newPassword.trim()
    const confirmPassword = passwordForm.confirmPassword.trim()
    if (!oldPassword || !newPassword || !confirmPassword) {
      ElMessage.warning('请填写完整密码信息')
      return
    }
    if (newPassword.length < 6) {
      ElMessage.warning('新密码长度不能小于 6 位')
      return
    }
    if (newPassword !== confirmPassword) {
      ElMessage.warning('两次输入的新密码不一致')
      return
    }
    passwordLoading.value = true
    try {
      await updateGrzyPassword({
        oldPassword,
        newPassword,
        confirmPassword
      })
      ElMessage.success('密码修改成功')
      passwordVisible.value = false
    } finally {
      passwordLoading.value = false
    }
  }

  const lockScreen = (): void => {
    closeUserMenu()
    mittBus.emit('openLockScreen')
  }

  const loginOut = (): void => {
    closeUserMenu()
    setTimeout(() => {
      ElMessageBox.confirm(t('common.logOutTips'), t('common.tips'), {
        confirmButtonText: t('common.confirm'),
        cancelButtonText: t('common.cancel'),
        customClass: 'login-out-dialog'
      }).then(() => {
        fetchLogout({ showErrorMessage: false }).catch(() => undefined)
        userStore.logOut()
      })
    }, 200)
  }

  const closeUserMenu = (): void => {
    setTimeout(() => {
      userMenuPopover.value?.hide?.()
    }, 100)
  }

  function parseBoolSwitch(raw: string): boolean {
    const val = String(raw || '').trim().toLowerCase()
    return val === '1' || val === 'true' || val === 'on' || val === 'yes'
  }

  function calcPasswordStrength(password: string): { label: string; percent: number; color: string } {
    const text = password || ''
    if (!text) {
      return { label: '弱', percent: 0, color: '#d4d4d8' }
    }
    let score = 0
    if (text.length >= 6) score += 1
    if (text.length >= 10) score += 1
    if (/[a-z]/.test(text)) score += 1
    if (/[A-Z]/.test(text)) score += 1
    if (/\d/.test(text)) score += 1
    if (/[^A-Za-z0-9]/.test(text)) score += 1

    if (score <= 2) {
      return { label: '弱', percent: 33, color: '#f56c6c' }
    }
    if (score <= 4) {
      return { label: '中', percent: 66, color: '#e6a23c' }
    }
    return { label: '强', percent: 100, color: '#409eff' }
  }
</script>

<style scoped>
  @reference '@styles/core/tailwind.css';

  @layer components {
    .btn-item {
      @apply flex items-center p-2 mb-3 select-none rounded-md cursor-pointer last:mb-0;

      span {
        @apply text-sm;
      }

      .art-svg-icon {
        @apply mr-2 text-base;
      }

      &:hover {
        background-color: var(--art-gray-200);
      }
    }
  }

  .log-out {
    @apply py-1.5
    mt-5
    text-xs
    text-center
    border
    border-g-400
    rounded-md
    transition-all
    duration-200
    hover:shadow-xl;
  }

  .pwd-strength-wrap {
    width: 100%;
    margin-top: 10px;
  }

  .pwd-strength-text {
    display: inline-block;
    margin-top: 6px;
    font-size: 12px;
    line-height: 1;
  }
</style>
