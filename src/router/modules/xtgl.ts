import { AppRouteRecord } from '@/types/router'

export const xtglRoutes: AppRouteRecord = {
  path: '/xtgl',
  name: 'Xtgl',
  component: '/index/index',
  meta: {
    title: '系统管理',
    icon: 'ri:settings-3-line',
    roles: ['R_SUPER', 'R_ADMIN']
  },
  children: [
    {
      path: 'jcpz',
      name: 'XtglJcpz',
      component: '/xtgl/jcpz',
      meta: {
        title: '基础配置',
        icon: 'ri:settings-2-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'wzsz',
          name: 'XtglJcpzWzsz',
          component: '/xtgl/jcpz/wzsz/wzsz',
          meta: {
            title: '网站设置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'ssgg',
          name: 'XtglJcpzSsgg',
          component: '/xtgl/jcpz/ssgg/index',
          meta: {
            title: '系统公告',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'bzpz',
          name: 'XtglJcpzBzpz',
          component: '/xtgl/jcpz/bzpz/bzpz',
          meta: {
            title: '帮助配置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'dsrw',
          name: 'XtglJcpzDsrw',
          component: '/xtgl/jcpz/dsrw/index',
          meta: {
            title: '督赛事务',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'cdgl',
          name: 'XtglJcpzCdgl',
          component: '/xtgl/jcpz/cdgl/cdgl',
          meta: {
            title: '菜单管理',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    },
    {
      path: 'sppz',
      name: 'XtglSppz',
      component: '/xtgl/sppz',
      meta: {
        title: '商品配置',
        icon: 'ri:stack-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'flsz',
          name: 'XtglSppzFlsz',
          component: '/xtgl/sppz/flsz/index',
          meta: {
            title: '分类设置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'spsz',
          name: 'XtglSppzSpsz',
          component: '/xtgl/sppz/spsz/index',
          meta: {
            title: '商品设置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'hypz',
          name: 'XtglSppzHypz',
          component: '/xtgl/sppz/hypz/index',
          meta: {
            title: '货源配置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'hyjk',
          name: 'XtglSppzHyjk',
          component: '/xtgl/sppz/hyjk/index',
          meta: {
            title: '货源监控',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'wkkg',
          name: 'XtglSppzWkkg',
          component: '/xtgl/sppz/wkkg/index',
          meta: {
            title: '网课开关',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'yjdj',
          name: 'XtglSppzYjdj',
          component: '/xtgl/sppz/yjdj/index',
          meta: {
            title: '一键对接',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    },
    {
      path: 'hdpz',
      name: 'XtglHdpz',
      component: '/xtgl/hdpz',
      meta: {
        title: '活动配置',
        icon: 'ri:calendar-event-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'hdpz',
          name: 'XtglHdpzHdpz',
          component: '/xtgl/hdpz/hdpz/index',
          meta: {
            title: '活动配置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'hdgl',
          name: 'XtglHdpzHdgl',
          component: '/xtgl/hdpz/hdgl/index',
          meta: {
            title: '活动管理',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'hdgl2',
          name: 'XtglHdpzHdgl2',
          component: '/xtgl/hdpz/hdgl2/index',
          meta: {
            title: '活动管理2',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'hdlq',
          name: 'XtglHdpzHdlq',
          component: '/grzx/hdlq/index',
          meta: {
            title: '活动领取',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    },
    {
      path: 'sjtj',
      name: 'XtglSjtj',
      component: '/xtgl/sjtj',
      meta: {
        title: '数据统计',
        icon: 'ri:bar-chart-box-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: '',
          name: 'XtglSjtjOverview',
          component: '/xtgl/sjtj/sjtj/index',
          meta: {
            title: '数据统计',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'phb',
          name: 'XtglSjtjPhb',
          component: '/xtgl/sjtj/phb/index',
          meta: {
            title: '排行榜统计',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'xhz',
          name: 'XtglSjtjXhz',
          component: '/xtgl/sjtj/xhz/index',
          meta: {
            title: '学号组统计',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    },
    {
      path: 'tzpz',
      name: 'XtglTzpz',
      component: '/xtgl/tzpz',
      meta: {
        title: '通知配置',
        icon: 'ri:notification-3-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'tdzh',
          name: 'XtglTzpzTdzh',
          component: '/xtgl/tzpz/tdzh/index',
          meta: {
            title: '通道账号',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'fszx',
          name: 'XtglTzpzFszx',
          component: '/xtgl/tzpz/fszx/index',
          meta: {
            title: '发送中心',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    },
    {
      path: 'xtxx',
      name: 'XtglXtxx',
      component: '/xtgl/xtxx',
      meta: {
        title: '系统信息',
        icon: 'ri:server-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'btzy',
          name: 'XtglXtxxBtzy',
          component: '/xtgl/xtxx/btzy/index',
          meta: {
            title: '宝塔资源',
            keepAlive: false,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'update-center',
          name: 'XtglXtxxUpdateCenter',
          component: '/xtgl/xtxx/update-center/index',
          meta: {
            title: '更新中心',
            keepAlive: false,
            roles: ['R_SUPER']
          }
        }
      ]
    },
    {
      path: 'zypz',
      name: 'XtglZypz',
      component: '/xtgl/zypz',
      meta: {
        title: '质押配置',
        icon: 'ri:user-settings-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'zypz',
          name: 'XtglZypzZypz',
          component: '/xtgl/zypz/zypz/index',
          meta: {
            title: '质押配置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'zygl',
          name: 'XtglZypzZygl',
          component: '/xtgl/zypz/zygl/index',
          meta: {
            title: '质押管理',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    },
    {
      path: 'zjgl',
      name: 'XtglZjgl',
      component: '/xtgl/zjgl',
      meta: {
        title: '资金管理',
        icon: 'ri:money-cny-box-line',
        keepAlive: true,
        roles: ['R_SUPER', 'R_ADMIN']
      },
      children: [
        {
          path: 'zjgl',
          name: 'XtglZjglZjgl',
          component: '/xtgl/zjgl/index',
          meta: {
            title: '资金概览',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'kmgl',
          name: 'XtglZjglKmgl',
          component: '/xtgl/zjgl/kmgl/index',
          meta: {
            title: '卡密管理',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'mjsz',
          name: 'XtglZjglMjsz',
          component: '/xtgl/zjgl/mjsz/index',
          meta: {
            title: '密价设置',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        },
        {
          path: 'czjl',
          name: 'XtglZjglCzjl',
          component: '/xtgl/zjgl/czjl/index',
          meta: {
            title: '充值记录',
            keepAlive: true,
            roles: ['R_SUPER', 'R_ADMIN']
          }
        }
      ]
    }
  ]
}
