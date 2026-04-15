<template>
  <div class="flex w-full h-screen">
    <LoginLeftView />

    <div class="relative flex-1">
      <AuthTopBar />

      <div class="auth-right-wrap">
        <div class="form">
          <h3 class="title">{{ $t('login.title') }}</h3>
          <p class="sub-title">{{ $t('login.subTitle') }}</p>
          <ElForm
            ref="formRef"
            :model="formData"
            :rules="rules"
            :key="formKey"
            @keyup.enter="handleSubmit"
            style="margin-top: 25px"
          >
            <ElFormItem prop="username">
              <ElInput
                class="custom-height"
                :placeholder="$t('login.placeholder.username')"
                v-model.trim="formData.username"
                autocomplete="off"
              />
            </ElFormItem>
            <ElFormItem prop="password">
              <ElInput
                class="custom-height"
                :placeholder="$t('login.placeholder.password')"
                v-model.trim="formData.password"
                type="password"
                autocomplete="off"
                show-password
              />
            </ElFormItem>

            <ElFormItem v-if="loginDigitVerifyEnabled" prop="vercode">
              <div class="captcha-combo">
                <ElInput
                  class="captcha-combo-input"
                  v-model.trim="formData.vercode"
                  :placeholder="$t('register.rule.vercodeRequired')"
                  autocomplete="off"
                  maxlength="4"
                />
                <button
                  class="captcha-refresh-segment"
                  type="button"
                  :title="$t('login.captcha.refreshTitle')"
                  :disabled="captchaLoading"
                  @click="handleRefreshCaptcha"
                >
                  <ElIcon :class="{ 'is-loading': captchaLoading }">
                    <RefreshRight />
                  </ElIcon>
                </button>
                <button
                  class="captcha-image-segment"
                  type="button"
                  :title="$t('login.captcha.clickRefreshTitle')"
                  :disabled="captchaLoading"
                  @click="handleRefreshCaptcha"
                >
                  <img class="captcha-image" :src="captchaImageSrc" :alt="$t('login.captcha.alt')" />
                </button>
              </div>
            </ElFormItem>

            <div v-if="loginSliderVerifyEnabled" class="relative pb-5 mt-6">
              <div
                class="relative z-[2] overflow-hidden select-none rounded-lg border border-transparent tad-300"
                :class="{ '!border-[#FF4E4F]': !isPassing && isClickPass }"
              >
                <ArtDragVerify
                  ref="dragVerify"
                  v-model:value="isPassing"
                  :text="$t('login.sliderText')"
                  textColor="var(--art-gray-700)"
                  :successText="$t('login.sliderSuccessText')"
                  :progressBarBg="getCssVar('--el-color-primary')"
                  :background="isDark ? '#26272F' : '#F1F1F4'"
                  handlerBg="var(--default-box-color)"
                />
              </div>
              <p
                class="absolute top-0 z-[1] px-px mt-2 text-xs text-[#f56c6c] tad-300"
                :class="{ 'translate-y-10': !isPassing && isClickPass }"
              >
                {{ $t('login.placeholder.slider') }}
              </p>
            </div>

            <div class="flex-cb mt-2 text-sm">
              <ElCheckbox v-model="formData.rememberPassword">{{
                $t('login.rememberPwd')
              }}</ElCheckbox>
              <RouterLink class="text-theme" :to="{ name: 'ForgetPassword' }">{{
                $t('login.forgetPwd')
              }}</RouterLink>
            </div>

            <div style="margin-top: 30px">
              <ElButton
                class="w-full custom-height"
                type="primary"
                @click="handleSubmit"
                :loading="loading"
                v-ripple
              >
                {{ $t('login.btnText') }}
              </ElButton>
            </div>

            <div class="mt-5 text-sm text-gray-600">
              <span>{{ $t('login.noAccount') }}</span>
              <RouterLink class="text-theme" :to="{ name: 'Register' }">{{
                $t('login.register')
              }}</RouterLink>
            </div>
          </ElForm>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { RefreshRight } from '@element-plus/icons-vue'
  import { useUserStore } from '@/store/modules/user'
  import { useCfpzStore } from '@/store/modules/cfpz'
  import { getCssVar } from '@/utils/ui'
  import { useI18n } from 'vue-i18n'
  import { HttpError } from '@/utils/http/error'
  import { fetchLogin, fetchLoginCaptcha } from '@/api/auth'
  import { ElMessage, ElNotification, type FormInstance, type FormRules } from 'element-plus'
  import { RoutesAlias } from '@/router/routesAlias'
  import { useSettingStore } from '@/store/modules/setting'
  import { HOME_PAGE_PATH } from '@/router'

  defineOptions({ name: 'Login' })

  const settingStore = useSettingStore()
  const { isDark } = storeToRefs(settingStore)
  const { t, locale } = useI18n()
  const formKey = ref(0)

  watch(locale, () => {
    formKey.value++
  })

  const dragVerify = ref()
  const captchaLoading = ref(false)
  const captchaImageSrc = ref('')
  const captchaId = ref('')

  const userStore = useUserStore()
  const cfpzStore = useCfpzStore()
  const router = useRouter()
  const route = useRoute()
  const isPassing = ref(false)
  const isClickPass = ref(false)

  const systemName = computed(() => cfpzStore.q('sitename', 'Art Design Pro'))
  const formRef = ref<FormInstance>()

  const formData = reactive({
    username: '',
    password: '',
    vercode: '',
    rememberPassword: true
  })

  const parseSwitch = (value: string | undefined, defaultValue: boolean) => {
    if (value === undefined || value === null || value === '') return defaultValue
    const normalized = String(value).trim().toLowerCase()
    return (
      normalized === '1' || normalized === 'true' || normalized === 'on' || normalized === 'yes'
    )
  }

  const loginSliderVerifyEnabled = computed(() =>
    parseSwitch(cfpzStore.q('login_slider_verify_enabled', '1'), true)
  )
  const loginDigitVerifyEnabled = computed(() =>
    parseSwitch(cfpzStore.q('login_digit_verify_enabled', '0'), false)
  )

  watch(loginDigitVerifyEnabled, (enabled) => {
    if (enabled) {
      captchaImageSrc.value = buildCaptchaImage('----')
      void loadLoginCaptcha()
      return
    }
    formData.vercode = ''
    captchaImageSrc.value = ''
    captchaId.value = ''
  })

  watch(loginSliderVerifyEnabled, (enabled) => {
    if (enabled) return
    isPassing.value = false
    isClickPass.value = false
    resetDragVerify()
  })

  onMounted(async () => {
    if (!loginDigitVerifyEnabled.value) return
    captchaImageSrc.value = buildCaptchaImage('----')
    await loadLoginCaptcha()
  })

  const rules = computed<FormRules>(() => ({
    username: [{ required: true, message: t('login.placeholder.username'), trigger: 'blur' }],
    password: [{ required: true, message: t('login.placeholder.password'), trigger: 'blur' }],
    ...(loginDigitVerifyEnabled.value
      ? {
          vercode: [
            { required: true, message: t('register.rule.vercodeRequired'), trigger: 'blur' }
          ]
        }
      : {})
  }))

  const loading = ref(false)

  const loadLoginCaptcha = async () => {
    if (!loginDigitVerifyEnabled.value) return
    captchaLoading.value = true
    try {
      const data = await fetchLoginCaptcha({ showErrorMessage: false })
      captchaId.value = String(data.captchaId || '')
      const imageFromServer = String(data.captchaImage || '')
      captchaImageSrc.value = imageFromServer || buildCaptchaImage('----')
    } catch (error) {
      captchaId.value = ''
      captchaImageSrc.value = buildCaptchaImage('----')
      if (error instanceof HttpError) {
        ElMessage.error(error.message || t('login.msg.captchaLoadFailed'))
      } else {
        ElMessage.error(t('login.msg.captchaLoadFailed'))
      }
    } finally {
      captchaLoading.value = false
    }
  }

  const handleRefreshCaptcha = () => {
    if (captchaLoading.value) return
    void loadLoginCaptcha()
  }

  const buildCaptchaImage = (code: string) => {
    const text = (code || '----').slice(0, 4)
    const width = 120
    const height = 40
    const lineColor = `hsl(${randomInt(0, 359)} 45% 45%)`
    const dots = Array.from({ length: 18 }, () => {
      const x = randomInt(4, width - 4)
      const y = randomInt(4, height - 4)
      const r = randomInt(1, 2)
      const opacity = (Math.random() * 0.35 + 0.2).toFixed(2)
      return `<circle cx="${x}" cy="${y}" r="${r}" fill="${lineColor}" fill-opacity="${opacity}" />`
    }).join('')
    const lines = Array.from({ length: 3 }, () => {
      const y1 = randomInt(8, height - 8)
      const y2 = randomInt(8, height - 8)
      return `<line x1="6" y1="${y1}" x2="${width - 6}" y2="${y2}" stroke="${lineColor}" stroke-width="1.2" stroke-opacity="0.55" />`
    }).join('')
    const chars = text
      .split('')
      .map((char, index) => {
        const x = 18 + index * 24 + randomInt(-2, 2)
        const y = 28 + randomInt(-2, 3)
        const rotate = randomInt(-16, 16)
        const color = `hsl(${randomInt(0, 359)} 55% 28%)`
        return `<text x="${x}" y="${y}" fill="${color}" font-size="22" font-family="Consolas, Monaco, monospace" font-weight="700" transform="rotate(${rotate},${x},${y})">${char}</text>`
      })
      .join('')

    const svg = `
      <svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="0 0 ${width} ${height}">
        <rect x="0" y="0" width="${width}" height="${height}" rx="6" ry="6" fill="#f7f8fa" />
        ${dots}
        ${lines}
        ${chars}
      </svg>
    `
    return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`
  }

  const randomInt = (min: number, max: number) => Math.floor(Math.random() * (max - min + 1)) + min

  const resolvePostLoginPath = (): string => {
    const redirectQuery = route.query.redirect
    const redirectPath = Array.isArray(redirectQuery) ? redirectQuery[0] : redirectQuery

    if (
      typeof redirectPath === 'string' &&
      redirectPath !== '/' &&
      redirectPath.startsWith('/') &&
      redirectPath !== RoutesAlias.Login
    ) {
      return redirectPath
    }

    return HOME_PAGE_PATH || '/'
  }

  const hardRedirectAfterLogin = (path: string) => {
    const resolved = router.resolve(path)
    window.location.assign(resolved.href)
  }

  const handleSubmit = async () => {
    if (!formRef.value) return

    try {
      const valid = await formRef.value.validate()
      if (!valid) return

      if (loginSliderVerifyEnabled.value && !isPassing.value) {
        isClickPass.value = true
        return
      }
      if (loginDigitVerifyEnabled.value && !captchaId.value) {
        await loadLoginCaptcha()
        ElMessage.error(t('login.msg.captchaRefreshed'))
        return
      }

      loading.value = true
      const { username, password } = formData

      const { token, refreshToken } = await fetchLogin(
        {
          userName: username,
          password,
          vercode: loginDigitVerifyEnabled.value ? formData.vercode : '',
          captchaId: loginDigitVerifyEnabled.value ? captchaId.value : ''
        },
        {
          showErrorMessage: false
        }
      )

      if (!token) {
        throw new Error(t('login.msg.loginFailedNoToken'))
      }

      userStore.setToken(token, refreshToken)
      userStore.setLoginStatus(true)
      showLoginSuccessNotice()

      const targetPath = resolvePostLoginPath()
      const navigationFailure = await router.replace(targetPath)

      if (navigationFailure) {
        console.warn('[Login] Navigation interrupted after login, fallback to hard redirect.', {
          targetPath,
          navigationFailure
        })
        hardRedirectAfterLogin(targetPath)
      } else if (router.currentRoute.value.path === RoutesAlias.Login) {
        // Guarded fallback: if route guard keeps us on login page, force redirect once.
        hardRedirectAfterLogin(targetPath)
      }
    } catch (error) {
      if (error instanceof HttpError) {
        if (error.code === 500) {
          ElMessage.error('Login service unavailable')
        } else if (error.code === 401 || error.code === 400) {
          ElMessage.error(error.message || 'Invalid username or password')
        } else {
          ElMessage.error(error.message || 'Login failed, please retry')
        }
      } else {
        ElMessage.error('Login failed, please retry')
        console.error('[Login] Unexpected error:', error)
      }
    } finally {
      loading.value = false
      if (loginDigitVerifyEnabled.value) {
        await loadLoginCaptcha()
      }
      resetDragVerify()
    }
  }

  const resetDragVerify = () => {
    dragVerify.value?.reset?.()
  }

  const showLoginSuccessNotice = () => {
    setTimeout(() => {
      ElNotification({
        title: t('login.success.title'),
        type: 'success',
        duration: 2500,
        zIndex: 10000,
        message: `${t('login.success.message')}, ${systemName.value}!`
      })
    }, 1000)
  }
</script>

<style scoped>
  @import './style.css';

  .captcha-combo {
    width: 100%;
    height: 40px;
    display: flex;
    align-items: center;
    border: 1px solid var(--el-border-color);
    border-radius: 8px;
    overflow: hidden;
    background: var(--el-bg-color);
  }

  .captcha-combo-input {
    flex: 1;
    min-width: 0;
    height: 100%;
  }

  .captcha-combo-input :deep(.el-input__wrapper) {
    height: 100%;
    box-shadow: none;
    border-radius: 0;
    background: transparent;
  }

  .captcha-combo-input :deep(.el-input__inner) {
    height: 100%;
    line-height: 40px;
  }

  .captcha-refresh-segment {
    width: 40px;
    height: 40px;
    border: 0;
    border-left: 1px solid var(--el-border-color);
    background: var(--el-fill-color-lighter);
    color: var(--el-text-color-regular);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
  }

  .captcha-refresh-segment:disabled,
  .captcha-image-segment:disabled {
    cursor: not-allowed;
    opacity: 0.75;
  }

  .captcha-refresh-segment .is-loading {
    animation: rotating 1s linear infinite;
  }

  .captcha-image-segment {
    width: 140px;
    height: 40px;
    border: 0;
    border-left: 1px solid var(--el-border-color);
    padding: 0;
    background: #f7f8fa;
    cursor: pointer;
  }

  .captcha-image {
    width: 100%;
    height: 40px;
    display: block;
    user-select: none;
  }

  @keyframes rotating {
    from {
      transform: rotate(0deg);
    }
    to {
      transform: rotate(360deg);
    }
  }
</style>
