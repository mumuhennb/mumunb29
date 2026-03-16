import { defineStore } from 'pinia'
import { ref } from 'vue'
import { AppRouteRecord } from '@/types/router'
import { getFirstMenuPath } from '@/utils'
import { HOME_PAGE_PATH } from '@/router'

const isExternalPath = (path: string): boolean => /^https?:\/\//.test(path)

const toAbsolutePath = (path: string, parentPath = ''): string => {
  if (!path) return ''
  if (isExternalPath(path) || path.startsWith('/outside/iframe/')) return path
  if (path.startsWith('/')) return path

  if (!parentPath) {
    return `/${path}`
  }

  const cleanParent = parentPath.replace(/\/$/, '')
  const cleanChild = path.replace(/^\//, '')
  return `${cleanParent}/${cleanChild}`
}

const normalizeMenuListPaths = (
  list: AppRouteRecord[],
  parentPath = ''
): AppRouteRecord[] => {
  return list.map((item) => {
    const normalizedPath = toAbsolutePath(item.path || '', parentPath)
    const children = item.children?.length
      ? normalizeMenuListPaths(item.children, normalizedPath || parentPath)
      : item.children

    return {
      ...item,
      path: normalizedPath,
      children
    }
  })
}

const hasPathInMenuTree = (list: AppRouteRecord[], targetPath: string): boolean => {
  return list.some((item) => {
    if (item.path === targetPath) {
      return true
    }
    if (item.children?.length) {
      return hasPathInMenuTree(item.children, targetPath)
    }
    return false
  })
}

export const useMenuStore = defineStore('menuStore', () => {
  const homePath = ref(HOME_PAGE_PATH)
  const menuList = ref<AppRouteRecord[]>([])
  const menuWidth = ref('')
  const removeRouteFns = ref<(() => void)[]>([])

  const setMenuList = (list: AppRouteRecord[]) => {
    const normalizedMenuList = normalizeMenuListPaths(list)
    menuList.value = normalizedMenuList

    const configuredHomePath = toAbsolutePath(HOME_PAGE_PATH || '')
    const firstMenuPath = getFirstMenuPath(normalizedMenuList)

    if (configuredHomePath) {
      const canUseConfiguredHome =
        normalizedMenuList.length === 0 || hasPathInMenuTree(normalizedMenuList, configuredHomePath)

      setHomePath(canUseConfiguredHome ? configuredHomePath : firstMenuPath || configuredHomePath)
      return
    }

    setHomePath(firstMenuPath)
  }

  const getHomePath = () => homePath.value

  const setHomePath = (path: string) => {
    homePath.value = path
  }

  const addRemoveRouteFns = (fns: (() => void)[]) => {
    removeRouteFns.value.push(...fns)
  }

  const removeAllDynamicRoutes = () => {
    removeRouteFns.value.forEach((fn) => fn())
    removeRouteFns.value = []
  }

  const clearRemoveRouteFns = () => {
    removeRouteFns.value = []
  }

  return {
    menuList,
    menuWidth,
    removeRouteFns,
    setMenuList,
    getHomePath,
    setHomePath,
    addRemoveRouteFns,
    removeAllDynamicRoutes,
    clearRemoveRouteFns
  }
})
