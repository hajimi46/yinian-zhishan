import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'
import type { MenuNode } from '@/api/types'

/** 静态路由：登录页 + 所有无需菜单展示的隐藏路由（编辑页等） */
const constantRoutes: RouteRecordRaw[] = [
  {
    path: '/Login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/Placeholder.vue'),
    meta: { title: '无权限', public: true }
  }
]

/** 隐藏的编辑类路由（不在侧边菜单出现，但可直接访问） */
const hiddenRoutes: RouteRecordRaw[] = [
  { path: 'Activity/Edit/:id?', name: 'ActivityEdit', component: () => import('@/views/activity/Edit.vue'), meta: { title: '活动编辑', hidden: true } },
  { path: 'Activity/Signups/:id', name: 'ActivitySignups', component: () => import('@/views/activity/Signups.vue'), meta: { title: '报名名单', hidden: true } },
  { path: 'Donation/Edit/:id?', name: 'DonationEdit', component: () => import('@/views/donation/Edit.vue'), meta: { title: '捐赠编辑', hidden: true } },
  { path: 'Elder/Edit/:id?', name: 'ElderEdit', component: () => import('@/views/elder/Edit.vue'), meta: { title: '老人编辑', hidden: true } },
  { path: 'Article/Edit/:id?', name: 'ArticleEdit', component: () => import('@/views/article/Edit.vue'), meta: { title: '资讯编辑', hidden: true } }
]

/**
 * 权限码 -> 真实页面组件映射（阶段2已实现的页面）。
 * 未列出的菜单继续使用占位页，后续阶段逐一替换。
 */
const PAGE_MAP: Record<string, () => Promise<any>> = {
  'workbench:view:query': () => import('@/views/Workbench.vue'),
  'activity:list:query': () => import('@/views/activity/List.vue'),
  'activity:signup:query': () => import('@/views/activity/Signups.vue'),
  'user:volunteer:query': () => import('@/views/user/Volunteer.vue'),
  'user:enterprise:query': () => import('@/views/user/Enterprise.vue'),
  'commendation:view:query': () => import('@/views/Commendation.vue'),
  'elder:list:query': () => import('@/views/elder/List.vue'),
  'elder:meal:query': () => import('@/views/elder/Meal.vue'),
  'donation:list:query': () => import('@/views/donation/List.vue'),
  'donation:audit:query': () => import('@/views/donation/List.vue'),
  'article:list:query': () => import('@/views/article/List.vue'),
  'stat:user:query': () => import('@/views/stat/User.vue'),
  'stat:elder:query': () => import('@/views/stat/Elder.vue'),
  'stat:volunteer:query': () => import('@/views/stat/Volunteer.vue'),
  'stat:donation:query': () => import('@/views/stat/Donation.vue')
}

function resolveComponent(code: string) {
  return PAGE_MAP[code] || (() => import('@/views/Placeholder.vue'))
}

const router = createRouter({
  history: createWebHistory(),
  routes: constantRoutes
})

/** 从后端菜单树生成动态路由，挂载在 MainLayout 下 */
function buildRoutes(menus: MenuNode[]): RouteRecordRaw[] {
  const children: RouteRecordRaw[] = []
  for (const m of menus) {
    if (m.type !== 'menu' || !m.path) continue
    children.push({
      // name 用 code 保证唯一（去掉冒号等非法字符友好）
      name: 'M_' + m.code.replace(/[^A-Za-z0-9_]/g, '_'),
      path: m.path.replace(/^\//, ''),
      component: resolveComponent(m.code),
      meta: { title: m.name, code: m.code, icon: m.icon }
    })
    if (m.children?.length) {
      children.push(...buildRoutes(m.children))
    }
  }
  return children
}

/** 登录成功后调用：注册动态路由 + 隐藏路由 */
export function registerDynamicRoutes() {
  const store = useUserStore()
  // 防止重复注册
  if (router.hasRoute('MainLayout')) {
    router.removeRoute('MainLayout')
  }
  const dynamicChildren = [...buildRoutes(store.menus), ...hiddenRoutes]
  // 首页重定向到用户拥有的第一个菜单（受限账号可能没有工作台权限）
  const firstMenuPath = store.menus.find((m) => m.type === 'menu' && m.path)?.path || '/Workbench'
  router.addRoute({
    path: '/',
    name: 'MainLayout',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      { path: '', redirect: firstMenuPath },
      ...dynamicChildren
    ]
  })
  // 兜底：未匹配路由
  if (router.hasRoute('NotFound')) router.removeRoute('NotFound')
  router.addRoute({ path: '/:pathMatch(.*)*', name: 'NotFound', redirect: '/Workbench' })
}

let dynamicRegistered = false

router.beforeEach((to) => {
  const store = useUserStore()
  if (to.meta.public) {
    return true
  }
  if (!store.isLoggedIn) {
    return { path: '/Login', query: { redirect: to.fullPath } }
  }
  // 已登录但动态路由尚未注册：注册后重新进入当前导航，保证组件可匹配
  if (!dynamicRegistered && store.menus.length > 0) {
    registerDynamicRoutes()
    dynamicRegistered = true
    return to.fullPath
  }
  return true
})

export default router
