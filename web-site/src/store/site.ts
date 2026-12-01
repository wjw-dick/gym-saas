import { reactive } from 'vue'
import { siteHome } from '../api'

export type Lang = 'zh' | 'en'

const savedLang = (localStorage.getItem('site_lang') as Lang) || 'zh'
const queryTenant = new URLSearchParams(window.location.search).get('tenant')

export const siteState = reactive({
  tenantCode: queryTenant || localStorage.getItem('site_tenant') || import.meta.env.VITE_TENANT_CODE || 'demo',
  lang: savedLang,
  home: null as any,
  loading: false,
  error: ''
})

const dict: Record<string, { zh: string; en: string }> = {
  'nav.home': { zh: '首页', en: 'Home' },
  'nav.stores': { zh: '门店', en: 'Clubs' },
  'nav.courses': { zh: '课程', en: 'Classes' },
  'nav.coaches': { zh: '教练', en: 'Coaches' },
  'nav.pricing': { zh: '价格', en: 'Pricing' },
  'nav.articles': { zh: '资讯', en: 'Journal' },
  'nav.about': { zh: '关于', en: 'About' },
  'nav.contact': { zh: '预约体验', en: 'Book a tour' },
  'hero.tag': { zh: '城市精品健身空间 · 杭州', en: 'Premium fitness space · Hangzhou' },
  'hero.copy': { zh: '团课、私教、器械与恒温泳池。多门店通练，用一套系统记录你每一次训练、每一张卡与每一节课。', en: 'Group classes, personal training, strength floors and a heated pool. One membership across clubs, one record for every session.' },
  'hero.cta': { zh: '预约免费体验', en: 'Book a free trial' },
  'hero.cta2': { zh: '浏览课程', en: 'Explore classes' },
  'stat.clubs': { zh: '城市门店', en: 'Clubs' },
  'stat.members': { zh: '在练会员', en: 'Members' },
  'stat.classes': { zh: '每周课程', en: 'Weekly classes' },
  'about.eyebrow': { zh: '关于力刻', en: 'About LIKEFIT' },
  'about.title': { zh: '训练不是打卡，<br />是长期主义。', en: 'Training is not a check-in.<br />It is a long game.' },
  'about.copy': { zh: '力刻健身成立于 2018 年，从一家 300 平米的社区工作室，走到今天的多店精品连锁。我们把教练、课程、器械与会员卡账放在同一套系统里，让每一次到店、每一节团课、每一次私教都有记录。', en: 'Founded in 2018, LIKEFIT grew from a 300 sqm neighbourhood studio into a multi-club brand. Coaches, classes, equipment and memberships live in one system, so every visit and every session is traceable.' },
  'stores.eyebrow': { zh: '门店与场馆', en: 'Clubs & venues' },
  'stores.title': { zh: '在你生活的半径里，<br />总有一家店。', en: 'A club within<br />your daily radius.' },
  'courses.eyebrow': { zh: '课程体系', en: 'Class system' },
  'courses.title': { zh: '从第一节课，<br />到第 1000 节。', en: 'From class one<br />to class one thousand.' },
  'coaches.eyebrow': { zh: '教练团队', en: 'Coaching team' },
  'coaches.title': { zh: '专业的人，<br />带你走得更远。', en: 'Expert coaches.<br />Longer progress.' },
  'pricing.eyebrow': { zh: '会员与价格', en: 'Membership' },
  'pricing.title': { zh: '按你的节奏，<br />选一张卡。', en: 'Choose the card<br />that fits your rhythm.' },
  'articles.eyebrow': { zh: '训练手记', en: 'Journal' },
  'articles.title': { zh: '把训练，<br />写进日常。', en: 'Make training<br />part of the day.' },
  'cta.title': { zh: '第一次来？<br />先练一节再说。', en: 'First time here?<br />Start with one class.' },
  'cta.copy': { zh: '留下联系方式，会籍顾问会在营业时间内联系你，安排一次免费体验与体测。', en: 'Leave your contact and a membership advisor will arrange a free trial and body assessment during opening hours.' },
  'lead.title': { zh: '预约到店体验', en: 'Book a visit' },
  'lead.sub': { zh: '填写信息，我们会在 24 小时内联系你。', en: 'Leave your details. We reply within 24 hours.' },
  'lead.name': { zh: '称呼', en: 'Name' },
  'lead.phone': { zh: '手机号', en: 'Phone' },
  'lead.store': { zh: '意向门店', en: 'Preferred club' },
  'lead.remark': { zh: '想练什么（选填）', en: 'Goals (optional)' },
  'lead.submit': { zh: '提交预约', en: 'Submit' },
  'lead.success': { zh: '预约已提交', en: 'Request received' },
  'lead.successSub': { zh: '会籍顾问会尽快联系你，请保持电话畅通。', en: 'An advisor will contact you shortly. Please keep your phone available.' },
  'common.viewAll': { zh: '查看全部', en: 'View all' },
  'common.book': { zh: '预约体验', en: 'Book a trial' },
  'common.details': { zh: '了解详情', en: 'Details' }
}

