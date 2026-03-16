import request from '@/utils/http'
import { AppRouteRecord } from '@/types/router'

interface ApiRequestOptions {
  showErrorMessage?: boolean
}

// 获取用户列表
export function fetchGetUserList(
  params: Api.SystemManage.UserSearchParams,
  options: ApiRequestOptions = {}
) {
  return request.get<Api.SystemManage.UserList>({
    url: '/api/user/list',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

// 获取角色列表
export function fetchGetRoleList(
  params: Api.SystemManage.RoleSearchParams,
  options: ApiRequestOptions = {}
) {
  return request.get<Api.SystemManage.RoleList>({
    url: '/api/role/list',
    params,
    showErrorMessage: options.showErrorMessage
  })
}

// 获取菜单列表
export function fetchGetMenuList(options: ApiRequestOptions = {}) {
  return request.get<AppRouteRecord[]>({
    url: '/api/v3/system/menus',
    showErrorMessage: options.showErrorMessage
  })
}
