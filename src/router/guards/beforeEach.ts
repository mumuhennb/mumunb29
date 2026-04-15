import type { NavigationGuardNext, RouteLocationNormalized, Router } from 'vue-router'
import { nextTick } from 'vue'
import NProgress from 'nprogress'

import { fetchGetUserInfo } from '@/api/auth'
import { fetchInstallStatus } from '@/api/install'
import { fetchGetCfpz, fetchGetPublicBranding } from '@/api/xtpz/cfpzapi'
import { useCommon } from '@/hooks/core/useCommon'
import {
  IframeRouteManager,
  MenuProcessor,
  RoutePermissionValidator,
  RouteRegistry
} from '@/router/core'
import { staticRoutes } from '@/router/routes/staticRoutes'
import { RoutesAlias } from '@/router/routesAlias'
import { useCfpzStore } from '@/store/modules/cfpz'
import { useMenuStore } from '@/store/modules/menu'
import { useSettingStore } from '@/store/modules/setting'
import { useUserStore } from '@/store/modules/user'
import { useWorktabStore } from '@/store/modules/worktab'
import { setWorktab } from '@/utils/navigation'
import { setPageTitle } from '@/utils/router'
import { loadingService } from '@/utils/ui'
import { isHttpError } from '@/utils/http/error'
import { ApiStatus } from '@/utils/http/status'

let routeRegistry: RouteRegistry | null = null
const menuProcessor = new MenuProcessor()
let pendingLoading = false
let publicBrandingLoaded = false
let publicBrandingPromise: Promise<void> | null = null
let installStatusPromise: Promise<boolean> | null = null
let installRequired = false

export function getPendingLoading(): boolean {
  return pendingLoading
}

export function resetPendingLoading(): void {
  pendingLoading = false
}

export function setupBeforeEachGuard(router: Router): void {
  routeRegistry = new RouteRegistry(router)

  router.beforeEach(
    async (
      to: RouteLocationNormalized,
      from: RouteLocationNormalized,
      next: NavigationGuardNext
    ) => {
      try {
        await handleRouteGuard(to, from, next, router)
      } catch (error) {
        console.error('[RouteGuard] Failed to process beforeEach guard:', error)
        closeLoading()
        next({ name: 'Exception500' })
      }
    }
  )
}

function closeLoading(): void {
  if (!pendingLoading) {
    return
  }

  nextTick(() => {
    loadingService.hideLoading()
    pendingLoading = false
  })
}

async function handleRouteGuard(
  to: RouteLocationNormalized,
  from: RouteLocationNormalized,
  next: NavigationGuardNext,
  router: Router
): Promise<void> {
  const settingStore = useSettingStore()
  const userStore = useUserStore()

  if (settingStore.showNprogress) {
    NProgress.start()
  }

  // Public branding is an optional enhancement; never block route navigation for it.
  void ensurePublicBrandingSafe()

  if (!(await handleInstallStatus(to, userStore, next))) {
    return
  }

  if (!handleLoginStatus(to, userStore, next)) {
    return
  }

  if (!routeRegistry?.isRegistered() && userStore.isLogin) {
    await handleDynamicRoutes(to, next, router)
    return
  }

  if (handleRootPathRedirect(to, next)) {
    return
  }

  if (to.matched.length > 0) {
    setWorktab(to)
    setPageTitle(to)
    next()
    return
  }

  next({ name: 'Exception404' })
}

function handleLoginStatus(
  to: RouteLocationNormalized,
  userStore: ReturnType<typeof useUserStore>,
  next: NavigationGuardNext
): boolean {
  if (userStore.isLogin && to.path === RoutesAlias.Login) {
    const { homePath } = useCommon()
    next({
      path: homePath.value || '/',
      replace: true
    })
    return false
  }

  if (userStore.isLogin || to.path === RoutesAlias.Login || isStaticRoute(to.path)) {
    return true
  }

  userStore.logOut()
  next({
    name: 'Login',
    query: { redirect: to.fullPath }
  })
  return false
}

async function handleInstallStatus(
  to: RouteLocationNormalized,
  userStore: ReturnType<typeof useUserStore>,
  next: NavigationGuardNext
): Promise<boolean> {
  const installed = await ensureInstallStatus()

  if (!installed && to.path !== '/install') {
    next({
      path: '/install',
      query: { redirect: to.fullPath },
      replace: true
    })
    return false
  }

  if (installed && to.path === '/install') {
    if (userStore.isLogin) {
      const { homePath } = useCommon()
      next({ path: homePath.value || '/', replace: true })
    } else {
      next({ path: RoutesAlias.Login, replace: true })
    }
    return false
  }

  return true
}

async function ensureInstallStatus(): Promise<boolean> {
  // Always re-check so dist/install lock-file changes can take effect immediately.
  if (installStatusPromise) {
    return installStatusPromise
  }
  installStatusPromise = (async () => {
    try {
      const data = await fetchInstallStatus()
      installRequired = !(data?.installed === true)
      return !installRequired
    } catch (error) {
      console.warn('[RouteGuard] Failed to load install status, skip install redirect.', error)
      installRequired = false
      return true
    } finally {
      installStatusPromise = null
    }
  })()
  return installStatusPromise
}

function isStaticRoute(path: string): boolean {
  const checkRoute = (routes: any[], targetPath: string): boolean => {
    return routes.some((route) => {
      const routePath = route.path
      const pattern = routePath.replace(/:[^/]+/g, '[^/]+').replace(/\*/g, '.*')
      const regex = new RegExp(`^${pattern}$`)

      if (regex.test(targetPath)) {
        return true
      }

      if (route.children && route.children.length > 0) {
        return checkRoute(route.children, targetPath)
      }

      return false
    })
  }

  return checkRoute(staticRoutes, path)
}