export function t(key: string): string {
  const item = dict[key]
  if (!item) return key
  return item[siteState.lang] || item.zh
}

export function content(item: any, field = 'title'): string {
  if (!item) return ''
  if (siteState.lang === 'en') {
    return item[`${field}En`] || item[field] || ''
  }
  return item[field] || ''
}

export function setLang(lang: Lang) {
  siteState.lang = lang
  localStorage.setItem('site_lang', lang)
  document.documentElement.lang = lang === 'en' ? 'en' : 'zh-CN'
}

export async function loadHome(force = false) {
  if (siteState.home && !force) return siteState.home
  siteState.loading = true
  siteState.error = ''
  try {
    siteState.home = await siteHome(siteState.tenantCode)
    localStorage.setItem('site_tenant', siteState.tenantCode)
    return siteState.home
  } catch (e: any) {
    siteState.error = e?.message || '官网数据加载失败'
    throw e
  } finally {
    siteState.loading = false
  }
}

export function storeImage(store: any, index: number): string {
  if (store?.images) {
    const first = String(store.images).split(',')[0]
    if (first) return first
  }
  const fallbacks = [
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=modern%20boutique%20gym%20interior%20with%20black%20steel%20equipment%2C%20warm%20wood%20floors%2C%20large%20windows%2C%20editorial%20architecture%20photography&image_size=landscape_4_3',
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=premium%20fitness%20studio%20with%20dumbbell%20racks%20and%20cardio%20machines%2C%20moody%20lighting%2C%20black%20and%20orange%20accents%2C%20wide%20shot&image_size=landscape_4_3',
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=indoor%20swimming%20pool%20in%20luxury%20gym%2C%20calm%20blue%20water%2C%20clean%20modern%20architecture%2C%20editorial%20photography&image_size=landscape_4_3'
  ]
  return fallbacks[index % fallbacks.length]
}

export function coachImage(coach: any, index: number): string {
  if (coach?.avatar) return coach.avatar
  const fallbacks = [
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20male%20fitness%20coach%20portrait%2C%20athletic%20build%2C%20black%20training%20shirt%2C%20dark%20studio%20background%2C%20dramatic%20lighting%2C%20editorial%20photography&image_size=portrait_4_3',
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20female%20yoga%20coach%20portrait%2C%20calm%20confident%20expression%2C%20dark%20studio%20background%2C%20soft%20dramatic%20lighting%2C%20editorial%20photography&image_size=portrait_4_3',
    'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=professional%20male%20cycling%20coach%20portrait%2C%20athletic%2C%20black%20sportswear%2C%20moody%20gym%20background%2C%20editorial%20photography&image_size=portrait_4_3'
  ]
  return fallbacks[index % fallbacks.length]
}
