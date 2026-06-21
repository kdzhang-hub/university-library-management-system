<template>
  <div class="page">
    <PageHeader title="借阅记录查询" subtitle="按读者、书号、状态和时间范围查询借阅明细" />
    <div class="toolbar">
      <el-input v-model="query.readerCardNo" clearable placeholder="借书证号" style="width: 170px" />
      <el-input v-model="query.isbn" clearable placeholder="ISBN" style="width: 170px" />
      <el-select v-model="query.status" clearable placeholder="状态" style="width: 130px"
        ><el-option label="借出" value="借出" /><el-option label="已归还" value="已归还"
      /></el-select>
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
      />
      <el-button type="primary" :icon="Search" @click="loadData(true)">查询</el-button>
      <el-button :icon="Warning" @click="loadOverdue">超期未还</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="department" label="单位" min-width="130" />
        <el-table-column prop="reader_name" label="姓名" width="100" />
        <el-table-column prop="reader_card_no" label="借书证号" width="130" />
        <el-table-column prop="isbn" label="ISBN" min-width="140" />
        <el-table-column prop="title" label="书名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="borrow_date" label="借书日期" width="120" />
        <el-table-column prop="due_date" label="应还日期" width="120" />
        <el-table-column prop="actual_return_date" label="实际归还日期" width="130" />
        <el-table-column label="逾期天数" width="100">
          <template #default="{ row }">{{ row.overdue_days ?? calcOverdue(row) }}</template>
        </el-table-column>
        <el-table-column prop="fine_amount" label="罚款金额" width="110" />
        <el-table-column prop="payment_status" label="缴纳状态" width="110" />
      </el-table>
      <PaginationBar
        v-model:pageNo="pageNo"
        v-model:pageSize="pageSize"
        :total="total"
        @update:page-no="() => loadData()"
        @update:page-size="() => loadData()"
      />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, computed } from 'vue'
import { Search, Warning } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import { useUserStore } from '@/store/user'
import { getBorrowDetails, getOverdueStats } from '@/api/statistics'

const userStore = useUserStore()
const isReader = computed(() => userStore.roleName === '读者')
const rows = ref([])
const dateRange = ref([])
const query = reactive({ readerCardNo: isReader.value ? userStore.readerCardNo : '', isbn: '', status: '' })
const pageNo = ref(1)
const pageSize = ref(10)
const total = ref(0)

function normalize(row) {
  return {
    ...row,
    department: row.department || row.DEPARTMENT,
    reader_name: row.reader_name || row.readerName,
    reader_card_no: row.reader_card_no || row.readerCardNo,
    borrow_date: row.borrow_date || row.borrowDate,
    due_date: row.due_date || row.dueDate,
    actual_return_date: row.actual_return_date || row.actualReturnDate,
    fine_amount: row.fine_amount || row.fineAmount || 0,
    payment_status: row.payment_status || row.paymentStatus || ''
  }
}
function calcOverdue(row) {
  if (!row.due_date || row.actual_return_date) return 0
  const days = Math.floor((Date.now() - new Date(row.due_date).getTime()) / 86400000)
  return Math.max(0, days)
}
async function loadData(resetPage) {
  if (resetPage === true) pageNo.value = 1
  const data = await getBorrowDetails({
    pageNo: pageNo.value,
    pageSize: pageSize.value,
    startDate: dateRange.value?.[0] || undefined,
    endDate: dateRange.value?.[1] || undefined,
    readerCardNo: query.readerCardNo || undefined,
    isbn: query.isbn || undefined,
    status: query.status || undefined
  })
  total.value = data.total || 0
  rows.value = (data.records || []).map(normalize)
}
async function loadOverdue() {
  const data = await getOverdueStats()
  const list = Array.isArray(data) ? data : data?.records || []
  total.value = list.length
  pageNo.value = 1
  const start = (pageNo.value - 1) * pageSize.value
  rows.value = list.slice(start, start + pageSize.value).map(normalize)
}
loadData()
</script>