async function handleDynamicRoutes(
  to: RouteLocationNormalized,
  next: NavigationGuardNext,
  router: Router
): Promise<void> {
  pendingLoading = true
  loadingService.showLoading()

  try {
    await fetchUserInfo()
    await fetchSysConfigSafe()

    const menuList = await menuProcessor.getMenuList({ silent: true })
    if (!menuProcessor.validateMenuList(menuList)) {
      throw new Error('Failed to load menu list, please login again.')
    }

    routeRegistry?.register(menuList)

    const menuStore = useMenuStore()
    menuStore.setMenuList(menuList)
    menuStore.addRemoveRouteFns(routeRegistry?.getRemoveRouteFns() || [])

    IframeRouteManager.getInstance().save()
    useWorktabStore().validateWorktabs(router)

    const { homePath } = useCommon()
    const targetPath = resolveTargetPathAfterRegister(router, to.path, homePath.value || '/')

    if (targetPath !== to.path) {
      closeLoading()
      next({
        path: targetPath,
        replace: true
      })
      return
    }

    const { path: validatedPath, hasPermission } = RoutePermissionValidator.validatePath(
      to.path,
      menuList,
      homePath.value || '/'
    )

    if (!hasPermission) {
      closeLoading()
      console.warn(`[RouteGuard] No permission for path ${to.path}, redirected to ${validatedPath}`)
      next({
        path: validatedPath,
        replace: true
      })
      return
    }

    next({
      path: to.path,
      query: to.query,
      hash: to.hash,
      replace: true
    })
  } catch (error) {
    console.error('[RouteGuard] Failed to register dynamic routes:', error)

    if (isUnauthorizedError(error)) {
      closeLoading()
      next(false)
      return
    }

    if (isNotFoundError(error)) {
      console.error('[RouteGuard] API returned 404, please check backend route configuration')
      routeRegistry?.markAsRegistered()
      closeLoading()
      next({ name: 'Exception404' })
      return
    }

    if (isServerError(error)) {
      console.error('[RouteGuard] Backend service error, returning to login page')
      closeLoading()
      useUserStore().logOut()
      next(false)
      return
    }

    next({ name: 'Exception500' })
  }
}

async function fetchUserInfo(): Promise<void> {
  const userStore = useUserStore()
  const data = await fetchGetUserInfo({ showErrorMessage: false })
  userStore.setUserInfo(data)
  userStore.checkAndClearWorktabs()
}

async function fetchSysConfigSafe(): Promise<void> {
  const cfpzStore = useCfpzStore()

  try {
    const data = await fetchGetCfpz()
    cfpzStore.setMap(data || {})
  } catch (error) {
    cfpzStore.setMap({})
    console.warn('[RouteGuard] Failed to load system config, using defaults.', error)
  }
}

async function ensurePublicBrandingSafe(): Promise<void> {
  if (publicBrandingLoaded) {
    return
  }

  if (publicBrandingPromise) {
    return publicBrandingPromise
  }

  publicBrandingPromise = (async () => {
    try {
      const data = await fetchGetPublicBranding()
      if (data && Object.keys(data).length > 0) {
        const brandMap: Record<string, string> = {}
        if (typeof data.sitename === 'string') brandMap.sitename = data.sitename
        if (typeof data.logo === 'string') brandMap.logo = data.logo
        if (typeof data.ico === 'string') brandMap.ico = data.ico
        if (typeof data.register_need_vercode === 'string') {
          brandMap.register_need_vercode = data.register_need_vercode
        }
        if (typeof data.login_slider_verify_enabled === 'string') {
          brandMap.login_slider_verify_enabled = data.login_slider_verify_enabled
        }
        if (typeof data.login_digit_verify_enabled === 'string') {
          brandMap.login_digit_verify_enabled = data.login_digit_verify_enabled
        }
        useCfpzStore().patchMap(brandMap)
        publicBrandingLoaded = true
      }
    } catch (error) {
      console.warn('[RouteGuard] Failed to load public branding config.', error)
    } finally {
      publicBrandingPromise = null
    }
  })()

  return publicBrandingPromise
}

export function resetRouterState(delay: number): void {
  setTimeout(() => {
    routeRegistry?.unregister()
    IframeRouteManager.getInstance().clear()

    const menuStore = useMenuStore()
    menuStore.removeAllDynamicRoutes()
    menuStore.setMenuList([])
  }, delay)
}

function handleRootPathRedirect(to: RouteLocationNormalized, next: NavigationGuardNext): boolean {
  if (to.path !== '/') {
    return false
  }

  const { homePath } = useCommon()
  if (homePath.value && homePath.value !== '/') {
    next({ path: homePath.value, replace: true })
    return true
  }

  return false
}

function resolveTargetPathAfterRegister(
  router: Router,
  targetPath: string,
  fallbackPath: string
): string {
  const resolvedTarget = router.resolve(targetPath)
  const targetIsOnly404 =
    resolvedTarget.matched.length === 1 && resolvedTarget.matched[0]?.name === 'Exception404'

  if (!targetIsOnly404) {
    return targetPath
  }

  const nextPath = fallbackPath || '/'
  const resolvedFallback = router.resolve(nextPath)
  const fallbackIsOnly404 =
    resolvedFallback.matched.length === 1 && resolvedFallback.matched[0]?.name === 'Exception404'

  return fallbackIsOnly404 ? '/' : nextPath
}

function isUnauthorizedError(error: unknown): boolean {
  return isHttpError(error) && error.code === ApiStatus.unauthorized
}

function isNotFoundError(error: unknown): boolean {
  return isHttpError(error) && error.code === ApiStatus.notFound
}

function isServerError(error: unknown): boolean {
  return isHttpError(error) && error.code === ApiStatus.internalServerError
}
