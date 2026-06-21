<template>
  <div class="page">
    <PageHeader title="图书库存查询" subtitle="查看馆藏图书的品种、数量和存放位置" />
    <div class="toolbar">
      <el-input v-model="search.isbn" clearable placeholder="ISBN" style="width: 180px" @keyup.enter="loadData" />
      <el-input v-model="search.title" clearable placeholder="书名" style="width: 200px" @keyup.enter="loadData" />
      <el-select v-model="search.status" clearable placeholder="状态" style="width: 120px">
        <el-option label="正常" value="正常" />
        <el-option label="剔旧" value="剔旧" />
      </el-select>
      <el-button type="primary" :icon="Search" @click="loadData">查询</el-button>
      <el-button :icon="Refresh" @click="resetSearch">重置</el-button>
    </div>
    <el-card>
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="isbn" label="ISBN" width="160" />
        <el-table-column prop="title" label="书名" min-width="200" />
        <el-table-column prop="category_name" label="类别" width="120" />
        <el-table-column prop="publisher_name" label="出版社" width="160" />
        <el-table-column prop="collection_count" label="馆藏数量" width="100" align="right" />
        <el-table-column prop="available_count" label="可借数量" width="100" align="right" />
        <el-table-column label="存放位置" min-width="200">
          <template #default="{ row }">
            <template v-if="row.area_name"> {{ row.area_name }} / {{ row.shelf_no }} / {{ row.layer_desc }} </template>
            <span v-else class="muted">未设置</span>
          </template>
        </el-table-column>
        <el-table-column prop="book_status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.book_status === '正常' ? 'success' : 'danger'" size="small">
              {{ row.book_status }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <PaginationBar
        v-model:pageNo="pageNo"
        v-model:pageSize="pageSize"
        :total="total"
        @update:page-no="onPageChange"
        @update:page-size="onPageChange"
      />
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import PaginationBar from '@/components/PaginationBar.vue'
import request from '@/api/request'

const loading = ref(false)
const allData = ref([])
const tableData = ref([])
const pageNo = ref(1)
const pageSize = ref(15)
const total = ref(0)
const search = reactive({ isbn: '', title: '', status: '' })

async function loadData() {
  loading.value = true
  try {
    const data = await request({ url: '/api/statistics/inventory', method: 'get' })
    const list = Array.isArray(data) ? data : data?.records || []
    // 前端筛选（后端 inventory 接口暂不支持筛选参数）
    const filtered = list.filter((row) => {
      if (search.isbn && !(row.isbn || '').includes(search.isbn)) return false
      if (search.title && !(row.title || '').includes(search.title)) return false
      if (search.status && row.book_status !== search.status) return false
      return true
    })
    allData.value = filtered
    total.value = filtered.length
    pageNo.value = 1
    const start = (pageNo.value - 1) * pageSize.value
    tableData.value = filtered.slice(start, start + pageSize.value)
  } catch {
    allData.value = []
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function onPageChange() {
  const start = (pageNo.value - 1) * pageSize.value
  tableData.value = allData.value.slice(start, start + pageSize.value)
}

function resetSearch() {
  search.isbn = ''
  search.title = ''
  search.status = ''
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.page {
  display: grid;
  gap: 16px;
}
.muted {
  color: #9ca3af;
}
</style>
