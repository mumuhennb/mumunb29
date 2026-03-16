import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchGetCfpz } from '@/api/xtpz/cfpzapi'

/**
 * 系统配置状态（qingka_wangke_config）
 * 快捷读取：cfpzStore.q('sitename', '系统')
 */
export const useCfpzStore = defineStore(
  'cfpzStore',
  () => {
    const map = ref<Record<string, string>>({})
    const loaded = ref(false)

    const setMap = (val: Record<string, string>) => {
      map.value = val || {}
      loaded.value = true
    }

    const patchMap = (val: Record<string, string>) => {
      if (!val) return
      map.value = {
        ...(map.value || {}),
        ...val
      }
    }

    const load = async (force = false) => {
      if (loaded.value && !force) return map.value
      try {
        const data = await fetchGetCfpz()
        setMap(data || {})
      } catch (error) {
        // 失败后也标记已加载，避免在同一会话内重复请求同一缺失接口
        setMap({})
        throw error
      }
      return map.value
    }

    /**
     * 类似 PHP $conf['key'] 的快捷取值
     * 仅当 key 不存在时使用默认值
     */
    const q = (key: string, defaultValue = ''): string => {
      const val = map.value[key]
      if (val === undefined || val === null) {
        return defaultValue
      }
      return String(val)
    }

    return {
      map,
      loaded,
      setMap,
      patchMap,
      load,
      q
    }
  },
  {
    persist: {
      key: 'cfpz',
      storage: localStorage
    }
  }
)
