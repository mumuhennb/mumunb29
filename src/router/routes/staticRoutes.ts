import { AppRouteRecordRaw } from '@/utils/router'

/**
 * Static routes that are accessible without menu permissions.
 * `isHideTab: true` means the route is hidden from worktabs.
 */
export const staticRoutes: AppRouteRecordRaw[] = [
  // Example route accessible without login:
  // {
  //   path: '/welcome',
  //   name: 'WelcomeStatic',
  //   component: () => import('@views/auth/login/index.vue'),
  //   meta: { title: 'menus.login.title' }
  // },
  {
    path: '/auth/login',
    name: 'Login',
    component: () => import('@views/auth/login/index.vue'),
    meta: { title: 'menus.login.title', isHideTab: true }
  },
  {
    path: '/auth/register',
    name: 'Register',
    component: () => import('@views/auth/register/index.vue'),
    meta: { title: 'menus.register.title', isHideTab: true }
  },
  {
    path: '/auth/forget-password',
    name: 'ForgetPassword',
    component: () => import('@views/auth/forget-password/index.vue'),
    meta: { title: 'menus.forgetPassword.title', isHideTab: true }
  },
  {
    path: '/privacy-policy',
    name: 'PrivacyPolicy',
    component: () => import('@views/auth/privacy-policy/index.vue'),
    meta: { title: '\u9690\u79c1\u653f\u7b56', isHideTab: true }
  },
  {
    path: '/install',
    name: 'Install',
    component: () => import('@views/install/index.vue'),
    meta: { title: '\u5b89\u88c5\u5411\u5bfc', isHideTab: true }
  },
  {
    path: '/403',
    name: 'Exception403',
    component: () => import('@views/system/error/403.vue'),
    meta: { title: '403', isHideTab: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'Exception404',
    component: () => import('@views/system/error/404.vue'),
    meta: { title: '404', isHideTab: true }
  },
  {
    path: '/500',
    name: 'Exception500',
    component: () => import('@views/system/error/500.vue'),
    meta: { title: '500', isHideTab: true }
  },
  {
    path: '/outside',
    component: () => import('@views/index/index.vue'),
    name: 'Outside',
    meta: { title: 'menus.outside.title' },
    children: [
      // iframe embedded page
      {
        path: '/outside/iframe/:path',
        name: 'Iframe',
        component: () => import('@/views/system/iframe/index.vue'),
        meta: { title: 'iframe' }
      }
    ]
  }
]
