import { createRouter, createWebHashHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Index.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/share/:code',
    name: 'Share',
    component: () => import('@/views/share/Index.vue'),
    meta: { title: '分享文件' },
  },
  {
    path: '/',
    component: () => import('@/layout/Index.vue'),
    redirect: '/space/mine',
    children: [
      { path: 'recent', name: 'Recent', component: () => import('@/views/recent/Index.vue'), meta: { title: '最近' } },
      { path: 'space/mine', name: 'MySpace', component: () => import('@/views/file/Index.vue'), meta: { title: '我的空间' } },
      { path: 'shared', name: 'Shared', component: () => import('@/views/shared/Index.vue'), meta: { title: '与我共享' } },
      { path: 'space/team/:deptId?', name: 'TeamSpace', component: () => import('@/views/file/Index.vue'), meta: { title: '团队空间' } },
      { path: 'file', redirect: '/space/mine' },
      { path: 'file/folder/:folderId', redirect: '/space/mine' },
      { path: 'trash', name: 'Trash', component: () => import('@/views/trash/Index.vue'), meta: { title: '回收站' } },
      { path: 'doc', name: 'Doc', component: () => import('@/views/doc/List.vue'), meta: { title: '在线文档' } },
      { path: 'doc/editor/:docId', name: 'DocEditor', component: () => import('@/views/doc/Editor.vue'), meta: { title: '文档编辑' } },
      { path: 'office/:fileId', name: 'OfficeEditor', component: () => import('@/views/office/Editor.vue'), meta: { title: '在线编辑' } },
      { path: 'system/user', name: 'SysUser', component: () => import('@/views/system/User.vue'), meta: { title: '用户管理' } },
      { path: 'system/role', name: 'SysRole', component: () => import('@/views/system/Role.vue'), meta: { title: '角色管理' } },
      { path: 'system/dept', name: 'SysDept', component: () => import('@/views/system/Dept.vue'), meta: { title: '部门管理' } },
      { path: 'system/menu', name: 'SysMenu', component: () => import('@/views/system/Menu.vue'), meta: { title: '菜单管理' } },
      { path: 'system/log', name: 'SysLog', component: () => import('@/views/system/Log.vue'), meta: { title: '操作日志' } },
      { path: 'dashboard', redirect: '/space/mine' },
      { path: 'test', name: 'Test', component: () => import('@/views/test/Simple.vue'), meta: { title: 'Test' } },
    ],
  },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
})

router.beforeEach(async (to, _from, next) => {
  document.title = (to.meta.title as string || '') + ' - eDoc'
  const userStore = useUserStore()
  if (to.path === '/login' || to.path.startsWith('/share/')) {
    return next()
  }
  if (!userStore.token) {
    return next('/login')
  }
  if (!userStore.userInfo) {
    await userStore.fetchUserInfo()
  }
  next()
})

export default router
