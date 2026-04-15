<template>
  <div class="flex w-full h-screen">
    <LoginLeftView />

    <div class="relative flex-1">
      <AuthTopBar />

      <div class="auth-right-wrap">
        <div class="form">
          <h3 class="title">{{ $t('forgetPassword.title') }}</h3>
          <p class="sub-title">{{ $t('forgetPassword.subTitle') }}</p>

          <ElForm
            class="mt-7.5"
            ref="formRef"
            :model="formData"
            :rules="rules"
            label-position="top"
            :key="formKey"
          >
            <ElFormItem prop="user">
              <ElInput
                class="custom-height"
                v-model.trim="formData.user"
                :placeholder="$t('forgetPassword.placeholder.user')"
                autocomplete="off"
              />
            </ElFormItem>

            <ElFormItem prop="vercode">
              <div class="w-full flex gap-2">
                <ElInput
                  class="custom-height"
                  v-model.trim="formData.vercode"
                  :placeholder="$t('forgetPassword.placeholder.vercode')"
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

            <ElFormItem prop="pass">
              <ElInput
                class="custom-height"
                v-model.trim="formData.pass"
                :placeholder="$t('forgetPassword.placeholder.password')"
                type="password"
                autocomplete="off"
                show-password
              />
              <div v-if="formData.pass" class="password-strength">
                <div class="password-strength-bars">
                  <span
                    v-for="step in 3"
                    :key="step"
                    class="password-strength-bar"
                    :style="getStrengthBarStyle(step)"
                  />
                </div>
                <span class="password-strength-text" :style="{ color: passwordStrength.color }">
                  {{ $t('forgetPassword.passwordStrength.title') }}：{{ passwordStrength.label }}
                </span>
              </div>
            </ElFormItem>

            <ElFormItem prop="confirmPass">
              <ElInput
                class="custom-height"
                v-model.trim="formData.confirmPass"
                :placeholder="$t('forgetPassword.placeholder.confirmPassword')"
                type="password"
                autocomplete="off"
                @keyup.enter="handleSubmit"
                show-password
              />
            </ElFormItem>

            <div style="margin-top: 15px">
              <ElButton
                class="w-full custom-height"
                type="primary"
                @click="handleSubmit"
                :loading="loading"
                v-ripple
              >
                {{ $t('forgetPassword.submitBtnText') }}
              </ElButton>
            </div>

            <div style="margin-top: 15px">
              <ElButton class="w-full custom-height" plain @click="toLogin">
                {{ $t('forgetPassword.backBtnText') }}
              </ElButton>
            </div>
          </ElForm>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { fetchForgetPasswordReset, fetchForgetPasswordSendCode } from '@/api/auth'
  import { HttpError } from '@/utils/http/error'
  import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
  import { useI18n } from 'vue-i18n'

  defineOptions({ name: 'ForgetPassword' })

  interface ForgetPasswordForm {
    user: string
    vercode: string
    pass: string
    confirmPass: string
  }

  const PASSWORD_MIN_LENGTH = 6
  const REDIRECT_DELAY = 800

  const { t, locale } = useI18n()
  const router = useRouter()
  const formRef = ref<FormInstance>()
  const formKey = ref(0)
  const loading = ref(false)
  const sendCodeLoading = ref(false)
  const cooldown = ref(0)
  let timer: ReturnType<typeof setInterval> | null = null

  watch(locale, () => {
    formKey.value++
  })

  onBeforeUnmount(() => {
    clearCooldownTimer()
  })

  const formData = reactive<ForgetPasswordForm>({
    user: '',
    vercode: '',
    pass: '',
    confirmPass: ''
  })

  const sendCodeText = computed(() => {
    if (sendCodeLoading.value) return t('forgetPassword.sendCodeSendingText')
    if (cooldown.value > 0) return `${cooldown.value}s`
    return t('forgetPassword.sendCodeBtnText')
  })

  const parseQq = (input: string) => {
    const raw = String(input || '').trim()
    if (!raw) return ''
    if (/^[1-9]\d{4,10}$/.test(raw)) return raw
    const mailMatch = raw.match(/^([1-9]\d{4,10})@qq(\.com)?$/i)
    if (mailMatch) return mailMatch[1]
    const fuzzyMatch = raw.match(/([1-9]\d{4,10})/)
    return fuzzyMatch ? fuzzyMatch[1] : ''
  }

  const validateUser = (_rule: unknown, value: string, callback: (error?: Error) => void) => {
    const qq = parseQq(value)
    if (!qq) {
      callback(new Error(t('forgetPassword.rule.userInvalid')))
      return
    }
    callback()
  }

  const validateConfirmPass = (
    _rule: unknown,
    value: string,
    callback: (error?: Error) => void
  ) => {
    if (!value) {
      callback(new Error(t('forgetPassword.rule.confirmPasswordRequired')))
      return
    }
    if (value !== formData.pass) {
      callback(new Error(t('forgetPassword.rule.passwordMismatch')))
      return
    }
    callback()
  }

  const rules = computed<FormRules<ForgetPasswordForm>>(() => ({
    user: [
      { required: true, message: t('forgetPassword.rule.userRequired'), trigger: 'blur' },
      { validator: validateUser, trigger: 'blur' }
    ],
    vercode: [
      { required: true, message: t('forgetPassword.rule.vercodeRequired'), trigger: 'blur' }
    ],
    pass: [
      { required: true, message: t('forgetPassword.rule.passwordRequired'), trigger: 'blur' },
      {
        min: PASSWORD_MIN_LENGTH,
        message: t('forgetPassword.rule.passwordLength'),
        trigger: 'blur'
      }
    ],
    confirmPass: [{ required: true, validator: validateConfirmPass, trigger: 'blur' }]
  }))

  const passwordStrength = computed(() => {
    const password = formData.pass || ''
    if (!password) {
      return {
        score: 0,
        label: t('forgetPassword.passwordStrength.empty'),
        color: 'var(--el-text-color-secondary)'
      }
    }

    let rawScore = 0
    if (password.length >= PASSWORD_MIN_LENGTH) rawScore += 1
    if (/[A-Za-z]/.test(password) && /\d/.test(password)) rawScore += 1
    if ((/[A-Z]/.test(password) && /[a-z]/.test(password)) || /[^A-Za-z0-9]/.test(password)) {
      rawScore += 1
    }
    const score = Math.min(rawScore, 3)

    if (score <= 1) return { score, label: t('forgetPassword.passwordStrength.weak'), color: '#f56c6c' }
    if (score === 2) return { score, label: t('forgetPassword.passwordStrength.medium'), color: '#e6a23c' }
    return { score, label: t('forgetPassword.passwordStrength.strong'), color: '#67c23a' }
  })

  const getStrengthBarStyle = (step: number) => {
    if (step <= passwordStrength.value.score) {
      return { backgroundColor: passwordStrength.value.color }
    }
    return { backgroundColor: 'var(--el-fill-color-light)' }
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
    const qq = parseQq(formData.user)
    if (!qq) {
      ElMessage.error(t('forgetPassword.rule.userInvalid'))
      return
    }

    sendCodeLoading.value = true
    try {
      const data = await fetchForgetPasswordSendCode(
        { user: qq },
        {
          showErrorMessage: false
        }
      )
      ElMessage.success(`${t('forgetPassword.msg.codeSent')}：${data.email}`)
      startCooldown(Number(data.cooldownSec || 60))
    } catch (error) {
      if (error instanceof HttpError) {
        ElMessage.error(error.message || t('forgetPassword.msg.sendCodeFailed'))
      } else {
        ElMessage.error(t('forgetPassword.msg.sendCodeFailed'))
      }
    } finally {
      sendCodeLoading.value = false
    }
  }

  const handleSubmit = async () => {
    if (!formRef.value) return

    try {
      await formRef.value.validate()
      loading.value = true

      const qq = parseQq(formData.user)
      if (!qq) {
        ElMessage.error(t('forgetPassword.rule.userInvalid'))
        return
      }

      await fetchForgetPasswordReset(
        {
          user: qq,
          pass: formData.pass,
          vercode: formData.vercode
        },
        {
          showErrorMessage: false
        }
      )

      ElMessage.success(t('forgetPassword.msg.resetSuccess'))
      setTimeout(() => {
        router.push({ name: 'Login' })
      }, REDIRECT_DELAY)
    } catch (error) {
      if (error instanceof HttpError) {
        ElMessage.error(error.message || t('forgetPassword.msg.resetFailed'))
      } else {
        ElMessage.error(t('forgetPassword.msg.resetFailed'))
      }
    } finally {
      loading.value = false
    }
  }

  const toLogin = () => {
    router.push({ name: 'Login' })
  }
</script>

<style scoped>
  @import '../login/style.css';

  .password-strength {
    width: 100%;
    flex: 0 0 100%;
    margin-top: 8px;
  }

  .password-strength-bars {
    width: 100%;
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 6px;
  }

  .password-strength-bar {
    height: 4px;
    border-radius: 999px;
    transition: all 0.2s ease;
  }

  .password-strength-text {
    display: inline-block;
    margin-top: 6px;
    font-size: 12px;
    line-height: 1;
  }
</style>
