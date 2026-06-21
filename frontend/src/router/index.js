import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import Layout from '@/layout/Layout.vue'

const can = (...permissions) => permissions

export const routes = [
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue'), meta: { public: true } },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '后台首页', icon: 'DataBoard' }
      },
      {
        path: 'books',
        name: 'BookManage',
        component: () => import('@/views/BookManage.vue'),
        meta: { title: '图书管理', icon: 'Reading', permissions: can('BOOK_QUERY', 'BOOK_MANAGE') }
      },
      {
        path: 'publishers',
        name: 'PublisherManage',
        component: () => import('@/views/PublisherManage.vue'),
        meta: { title: '出版社管理', icon: 'OfficeBuilding', permissions: can('BOOK_MANAGE') }
      },
      {
        path: 'categories',
        name: 'CategoryManage',
        component: () => import('@/views/CategoryManage.vue'),
        meta: { title: '图书类别', icon: 'Collection', permissions: can('BOOK_MANAGE') }
      },
      {
        path: 'locations',
        name: 'LocationManage',
        component: () => import('@/views/LocationManage.vue'),
        meta: { title: '书架位置', icon: 'Location', permissions: can('BOOK_MANAGE') }
      },
      {
        path: 'reader-types',
        name: 'ReaderTypeManage',
        component: () => import('@/views/ReaderTypeManage.vue'),
        meta: {
          title: '读者类型',
          icon: 'SetUp',
          permissions: can('CONFIG_MANAGE', 'READER_MANAGE', 'BORROW_MANAGE', 'PROFILE_VIEW')
        }
      },
      {
        path: 'readers',
        name: 'ReaderManage',
        component: () => import('@/views/ReaderManage.vue'),
        meta: { title: '读者管理', icon: 'User', permissions: can('READER_MANAGE') }
      },
      {
        path: 'borrow-book',
        name: 'BorrowBook',
        component: () => import('@/views/BorrowBook.vue'),
        meta: { title: '借书登记', icon: 'CirclePlus', permissions: can('BORROW_MANAGE') }
      },
      {
        path: 'return-book',
        name: 'ReturnBook',
        component: () => import('@/views/ReturnBook.vue'),
        meta: { title: '还书登记', icon: 'RefreshLeft', permissions: can('BORROW_MANAGE') }
      },
      {
        path: 'renew-book',
        name: 'RenewBook',
        component: () => import('@/views/RenewBook.vue'),
        meta: { title: '续借处理', icon: 'Refresh', permissions: can('BORROW_QUERY', 'BORROW_MANAGE') }
      },
      {
        path: 'fines',
        name: 'FineManage',
        component: () => import('@/views/FineManage.vue'),
        meta: { title: '罚款管理', icon: 'Money', permissions: can('FINE_MANAGE', 'BORROW_QUERY', 'PROFILE_VIEW') }
      },
      {
        path: 'borrow-records',
        name: 'BorrowRecord',
        component: () => import('@/views/BorrowRecord.vue'),
        meta: { title: '借阅记录', icon: 'Tickets', permissions: can('BORROW_QUERY', 'BORROW_MANAGE') }
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: () => import('@/views/Statistics.vue'),
        meta: { title: '统计分析', icon: 'TrendCharts', permissions: can('BORROW_MANAGE') }
      },
      {
        path: 'users',
        name: 'UserManage',
        component: () => import('@/views/UserManage.vue'),
        meta: { title: '用户管理', icon: 'Avatar', permissions: can('USER_MANAGE') }
      },
      {
        path: 'configs',
        name: 'SysConfig',
        component: () => import('@/views/SysConfig.vue'),
        meta: { title: '系统参数', icon: 'Setting', permissions: can('CONFIG_MANAGE') }
      },
      {
        path: 'logs',
        name: 'AuditLog',
        component: () => import('@/views/AuditLog.vue'),
        meta: { title: '操作日志', icon: 'Document', permissions: can('AUDIT_VIEW') }
      },
      {
        path: 'roles',
        name: 'RoleManage',
        component: () => import('@/views/RoleManage.vue'),
        meta: { title: '角色权限', icon: 'Key', permissions: can('ROLE_MANAGE') }
      },
      {
        path: 'inventory',
        name: 'BookInventory',
        component: () => import('@/views/BookInventory.vue'),
        meta: { title: '库存查询', icon: 'Box', permissions: can('BOOK_QUERY', 'BOOK_MANAGE') }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', icon: 'UserFilled' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach(async (to) => {
  const store = useUserStore()
  if (to.meta.public) return true
  await store.restoreSession()
  if (!store.isLoggedIn) return '/login'
  if (store.mustChangePassword && to.path !== '/profile') return '/profile?forcePasswordChange=1'
  const permissions = to.meta.permissions || []
  if (permissions.length && !permissions.some((item) => store.permissions.includes(item))) return '/dashboard'
  return true
})

export default router
