<template>
  <div class="flex w-full h-screen">
    <LoginLeftView />

    <div class="relative flex-1">
      <AuthTopBar />

      <div class="auth-right-wrap">
        <div class="form">
          <h3 class="title">{{ $t('register.title') }}</h3>
          <p class="sub-title">{{ $t('register.subTitle') }}</p>
          <ElForm
            class="mt-7.5"
            ref="formRef"
            :model="formData"
            :rules="rules"
            label-position="top"
            :key="formKey"
          >
            <ElFormItem prop="name">
              <ElInput
                class="custom-height"
                v-model.trim="formData.name"
                :placeholder="$t('register.placeholder.name')"
                autocomplete="off"
              />
            </ElFormItem>

            <ElFormItem prop="user">
              <ElInput
                class="custom-height"
                v-model.trim="formData.user"
                :placeholder="$t('register.placeholder.user')"
                autocomplete="off"
              />
            </ElFormItem>

            <ElFormItem v-if="needRegisterVercode" prop="vercode">
              <div class="w-full flex gap-2">
                <ElInput
                  class="custom-height"
                  v-model.trim="formData.vercode"
                  :placeholder="$t('register.placeholder.vercode')"
                  autocomplete="off"
                />
                <ElButton
                  type="primary"
                  :loading="sendCodeLoading"
                  :disabled="sendCodeLoading || cooldown > 0"
                  @click="handleSendCode"
                >
                  {{ sendCodeText }}
                </ElButton>
              </div>
            </ElFormItem>

            <ElFormItem prop="password">
              <ElInput
                class="custom-height"
                v-model.trim="formData.password"
                :placeholder="$t('register.placeholder.password')"
                type="password"
                autocomplete="off"
                show-password
              />
            </ElFormItem>

            <ElFormItem prop="confirmPassword">
              <ElInput
                class="custom-height"
                v-model.trim="formData.confirmPassword"
                :placeholder="$t('register.placeholder.confirmPassword')"
                type="password"
                autocomplete="off"
                @keyup.enter="register"
                show-password
              />
            </ElFormItem>

            <ElFormItem prop="inviteCode">
              <ElInput
                class="custom-height"
                v-model.trim="formData.inviteCode"
                :placeholder="$t('register.placeholder.inviteCode')"
                autocomplete="off"
              />
            </ElFormItem>

            <ElFormItem prop="agreement">
              <ElCheckbox v-model="formData.agreement">
                {{ $t('register.agreeText') }}
                <RouterLink
                  style="color: var(--theme-color); text-decoration: none"
                  to="/privacy-policy"
                >
                  {{ $t('register.privacyPolicy') }}
                </RouterLink>
              </ElCheckbox>
            </ElFormItem>

            <div style="margin-top: 15px">
              <ElButton
                class="w-full custom-height"
                type="primary"
                @click="register"
                :loading="loading"
                v-ripple
              >
                {{ $t('register.submitBtnText') }}
              </ElButton>
            </div>

            <div class="mt-5 text-sm text-g-600">
              <span>{{ $t('register.hasAccount') }}</span>
              <RouterLink class="text-theme" :to="{ name: 'Login' }">{{
                $t('register.toLogin')
              }}</RouterLink>
            </div>
          </ElForm>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { fetchRegister, fetchRegisterSendCode } from '@/api/auth'
  import { useCfpzStore } from '@/store/modules/cfpz'
  import { HttpError } from '@/utils/http/error'
  import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
  import { useI18n } from 'vue-i18n'

  defineOptions({ name: 'Register' })

  interface RegisterForm {
    name: string
    user: string
    vercode: string
    password: string
    confirmPassword: string
    inviteCode: string
    agreement: boolean
  }

  const PASSWORD_MIN_LENGTH = 6
  const REDIRECT_DELAY = 800

  const { t, locale } = useI18n()
  const router = useRouter()
  const cfpzStore = useCfpzStore()
  const formRef = ref<FormInstance>()
  const loading = ref(false)
  const sendCodeLoading = ref(false)
  const cooldown = ref(0)
  const formKey = ref(0)

  let timer: ReturnType<typeof setInterval> | null = null

  watch(locale, () => {
    formKey.value++
  })

  onBeforeUnmount(() => {
    clearCooldownTimer()
  })

  const formData = reactive<RegisterForm>({
    name: '',
    user: '',
    vercode: '',
    password: '',
    confirmPassword: '',
    inviteCode: '',
    agreement: false
  })

  const sendCodeText = computed(() => {
    if (sendCodeLoading.value) return t('register.sendCodeSendingText')
    if (cooldown.value > 0) return `${cooldown.value}s`
    return t('register.sendCodeBtnText')
  })

  const parseSwitch = (value: string | undefined, defaultValue: boolean) => {
    if (value === undefined || value === null || value === '') return defaultValue
    const normalized = String(value).trim().toLowerCase()
    return (
      normalized === '1' || normalized === 'true' || normalized === 'on' || normalized === 'yes'
    )
  }

  const needRegisterVercode = computed(() =>
    parseSwitch(cfpzStore.q('register_need_vercode', '1'), true)
  )

  watch(needRegisterVercode, (enabled) => {
    if (enabled) return
    formData.vercode = ''
    clearCooldownTimer()
  })

  const validateUser = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
    const qq = parseQq(value)
    if (!qq) {
      callback(new Error(t('register.rule.userInvalid')))
      return
    }
    callback()
  }

  const validatePassword = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
    if (!value) {
      callback(new Error(t('register.placeholder.password')))
      return
    }
    if (formData.confirmPassword) {
      formRef.value?.validateField('confirmPassword')
    }
    callback()
  }

  const validateConfirmPassword = (
    _rule: unknown,
    value: string,
    callback: (error?: Error) => void
  ) => {
    if (!value) {
      callback(new Error(t('register.rule.confirmPasswordRequired')))
      return
    }
    if (value !== formData.password) {
      callback(new Error(t('register.rule.passwordMismatch')))
      return
    }
    callback()
  }

  const validateAgreement = (_rule: unknown, value: boolean, callback: (error?: Error) => void) => {
    if (!value) {
      callback(new Error(t('register.rule.agreementRequired')))
      return
    }
    callback()
  }

  const rules = computed<FormRules<RegisterForm>>(() => ({
    name: [{ required: true, message: t('register.rule.nameRequired'), trigger: 'blur' }],
    user: [
      { required: true, message: t('register.rule.userRequired'), trigger: 'blur' },
      { validator: validateUser, trigger: 'blur' }
    ],
    ...(needRegisterVercode.value
      ? {
          vercode: [
            { required: true, message: t('register.rule.vercodeRequired'), trigger: 'blur' }
          ]
        }
      : {}),
    password: [
      { required: true, validator: validatePassword, trigger: 'blur' },
      { min: PASSWORD_MIN_LENGTH, message: t('register.rule.passwordLength'), trigger: 'blur' }
    ],
    confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }],
    inviteCode: [
      { required: true, message: t('register.rule.inviteCodeRequired'), trigger: 'blur' }
    ],
    agreement: [{ validator: validateAgreement, trigger: 'change' }]
  }))

  const parseQq = (input: string) => {
    const raw = String(input || '').trim()
    if (!raw) return ''
    if (/^[1-9]\d{4,10}$/.test(raw)) return raw
    const mailMatch = raw.match(/^([1-9]\d{4,10})@qq(\.com)?$/i)
    if (mailMatch) return mailMatch[1]
    const fuzzyMatch = raw.match(/([1-9]\d{4,10})/)
    return fuzzyMatch ? fuzzyMatch[1] : ''
  }

  const startCooldown = (seconds: number) => {
    clearCooldownTimer()
    cooldown.value = Math.max(0, seconds)
    if (cooldown.value <= 0) return
    timer = setInterval(() => {
      cooldown.value -= 1
      if (cooldown.value <= 0) {
        clearCooldownTimer()
      }
    }, 1000)
  }

  const clearCooldownTimer = () => {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
    if (cooldown.value < 0) cooldown.value = 0
  }

  const handleSendCode = async () => {
    if (!needRegisterVercode.value) {
      return
    }
    const qq = parseQq(formData.user)
    if (!qq) {
      ElMessage.error(t('register.rule.userInvalid'))
      return
    }

    sendCodeLoading.value = true
    try {
      const data = await fetchRegisterSendCode(
        { user: qq },
        {
          showErrorMessage: false
        }
      )
      ElMessage.success(`${t('register.msg.codeSent')}：${data.email}`)
      startCooldown(Number(data.cooldownSec || 60))
    } catch (error) {
      if (error instanceof HttpError) {
        ElMessage.error(error.message || t('register.msg.sendCodeFailed'))
      } else {
        ElMessage.error(t('register.msg.sendCodeFailed'))
      }
    } finally {
      sendCodeLoading.value = false
    }
  }

  const register = async () => {
    if (!formRef.value) return

    try {
      await formRef.value.validate()
      loading.value = true

      const qq = parseQq(formData.user)
      if (!qq) {
        ElMessage.error(t('register.rule.userInvalid'))
        return
      }

      await fetchRegister(
        {
          name: formData.name,
          user: qq,
          pass: formData.password,
          yqm: formData.inviteCode,
          vercode: needRegisterVercode.value ? formData.vercode : ''
        },
        {
          showErrorMessage: false
        }
      )

      ElMessage.success(t('register.msg.registerSuccess'))
      setTimeout(() => {
        router.push({ name: 'Login' })
      }, REDIRECT_DELAY)
    } catch (error) {
      if (error instanceof HttpError) {
        ElMessage.error(error.message || t('register.msg.registerFailed'))
      } else {
        ElMessage.error(t('register.msg.registerFailed'))
      }
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped>
  @import '../login/style.css';
</style>
