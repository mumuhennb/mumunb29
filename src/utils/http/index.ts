import axios, {
  AxiosError,
  AxiosHeaders,
  AxiosRequestConfig,
  AxiosResponse,
  InternalAxiosRequestConfig
} from 'axios'
import { useUserStore } from '@/store/modules/user'
import { ApiStatus } from './status'
import { ErrorResponse, HttpError, handleError, showError, showSuccess } from './error'
import { $t } from '@/locales'
import { BaseResponse } from '@/types'

const REQUEST_TIMEOUT = 15000
const LOGOUT_DELAY = 500
const MAX_RETRIES = 0
const RETRY_DELAY = 1000
const UNAUTHORIZED_DEBOUNCE_TIME = 3000

const { VITE_API_URL, VITE_WITH_CREDENTIALS } = import.meta.env

let isUnauthorizedErrorShown = false
let unauthorizedTimer: NodeJS.Timeout | null = null
let refreshPromise: Promise<Api.Auth.RefreshTokenResponse> | null = null

interface ExtendedAxiosRequestConfig extends AxiosRequestConfig {
  showErrorMessage?: boolean
  showSuccessMessage?: boolean
  skipAuthRefresh?: boolean
  _retryAfterRefresh?: boolean
}

const transformJsonResponse = (data: unknown, headers?: Record<string, string>) => {
  if (typeof data !== 'string') return data

  const contentType = headers?.['content-type'] || headers?.['Content-Type']
  if (!contentType?.includes('application/json')) return data

  try {
    return JSON.parse(data)
  } catch {
    return data
  }
}

const axiosInstance = axios.create({
  timeout: REQUEST_TIMEOUT,
  baseURL: VITE_API_URL,
  withCredentials: VITE_WITH_CREDENTIALS === 'true',
  validateStatus: (status) => status >= 200 && status < 300,
  transformResponse: [transformJsonResponse]
})

const refreshAxios = axios.create({
  timeout: REQUEST_TIMEOUT,
  baseURL: VITE_API_URL,
  withCredentials: VITE_WITH_CREDENTIALS === 'true',
  validateStatus: (status) => status >= 200 && status < 300,
  transformResponse: [transformJsonResponse]
})

axiosInstance.interceptors.request.use(
  (request: InternalAxiosRequestConfig) => {
    const { accessToken } = useUserStore()
    if (accessToken) {
      request.headers.set('Authorization', accessToken)
    }

    if (request.data && !(request.data instanceof FormData) && !request.headers['Content-Type']) {
      request.headers.set('Content-Type', 'application/json')
      request.data = JSON.stringify(request.data)
    }

    return request
  },
  (error) => {
    showError(createHttpError($t('httpMsg.requestConfigError'), ApiStatus.error))
    return Promise.reject(error)
  }
)

axiosInstance.interceptors.response.use(
  async (response: AxiosResponse<BaseResponse>) => {
    const { code, msg } = response.data || {}
    if (code === ApiStatus.success) return response

    if (code === ApiStatus.unauthorized) {
      return handleUnauthorizedWithRefresh(response.config as ExtendedAxiosRequestConfig, msg)
    }

    throw createHttpError(msg || $t('httpMsg.requestFailed'), code || ApiStatus.error)
  },
  async (error: AxiosError<ErrorResponse>) => {
    if (error.response?.status === ApiStatus.unauthorized) {
      return handleUnauthorizedWithRefresh(
        (error.config || {}) as ExtendedAxiosRequestConfig,
        error.response?.data?.msg
      )
    }
    return Promise.reject(handleError(error))
  }
)

function createHttpError(message: string, code: number) {
  return new HttpError(message, code)
}

async function handleUnauthorizedWithRefresh(
  requestConfig: ExtendedAxiosRequestConfig,
  message?: string
) {
  if (requestConfig.skipAuthRefresh || requestConfig._retryAfterRefresh) {
    return handleUnauthorizedError(message)
  }

  try {
    const refreshed = await refreshAccessToken()
    const retryConfig: ExtendedAxiosRequestConfig = {
      ...requestConfig,
      _retryAfterRefresh: true
    }
    const headers = ensureHeaders(retryConfig)
    headers.set('Authorization', refreshed.token)
    return axiosInstance.request(retryConfig)
  } catch (error) {
    const fallback = error instanceof HttpError ? error.message : message
    return handleUnauthorizedError(fallback)
  }
}

