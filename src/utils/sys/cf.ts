import { useCfpzStore } from '@/store/modules/cfpz'

/**
 * 快捷取值：类似 PHP 的 $conf['key']
 * 用法：cf('sitename', '系统')
 */
export const cf = (key: string, defaultValue = '') => {
  return useCfpzStore().q(key, defaultValue)
}

/**
 * 主动刷新系统配置
 */
export const cfLoad = (force = false) => {
  return useCfpzStore().load(force)
}

