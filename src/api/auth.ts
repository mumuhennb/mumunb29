import request from '@/utils/http'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

export function fetchLogin(
  params: Api.Auth.LoginParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.LoginResponse>({
    url: '/api/auth/login',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchRefreshToken(
  params: Api.Auth.RefreshTokenParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.RefreshTokenResponse>({
    url: '/api/auth/refresh',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchRegisterSendCode(
  params: Api.Auth.RegisterSendCodeParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.RegisterSendCodeResponse>({
    url: '/api/auth/register/send-code',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchLoginSendCode(
  params: Api.Auth.RegisterSendCodeParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.RegisterSendCodeResponse>({
    url: '/api/auth/login/send-code',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchLoginCaptcha(options: ApiRequestOptions = { showErrorMessage: false }) {
  return request.get<Api.Auth.LoginCaptchaResponse>({
    url: '/api/auth/login/captcha',
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchRegister(
  params: Api.Auth.RegisterParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.RegisterResponse>({
    url: '/api/auth/register',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchForgetPasswordSendCode(
  params: Api.Auth.ForgetPasswordSendCodeParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.ForgetPasswordSendCodeResponse>({
    url: '/api/auth/forget-password/send-code',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchForgetPasswordReset(
  params: Api.Auth.ForgetPasswordResetParams,
  options: ApiRequestOptions = { showErrorMessage: false }
) {
  return request.post<Api.Auth.ForgetPasswordResetResponse>({
    url: '/api/auth/forget-password/reset',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchGetUserInfo(options: ApiRequestOptions = {}) {
  return request.get<Api.Auth.UserInfo>({
    url: '/api/user/info',
    showErrorMessage: options.showErrorMessage
  })
}

export function fetchGetUserProfile() {
  return request.get<Api.Auth.UserProfile>({
    url: '/api/user/profile'
  })
}

export function fetchLogout(options: ApiRequestOptions = { showErrorMessage: false }) {
  return request.post<boolean>({
    url: '/api/auth/logout',
    showErrorMessage: options.showErrorMessage
  })
}
