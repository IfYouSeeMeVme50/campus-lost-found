import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '../layouts/AppLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      component: AppLayout,
      children: [
        { path: '', name: 'home', component: () => import('../views/Home.vue') },
        { path: 'lost', name: 'lost', component: () => import('../views/ItemList.vue'), props: { type: 'lost' } },
        { path: 'found', name: 'found', component: () => import('../views/ItemList.vue'), props: { type: 'found' } },
        { path: 'item/:type/:id', name: 'item-detail', component: () => import('../views/ItemDetail.vue'), props: true },
        { path: 'publish', name: 'publish', component: () => import('../views/Publish.vue'), meta: { auth: true } },
        { path: 'my', name: 'my', component: () => import('../views/MyCenter.vue'), meta: { auth: true } },
        { path: 'messages', name: 'messages', component: () => import('../views/Messages.vue'), meta: { auth: true } },
        { path: 'admin', name: 'admin', component: () => import('../views/Admin.vue'), meta: { auth: true, admin: true } },
        { path: 'progress', name: 'progress', component: () => import('../views/Progress.vue') }
      ]
    },
    { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  let user: any = null
  try {
    user = JSON.parse(localStorage.getItem('user') || 'null')
  } catch {
    user = null
  }
  if (to.meta.auth && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && user?.role !== 'ADMIN') {
    return { path: '/' }
  }
  return true
})

export default router
