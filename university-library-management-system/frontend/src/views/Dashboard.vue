<template>
  <div class="page">
    <PageHeader title="后台首页" subtitle="馆藏、借阅和罚款运行概览" />

    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon" style="background: #eff6ff; color: #3b82f6">
          <el-icon :size="24"><Reading /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">图书总数</div>
          <div class="value">{{ totals.books ?? '--' }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #fffbeb; color: #f59e0b">
          <el-icon :size="24"><Tickets /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">当前借出</div>
          <div class="value">{{ totals.borrowed ?? '--' }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #fef2f2; color: #ef4444">
          <el-icon :size="24"><WarningFilled /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">超期未还</div>
          <div class="value">{{ totals.overdue ?? '--' }}</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background: #ecfdf5; color: #10b981">
          <el-icon :size="24"><Money /></el-icon>
        </div>
        <div class="stat-info">
          <div class="label">未缴罚款</div>
          <div class="value">{{ totals.fines ?? '--' }}</div>
        </div>
      </div>
    </div>

    <div class="table-panel">
      <h3>快捷入口</h3>
      <div class="quick-grid">
        <el-button
          v-for="item in quickLinks"
          :key="item.path"
          :icon="item.icon"
          type="default"
          class="quick-btn"
          @click="$router.push(item.path)"
        >
          {{ item.title }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, onMounted } from 'vue'
import { Reading, Tickets, WarningFilled, Money } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { useUserStore } from '@/store/user'
import { getBooks } from '@/api/book'
import { getBorrows } from '@/api/borrow'
import { getUnpaidFines } from '@/api/fine'
import { getOverdueStats } from '@/api/statistics'

const userStore = useUserStore()
const totals = reactive({
  books: null,
  borrowed: null,
  overdue: null,
  fines: null
})

const quickLinks = computed(() => {
  const role = userStore.roleName
  if (role === '读者') {
    return [
      { title: '查询图书', path: '/books', icon: 'Reading' },
      { title: '个人借阅', path: '/profile', icon: 'Tickets' },
      { title: '我的罚款', path: '/fines', icon: 'Money' }
    ]
  }
  if (role === '系统管理员') {
    return [
      { title: '用户管理', path: '/users', icon: 'Avatar' },
      { title: '系统参数', path: '/configs', icon: 'Setting' },
      { title: '操作日志', path: '/logs', icon: 'Document' }
    ]
  }
  return [
    { title: '借书登记', path: '/borrow-book', icon: 'CirclePlus' },
    { title: '还书登记', path: '/return-book', icon: 'RefreshLeft' },
    { title: '罚款收缴', path: '/fines', icon: 'Money' },
    { title: '统计分析', path: '/statistics', icon: 'TrendCharts' }
  ]
})

async function loadData() {
  const results = await Promise.allSettled(
    [
      { label: 'books', promise: getBooks({ pageNo: 1, pageSize: 1 }) },
      { label: 'fines', promise: getUnpaidFines({}) },
      ...(userStore.roleName !== '读者'
        ? [
            { label: 'borrowPage', promise: getBorrows({ pageNo: 1, pageSize: 1, status: '借出' }) },
            { label: 'overdue', promise: getOverdueStats() }
          ]
        : [])
    ].map(({ label, promise }) => promise.then((value) => ({ label, value })).catch(() => ({ label, value: null })))
  )
  for (const r of results) {
    if (r.status === 'fulfilled' && r.value) {
      if (r.value.label === 'books') totals.books = r.value.value?.total || 0
      if (r.value.label === 'fines') totals.fines = r.value.value?.length || 0
      if (r.value.label === 'borrowPage') totals.borrowed = r.value.value?.total || 0
      if (r.value.label === 'overdue') totals.overdue = r.value.value?.length || 0
    }
  }
}

onMounted(loadData)
</script>

<style scoped>
.table-panel h3 {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 700;
}

/* ===== 统计卡片 ===== */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 22px 24px;
  background: #fff;
  border: 1px solid var(--border, #e2e8f0);
  border-radius: var(--radius, 10px);
  box-shadow: var(--shadow-sm, 0 1px 2px rgba(0, 0, 0, 0.05));
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
  cursor: default;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md, 0 4px 12px rgba(0, 0, 0, 0.08));
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-info .label {
  font-size: 12px;
  font-weight: 600;
  color: var(--text-muted, #64748b);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}

.stat-info .value {
  margin-top: 4px;
  font-size: 30px;
  font-weight: 800;
  color: var(--text, #1e293b);
  letter-spacing: -0.5px;
}

/* ===== 快捷入口 ===== */
.quick-grid {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.quick-btn {
  height: 48px;
  padding: 0 24px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  border: 1px solid var(--border, #e2e8f0);
  background: #f8fafc;
  transition: all 0.2s ease;
}

.quick-btn:hover {
  background: var(--primary-light, #eff6ff);
  border-color: var(--primary, #3b82f6);
  color: var(--primary, #3b82f6);
  transform: translateY(-1px);
  box-shadow: 0 2px 8px rgba(59, 130, 246, 0.12);
}

@media (max-width: 768px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 500px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
