<template>
  <el-container class="app-shell">
    <el-aside width="232px" class="sidebar">
      <div class="brand">
        <el-icon><Reading /></el-icon>
        <span>高校图书借阅</span>
      </div>
      <el-menu :default-active="$route.path" router class="side-menu">
        <el-menu-item v-for="item in menus" :key="item.path" :index="`/${item.path}`">
          <el-icon><component :is="item.meta.icon" /></el-icon>
          <span>{{ item.meta.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="topbar">
        <div>
          <h1>{{ $route.meta.title || '后台首页' }}</h1>
          <span class="muted">高校图书借阅管理系统</span>
        </div>
        <div class="userbox">
          <el-tag type="success">{{ userStore.roleName }}</el-tag>
          <span>{{ userStore.username }}</span>
          <el-button :icon="SwitchButton" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { SwitchButton } from '@element-plus/icons-vue'
import { routes } from '@/router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const menus = computed(() => {
  const children = routes.find((item) => item.path === '/')?.children || []
  return children.filter((item) => {
    const permissions = item.meta?.permissions || []
    return permissions.length === 0 || permissions.some((permission) => userStore.permissions.includes(permission))
  })
})

async function handleLogout() {
  userStore.logout()
  router.replace('/login')
}
</script>

<style scoped>
.app-shell {
  min-height: 100vh;
}

/* ===== 侧边栏 ===== */
.sidebar {
  background: linear-gradient(180deg, #0f172a 0%, #1e293b 100%);
  color: #fff;
  box-shadow: 2px 0 12px rgba(0, 0, 0, 0.15);
  position: relative;
  z-index: 10;
}

.brand {
  height: 72px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
  font-size: 19px;
  font-weight: 800;
  letter-spacing: 0.5px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.03);
}

.brand .el-icon {
  font-size: 24px;
  color: #60a5fa;
}

.side-menu {
  border-right: 0;
  background: transparent;
  padding: 8px 0;
}

.side-menu :deep(.el-menu-item) {
  color: #94a3b8;
  margin: 2px 10px;
  border-radius: 8px;
  height: 44px;
  line-height: 44px;
  font-size: 14px;
  font-weight: 500;
  transition: all 0.2s ease;
}

.side-menu :deep(.el-menu-item .el-icon) {
  font-size: 18px;
  color: #64748b;
  transition: color 0.2s ease;
}

.side-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #e2e8f0;
}
.side-menu :deep(.el-menu-item:hover .el-icon) {
  color: #93c5fd;
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.3), rgba(37, 99, 235, 0.2));
  color: #fff;
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.15);
}
.side-menu :deep(.el-menu-item.is-active .el-icon) {
  color: #60a5fa;
}

/* ===== 顶栏 ===== */
.topbar {
  height: 72px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--surface, #fff);
  border-bottom: 1px solid var(--border, #e2e8f0);
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
  padding: 0 24px;
}

.topbar h1 {
  margin: 0 0 4px;
  font-size: 19px;
  font-weight: 700;
  color: #1e293b;
}

.userbox {
  display: flex;
  gap: 14px;
  align-items: center;
}

.userbox .el-tag {
  font-weight: 600;
  padding: 4px 12px;
  border-radius: 6px;
}

.userbox > span {
  font-weight: 500;
  color: #475569;
}

/* ===== 主内容区 ===== */
.main {
  padding: 20px 24px;
  background: var(--bg, #f0f4f8);
  min-height: calc(100vh - 72px);
}
</style>
