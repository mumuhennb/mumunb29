import request from '@/utils/http'

/**
 * 获取系统配置（qingka_wangke_config）
 * @param keys 可选，逗号分隔的配置键（不传则返回全部）
 */
export function fetchGetCfpz(keys?: string) {
  return request.get<Record<string, string>>({
    url: '/api/xtpz/cf',
    params: keys ? { keys } : undefined,
    // 系统配置为增强能力，失败时不打断主流程，也不弹全局错误
    showErrorMessage: false
  })
}

/**
 * 匿名读取登录页品牌信息（仅 sitename/logo/ico）
 */
export function fetchGetPublicBranding() {
  return request.get<Api.Common.PublicBranding>({
    url: '/api/public/brand',
    timeout: 2500,
    showErrorMessage: false
  })
}
