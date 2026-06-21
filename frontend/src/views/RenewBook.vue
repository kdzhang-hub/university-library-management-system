<template>
  <div class="page">
    <PageHeader title="续借处理" subtitle="未归还、未超期且未续借过的记录可续借一次" />
    <div class="toolbar">
      <el-input v-model="query.readerCardNo" clearable placeholder="借书证号" style="width: 180px" />
      <el-input v-model="query.isbn" clearable placeholder="ISBN" style="width: 180px" />
      <el-button type="primary" :icon="Search" @click="loadData">查询未还记录</el-button>
    </div>
    <div class="table-panel">
      <el-table :data="rows" border>
        <el-table-column prop="borrowId" label="借阅编号" width="100" />
        <el-table-column prop="readerCardNo" label="借书证号" width="130" />
        <el-table-column prop="isbn" label="ISBN" min-width="150" />
        <el-table-column prop="borrowDate" label="借书日期" width="120" />
        <el-table-column prop="dueDate" label="应还日期" width="120" />
        <el-table-column prop="renewCount" label="续借次数" width="100" />
        <el-table-column label="状态说明" min-width="160">
          <template #default="{ row }">{{ canRenew(row).text }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }"
            ><el-button link type="primary" :disabled="!canRenew(row).ok" @click="renew(row)">续借</el-button></template
          >
        </el-table-column>
      </el-table>
    </div>
    <el-alert v-if="message" type="success" show-icon :closable="false" :title="message" />
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import { getBorrows, renewBook } from '@/api/borrow'

const rows = ref([])
const message = ref('')
const query = reactive({ readerCardNo: '', isbn: '' })

function canRenew(row) {
  const today = new Date().toISOString().slice(0, 10)
  if (row.renewCount > 0) return { ok: false, text: '已续借，不能再次续借' }
  if (row.dueDate < today) return { ok: false, text: '已超期，不能续借' }
  return { ok: true, text: '可续借' }
}
async function loadData() {
  const data = await getBorrows({
    pageNo: 1,
    pageSize: 100,
    status: '借出',
    readerCardNo: query.readerCardNo,
    isbn: query.isbn
  })
  rows.value = data.records || []
}
async function renew(row) {
  await renewBook(row.borrowId)
  await loadData()
  message.value = `借阅编号 ${row.borrowId} 续借成功，新应还日期已刷新`
  ElMessage.success('续借成功，借阅记录已刷新')
}
onMounted(loadData)
</script>
