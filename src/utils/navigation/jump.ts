import { AppRouteRecord } from '@/types/router'
import { router } from '@/router'

const isExternalPath = (path: string): boolean => /^https?:\/\//.test(path)

const toAbsolutePath = (path?: string): string => {
  if (!path) return ''
  if (isExternalPath(path) || path.startsWith('/outside/iframe/')) return path
  return path.startsWith('/') ? path : `/${path}`
}

const pushByPath = (path?: string) => {
  const targetPath = toAbsolutePath(path)
  if (!targetPath) return
  void router.push(targetPath)
}

export const openExternalLink = (link: string) => {
  window.open(link, '_blank')
}

export const handleMenuJump = (item: AppRouteRecord, jumpToFirst: boolean = false) => {
  const { link, isIframe } = item.meta
  if (link && !isIframe) {
    return openExternalLink(link)
  }

  if (!jumpToFirst || !item.children?.length) {
    return pushByPath(item.path)
  }

  const isNavigableRoute = (route: AppRouteRecord): boolean => {
    return !!(
      !route.meta?.isHide &&
      ((route.path && route.path.trim()) || route.meta?.link || route.meta?.isIframe === true) &&
      (route.component || route.meta?.link || route.meta?.isIframe === true)
    )
  }

  const findFirstLeafMenu = (items: AppRouteRecord[]): AppRouteRecord | undefined => {
    for (const child of items) {
      if (child.meta?.isHide) continue

      if (child.children?.length) {
        const firstVisibleChild = findFirstLeafMenu(child.children)
        if (firstVisibleChild) return firstVisibleChild
      }

      if (isNavigableRoute(child)) {
        return child
      }
    }

    return undefined
  }

  const firstChild = findFirstLeafMenu(item.children)

  if (!firstChild) {
    return pushByPath(item.path)
  }

  if (firstChild.meta?.link) {
    return openExternalLink(firstChild.meta.link)
  }

  pushByPath(firstChild.path || item.path)
}
