<template>
  <div class="page">
    <PageHeader title="还书登记" subtitle="可输入借阅编号，也可从未还记录中选择还书" />
    <div class="toolbar">
      <el-input v-model="borrowId" placeholder="借阅编号" style="width: 180px" />
      <el-date-picker v-model="returnDate" value-format="YYYY-MM-DD" type="date" placeholder="归还日期" />
      <el-button type="primary" :icon="RefreshLeft" @click="handleReturn(Number(borrowId))">还书</el-button>
      <el-button :icon="Search" @click="loadUnreturned">刷新未还记录</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="borrowId" label="借阅编号" width="100" />
        <el-table-column prop="readerCardNo" label="借书证号" width="130" />
        <el-table-column prop="isbn" label="ISBN" min-width="140" />
        <el-table-column prop="borrowDate" label="借书日期" width="120" />
        <el-table-column prop="dueDate" label="应还日期" width="120" />
        <el-table-column label="逾期天数" width="110">
          <template #default="{ row }">{{ overdueDays(row.dueDate) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }"
            ><el-button link type="primary" @click="handleReturn(row.borrowId)">还书</el-button></template
          >
        </el-table-column>
      </el-table>
      <PaginationBar
        v-model:page-no="page.pageNo"
        v-model:page-size="page.pageSize"
        :total="page.total"
        @update:page-no="loadUnreturned"
        @update:page-size="loadUnreturned"
      />
    </div>
    <el-alert v-if="result.visible" type="success" show-icon :closable="false">
      <template #title
        >还书成功，逾期天数：{{ result.overdueDays }}，预计罚款：{{ result.fineAmount }} 元，缴纳状态：{{
          result.paymentStatus
        }}</template
      >
    </el-alert>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { RefreshLeft, Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { getBorrows, returnBook } from '@/api/borrow'
import request from '@/api/request'

const borrowId = ref('')
const returnDate = ref('')
const rows = ref([])
const page = reactive({ pageNo: 1, pageSize: 10, total: 0 })
const result = reactive({ visible: false, overdueDays: 0, fineAmount: '0.00', paymentStatus: '无罚款' })

function daysBetween(a, b) {
  return Math.floor((new Date(a).getTime() - new Date(b).getTime()) / 86400000)
}
function overdueDays(dueDate) {
  const today = returnDate.value || new Date().toISOString().slice(0, 10)
  return Math.max(0, daysBetween(today, dueDate))
}
async function loadUnreturned() {
  const data = await getBorrows({ pageNo: page.pageNo, pageSize: page.pageSize, status: '借出' })
  rows.value = data.records || []
  page.total = data.total || 0
}
async function handleReturn(id) {
  if (!id) return ElMessage.warning('请输入或选择借阅编号')
  await ElMessageBox.confirm(`确认归还借阅编号 ${id}？`, '还书确认', { type: 'warning' })
  await returnBook(id, { returnDate: returnDate.value || undefined })
  // 从后端查询实际罚款记录，避免前端计算不一致
  try {
    // 注意：后端 FineMapper 返回的 Map key 是数据库列名（蛇形命名），不是实体字段（驼峰命名）
    const fines = await request({ url: '/api/fines/unpaid', method: 'get', params: { readerCardNo: undefined } })
    const fineForThis = Array.isArray(fines) ? fines.find((f) => String(f.borrow_id) === String(id)) : null
    result.visible = true
    if (fineForThis) {
      result.overdueDays = fineForThis.overdue_days || 0
      result.fineAmount = parseFloat(fineForThis.fine_amount || 0).toFixed(2)
      result.paymentStatus = fineForThis.payment_status || '未缴'
    } else {
      result.overdueDays = 0
      result.fineAmount = '0.00'
      result.paymentStatus = '无罚款'
    }
  } catch {
    result.visible = true
    result.overdueDays = 0
    result.fineAmount = '--'
    result.paymentStatus = '罚款查询失败，请到罚款管理核对'
  }
  await loadUnreturned()
  ElMessage.success('还书成功，借阅记录已刷新')
}
onMounted(async () => {
  await loadUnreturned()
})
</script>
