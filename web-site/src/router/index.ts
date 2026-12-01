import { createRouter, createWebHistory } from 'vue-router'
import { siteState } from '../store/site'

const routes = [
  { path: '/', component: () => import('../views/Home.vue'), meta: { title: '力刻健身 LIKEFIT · 训练，是唯一的答案', desc: '城市精品健身空间，团课、私教、器械与恒温泳池，多门店通练，在线预约体验。' } },
  { path: '/stores', component: () => import('../views/Stores.vue'), meta: { title: '门店与场馆 · 力刻健身', desc: '力刻健身杭州门店，含地址、营业时间、设施与导航。' } },
  { path: '/stores/:id', component: () => import('../views/StoreDetail.vue'), meta: { title: '门店详情 · 力刻健身', desc: '门店环境、设施、教练与课程。' } },
  { path: '/courses', component: () => import('../views/Courses.vue'), meta: { title: '课程体系 · 力刻健身', desc: '团课、私教、小班与公开课，按难度与消耗次数选择。' } },
  { path: '/coaches', component: () => import('../views/Coaches.vue'), meta: { title: '教练团队 · 力刻健身', desc: '持证教练团队，擅长减脂、体态、力量与瑜伽。' } },
  { path: '/pricing', component: () => import('../views/Pricing.vue'), meta: { title: '会员价格 · 力刻健身', desc: '期限卡、次卡、储值卡与私教课时包。' } },
  { path: '/articles', component: () => import('../views/Articles.vue'), meta: { title: '训练手记 · 力刻健身', desc: '训练方法、营养建议与会员故事。' } },
  { path: '/articles/:id', component: () => import('../views/ArticleDetail.vue'), meta: { title: '训练手记 · 力刻健身', desc: '阅读力刻健身训练手记。' } },
  { path: '/about', component: () => import('../views/About.vue'), meta: { title: '关于力刻 · 力刻健身', desc: '力刻健身品牌故事、训练理念与团队。' } },
  { path: '/contact', component: () => import('../views/Contact.vue'), meta: { title: '预约体验 · 力刻健身', desc: '预约到店体验与免费体测。' } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.afterEach((to) => {
  const title = (to.meta.title as string) || '力刻健身 LIKEFIT'
  document.title = title
  let meta = document.querySelector('meta[name="description"]')
  if (!meta) {
    meta = document.createElement('meta')
    meta.setAttribute('name', 'description')
    document.head.appendChild(meta)
  }
  meta.setAttribute('content', (to.meta.desc as string) || '力刻健身，城市精品健身空间。')
  document.documentElement.lang = siteState.lang === 'en' ? 'en' : 'zh-CN'
})

export default router
