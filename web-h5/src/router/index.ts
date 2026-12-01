import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '../utils/session'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
    { path: '/', redirect: '/home' },
    { path: '/home', component: () => import('../views/Home.vue'), meta: { tab: true } },
    { path: '/schedule', component: () => import('../views/Schedule.vue'), meta: { tab: true } },
    { path: '/cards', component: () => import('../views/Cards.vue'), meta: { tab: true } },
    { path: '/orders', component: () => import('../views/Orders.vue'), meta: { tab: true } },
    { path: '/profile', component: () => import('../views/Profile.vue'), meta: { tab: true } },
    { path: '/checkin', component: () => import('../views/Checkin.vue') },
    { path: '/venue', component: () => import('../views/Venue.vue') },
    { path: '/coupons', component: () => import('../views/Coupons.vue') },
    { path: '/messages', component: () => import('../views/Messages.vue') },
    { path: '/body-tests', component: () => import('../views/BodyTests.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/home' }
  ]
})

router.beforeEach((to) => {
  const token = getToken()
  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && token) {
    return '/home'
  }
  return true
})

export default router
