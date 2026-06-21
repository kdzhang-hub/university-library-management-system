<template>
  <div class="page">
    <PageHeader title="统计分析" subtitle="按类别、读者和单位统计借阅情况">
      <el-button :icon="Download" @click="exportServerExcel">导出 Excel</el-button>
      <el-button :icon="Printer" @click="printTable(active + 'Table')">打印</el-button>
    </PageHeader>
    <div class="toolbar">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
      />
      <el-button type="primary" :icon="Search" @click="loadAll">查询</el-button>
    </div>
    <el-tabs v-model="active">
      <el-tab-pane label="按类别" name="category">
        <div id="categoryTable" class="table-panel">
          <el-table :data="categoryRows" border
            ><el-table-column prop="category_name" label="类别" /><el-table-column
              prop="borrow_total"
              label="借阅总次数"
              sortable /><el-table-column prop="current_borrowed" label="当前被借数量" sortable
          /></el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="按读者" name="reader">
        <div id="readerTable" class="table-panel">
          <el-table :data="readerRows" border
            ><el-table-column prop="reader_card_no" label="借书证号" /><el-table-column
              prop="reader_name"
              label="姓名" /><el-table-column prop="department" label="单位" /><el-table-column
              prop="borrow_total"
              label="借阅总次数"
              sortable /><el-table-column prop="current_borrowed" label="当前借书数量" sortable /><el-table-column
              prop="fine_total"
              label="累计罚款金额"
              sortable
          /></el-table>
        </div>
      </el-tab-pane>
      <el-tab-pane label="按单位" name="department">
        <div id="departmentTable" class="table-panel">
          <el-table :data="departmentRows" border
            ><el-table-column prop="department" label="单位" /><el-table-column
              prop="borrow_total"
              label="总借阅次数"
              sortable
          /></el-table>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Download, Printer } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import {
  getCategoryStats,
  getReaderStats,
  getDepartmentStats,
  exportCategoryExcel,
  exportReaderExcel,
  exportDepartmentExcel
} from '@/api/statistics'

const active = ref('category')
const dateRange = ref([])
const categoryRows = ref([])
const readerRows = ref([])
const departmentRows = ref([])

function params() {
  return { startDate: dateRange.value?.[0], endDate: dateRange.value?.[1] }
}
function normalizeList(list) {
  return (list || []).map((row) => {
    const result = {}
    Object.keys(row).forEach((key) => {
      result[key.toLowerCase()] = row[key]
    })
    return result
  })
}
async function loadAll() {
  const [cat, reader, dept] = await Promise.all([
    getCategoryStats(params()),
    getReaderStats(params()),
    getDepartmentStats(params())
  ])
  categoryRows.value = normalizeList(cat)
  readerRows.value = normalizeList(reader)
  departmentRows.value = normalizeList(dept)
}
/** 服务端导出：调用后端 Apache POI 生成 Excel（与后端统计口径完全一致） */
function downloadBase64(base64, filename) {
  const link = document.createElement('a')
  link.href = 'data:application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;base64,' + base64
  link.download = filename
  link.click()
}
async function exportServerExcel() {
  try {
    const p = params()
    const [cat, reader, dept] = await Promise.all([
      exportCategoryExcel(p),
      exportReaderExcel(p),
      exportDepartmentExcel(p)
    ])
    downloadBase64(cat.base64, '图书类别统计.xlsx')
    setTimeout(() => downloadBase64(reader.base64, '读者借阅统计.xlsx'), 300)
    setTimeout(() => downloadBase64(dept.base64, '单位借阅统计.xlsx'), 600)
    ElMessage.success('导出完成，请查看下载文件')
  } catch {
    ElMessage.error('Excel 导出失败，请稍后重试')
  }
}
function printTable(tableId) {
  const el = document.getElementById(tableId) || document.querySelector('.el-table__body')
  if (!el) {
    ElMessage.warning('未找到可打印的内容')
    return
  }
  const win = window.open('', '_blank', 'width=900,height=600')
  win.document.write(`
    <html><head><title>打印</title>
    <style>
      body { font-family: sans-serif; padding: 20px; }
      table { border-collapse: collapse; width: 100%; }
      th, td { border: 1px solid #333; padding: 6px 10px; text-align: left; }
      th { background: #f0f0f0; }
    </style></head><body>
    <h2>${document.title}</h2>
    ${el.outerHTML}
    </body></html>
  `)
  win.document.close()
  win.focus()
  setTimeout(() => win.print(), 300)
}
onMounted(loadAll)
</script>
