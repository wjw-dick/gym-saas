import { getToken } from '../utils/auth'

export const routes = [
  { path: '/', redirect: '/tenant/login' },
  {
    path: '/platform/login',
    component: () => import('../views/platform/Login.vue'),
    meta: { realm: 'platform', title: '平台登录' }
  },
  {
    path: '/platform',
    component: () => import('../layouts/PlatformLayout.vue'),
    meta: { realm: 'platform' },
    redirect: '/platform/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/platform/Dashboard.vue'), meta: { title: '运营概览' } },
      { path: 'tenants', component: () => import('../views/platform/Tenants.vue'), meta: { title: '租户管理' } },
      { path: 'plans', component: () => import('../views/platform/Plans.vue'), meta: { title: '套餐与配额' } },
      { path: 'bills', component: () => import('../views/platform/Bills.vue'), meta: { title: '账单与计费' } },
      { path: 'announcements', component: () => import('../views/platform/Announcements.vue'), meta: { title: '平台公告' } },
      { path: 'accounts', component: () => import('../views/platform/Accounts.vue'), meta: { title: '平台账号' } },
      { path: 'settings', component: () => import('../views/platform/Settings.vue'), meta: { title: '审计与模板' } }
    ]
  },
  {
    path: '/tenant/login',
    component: () => import('../views/tenant/Login.vue'),
    meta: { realm: 'tenant', title: '租户登录' }
  },
  {
    path: '/tenant',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { realm: 'tenant' },
    redirect: '/tenant/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/tenant/Dashboard.vue'), meta: { title: '工作台' } },
      { path: 'members', component: () => import('../views/tenant/Members.vue'), meta: { title: '会员管理' } },
      { path: 'schedules', component: () => import('../views/tenant/Schedules.vue'), meta: { title: '课程与约课' } },
      { path: 'orders', component: () => import('../views/tenant/Orders.vue'), meta: { title: '订单与退款' } },
      { path: 'venues', component: () => import('../views/tenant/Venues.vue'), meta: { title: '场地预约' } },
      { path: 'stores', component: () => import('../views/tenant/Stores.vue'), meta: { title: '门店与员工' } },
      { path: 'equipment', component: () => import('../views/tenant/Equipment.vue'), meta: { title: '门店设备' } },
      { path: 'marketing', component: () => import('../views/tenant/Marketing.vue'), meta: { title: '营销与渠道' } },
      { path: 'supply', component: () => import('../views/tenant/Supply.vue'), meta: { title: '供应商' } },
      { path: 'cms', component: () => import('../views/tenant/Cms.vue'), meta: { title: 'CMS 官网' } },
      { path: 'wechat', component: () => import('../views/tenant/Wechat.vue'), meta: { title: '公众号运营' } },
      { path: 'reports', component: () => import('../views/tenant/Reports.vue'), meta: { title: '统计报表' } },
      { path: 'system', component: () => import('../views/tenant/System.vue'), meta: { title: '系统配置' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/tenant/login' }
]

export function setupGuard(router: any) {
  router.beforeEach((to: any) => {
    const realm = to.meta?.realm
    if (realm && !to.path.endsWith('/login') && !getToken(realm)) {
      return realm === 'platform' ? '/platform/login' : '/tenant/login'
    }
    if (realm && to.path.endsWith('/login') && getToken(realm)) {
      return realm === 'platform' ? '/platform/dashboard' : '/tenant/dashboard'
    }
    return true
  })
}