async function refreshAccessToken(): Promise<Api.Auth.RefreshTokenResponse> {
  if (refreshPromise) {
    return refreshPromise
  }

  const userStore = useUserStore()
  const currentRefreshToken = userStore.refreshToken
  if (!currentRefreshToken) {
    throw createHttpError($t('httpMsg.unauthorized'), ApiStatus.unauthorized)
  }

  refreshPromise = (async () => {
    try {
      const response = await refreshAxios.request<BaseResponse<Api.Auth.RefreshTokenResponse>>({
        url: '/api/auth/refresh',
        method: 'POST',
        data: JSON.stringify({ refreshToken: currentRefreshToken }),
        headers: {
          'Content-Type': 'application/json'
        }
      })

      const payload = response.data
      const token = payload?.data?.token
      const refreshToken = payload?.data?.refreshToken
      if (
        payload?.code !== ApiStatus.success ||
        !token ||
        typeof token !== 'string' ||
        !refreshToken ||
        typeof refreshToken !== 'string'
      ) {
        const code = payload?.code || ApiStatus.unauthorized
        const msg = payload?.msg || $t('httpMsg.unauthorized')
        throw createHttpError(msg, code)
      }

      userStore.setToken(token, refreshToken)
      userStore.setLoginStatus(true)
      return payload.data
    } catch (error) {
      if (axios.isAxiosError(error)) {
        if (error.response?.status === ApiStatus.unauthorized) {
          throw createHttpError($t('httpMsg.unauthorized'), ApiStatus.unauthorized)
        }
        throw handleError(error as AxiosError<ErrorResponse>)
      }
      throw error
    } finally {
      refreshPromise = null
    }
  })()

  return refreshPromise
}

function ensureHeaders(config: AxiosRequestConfig): AxiosHeaders {
  if (config.headers instanceof AxiosHeaders) {
    return config.headers
  }
  const headers = new AxiosHeaders(config.headers as any)
  config.headers = headers
  return headers
}

function handleUnauthorizedError(message?: string): never {
  const normalizedMessage = normalizeUnauthorizedMessage(message)
  const error = createHttpError(normalizedMessage, ApiStatus.unauthorized)

  if (!isUnauthorizedErrorShown) {
    isUnauthorizedErrorShown = true
    logOut()
    unauthorizedTimer = setTimeout(resetUnauthorizedError, UNAUTHORIZED_DEBOUNCE_TIME)
    showError(error, true)
  }

  throw error
}

function normalizeUnauthorizedMessage(message?: string): string {
  const fallback = $t('httpMsg.unauthorized')
  if (!message) return fallback

  const trimmed = message.trim()
  if (!trimmed) return fallback

  const lowered = trimmed.toLowerCase()
  if (lowered === 'unauthorized' || lowered === 'authorization failed') {
    return fallback
  }

  return trimmed
}

function resetUnauthorizedError() {
  isUnauthorizedErrorShown = false
  if (unauthorizedTimer) clearTimeout(unauthorizedTimer)
  unauthorizedTimer = null
}

function logOut() {
  setTimeout(() => {
    useUserStore().logOut()
  }, LOGOUT_DELAY)
}

function shouldRetry(statusCode: number) {
  return [
    ApiStatus.requestTimeout,
    ApiStatus.internalServerError,
    ApiStatus.badGateway,
    ApiStatus.serviceUnavailable,
    ApiStatus.gatewayTimeout
  ].includes(statusCode)
}

async function retryRequest<T>(
  config: ExtendedAxiosRequestConfig,
  retries: number = MAX_RETRIES
): Promise<T> {
  try {
    return await request<T>(config)
  } catch (error) {
    if (retries > 0 && error instanceof HttpError && shouldRetry(error.code)) {
      await delay(RETRY_DELAY)
      return retryRequest<T>(config, retries - 1)
    }
    throw error
  }
}

function delay(ms: number) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

async function request<T = any>(config: ExtendedAxiosRequestConfig): Promise<T> {
  if (
    ['POST', 'PUT'].includes(config.method?.toUpperCase() || '') &&
    config.params &&
    !config.data
  ) {
    config.data = config.params
    config.params = undefined
  }

  try {
    const response = await axiosInstance.request<BaseResponse<T>>(config)
    if (config.showSuccessMessage && response.data.msg) {
      showSuccess(response.data.msg)
    }
    return response.data.data as T
  } catch (error) {
    if (error instanceof HttpError && error.code !== ApiStatus.unauthorized) {
      const showMessage = config.showErrorMessage !== false
      showError(error, showMessage)
    }
    return Promise.reject(error)
  }
}

const api = {
  get<T>(config: ExtendedAxiosRequestConfig) {
    return retryRequest<T>({ ...config, method: 'GET' })
  },
  post<T>(config: ExtendedAxiosRequestConfig) {
    return retryRequest<T>({ ...config, method: 'POST' })
  },
  put<T>(config: ExtendedAxiosRequestConfig) {
    return retryRequest<T>({ ...config, method: 'PUT' })
  },
  del<T>(config: ExtendedAxiosRequestConfig) {
    return retryRequest<T>({ ...config, method: 'DELETE' })
  },
  request<T>(config: ExtendedAxiosRequestConfig) {
    return retryRequest<T>(config)
  }
}

export default api
