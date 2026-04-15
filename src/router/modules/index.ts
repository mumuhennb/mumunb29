import { AppRouteRecord } from '@/types/router'
import { systemRoutes } from './system'
import { helpRoutes } from './help'
import { xtglRoutes } from './xtgl'

/**
 * 导出所有模块化路由
 */
export const routeModules: AppRouteRecord[] = [
  systemRoutes,
  xtglRoutes,
  ...helpRoutes
]
